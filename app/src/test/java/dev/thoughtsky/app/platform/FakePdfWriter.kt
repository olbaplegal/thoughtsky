package dev.thoughtsky.app.platform

import java.io.OutputStream

/**
 * Test [PdfWriter] (Android's PdfDocument does not work under Robolectric): records the title and
 * body it was given and writes them after a `%PDF-fake` header.
 */
class FakePdfWriter : PdfWriter {
    val calls = mutableListOf<Pair<String, String>>()

    override fun write(title: String, body: String, out: OutputStream) {
        calls += title to body
        out.write("%PDF-fake\n$title\n---\n$body".toByteArray(Charsets.UTF_8))
    }
}
