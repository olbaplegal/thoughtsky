package dev.thoughtsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import dev.thoughtsky.app.domain.AttachmentLine
import dev.thoughtsky.app.domain.attachmentLines
import org.junit.Assert.assertEquals
import org.junit.Test

/** ANX-01 AC 5 (where the link goes) and ANX-03 AC 4 (removing the line). */
class AttachmentActionsTest {

    private val link = "![](anexos/a.png)"

    private fun value(text: String, start: Int, end: Int = start) = TextFieldValue(text, TextRange(start, end))

    private fun assertValue(text: String, cursor: Int, actual: TextFieldValue) {
        assertEquals(text, actual.text)
        assertEquals(TextRange(cursor), actual.selection)
    }

    @Test
    fun emptyLineGetsTheLink() {
        assertValue("T\n$link\nfim", 2 + link.length + 1, insertAttachmentLink(value("T\n\nfim", 2), link))
    }

    @Test
    fun lineWithTextPutsTheLinkOnTheLineBelow() {
        val text = "T\numa ideia\nfim"
        assertValue("T\numa ideia\n$link\nfim", 12 + link.length + 1, insertAttachmentLink(value(text, 5), link))
    }

    @Test
    fun cursorAtTheEndOfTheTextCreatesTheNextLine() {
        assertValue("T\nfim\n$link\n", 6 + link.length + 1, insertAttachmentLink(value("T\nfim", 5), link))
    }

    @Test
    fun emptyLastLineGetsTheLinkAndANewLineAfter() {
        assertValue("T\n$link\n", 2 + link.length + 1, insertAttachmentLink(value("T\n", 2), link))
    }

    @Test
    fun cursorEndsAtTheStartOfTheLineAfterTheLink() {
        val result = insertAttachmentLink(value("T\n\nfim", 2), link)
        assertEquals("fim", result.text.substring(result.selection.start))
    }

    @Test
    fun cursorInTheTitleLineStillPutsTheLinkBelow() {
        assertValue("Título\n$link\ncorpo", 7 + link.length + 1, insertAttachmentLink(value("Título\ncorpo", 3), link))
    }

    @Test
    fun removingAMiddleLineDropsItAndItsBreak() {
        val text = "T\n$link\nfim"
        val line = attachmentLines(text).single()
        assertValue("T\nfim", 2, removeAttachmentLine(value(text, 2 + link.length + 1), line))
    }

    @Test
    fun removingTheLastLineDropsTheBreakBeforeIt() {
        val text = "T\ntexto\n$link"
        val line = attachmentLines(text).single()
        assertValue("T\ntexto", 7, removeAttachmentLine(value(text, text.length), line))
    }

    @Test
    fun removingTheLineBeforeAnEmptyEndKeepsTheRest() {
        val text = "T\n$link\n"
        val line = attachmentLines(text).single()
        assertValue("T\n", 0, removeAttachmentLine(value(text, 0), line))
    }

    @Test
    fun removingKeepsTheCursorOnTheSameCharacter() {
        val text = "T\n$link\nfim"
        val line = AttachmentLine(2, 2 + link.length, "anexos/a.png", true)
        val result = removeAttachmentLine(value(text, text.length), line)
        assertValue("T\nfim", 5, result)
    }
}
