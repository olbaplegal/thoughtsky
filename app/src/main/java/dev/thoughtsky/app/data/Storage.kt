package dev.thoughtsky.app.data

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.attribute.BasicFileAttributes

/**
 * The notes folder and what is inside it, by paths relative to it: `x.md`, `.lixeira/x.md`, `anexos/a.png`,
 * `Modelos/Reunião.md`, `.thoughtsky.json`. Blocking I/O. [SafStorage] is the folder the user picked (Storage
 * Access Framework, AD-011); [FileStorage] is a plain folder (the tests).
 */
interface Storage {
    /** The files (not folders) directly in [dir] (`""` is the notes folder); empty when [dir] is missing. */
    fun files(dir: String = ""): List<StorageEntry>

    /** True when [path] is a file. */
    fun isFile(path: String): Boolean

    /** The bytes of [path], or null when it is not a file. */
    fun read(path: String): ByteArray?

    /** A stream of [path] to be closed by the caller, or null when it is not a file. */
    fun open(path: String): InputStream?

    /** When [path] was last modified (epoch millis), or null when it is not a file. */
    fun modifiedAt(path: String): Long?

    /** When [path] was created (epoch millis), or null when it is not a file or the storage cannot tell. */
    fun createdAt(path: String): Long?

    /**
     * Writes [input] (closed by the caller) to [path], replacing it, creating its folder when missing. A failed
     * write leaves no partial file under [path].
     * @throws IOException when it cannot be written.
     */
    fun write(path: String, input: InputStream)

    /** [write] of [bytes]. */
    fun write(path: String, bytes: ByteArray) = write(path, bytes.inputStream())

    /** Sets when [path] was modified; false when the storage cannot (the folder picker, AD-011). */
    fun setModifiedAt(path: String, time: Long): Boolean

    /**
     * Moves or renames the file [from] to [to], a free path, maybe in another folder (created when missing).
     * @throws IOException when it cannot be moved.
     */
    fun move(from: String, to: String)

    /** Deletes the file [path]; true when it is not there afterwards (also when it never was). */
    fun delete(path: String): Boolean

    /**
     * Creates the folder [dir] (and its parents) when missing.
     * @throws IOException when it cannot be created.
     */
    fun makeDir(dir: String)

    /** The `content://` address another app can open [path] with, or null when the storage has none. */
    fun contentUri(path: String): String? = null

    /** The plain file of [path], or null when the storage is not a plain folder. */
    fun localFile(path: String): File? = null
}

/** A file directly in a folder of a [Storage]. [createdAt] is null when the storage cannot tell. */
data class StorageEntry(val name: String, val modifiedAt: Long, val createdAt: Long? = null)

/** The folder part of [path] (`""` for the notes folder) and its name. */
internal fun splitPath(path: String): Pair<String, String> {
    val slash = path.lastIndexOf('/')
    return if (slash < 0) "" to path else path.substring(0, slash) to path.substring(slash + 1)
}

/** A file of the notes folder as the screens see it (an attachment): its [path] read through [storage]. */
class StoredFile(private val storage: Storage, val path: String) {
    val name: String get() = splitPath(path).second

    /** The extension after the last `.`, as written (`""` when none). */
    val extension: String get() = name.substringAfterLast('.', "")

    fun exists(): Boolean = storage.isFile(path)

    fun open(): InputStream? = storage.open(path)

    fun modifiedAt(): Long? = storage.modifiedAt(path)

    fun contentUri(): String? = storage.contentUri(path)

    fun localFile(): File? = storage.localFile(path)

    override fun equals(other: Any?) = other is StoredFile && other.path == path && other.storage === storage

    override fun hashCode() = path.hashCode()

    override fun toString() = "StoredFile($path)"
}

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
 * [Storage] over the plain folder [root] (the tests, and any folder the app reads with `java.io.File`). Writes go
 * to a `.tmp` file renamed over the target (atomic replace). [creationTimeOf] reads a file's creation time.
 */
class FileStorage(
    val root: File,
    private val creationTimeOf: (File) -> Long? = ::fileCreationTime,
) : Storage {

    private fun file(path: String) = if (path.isEmpty()) root else File(root, path)

    override fun files(dir: String): List<StorageEntry> =
        file(dir).listFiles()?.filter { it.isFile }?.map { StorageEntry(it.name, it.lastModified(), creationTimeOf(it)) }.orEmpty()

    override fun isFile(path: String) = file(path).isFile

    override fun read(path: String): ByteArray? = file(path).takeIf { it.isFile }?.readBytes()

    override fun open(path: String): InputStream? = file(path).takeIf { it.isFile }?.inputStream()

    override fun modifiedAt(path: String): Long? = file(path).takeIf { it.isFile }?.lastModified()

    override fun createdAt(path: String): Long? = file(path).takeIf { it.isFile }?.let(creationTimeOf)

    override fun write(path: String, input: InputStream) {
        val target = file(path)
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, target.name + ".tmp")
        try {
            tmp.outputStream().use { input.copyTo(it) }
            if (!tmp.renameTo(target)) throw IOException("Could not move $tmp to $target")
        } finally {
            tmp.delete()
        }
    }

    override fun setModifiedAt(path: String, time: Long) = file(path).setLastModified(time)

    override fun move(from: String, to: String) {
        val target = file(to)
        target.parentFile?.mkdirs()
        if (!file(from).renameTo(target)) throw IOException("Could not move $from to $to")
    }

    override fun delete(path: String): Boolean {
        val target = file(path)
        return !target.exists() || target.delete()
    }

    override fun makeDir(dir: String) {
        val folder = file(dir)
        folder.mkdirs()
        if (!folder.isDirectory) throw IOException("Could not create $folder")
    }

    override fun localFile(path: String): File = file(path)
}
