package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.TEMPLATES_FOLDER
import dev.thoughtsky.app.domain.ATTACHMENTS_DIR
import dev.thoughtsky.app.domain.TRASH_PREFIX
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes a backup of the notes folder [root] as a zip (BKP-01): every `*.md` of the folder, every
 * `*.md` of `.lixeira/` (as `.lixeira/<name>.md`) and `.thoughtsky.json` when it exists, every file of `anexos/` (as `anexos/<name>`)
 * and every template of `Modelos/` (as `Modelos/<name>.md`, MOD-04), byte for byte.
 * Only reads the folder; nothing in it changes.
 */
class BackupService(private val root: File) {

    /**
     * Writes the zip to [out] and finishes it; closing [out] is up to the caller.
     * @throws java.io.IOException when a file cannot be read or [out] cannot be written.
     */
    fun writeBackup(out: OutputStream) {
        val zip = ZipOutputStream(out, Charsets.UTF_8)
        for ((name, file) in entries()) {
            zip.putNextEntry(ZipEntry(name))
            file.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
        zip.finish()
        zip.flush()
    }

    private fun entries(): List<Pair<String, File>> {
        val notes = mdFiles(root).map { it.name to it }
        val trash = mdFiles(File(root, TRASH_PREFIX)).map { TRASH_PREFIX + it.name to it }
        val meta = File(root, META_FILE_NAME).takeIf { it.isFile }?.let { listOf(META_FILE_NAME to it) }.orEmpty()
        val attachments = File(root, ATTACHMENTS_DIR).listFiles()?.filter { it.isFile }?.sortedBy { it.name }
            ?.map { "$ATTACHMENTS_DIR/${it.name}" to it }.orEmpty()
        val templates = mdFiles(File(root, TEMPLATES_FOLDER)).map { "$TEMPLATES_FOLDER/${it.name}" to it }
        return notes + trash + meta + attachments + templates
    }

    private fun mdFiles(dir: File): List<File> =
        dir.listFiles()?.filter { it.isFile && it.name.endsWith(".md") }?.sortedBy { it.name }.orEmpty()
}
