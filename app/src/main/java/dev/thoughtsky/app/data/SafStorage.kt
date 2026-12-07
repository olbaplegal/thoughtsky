package dev.thoughtsky.app.data

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import java.io.IOException
import java.io.InputStream
import java.util.UUID

/**
 * [Storage] over the folder the user picked with the system folder picker (Storage Access Framework, AD-011):
 * [tree] is its tree address, read at every call (null until a folder is picked: then nothing is listed and
 * writing fails). Folders are found by name from the picked one down; what each listing finds is cached until
 * the next change made here (a fresh [files] of a folder lists it again, so changes made by other apps show up).
 *
 * The provider cannot replace a file atomically nor rename onto a taken name, so [write] writes `<name>.tmp`,
 * deletes the old file and renames the new one into place; nor set the modification time nor tell the creation
 * time ([setModifiedAt] is false and [createdAt] null, AD-010).
 */
class SafStorage(private val resolver: ContentResolver, private val tree: () -> Uri?) : Storage {

    private class Row(val id: String, val name: String, val isDir: Boolean, val modifiedAt: Long)

    /** Children of each folder listed since the last change, by document id. */
    private val listed = mutableMapOf<String, Map<String, Row>>()
    private var listedTree: Uri? = null

    @Synchronized
    override fun files(dir: String): List<StorageEntry> {
        val t = tree() ?: return emptyList()
        val id = folderId(t, dir) ?: return emptyList()
        return list(t, id, fresh = true).values.filter { !it.isDir }.map { StorageEntry(it.name, it.modifiedAt) }
    }

    @Synchronized
    override fun isFile(path: String) = row(path)?.isDir == false

    override fun read(path: String): ByteArray? = open(path)?.use { it.readBytes() }

    override fun open(path: String): InputStream? {
        // Only the lookup holds the lock: the provider calls of several reads run side by side.
        val document = synchronized(this) {
            val t = tree() ?: return null
            val row = row(path)?.takeIf { !it.isDir } ?: return null
            uri(t, row.id)
        }
        return try {
            resolver.openInputStream(document)
        } catch (e: Exception) {
            if (e is IOException || e is SecurityException || e is IllegalArgumentException || e is IllegalStateException) null else throw e
        }
    }

    @Synchronized
    override fun modifiedAt(path: String): Long? = row(path)?.takeIf { !it.isDir }?.modifiedAt

    override fun createdAt(path: String): Long? = null

    @Synchronized
    override fun write(path: String, input: InputStream) = changing {
        val t = treeOrFail()
        val (dir, name) = splitPath(path)
        val parent = makeFolders(t, dir)
        val tmp = DocumentsContract.createDocument(resolver, uri(t, parent), OCTET_STREAM, "$name.tmp")
            ?: throw IOException("Could not create $path")
        try {
            (resolver.openOutputStream(tmp, "wt") ?: throw IOException("Could not write $path")).use { input.copyTo(it) }
            child(t, parent, name)?.let { old ->
                if (!DocumentsContract.deleteDocument(resolver, uri(t, old.id))) throw IOException("Could not replace $path")
            }
            DocumentsContract.renameDocument(resolver, tmp, name) ?: throw IOException("Could not name $path")
            Unit
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, tmp) }
            throw e
        }
    }

    override fun setModifiedAt(path: String, time: Long) = false

    @Synchronized
    override fun move(from: String, to: String) = changing {
        val t = treeOrFail()
        val (fromDir, fromName) = splitPath(from)
        val (toDir, toName) = splitPath(to)
        val source = folderId(t, fromDir)?.let { child(t, it, fromName) } ?: throw IOException("No file $from")
        val target = makeFolders(t, toDir)
        val sourceParent = folderId(t, fromDir)!!
        if (sourceParent == target) {
            DocumentsContract.renameDocument(resolver, uri(t, source.id), toName) ?: throw IOException("Could not rename $from")
            return@changing
        }
        // The provider moves under the same name: a free temporary one first, so neither folder has a clash.
        val passing = if (fromName == toName && child(t, target, toName) == null) {
            uri(t, source.id)
        } else {
            DocumentsContract.renameDocument(resolver, uri(t, source.id), ".move-${UUID.randomUUID()}") ?: throw IOException("Could not move $from")
        }
        val moved = DocumentsContract.moveDocument(resolver, passing, uri(t, sourceParent), uri(t, target))
            ?: throw IOException("Could not move $from")
        if (fromName != toName || passing != uri(t, source.id)) {
            DocumentsContract.renameDocument(resolver, moved, toName) ?: throw IOException("Could not name $to")
        }
    }

    @Synchronized
    override fun delete(path: String): Boolean {
        val t = tree() ?: return true
        val row = row(path)?.takeIf { !it.isDir } ?: return true
        return try {
            changing { DocumentsContract.deleteDocument(resolver, uri(t, row.id)) }
        } catch (e: IOException) {
            false
        }
    }

    @Synchronized
    override fun makeDir(dir: String) = changing { makeFolders(treeOrFail(), dir); Unit }

    @Synchronized
    override fun contentUri(path: String): String? {
        val t = tree() ?: return null
        return row(path)?.takeIf { !it.isDir }?.let { uri(t, it.id).toString() }
    }

    private fun treeOrFail() = tree() ?: throw IOException("No notes folder picked")

    private fun uri(t: Uri, id: String): Uri = DocumentsContract.buildDocumentUriUsingTree(t, id)

    /** Runs [block], a change: the cached listings go, and the provider's own errors become [IOException]. */
    private fun <T> changing(block: () -> T): T = try {
        block()
    } catch (e: IOException) {
        throw e
    } catch (e: Exception) {
        if (e is SecurityException || e is IllegalArgumentException || e is IllegalStateException || e is UnsupportedOperationException) {
            throw IOException(e)
        }
        throw e
    } finally {
        listed.clear()
    }

    private fun row(path: String): Row? {
        val t = tree() ?: return null
        val (dir, name) = splitPath(path)
        val parent = folderId(t, dir) ?: return null
        return child(t, parent, name)
    }

    /** The document id of the folder [dir] (`""` is the picked one), or null when it is missing. */
    private fun folderId(t: Uri, dir: String): String? {
        var id = DocumentsContract.getTreeDocumentId(t)
        if (dir.isEmpty()) return id
        for (part in dir.split('/')) {
            id = child(t, id, part)?.takeIf { it.isDir }?.id ?: return null
        }
        return id
    }

    /** The folder [dir] (and its parents), created when missing; its document id. */
    private fun makeFolders(t: Uri, dir: String): String {
        var id = DocumentsContract.getTreeDocumentId(t)
        if (dir.isEmpty()) return id
        for (part in dir.split('/')) {
            val existing = child(t, id, part)
            id = when {
                existing == null -> {
                    val created = DocumentsContract.createDocument(resolver, uri(t, id), Document.MIME_TYPE_DIR, part)
                        ?: throw IOException("Could not create $dir")
                    listed.clear()
                    DocumentsContract.getDocumentId(created)
                }
                existing.isDir -> existing.id
                else -> throw IOException("$part is a file")
            }
        }
        return id
    }

    private fun child(t: Uri, parent: String, name: String): Row? = list(t, parent, fresh = false)[name]

    /** The children of the folder [parent] by name, from the cache unless [fresh]. */
    private fun list(t: Uri, parent: String, fresh: Boolean): Map<String, Row> {
        if (listedTree != t) {
            listed.clear()
            listedTree = t
        }
        if (!fresh) listed[parent]?.let { return it }
        val rows = mutableMapOf<String, Row>()
        try {
            resolver.query(DocumentsContract.buildChildDocumentsUriUsingTree(t, parent), COLUMNS, null as Bundle?, null)?.use { c ->
                while (c.moveToNext()) {
                    val row = Row(c.getString(0), c.getString(1), c.getString(2) == Document.MIME_TYPE_DIR, c.longOrZero(3))
                    rows[row.name] = row
                }
            }
        } catch (e: Exception) {
            if (!(e is SecurityException || e is IllegalArgumentException || e is IllegalStateException)) throw e
        }
        return rows.also { listed[parent] = it }
    }

    private fun Cursor.longOrZero(index: Int) = if (isNull(index)) 0L else getLong(index)

    private companion object {
        const val OCTET_STREAM = "application/octet-stream"
        val COLUMNS = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_LAST_MODIFIED)
    }
}
