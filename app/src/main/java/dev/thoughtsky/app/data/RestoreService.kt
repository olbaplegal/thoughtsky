package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.TEMPLATES_FOLDER
import dev.thoughtsky.app.domain.ATTACHMENTS_DIR
import dev.thoughtsky.app.domain.NoteMeta
import dev.thoughtsky.app.domain.TRASH_PREFIX
import dev.thoughtsky.app.domain.uniqueFileName
import kotlinx.serialization.SerializationException
import java.io.ByteArrayInputStream
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipException
import java.util.zip.ZipInputStream

/** How a restore ended (BKP-02). */
enum class RestoreResult { RESTORED, INVALID, FAILED }

private const val EXTENSION = ".md"
private const val END_RECORD_SIZE = 22
private const val MAX_COMMENT = 0xFFFF

/**
 * Restores a backup made by [BackupService] into the notes folder of [store] without deleting or
 * overwriting anything (BKP-02): a note whose bytes are already there under its name or a ` 2`, ` 3`… copy is skipped, one with
 * different bytes enters as ` 2`, ` 3`…; trashed notes go back to `.lixeira/`; the files of `anexos/` that are missing are copied and the existing ones stay unchanged; the templates of `Modelos/` (MOD-04) enter as the notes do (same bytes: skipped; other bytes: ` 2`…). The pinned, locked and
 * archived marks of the backup are added to the current ones under the final names.
 * Runs under the [repository] lock, which re-reads the lists afterwards.
 */
class RestoreService(
    private val repository: NoteRepository,
    private val store: NoteFileStore,
    private val metaStore: MetaStore = MetaStore(store.root),
) {

    /** Restores the zip read from [input]; closing [input] is up to the caller. */
    suspend fun restore(input: InputStream): RestoreResult = repository.exclusive {
        val backup = try {
            readBackup(input) ?: return@exclusive RestoreResult.INVALID
        } catch (e: ZipException) {
            return@exclusive RestoreResult.INVALID
        } catch (e: EOFException) {
            return@exclusive RestoreResult.INVALID
        } catch (e: IOException) {
            return@exclusive RestoreResult.FAILED
        }
        try {
            copy(backup)
            RestoreResult.RESTORED
        } catch (e: IOException) {
            RestoreResult.FAILED
        }
    }

    private class Backup(
        val notes: Map<String, ByteArray>,
        val trash: Map<String, ByteArray>,
        val meta: ByteArray?,
        val attachments: Map<String, ByteArray>,
        val templates: Map<String, ByteArray>,
    )

    /** The accepted entries of the zip, or null when it has no note and no `.thoughtsky.json`. */
    private fun readBackup(input: InputStream): Backup? {
        val bytes = input.readBytes()
        // A zip cut short loses its end record; ZipInputStream alone would read the entries before the cut.
        if (!hasEndRecord(bytes)) return null
        val notes = sortedMapOf<String, ByteArray>()
        val trash = sortedMapOf<String, ByteArray>()
        val attachments = sortedMapOf<String, ByteArray>()
        val templates = sortedMapOf<String, ByteArray>()
        var meta: ByteArray? = null
        val zip = ZipInputStream(ByteArrayInputStream(bytes), Charsets.UTF_8)
        while (true) {
            val entry = zip.nextEntry ?: break
            if (entry.isDirectory) continue
            val name = entry.name
            when {
                name == META_FILE_NAME -> meta = zip.readBytes()
                // A backup of before the rename has the marks under the old name (the new one wins if both are there).
                name == OLD_META_FILE_NAME -> zip.readBytes().let { if (meta == null) meta = it }
                name.startsWith(TRASH_PREFIX) && isNoteName(name.removePrefix(TRASH_PREFIX)) ->
                    trash[name.removePrefix(TRASH_PREFIX)] = zip.readBytes()
                isNoteName(name) -> notes[name] = zip.readBytes()
                name.startsWith("$TEMPLATES_FOLDER/") && isNoteName(name.removePrefix("$TEMPLATES_FOLDER/")) ->
                    templates[name.removePrefix("$TEMPLATES_FOLDER/")] = zip.readBytes()
                name.startsWith("$ATTACHMENTS_DIR/") && isAttachmentName(name.removePrefix("$ATTACHMENTS_DIR/")) ->
                    attachments[name.removePrefix("$ATTACHMENTS_DIR/")] = zip.readBytes()
                // Anything else, including paths outside the folder (`../x.md`, `/x.md`), is ignored.
            }
        }
        if (notes.isEmpty() && trash.isEmpty() && meta == null) return null
        return Backup(notes, trash, meta, attachments, templates)
    }

    /** True when [bytes] ends with a zip "end of central directory" record (signature `PK 5 6`, then up to 64 KiB of comment). */
    private fun hasEndRecord(bytes: ByteArray): Boolean {
        val last = bytes.size - END_RECORD_SIZE
        val first = maxOf(0, last - MAX_COMMENT)
        return (last downTo first).any { i ->
            bytes[i] == 0x50.toByte() && bytes[i + 1] == 0x4B.toByte() && bytes[i + 2] == 5.toByte() && bytes[i + 3] == 6.toByte()
        }
    }

    /** A plain `<name>.md` file name: no folder part, so it cannot point outside the folder. */
    private fun isNoteName(name: String) =
        name.endsWith(EXTENSION) && name.length > EXTENSION.length && '/' !in name && '\\' !in name

    /** A plain file name for `anexos/`: no folder part, no `\\`, not `.` or `..`, so it cannot point outside it (`a..b.jpg` is fine). */
    private fun isAttachmentName(name: String) =
        name.isNotEmpty() && '/' !in name && '\\' !in name && name != "." && name != ".."

    /** Copies the templates of the backup into `Modelos/`: one already there with the same bytes is skipped, another name is found for different bytes. */
    private fun copyTemplates(templates: Map<String, ByteArray>) {
        val dir = File(store.root, TEMPLATES_FOLDER)
        for ((name, bytes) in templates) {
            val taken = dir.list().orEmpty().toSet()
            val base = name.removeSuffix(EXTENSION)
            val same = taken.filter { it == name || it.startsWith("$base ") && it.endsWith(EXTENSION) }
                .any { File(dir, it).readBytes().contentEquals(bytes) }
            if (same) continue
            dir.mkdirs()
            store.writeBytes("$TEMPLATES_FOLDER/${uniqueFileName(base, taken, null)}", bytes)
        }
    }

    /** Copies the attachments of the backup that are not in `anexos/`; one that is there stays as it is. */
    private fun copyAttachments(attachments: Map<String, ByteArray>) {
        val dir = File(store.root, ATTACHMENTS_DIR)
        for ((name, bytes) in attachments) {
            if (File(dir, name).exists()) continue
            dir.mkdirs()
            store.writeBytes("$ATTACHMENTS_DIR/$name", bytes)
        }
    }

    /**
     * Plans every final name first, writes the marks, then the notes, so a failed marks write leaves the
     * folder as it was and no note locked in the backup is ever shown unlocked.
     */
    private fun copy(backup: Backup) {
        store.ensureRoot()
        val finalNames = mutableMapOf<String, String>()
        val writes = linkedMapOf<String, ByteArray>()
        plan(backup.notes, store.noteNames().toMutableSet(), "", finalNames, writes)
        plan(backup.trash, store.trashNames().toMutableSet(), TRASH_PREFIX, finalNames, writes)
        val restored = backup.meta?.let { meta ->
            // An unreadable `.thoughtsky.json` cannot say which notes were locked, so every written note is locked.
            val marks = marksOf(meta) ?: return@let NoteMeta(locked = writes.keys.toSet())
            marks.filterNames { it in finalNames }.let { m ->
                NoteMeta(
                    pinned = m.pinned.mapTo(mutableSetOf()) { finalNames.getValue(it) },
                    locked = m.locked.mapTo(mutableSetOf()) { finalNames.getValue(it) },
                    archived = m.archived.mapTo(mutableSetOf()) { finalNames.getValue(it) },
                )
            }
        } ?: NoteMeta()
        val current = metaStore.read()
        val merged = merge(current, restored)
        if (merged != current) metaStore.write(merged)
        val written = mutableSetOf<String>()
        try {
            for ((path, bytes) in writes) {
                store.writeBytes(path, bytes)
                written += path
            }
        } catch (e: IOException) {
            // Drops the marks of the notes that were not written, so no stray mark waits for a later note of that name.
            val kept = merge(current, restored.filterNames { it !in writes || it in written })
            if (kept != merged) {
                try {
                    metaStore.write(kept)
                } catch (ignored: IOException) {
                    // The lists only show marks of existing notes, so a stray mark stays harmless until then.
                }
            }
            throw e
        }
        copyAttachments(backup.attachments)
        copyTemplates(backup.templates)
    }

    private fun merge(a: NoteMeta, b: NoteMeta) = NoteMeta(a.pinned + b.pinned, a.locked + b.locked, a.archived + b.archived)

    /**
     * Records in [finalNames] the final name of each of [entries] (in the folder [dir], `""` or `.lixeira/`) and
     * in [writes] the ones to write; [taken] holds the names already there and grows with the planned ones.
     */
    private fun plan(
        entries: Map<String, ByteArray>,
        taken: MutableSet<String>,
        dir: String,
        finalNames: MutableMap<String, String>,
        writes: MutableMap<String, ByteArray>,
    ) {
        for ((name, bytes) in entries) {
            val existing = sameIn(name, bytes, taken, dir)
            val target = existing ?: uniqueFileName(name.removeSuffix(EXTENSION), taken, null)
            if (existing == null) {
                taken += target
                writes[dir + target] = bytes
            }
            finalNames[dir + name] = dir + target
        }
    }

    /**
     * The name under which [bytes] are already in [dir], as [name] or as one of its ` 2`, ` 3`… copies, so
     * restoring the same backup again adds nothing; null when they are not there.
     */
    private fun sameIn(name: String, bytes: ByteArray, taken: Set<String>, dir: String): String? {
        val base = name.removeSuffix(EXTENSION)
        val copy = Regex(Regex.escape(base) + "( [2-9]|( [1-9][0-9]+))?" + Regex.escape(EXTENSION), RegexOption.IGNORE_CASE)
        return taken.filter { copy.matches(it) }.sortedBy { it.length }
            .firstOrNull { store.readBytes(dir + it)?.contentEquals(bytes) == true }
    }

    /** The marks of the backup; null when its `.thoughtsky.json` is not valid. */
    private fun marksOf(bytes: ByteArray): NoteMeta? = try {
        decodeMeta(String(bytes, Charsets.UTF_8))
    } catch (e: SerializationException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }
}
