package dev.thoughtsky.app.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** LIVE-02: an opening symbol without its closing styles the rest of its line. */
class OpenMarkupTest {

    private val colors = EditorColors(
        text = Color(0xFF111111),
        secondary = Color(0xFF666666),
        syntax = Color(0xFFBBBBBB),
        accent = Color(0xFF3F5BD9),
        tagBackground = Color(0x143F5BD9),
    )

    private fun AnnotatedString.styleAt(index: Int): SpanStyle =
        spanStyles.filter { index >= it.start && index < it.end }.fold(SpanStyle()) { acc, r -> acc.merge(r.item) }

    private data class Kind(val opening: String, val check: (SpanStyle) -> Boolean)

    private val kinds = listOf(
        Kind("**") { it.fontWeight == FontWeight.Bold },
        Kind("_") { it.fontStyle == FontStyle.Italic },
        Kind("*") { it.fontStyle == FontStyle.Italic },
        Kind("~~") { it.textDecoration == TextDecoration.LineThrough },
        Kind("==") { it.background == colors.highlight },
        Kind("<u>") { it.textDecoration == TextDecoration.Underline },
        Kind("`") { it.fontFamily == FontFamily.Monospace },
    )

    // LIVE-02 AC 1–3 + 5: o texto depois da abertura, até o fim da linha, ganha o estilo; o símbolo fica na cor
    // de sintaxe; antes da abertura e na linha seguinte nada muda — com a opção desligada ou ligada
    @Test
    fun eachOpeningStylesTheRestOfItsLine() {
        for (kind in kinds) {
            val text = "a ${kind.opening}negr\nseguinte"
            val open = 2
            val after = open + kind.opening.length
            val lineEnd = text.indexOf('\n')
            for (h in listOf(highlight(text, colors), highlight(text, colors, hideSyntax = true, cursor = null))) {
                (open until after).forEach { assertEquals("${kind.opening} symbol @$it", colors.syntax, h.styleAt(it).color) }
                (open until after).forEach { assertNotEquals("${kind.opening} symbol @$it", 0.01.sp, h.styleAt(it).fontSize) }
                (after until lineEnd).forEach { assertTrue("${kind.opening} styled @$it", kind.check(h.styleAt(it))) }
                (0 until open).forEach { assertFalse("${kind.opening} before @$it", kind.check(h.styleAt(it))) }
                (lineEnd until text.length).forEach { assertFalse("${kind.opening} next line @$it", kind.check(h.styleAt(it))) }
                (lineEnd + 1 until text.length).forEach { assertNotEquals("${kind.opening} next line @$it", colors.syntax, h.styleAt(it).color) }
            }
        }
    }

    // LIVE-02 AC 4: ao digitar o fechamento o estilo fica só entre os dois símbolos
    @Test
    fun closingLimitsTheStyle() {
        val closings = mapOf("**" to "**", "_" to "_", "*" to "*", "~~" to "~~", "==" to "==", "<u>" to "</u>", "`" to "`")
        for (kind in kinds) {
            val text = "a ${kind.opening}negrito${closings[kind.opening]} fim"
            val h = highlight(text, colors)
            val inner = text.indexOf("negrito").let { it until it + 7 }
            inner.forEach { assertTrue("${kind.opening} inner @$it", kind.check(h.styleAt(it))) }
            (text.indices - inner).forEach { assertFalse("${kind.opening} outside @$it", kind.check(h.styleAt(it))) }
        }
    }

    // Independent test: `**negr` em negrito; depois `ito** fim` deixa só "negrito" em negrito
    @Test
    fun typingTheClosingAsInTheIndependentTest() {
        val typing = highlight("**negr", colors)
        (2..5).forEach { assertEquals(FontWeight.Bold, typing.styleAt(it).fontWeight) }
        val done = "**negrito** fim"
        val h = highlight(done, colors)
        (2..8).forEach { assertEquals(FontWeight.Bold, h.styleAt(it).fontWeight) }
        (11 until done.length).forEach { assertNotEquals(FontWeight.Bold, h.styleAt(it).fontWeight) }
    }

    // Edge case: `**a** e **b` → o primeiro par é fechado (oculto sem o cursor), o segundo abre até o fim da linha
    @Test
    fun closedPairThenAnOpening() {
        val text = "**a** e **b c\nfim"
        val h = highlight(text, colors, hideSyntax = true, cursor = TextRange(text.length))
        assertEquals(FontWeight.Bold, h.styleAt(2).fontWeight)
        listOf(0, 1, 3, 4).forEach { assertEquals("closed ** @$it", Color.Transparent, h.styleAt(it).color) }
        (5..7).forEach { assertNotEquals("between @$it", FontWeight.Bold, h.styleAt(it).fontWeight) }
        listOf(8, 9).forEach { assertEquals("open ** @$it", colors.syntax, h.styleAt(it).color) }
        (10..12).forEach { assertEquals("open bold @$it", FontWeight.Bold, h.styleAt(it).fontWeight) }
        (14 until text.length).forEach { assertNotEquals("next line @$it", FontWeight.Bold, h.styleAt(it).fontWeight) }
    }

    // Edge case: dentro de código aberto, os outros símbolos são texto do código
    @Test
    fun symbolsInsideOpenCodeAreCodeText() {
        val text = "`a **b**"
        val h = highlight(text, colors, hideSyntax = true, cursor = null)
        (1 until text.length).forEach {
            assertEquals("@$it", FontFamily.Monospace, h.styleAt(it).fontFamily)
            assertNotEquals("@$it", FontWeight.Bold, h.styleAt(it).fontWeight)
            assertNotEquals("@$it", Color.Transparent, h.styleAt(it).color)
        }
    }

    // Os símbolos sem texto depois, dentro de palavra ou com espaço não abrem marcação
    @Test
    fun notOpenings() {
        listOf("a **", "a ** b", "nome_de_arquivo", "* item", "2 * 3", "a ~~ b", "~~~~", "a == b", "====", "a ` b", "``", "a <u>", "a <u> b")
            .forEach { text ->
                val h = highlight(text, colors)
                text.indices.forEach {
                    val style = h.styleAt(it)
                    assertEquals("$text @$it", null, style.fontWeight)
                    assertEquals("$text @$it", null, style.fontStyle)
                    assertEquals("$text @$it", null, style.textDecoration)
                    assertEquals("$text @$it", null, style.fontFamily)
                    assertEquals("$text @$it", Color.Unspecified, style.background)
                }
            }
    }

    // Edge case: o comprimento desenhado é o do texto
    @Test
    fun lengthIsPreserved() {
        val text = "**a _b ~~c ==d <u>e `f\n- [ ] g **h"
        val h = highlight(text, colors, hideSyntax = true, cursor = TextRange(3))
        assertEquals(text.length, h.length)
        assertEquals(text.replace("[ ]", "☐  "), h.text)
    }
}
