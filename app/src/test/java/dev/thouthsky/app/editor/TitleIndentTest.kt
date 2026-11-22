package dev.thouthsky.app.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** EDTOP-01 AC 6: only the first paragraph (the title) is indented, and only on its first line. */
class TitleIndentTest {

    @Test
    fun indentsOnlyTheTitleParagraphFirstLine() {
        val out = withTitleIndent(AnnotatedString("ola\nisso e um teste"), 20.sp)
        val style = out.paragraphStyles.single()
        assertEquals(0, style.start)
        assertEquals("ola\n".length, style.end)
        assertEquals(TextIndent(firstLine = 20.sp, restLine = 0.sp), style.item.textIndent)
    }

    // No '\n' at the title paragraph's edge (it would draw an extra empty line); only that one changes.
    @Test
    fun drawsTheTitleBreakAsZeroWidthAndKeepsTheOtherBreaks() {
        val out = withTitleIndent(AnnotatedString("ola\nisso\n\nfim"), 20.sp)
        assertEquals("ola${TITLE_BREAK}isso\n\nfim", out.text)
        assertEquals("ola\nisso\n\nfim".length, out.length)
    }

    // Enter typed after the title with nothing below: the break stays real, so the cursor goes one line down.
    @Test
    fun keepsTheTitleBreakWhenNothingFollowsIt() {
        val out = withTitleIndent(AnnotatedString("ola\n"), 20.sp)
        assertEquals("ola\n", out.text)
        assertEquals(0, out.paragraphStyles.single().start)
        assertEquals("ola\n".length, out.paragraphStyles.single().end)
    }

    @Test
    fun singleLineNoteIsIndentedWhole() {
        val out = withTitleIndent(AnnotatedString("so o titulo"), 20.sp)
        assertEquals("so o titulo", out.text)
        assertEquals(0, out.paragraphStyles.single().start)
        assertEquals("so o titulo".length, out.paragraphStyles.single().end)
    }

    @Test
    fun emptyFirstLineStillGetsTheIndent() {
        val out = withTitleIndent(AnnotatedString("\nabc"), 20.sp)
        assertEquals("${TITLE_BREAK}abc", out.text)
        assertEquals(0, out.paragraphStyles.single().start)
        assertEquals(1, out.paragraphStyles.single().end)
    }

    @Test
    fun keepsTheExistingSpanStyles() {
        val input = highlight("# Titulo\n**forte**", EditorColors(Color.Black, Color.Gray, Color.LightGray, Color.Blue, Color.Cyan))
        assertEquals(input.spanStyles, withTitleIndent(input, 20.sp).spanStyles)
    }

    @Test
    fun emptyTextIsUnchanged() {
        assertTrue(withTitleIndent(AnnotatedString(""), 20.sp).paragraphStyles.isEmpty())
    }
}
