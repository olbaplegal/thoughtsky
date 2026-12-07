package dev.thoughtsky.app.data

import java.util.stream.Collectors
import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.domain.uniqueFileName
import java.io.IOException

private const val EXTENSION = ".md"
private const val TRASH_DIR = ".lixeira"

/** Blocking I/O for the notes folder of [storage] and its `.lixeira/` trash. Only `*.md` files are touched. */
class NoteFileStore(val storage: Storage) {

    /** Creates the trash folder when missing. */
    fun ensureRoot() = storage.makeDir(TRASH_DIR)

    fun listNotes(): List<Note> = notesIn("")

    fun listTrash(): List<Note> = notesIn(TRASH_DIR)

    /** Names of the `.md` files in the notes folder. */
    fun noteNames(): Set<String> = mdFiles("").map { it.name }.toSet()

    /** Text of a note, or null when the file does not exist. Invalid UTF-8 bytes become `�`. */
    fun read(fileName: String): String? = storage.read(fileName)?.let(::utf8)

    /**
     * When the note was created (epoch millis): the file's creation time, or its modification time
     * when the storage does not provide one; null when the file does not exist.
     */
    fun createdAt(fileName: String): Long? = storage.createdAt(fileName) ?: storage.modifiedAt(fileName)

    /** Writes [text] as UTF-8 over [fileName] (atomic replace where the storage allows it). */
    fun write(fileName: String, text: String) = writeBytes(fileName, text.toByteArray(Charsets.UTF_8))

    /** Names of the `.md` files in the trash. */
    fun trashNames(): Set<String> = mdFiles(TRASH_DIR).map { it.name }.toSet()

    /** Bytes of the file at [path] (relative to the notes folder, e.g. `x.md` or `.lixeira/x.md`), or null when missing. */
    fun readBytes(path: String): ByteArray? = storage.read(path)

    /** Writes [bytes] over [path] (relative to the notes folder). */
    fun writeBytes(path: String, bytes: ByteArray) = storage.write(path, bytes)

    /**
     * Writes [text] to [path] (relative to the notes folder, e.g. `x.md` or `.lixeira/x.md`) like [writeBytes] and
     * sets its modification time back to [modifiedAt], so the note keeps its place in the list. The folder picker
     * cannot set it: there the note counts as modified now (AD-011).
     */
    fun writeKeepingTime(path: String, text: String, modifiedAt: Long) {
        writeBytes(path, text.toByteArray(Charsets.UTF_8))
        storage.setModifiedAt(path, modifiedAt)
    }

    fun rename(from: String, to: String) = storage.move(from, to)

    fun delete(fileName: String) = deleteFile(fileName)

    /** Moves a note to the trash and returns its name there (` 2`, ` 3`… on collision). */
    fun moveToTrash(fileName: String): String {
        ensureRoot()
        val target = uniqueFileName(baseOf(fileName), trashNames(), null)
        storage.move(fileName, "$TRASH_DIR/$target")
        return target
    }

    /**
     * Moves a note from the trash back to the notes folder as [asName] (default: same name),
     * returning the final name (` 2`, ` 3`… on collision).
     */
    fun restore(fileName: String, asName: String = fileName): String {
        val target = uniqueFileName(baseOf(asName), noteNames(), null)
        storage.move("$TRASH_DIR/$fileName", target)
        return target
    }

    fun deleteFromTrash(fileName: String) = deleteFile("$TRASH_DIR/$fileName")

    /** Deletes every `.md` file in the trash; other files stay. */
    fun emptyTrash() = mdFiles(TRASH_DIR).forEach { deleteFile("$TRASH_DIR/${it.name}") }

    private fun notesIn(dir: String): List<Note> {
        val prefix = if (dir.isEmpty()) "" else "$dir/"
        // Read side by side: in the picked folder each file is a call to the system's provider (AD-011).
        return mdFiles(dir).parallelStream().map { entry ->
            // A file removed between the listing and the read (e.g. by Syncthing) is left out.
            storage.read(prefix + entry.name)?.let { Note(entry.name, utf8(it), entry.modifiedAt, entry.createdAt ?: entry.modifiedAt) }
        }.collect(Collectors.toList()).filterNotNull()
    }

    private fun mdFiles(dir: String): List<StorageEntry> = storage.files(dir).filter { it.name.endsWith(EXTENSION) }

    private fun utf8(bytes: ByteArray) = String(bytes, Charsets.UTF_8)

    private fun baseOf(fileName: String) = fileName.removeSuffix(EXTENSION)

    private fun deleteFile(path: String) {
        if (!storage.delete(path)) throw IOException("Could not delete $path")
    }
}
