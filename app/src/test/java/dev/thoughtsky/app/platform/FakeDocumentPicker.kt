package dev.thoughtsky.app.platform

import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

/** Test file picker: returns the configured documents, or cancels/fails as configured. */
class FakeDocumentPicker : DocumentPicker {
    /** Mimes of every request, in order: `"open"` or `"openMany"` to the mimes asked for. */
    val requests = mutableListOf<Pair<String, List<String>>>()

    /** Bytes of the document chosen by [open]; null cancels. */
    var document: ByteArray? = null

    /** Name and bytes of the documents chosen by [openMany] (null bytes: that document cannot be read); empty cancels. */
    var documents: List<Pair<String, ByteArray?>> = emptyList()

    /** Error thrown when the picker cannot open or the provider refuses the file. */
    var failOpenWith: RuntimeException? = null

    /** Streams handed out by [open], to check they were closed. */
    val opened = mutableListOf<TrackedStream>()

    override suspend fun open(mimes: List<String>): InputStream? {
        requests += "open" to mimes
        failOpenWith?.let { throw it }
        return document?.let { TrackedStream(it).also(opened::add) }
    }

    override suspend fun openMany(mimes: List<String>): List<Pair<String, InputStream>> {
        requests += "openMany" to mimes
        failOpenWith?.let { throw it }
        return documents.map { (name, bytes) -> name to (bytes?.let(::TrackedStream) ?: Unreadable) }
    }

    class TrackedStream(bytes: ByteArray) : ByteArrayInputStream(bytes) {
        var closed = false

        override fun close() {
            closed = true
            super.close()
        }
    }

    private object Unreadable : InputStream() {
        override fun read(): Int = throw IOException("unreadable")
    }
}
