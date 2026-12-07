package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.TEMPLATES_FOLDER
import dev.thoughtsky.app.domain.ATTACHMENTS_DIR
import dev.thoughtsky.app.domain.TRASH_PREFIX
import java.io.IOException
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes a backup of the notes folder of [storage] as a zip (BKP-01): every `*.md` of the folder, every
 * `*.md` of `.lixeira/` (as `.lixeira/<name>.md`) and `.thoughtsky.json` when it exists, every file of `anexos/` (as `anexos/<name>`)
 * and every template of `Modelos/` (as `Modelos/<name>.md`, MOD-04), byte for byte.
 * Only reads the folder; nothing in it changes.
 */
class BackupService(private val storage: Storage) {

    /**
     * Writes the zip to [out] and finishes it; closing [out] is up to the caller.
     * @throws java.io.IOException when a file cannot be read or [out] cannot be written.
     */
    fun writeBackup(out: OutputStream) {
        val zip = ZipOutputStream(out, Charsets.UTF_8)
        for (path in entries()) {
            zip.putNextEntry(ZipEntry(path))
            (storage.open(path) ?: throw IOException("Could not read $path")).use { it.copyTo(zip) }
            zip.closeEntry()
        }
        zip.finish()
        zip.flush()
    }

    private fun entries(): List<String> {
        val notes = mdFiles("")
        val trash = mdFiles(TRASH_PREFIX.removeSuffix("/")).map { TRASH_PREFIX + it }
        val meta = listOf(META_FILE_NAME).filter { storage.isFile(it) }
        val attachments = storage.files(ATTACHMENTS_DIR).map { it.name }.sorted().map { "$ATTACHMENTS_DIR/$it" }
        val templates = mdFiles(TEMPLATES_FOLDER).map { "$TEMPLATES_FOLDER/$it" }
        return notes + trash + meta + attachments + templates
    }

    private fun mdFiles(dir: String): List<String> =
        storage.files(dir).map { it.name }.filter { it.endsWith(".md") }.sorted()
}
