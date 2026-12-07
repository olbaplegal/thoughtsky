package dev.thoughtsky.app.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Ajuste de uso 2026-11-22: `---` (linha divisória) é desenhada como uma linha, não como três traços. */
class DividerTest {

    private val colors = EditorColors(
        text = Color(0xFF111111),
        secondary = Color(0xFF666666),
        syntax = Color(0xFFBBBBBB),
        accent = Color(0xFF3F5BD9),
        tagBackground = Color(0x143F5BD9),
    )

    private fun AnnotatedString.styleAt(index: Int): SpanStyle =
        spanStyles.filter { index >= it.start && index < it.end }.fold(SpanStyle()) { acc, r -> acc.merge(r.item) }

    @Test
    fun findsTheDividerLines() {
        val text = "Titulo\n\n---\ntexto\n***\n- - -\n___  \nfim"
        assertEquals(listOf(8, 18, 22, 28), dividerLines(text))
    }

    @Test
    fun twoDashesTextOrAListAreNotDividers() {
        assertEquals(emptyList<Int>(), dividerLines("--\n- item\n--- a\na ---\n-*-"))
    }

    @Test
    fun dividerOnTheLastLineAndAtTheStart() {
        assertEquals(listOf(0, 10), dividerLines("---\ntexto\n----"))
    }

    // Longe do cursor os traços ficam invisíveis (a linha é desenhada no lugar), mas a linha mantém a altura
    @Test
    fun dashesAreInvisibleAwayFromTheCursor() {
        val text = "Titulo\n\n---\nfim"
        val out = highlight(text, colors, hideSyntax = true, cursor = TextRange(0))
        val style = out.styleAt(text.indexOf("---") + 1)
        assertEquals(Color.Transparent, style.color)
        assertNotEquals(0.01.sp(), style.fontSize)
        assertEquals(Color.Transparent, highlight(text, colors, hideSyntax = true, cursor = null).styleAt(9).color)
    }

    // Com o cursor na linha, os traços aparecem na cor de sintaxe para poder editar
    @Test
    fun dashesShowUnderTheCursor() {
        val text = "Titulo\n\n---\nfim"
        val at = text.indexOf("---")
        val out = highlight(text, colors, hideSyntax = true, cursor = TextRange(at + 3))
        assertEquals(colors.syntax, out.styleAt(at).color)
    }

    @Test
    fun ruleIsDrawnOnlyAwayFromTheCursor() {
        val text = "Titulo\n\n---\nfim"
        val at = text.indexOf("---")
        assertEquals(listOf(at), dividersToDraw(text, cursor = null))
        assertEquals(listOf(at), dividersToDraw(text, cursor = TextRange(0)))
        assertEquals(emptyList<Int>(), dividersToDraw(text, cursor = TextRange(at + 1)))
        assertEquals(emptyList<Int>(), dividersToDraw(text, cursor = TextRange(at + 3)))
    }

    private fun Double.sp() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
}
