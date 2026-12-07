package dev.thoughtsky.app.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** LINK-01 AC 1-4, 9: links between notes in the editor. */
class LinkHighlightTest {

    private val link = Color(0xFF7C4DDB)
    private val colors = EditorColors(
        text = Color(0xFF111111),
        secondary = Color(0xFF666666),
        syntax = Color(0xFFBBBBBB),
        accent = Color(0xFF3F5BD9),
        tagBackground = Color(0x143F5BD9),
        link = link,
    )

    private fun AnnotatedString.styleAt(index: Int): SpanStyle =
        spanStyles.filter { index >= it.start && index < it.end }.fold(SpanStyle()) { acc, r -> acc.merge(r.item) }

    private fun h(text: String, cursor: Int? = null, hide: Boolean = true) =
        highlight(text, colors, hideSyntax = hide, cursor = cursor?.let { TextRange(it) })

    private fun assertHidden(s: AnnotatedString, range: IntRange) = range.forEach {
        assertEquals("$it color", Color.Transparent, s.styleAt(it).color)
        assertEquals("$it size", 0.01.sp, s.styleAt(it).fontSize)
    }

    private fun assertSyntax(s: AnnotatedString, range: IntRange) = range.forEach {
        assertEquals("$it color", colors.syntax, s.styleAt(it).color)
        assertNotEquals("$it size", 0.01.sp, s.styleAt(it).fontSize)
    }

    private fun assertLink(s: AnnotatedString, range: IntRange) = range.forEach {
        assertEquals("$it color", link, s.styleAt(it).color)
        assertNotEquals("$it size", 0.01.sp, s.styleAt(it).fontSize)
    }

    @Test
    fun linkWithoutTheCursorShowsOnlyTheTargetInLinkColor() {
        val text = "Veja [[Plano]] hoje\nfim"
        listOf(true, false).forEach { hide ->
            listOf(null, text.length).forEach { cursor ->
                val s = h(text, cursor, hide)
                assertHidden(s, 5..6)
                assertLink(s, 7..11)
                assertHidden(s, 12..13)
                assertEquals(Color.Unspecified, s.styleAt(4).color)
                assertEquals(Color.Unspecified, s.styleAt(14).color)
            }
        }
    }

    @Test
    fun aliasHidesTheTarget() {
        val text = "[[Plano|meu plano]] x"
        listOf(true, false).forEach { hide ->
            val s = h(text, cursor = 21, hide = hide)
            assertHidden(s, 0..7)
            assertLink(s, 8..16)
            assertHidden(s, 17..18)
        }
    }

    @Test
    fun cursorInsideOrTouchingShowsEverything() {
        val text = "a [[Plano|meu]] b"
        listOf(2, 5, 10, 15).forEach { cursor ->
            listOf(true, false).forEach { hide ->
                val s = h(text, cursor, hide)
                assertSyntax(s, 2..3)
                assertLink(s, 4..12)
                assertSyntax(s, 13..14)
            }
        }
    }

    @Test
    fun linkInCodeIsNotPainted() {
        listOf("`[[Plano]]`", "`aberto [[Plano]]").forEach { text ->
            val s = h(text, cursor = null)
            text.indices.forEach { assertNotEquals("$text $it", link, s.styleAt(it).color) }
        }
    }

    @Test
    fun invalidAndEmbedAreNotPainted() {
        listOf("[[]]", "[[a|]]", "![[x]]", "\\[[x]]", "[[a").forEach { text ->
            val s = h(text, cursor = null)
            text.indices.forEach { assertNotEquals("$text $it", link, s.styleAt(it).color) }
        }
    }

    @Test
    fun lengthNeverChanges() {
        listOf("[[A]]", "x [[A|b]] `[[c]]` - [ ] [[d]]", "# [[T]]\n**[[B]]**").forEach { text ->
            assertEquals(text.length, h(text).length)
            assertEquals(text, h(text).text)
        }
    }

    @Test
    fun onlyBrokenLinksAreUnderlined() {
        val text = "[[Plano]] e [[Ideia nova|ideia]] e `[[Nada]]`"
        val ranges = brokenLinkRanges(text) { it.target == "Plano" }
        assertEquals(listOf(25 until 30), ranges)
        assertEquals("ideia", text.substring(25, 30))
        assertEquals(emptyList<IntRange>(), brokenLinkRanges(text) { true })
    }

    @Test
    fun linkInsideBoldKeepsTheBold() {
        val s = h("**[[A]]** fim", cursor = null)
        assertLink(s, 4..4)
        assertEquals(androidx.compose.ui.text.font.FontWeight.Bold, s.styleAt(4).fontWeight)
    }
}
