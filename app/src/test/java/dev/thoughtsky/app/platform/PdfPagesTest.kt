package dev.thoughtsky.app.platform

import org.junit.Assert.assertEquals
import org.junit.Test

/** EXP-01 edge case: a long text continues on new pages without losing a line. */
class PdfPagesTest {

    // A4 = 842 pt high, 56 pt margins → 730 pt usable; 10 pt lines → 73 per page, the first loses the title.
    @Test
    fun longTextContinuesOnNewPagesKeepingEveryLineInOrder() {
        val lines = (1..200).map { "linha $it" }
        val pages = pdfPages(lines, lineHeight = 10f, titleHeight = 30f)
        assertEquals(listOf(70, 73, 57), pages.map { it.size })
        assertEquals(lines, pages.flatten())
    }

    @Test
    fun shortTextFitsOnTheFirstPage() {
        val pages = pdfPages(listOf("a", "b"), lineHeight = 10f, titleHeight = 30f)
        assertEquals(listOf(listOf("a", "b")), pages)
    }

    @Test
    fun exactlyFullFirstPageAddsNoEmptyPage() {
        val lines = (1..70).map { "l$it" }
        assertEquals(listOf(lines), pdfPages(lines, lineHeight = 10f, titleHeight = 30f))
        val oneMore = lines + "l71"
        assertEquals(listOf(lines, listOf("l71")), pdfPages(oneMore, lineHeight = 10f, titleHeight = 30f))
    }
}
