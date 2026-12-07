package dev.thoughtsky.app.platform

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.CompletableDeferred
import java.io.IOException
import java.io.InputStream

/** Android's file picker: asks for one or several documents to read. */
interface DocumentPicker {
    /** Stream of the document the person chose among [mimes], or null when they cancelled. */
    suspend fun open(mimes: List<String>): InputStream?

    /** Display name and stream of each document chosen among [mimes]; empty when they cancelled. */
    suspend fun openMany(mimes: List<String>): List<Pair<String, InputStream>>
}

/** Used until an activity provides a real [DocumentPicker]: behaves as cancelled. */
object NoDocumentPicker : DocumentPicker {
    override suspend fun open(mimes: List<String>): InputStream? = null
    override suspend fun openMany(mimes: List<String>): List<Pair<String, InputStream>> = emptyList()
}

/**
 * [DocumentPicker] backed by [ActivityResultContracts.OpenDocument] and [ActivityResultContracts.OpenMultipleDocuments].
 * Build it in the activity's `onCreate`, before it starts. A result that arrives after the
 * activity was recreated has no one waiting for it and is ignored.
 */
class ActivityDocumentPicker(private val activity: ComponentActivity) : DocumentPicker {
    private var pendingOne: CompletableDeferred<Uri?>? = null
    private var pendingMany: CompletableDeferred<List<Uri>>? = null
    private val one = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pendingOne?.complete(uri)
        pendingOne = null
    }
    private val many = activity.registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        pendingMany?.complete(uris)
        pendingMany = null
    }

    override suspend fun open(mimes: List<String>): InputStream? {
        val result = CompletableDeferred<Uri?>().also { pendingOne = it }
        one.launch(mimes.toTypedArray())
        val uri = result.await() ?: return null
        return activity.contentResolver.openInputStream(uri) ?: throw IOException("Could not open $uri")
    }

    override suspend fun openMany(mimes: List<String>): List<Pair<String, InputStream>> {
        val result = CompletableDeferred<List<Uri>>().also { pendingMany = it }
        many.launch(mimes.toTypedArray())
        return result.await().map { uri -> displayName(uri) to OpenOnRead(uri) }
    }

    /** The name the provider shows for [uri] ([OpenableColumns.DISPLAY_NAME]), or its last path segment. */
    private fun displayName(uri: Uri): String {
        val name = try {
            activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (e: SecurityException) {
            null
        }
        return name ?: uri.lastPathSegment.orEmpty()
    }

    /** Opens [uri] only when read, so one document that cannot be opened fails alone (as an [IOException]). */
    private inner class OpenOnRead(private val uri: Uri) : InputStream() {
        private var stream: InputStream? = null

        private fun stream(): InputStream = stream ?: try {
            activity.contentResolver.openInputStream(uri) ?: throw IOException("Could not open $uri")
        } catch (e: SecurityException) {
            throw IOException(e)
        }.also { stream = it }

        override fun read(): Int = stream().read()
        override fun read(b: ByteArray, off: Int, len: Int): Int = stream().read(b, off, len)
        override fun close() {
            stream?.close()
        }
    }
}
