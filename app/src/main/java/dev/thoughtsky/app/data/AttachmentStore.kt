package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.ATTACHMENTS_DIR
import dev.thoughtsky.app.domain.uniqueAttachmentName
import java.io.File
import java.io.IOException
import java.io.InputStream

/** Blocking file I/O for the `anexos/` folder inside the notes folder [root]. */
class AttachmentStore(private val root: File) {

    private val dir = File(root, ATTACHMENTS_DIR)

    /**
     * Copies the bytes of [open] into `anexos/` as [displayName] (` 2`, ` 3`… when it is taken),
     * through a `.tmp` file renamed at the end. Returns `anexos/<name>`. On failure throws
     * [IOException] and leaves no file behind, not even the `.tmp`.
     */
    @Synchronized
    fun copyIn(displayName: String, open: () -> InputStream): String {
        dir.mkdirs()
        if (!dir.isDirectory) throw IOException("Could not create $dir")
        val safe = displayName.substringAfterLast('/').substringAfterLast('\\').trim().ifEmpty { "anexo" }
        val name = uniqueAttachmentName(safe, names())
        val tmp = File(dir, "$name.tmp")
        try {
            open().use { input -> tmp.outputStream().use { input.copyTo(it) } }
            if (!tmp.renameTo(File(dir, name))) throw IOException("Could not move $tmp to $name")
        } finally {
            tmp.delete()
        }
        return "$ATTACHMENTS_DIR/$name"
    }

    /** The file of [path] (`anexos/<name>`, relative to the notes folder). */
    fun file(path: String): File = File(root, path)

    /** Names of the files in `anexos/`. */
    fun names(): Set<String> = dir.listFiles()?.filter { it.isFile }?.map { it.name }?.toSet().orEmpty()

    /** Deletes the [candidates] that are not in [stillReferenced]; a file that cannot be deleted stays. */
    fun deleteUnreferenced(candidates: Set<String>, stillReferenced: Set<String>) {
        (candidates - stillReferenced)
            .filter { '/' !in it && '\\' !in it && it != ".." }
            .forEach { File(dir, it).takeIf(File::isFile)?.delete() }
    }
}
