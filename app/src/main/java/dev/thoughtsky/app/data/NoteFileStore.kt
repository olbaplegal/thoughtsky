package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.domain.uniqueFileName
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.attribute.BasicFileAttributes

private const val EXTENSION = ".md"
private const val TRASH_DIR = ".lixeira"

/**
 * Creation time the file system reports for [file] (epoch millis), or null when it has none.
 * Some storages report 0 or the modification time instead; 0 counts as none.
 */
fun fileCreationTime(file: File): Long? = try {
    Files.readAttributes(file.toPath(), BasicFileAttributes::class.java).creationTime().toMillis().takeIf { it > 0 }
} catch (e: IOException) {
    null
} catch (e: UnsupportedOperationException) {
    null
}

/**
 * Blocking file I/O for the notes folder [root] and its `.lixeira/` trash. Only `*.md` files are touched.
 * [creationTimeOf] reads a file's creation time (replaceable in tests).
 */
class NoteFileStore(
    val root: File,
    private val creationTimeOf: (File) -> Long? = ::fileCreationTime,
) {

    private val trashDir = File(root, TRASH_DIR)

    /** Creates the notes folder and the trash folder when missing. */
    fun ensureRoot() {
        trashDir.mkdirs()
        if (!trashDir.isDirectory) throw IOException("Could not create $trashDir")
    }

    fun listNotes(): List<Note> = notesIn(root)

    fun listTrash(): List<Note> = notesIn(trashDir)

    /** Names of the `.md` files in the notes folder. */
    fun noteNames(): Set<String> = mdFiles(root).map { it.name }.toSet()

    /** Text of a note, or null when the file does not exist. Invalid UTF-8 bytes become `�`. */
    fun read(fileName: String): String? = File(root, fileName).takeIf { it.isFile }?.let(::readUtf8)

    /**
     * When the note was created (epoch millis): the file's creation time, or its modification time
     * when the storage does not provide one; null when the file does not exist.
     */
    fun createdAt(fileName: String): Long? {
        val file = File(root, fileName).takeIf { it.isFile } ?: return null
        return creationTimeOf(file) ?: file.lastModified()
    }

    /** Writes [text] as UTF-8 to a `.tmp` file, then renames it over [fileName] (atomic replace). */
    fun write(fileName: String, text: String) = writeBytes(fileName, text.toByteArray(Charsets.UTF_8))

    /** Names of the `.md` files in the trash. */
    fun trashNames(): Set<String> = mdFiles(trashDir).map { it.name }.toSet()

    /** Bytes of the file at [path] (relative to [root], e.g. `x.md` or `.lixeira/x.md`), or null when missing. */
    fun readBytes(path: String): ByteArray? = File(root, path).takeIf { it.isFile }?.readBytes()

    /** Writes [bytes] to a `.tmp` file, then renames it over [path] (relative to [root]; atomic replace). */
    fun writeBytes(path: String, bytes: ByteArray) {
        val tmp = File(root, "$path.tmp")
        try {
            tmp.writeBytes(bytes)
            move(tmp, File(root, path))
        } finally {
            tmp.delete()
        }
    }

    /**
     * Writes [text] to [path] (relative to [root], e.g. `x.md` or `.lixeira/x.md`) like [writeBytes] and
     * sets its modification time back to [modifiedAt], so the note keeps its place in the list.
     */
    fun writeKeepingTime(path: String, text: String, modifiedAt: Long) {
        writeBytes(path, text.toByteArray(Charsets.UTF_8))
        File(root, path).setLastModified(modifiedAt)
    }

    fun rename(from: String, to: String) = move(File(root, from), File(root, to))

    fun delete(fileName: String) = deleteFile(File(root, fileName))

    /** Moves a note to the trash and returns its name there (` 2`, ` 3`… on collision). */
    fun moveToTrash(fileName: String): String {
        ensureRoot()
        val target = uniqueFileName(baseOf(fileName), mdFiles(trashDir).map { it.name }.toSet(), null)
        move(File(root, fileName), File(trashDir, target))
        return target
    }

    /**
     * Moves a note from the trash back to the notes folder as [asName] (default: same name),
     * returning the final name (` 2`, ` 3`… on collision).
     */
    fun restore(fileName: String, asName: String = fileName): String {
        val target = uniqueFileName(baseOf(asName), noteNames(), null)
        move(File(trashDir, fileName), File(root, target))
        return target
    }

    fun deleteFromTrash(fileName: String) = deleteFile(File(trashDir, fileName))

    /** Deletes every `.md` file in the trash; other files stay. */
    fun emptyTrash() = mdFiles(trashDir).forEach(::deleteFile)

    private fun notesIn(dir: File): List<Note> =
        mdFiles(dir).map {
            val modified = it.lastModified()
            Note(it.name, readUtf8(it), modified, creationTimeOf(it) ?: modified)
        }

    private fun mdFiles(dir: File): List<File> =
        dir.listFiles()?.filter { it.isFile && it.name.endsWith(EXTENSION) }.orEmpty()

    private fun readUtf8(file: File): String = String(file.readBytes(), Charsets.UTF_8)

    private fun baseOf(fileName: String) = fileName.removeSuffix(EXTENSION)

    private fun move(from: File, to: File) {
        if (!from.renameTo(to)) throw IOException("Could not move $from to $to")
    }

    private fun deleteFile(file: File) {
        if (file.exists() && !file.delete()) throw IOException("Could not delete $file")
    }
}
