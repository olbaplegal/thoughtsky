package dev.thoughtsky.app.platform

import java.io.File
import java.io.IOException
import java.io.OutputStream

/** Test "Salvar como": creates the file in [dir] under the suggested name, or cancels/fails as configured. */
class FakeDocumentCreator(private val dir: File) : DocumentCreator {
    /** Suggested name and mime of every request, in order. */
    val requests = mutableListOf<Pair<String, String>>()

    /** When true, the person cancels the picker. */
    var cancel = false

    /** When true, the chosen file cannot be written. */
    var failWrite = false

    /** Error thrown when the picker cannot open or the provider refuses the file (e.g. SecurityException). */
    var failOpenWith: RuntimeException? = null

    override suspend fun create(suggestedName: String, mime: String): OutputStream? {
        requests += suggestedName to mime
        failOpenWith?.let { throw it }
        if (cancel) return null
        if (failWrite) return object : OutputStream() {
            override fun write(b: Int) = throw IOException("disk full")
        }
        return File(dir, suggestedName).outputStream()
    }
}
