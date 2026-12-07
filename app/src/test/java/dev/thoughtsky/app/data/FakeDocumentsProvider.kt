package dev.thoughtsky.app.data

import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract.Document
import android.provider.DocumentsProvider
import java.io.File
import java.io.FileNotFoundException

/**
 * A documents provider over a plain folder ([root], set by the test) that behaves like Android's own storage provider
 * where [SafStorage] depends on it: document ids are paths (`root/x.md`), creating or renaming onto a taken name
 * picks `name (1).ext`, and moving onto a taken name fails.
 */
class FakeDocumentsProvider : DocumentsProvider() {
    override fun onCreate() = true

    private fun file(id: String): File = if (id == ROOT_ID) root else File(root, id.removePrefix("$ROOT_ID/"))

    private fun id(file: File): String = if (file == root) ROOT_ID else "$ROOT_ID/" + file.relativeTo(root).path

    private fun row(cursor: MatrixCursor, file: File) {
        cursor.newRow()
            .add(Document.COLUMN_DOCUMENT_ID, id(file))
            .add(Document.COLUMN_DISPLAY_NAME, file.name)
            .add(Document.COLUMN_MIME_TYPE, if (file.isDirectory) Document.MIME_TYPE_DIR else "application/octet-stream")
            .add(Document.COLUMN_LAST_MODIFIED, file.lastModified())
            .add(Document.COLUMN_FLAGS, Document.FLAG_SUPPORTS_DELETE or Document.FLAG_SUPPORTS_RENAME or Document.FLAG_SUPPORTS_MOVE or Document.FLAG_DIR_SUPPORTS_CREATE)
    }

    override fun queryRoots(projection: Array<out String>?): Cursor = MatrixCursor(arrayOf("root_id"))

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        val file = file(documentId)
        if (!file.exists()) throw FileNotFoundException(documentId)
        return MatrixCursor(projection ?: COLUMNS).also { row(it, file) }
    }

    override fun queryChildDocuments(parentDocumentId: String, projection: Array<out String>?, sortOrder: String?): Cursor {
        val cursor = MatrixCursor(projection ?: COLUMNS)
        file(parentDocumentId).listFiles()?.forEach { row(cursor, it) }
        return cursor
    }

    override fun openDocument(documentId: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor {
        val file = file(documentId)
        if (!file.isFile) throw FileNotFoundException(documentId)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode))
    }

    override fun isChildDocument(parentDocumentId: String, documentId: String) =
        documentId == parentDocumentId || documentId.startsWith("$parentDocumentId/")

    override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
        val file = unique(file(parentDocumentId), displayName)
        if (mimeType == Document.MIME_TYPE_DIR) file.mkdirs() else file.createNewFile()
        return id(file)
    }

    override fun renameDocument(documentId: String, displayName: String): String {
        val before = file(documentId)
        val after = unique(before.parentFile!!, displayName)
        check(before.renameTo(after))
        return id(after)
    }

    override fun moveDocument(sourceDocumentId: String, sourceParentDocumentId: String, targetParentDocumentId: String): String {
        val before = file(sourceDocumentId)
        val after = File(file(targetParentDocumentId), before.name)
        check(!after.exists()) { "Already exists" }
        check(before.renameTo(after))
        return id(after)
    }

    override fun deleteDocument(documentId: String) {
        check(file(documentId).deleteRecursively())
    }

    /** [name] in [dir], or `base (1).ext`, `base (2).ext`… when it is taken, as Android's storage provider does. */
    private fun unique(dir: File, name: String): File {
        var file = File(dir, name)
        val base = name.substringBeforeLast('.')
        val ext = name.substringAfterLast('.', "").let { if (it.isEmpty() || '.' !in name) "" else ".$it" }
        var n = 1
        while (file.exists()) file = File(dir, "$base (${n++})$ext")
        return file
    }

    companion object {
        const val AUTHORITY = "dev.thoughtsky.test.documents"
        const val ROOT_ID = "notes"
        lateinit var root: File
        private val COLUMNS = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_LAST_MODIFIED, Document.COLUMN_FLAGS)
    }
}
