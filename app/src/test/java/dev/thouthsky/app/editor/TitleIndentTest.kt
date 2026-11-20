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
    fun indentsOnlyTheFirstParagraphFirstLine() {
        val out = withTitleIndent(AnnotatedString("ola\nisso e um teste"), 20.sp)
        val styles = out.paragraphStyles
        assertEquals(1, styles.size)
        assertEquals(0, styles[0].start)
        assertEquals("ola\n".length, styles[0].end)
        assertEquals(TextIndent(firstLine = 20.sp, restLine = 0.sp), styles[0].item.textIndent)
        assertEquals("ola\nisso e um teste", out.text)
    }

    @Test
    fun singleLineNoteIsIndentedWhole() {
        val out = withTitleIndent(AnnotatedString("so o titulo"), 20.sp)
        assertEquals(0, out.paragraphStyles.single().start)
        assertEquals("so o titulo".length, out.paragraphStyles.single().end)
    }

    @Test
    fun keepsTheExistingSpanStyles() {
        val input = highlight("# Titulo\n**forte**", EditorColors(Color.Black, Color.Gray, Color.LightGray, Color.Blue, Color.Cyan))
        val out = withTitleIndent(input, 20.sp)
        assertEquals(input.spanStyles, out.spanStyles)
    }

    @Test
    fun emptyTextHasNoParagraphStyle() {
        assertTrue(withTitleIndent(AnnotatedString(""), 20.sp).paragraphStyles.isEmpty())
    }
}
