package dev.thouthsky.app.data

import dev.thouthsky.app.domain.NoteMeta
import dev.thouthsky.app.domain.TRASH_PREFIX
import dev.thouthsky.app.domain.uniqueFileName
import kotlinx.serialization.SerializationException
import java.io.ByteArrayInputStream
import java.io.EOFException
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
 * different bytes enters as ` 2`, ` 3`…; trashed notes go back to `.lixeira/`. The pinned, locked and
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

    private class Backup(val notes: Map<String, ByteArray>, val trash: Map<String, ByteArray>, val meta: ByteArray?)

    /** The accepted entries of the zip, or null when it has no note and no `.thouthsky.json`. */
    private fun readBackup(input: InputStream): Backup? {
        val bytes = input.readBytes()
        // A zip cut short loses its end record; ZipInputStream alone would read the entries before the cut.
        if (!hasEndRecord(bytes)) return null
        val notes = sortedMapOf<String, ByteArray>()
        val trash = sortedMapOf<String, ByteArray>()
        var meta: ByteArray? = null
        val zip = ZipInputStream(ByteArrayInputStream(bytes), Charsets.UTF_8)
        while (true) {
            val entry = zip.nextEntry ?: break
            if (entry.isDirectory) continue
            val name = entry.name
            when {
                name == META_FILE_NAME -> meta = zip.readBytes()
                name.startsWith(TRASH_PREFIX) && isNoteName(name.removePrefix(TRASH_PREFIX)) ->
                    trash[name.removePrefix(TRASH_PREFIX)] = zip.readBytes()
                isNoteName(name) -> notes[name] = zip.readBytes()
                // Anything else, including paths outside the folder (`../x.md`, `/x.md`), is ignored.
            }
        }
        if (notes.isEmpty() && trash.isEmpty() && meta == null) return null
        return Backup(notes, trash, meta)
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

    private fun copy(backup: Backup) {
        store.ensureRoot()
        val finalNames = mutableMapOf<String, String>()
        for ((name, bytes) in backup.notes) {
            finalNames[name] = place(name, bytes, store.noteNames(), "")
        }
        for ((name, bytes) in backup.trash) {
            finalNames[TRASH_PREFIX + name] = TRASH_PREFIX + place(name, bytes, store.trashNames(), TRASH_PREFIX)
        }
        val marks = backup.meta?.let(::marksOf) ?: return
        val restored = marks.filterNames { it in finalNames }.let { m ->
            NoteMeta(
                pinned = m.pinned.mapTo(mutableSetOf()) { finalNames.getValue(it) },
                locked = m.locked.mapTo(mutableSetOf()) { finalNames.getValue(it) },
                archived = m.archived.mapTo(mutableSetOf()) { finalNames.getValue(it) },
            )
        }
        val current = metaStore.read()
        val merged = NoteMeta(current.pinned + restored.pinned, current.locked + restored.locked, current.archived + restored.archived)
        if (merged != current) metaStore.write(merged)
    }

    /**
     * Writes [bytes] as [name] in the folder [dir] (`""` or `.lixeira/`) unless the same bytes are already there
     * as [name] or as one of its ` 2`, ` 3`… copies, so restoring the same backup again adds nothing; returns the final name.
     */
    private fun place(name: String, bytes: ByteArray, taken: Set<String>, dir: String): String {
        val base = name.removeSuffix(EXTENSION)
        val copy = Regex(Regex.escape(base) + "( [2-9]|( [1-9][0-9]+))?" + Regex.escape(EXTENSION), RegexOption.IGNORE_CASE)
        val same = taken.filter { copy.matches(it) }.sortedBy { it.length }
            .firstOrNull { store.readBytes(dir + it)?.contentEquals(bytes) == true }
        if (same != null) return same
        val target = uniqueFileName(base, taken, null)
        store.writeBytes(dir + target, bytes)
        return target
    }

    /** The marks of the backup; none when its `.thouthsky.json` is not valid. */
    private fun marksOf(bytes: ByteArray): NoteMeta = try {
        decodeMeta(String(bytes, Charsets.UTF_8))
    } catch (e: SerializationException) {
        NoteMeta()
    } catch (e: IllegalArgumentException) {
        NoteMeta()
    }
}
