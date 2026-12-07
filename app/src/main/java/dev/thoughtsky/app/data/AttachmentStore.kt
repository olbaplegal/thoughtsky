package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.ATTACHMENTS_DIR
import dev.thoughtsky.app.domain.uniqueAttachmentName
import java.io.IOException
import java.io.InputStream

/** Blocking I/O for the `anexos/` folder inside the notes folder of [storage]. */
class AttachmentStore(private val storage: Storage) {

    /**
     * Copies the bytes of [open] into `anexos/` as [displayName] (` 2`, ` 3`… when it is taken). Returns
     * `anexos/<name>`. On failure throws [IOException] and leaves no file behind.
     */
    @Synchronized
    fun copyIn(displayName: String, open: () -> InputStream): String {
        storage.makeDir(ATTACHMENTS_DIR)
        val safe = displayName.substringAfterLast('/').substringAfterLast('\\').trim().ifEmpty { "anexo" }
        val path = "$ATTACHMENTS_DIR/${uniqueAttachmentName(safe, names())}"
        open().use { storage.write(path, it) }
        return path
    }

    /** The file of [path] (`anexos/<name>`, relative to the notes folder). */
    fun file(path: String): StoredFile = StoredFile(storage, path)

    /** Names of the files in `anexos/`. */
    fun names(): Set<String> = storage.files(ATTACHMENTS_DIR).map { it.name }.toSet()

    /** Deletes the [candidates] that are not in [stillReferenced]; a file that cannot be deleted stays. */
    fun deleteUnreferenced(candidates: Set<String>, stillReferenced: Set<String>) {
        (candidates - stillReferenced)
            .filter { '/' !in it && '\\' !in it && it != ".." }
            .forEach { storage.delete("$ATTACHMENTS_DIR/$it") }
    }
}
