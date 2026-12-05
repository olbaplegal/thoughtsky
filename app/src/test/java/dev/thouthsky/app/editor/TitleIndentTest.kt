package dev.thouthsky.app.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.TextUnit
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

    // TIT-01: the title is larger, in bold, with a gap down to the body
    private val look = TitleLook.of(fontSize = 16, lineHeight = 1.5f)

    @Test
    fun lookIsAQuarterLargerWithHalfABodyLineOfGap() {
        assertEquals(20.sp, look.fontSize)
        assertEquals(12.sp, look.gap)
        assertEquals((20 * 1.15f + 12).sp, look.lineHeight)
    }

    // TIT-01 AC 6: as linhas do título são mais justas que as do corpo; nunca mais altas que as dele
    @Test
    fun titleLinesAreTighterThanTheBodyOnes() {
        assertEquals((20 * 1.15f + 12).sp, look.lineHeight)
        val tight = TitleLook.of(fontSize = 16, lineHeight = 1.0f)
        assertEquals((20 * 1.0f + 8).sp, tight.lineHeight)
    }

    // TIT-01 AC 1: só a primeira linha, 1,25 × o tamanho, no peso e na cor do corpo
    @Test
    fun titleLineIsLargerInTheBodyWeightUpToItsLineBreak() {
        val out = withTitleIndent(AnnotatedString("ola\nisso e um teste"), 20.sp, look)
        val title = out.spanStyles.single()
        assertEquals(0, title.start)
        assertEquals("ola".length, title.end)
        assertEquals(20.sp, title.item.fontSize)
        assertEquals(null, title.item.fontWeight)
        assertEquals(androidx.compose.ui.graphics.Color.Unspecified, title.item.color)
    }

    @Test
    fun singleLineNoteIsStyledWhole() {
        val out = withTitleIndent(AnnotatedString("so o titulo"), 20.sp, look)
        assertEquals("so o titulo".length, out.spanStyles.single().end)
    }

    // TIT-01 AC 3: the title paragraph is taller by the gap, text at the top, nothing trimmed below
    @Test
    fun titleParagraphCarriesTheLineHeightWithTheGapBelow() {
        val style = withTitleIndent(AnnotatedString("ola\ncorpo"), 20.sp, look).paragraphStyles.single()
        assertEquals("ola\n".length, style.end)
        assertEquals(look.lineHeight, style.item.lineHeight)
        assertEquals(LineHeightStyle(LineHeightStyle.Alignment.Top, LineHeightStyle.Trim.None), style.item.lineHeightStyle)
        assertEquals(TextIndent(firstLine = 20.sp, restLine = 0.sp), style.item.textIndent)
    }

    // TIT-01 AC 2: the title style goes first, so a heading's size (a later span) wins over it
    @Test
    fun headingSpansComeAfterTheTitleStyle() {
        val input = highlight("# Titulo\n**forte**", EditorColors(Color.Black, Color.Gray, Color.LightGray, Color.Blue, Color.Cyan))
        val out = withTitleIndent(input, 20.sp, look)
        assertEquals(20.sp, out.spanStyles.first().item.fontSize)
        assertEquals(input.spanStyles, out.spanStyles.drop(1))
        assertTrue(input.spanStyles.any { it.start == 0 && it.item.fontSize == 24.sp })
    }

    @Test
    fun withoutALookNothingButTheIndentChanges() {
        val out = withTitleIndent(AnnotatedString("ola\ncorpo"), 20.sp)
        assertTrue(out.spanStyles.isEmpty())
        assertEquals(TextUnit.Unspecified, out.paragraphStyles.single().item.lineHeight)
    }
}
