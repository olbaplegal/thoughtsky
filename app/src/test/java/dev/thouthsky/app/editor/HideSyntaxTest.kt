package dev.thouthsky.app.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** GER-03: "Ocultar markdown" — symbols hidden outside the cursor's line. */
class HideSyntaxTest {

    private val colors = EditorColors(
        text = Color(0xFF111111),
        secondary = Color(0xFF666666),
        syntax = Color(0xFFBBBBBB),
        accent = Color(0xFF3F5BD9),
        tagBackground = Color(0x143F5BD9),
    )

    private fun AnnotatedString.styleAt(index: Int): SpanStyle =
        spanStyles.filter { index >= it.start && index < it.end }.fold(SpanStyle()) { acc, r -> acc.merge(r.item) }

    /** Character range of line [n] of [text]. */
    private fun lineRange(text: String, n: Int): IntRange {
        val starts = listOf(0) + text.indices.filter { text[it] == '\n' }.map { it + 1 }
        val start = starts[n]
        val end = text.indexOf('\n', start).let { if (it == -1) text.length else it }
        return start until end
    }

    private fun assertHidden(style: SpanStyle, what: String) {
        assertEquals("$what: color", Color.Transparent, style.color)
        assertEquals("$what: font size", 0.01.sp, style.fontSize)
        assertEquals("$what: letter spacing", 0.sp, style.letterSpacing)
    }

    private fun assertShownAsSyntax(style: SpanStyle, what: String) {
        assertEquals("$what: color", colors.syntax, style.color)
        assertNotEquals("$what: font size", 0.01.sp, style.fontSize)
    }

    /** Each symbol of the spec with a line using it; the symbols are at the given offsets of that line. */
    private val symbolLines = listOf(
        "#" to ("# Título" to listOf(0)),
        "**" to ("a **negrito** b" to listOf(2, 3, 11, 12)),
        "_" to ("a _itálico_ b" to listOf(2, 10)),
        // SPEC_DEVIATION em MarkdownHighlighter: o `*` do *itálico* também é símbolo de sintaxe
        "*" to ("a *itálico* b" to listOf(2, 10)),
        "~~" to ("a ~~riscado~~ b" to listOf(2, 3, 11, 12)),
        "==" to ("a ==marcado== b" to listOf(2, 3, 11, 12)),
        "<u>" to ("a <u>sub</u> b" to listOf(2, 3, 4)),
        "</u>" to ("a <u>sub</u> b" to listOf(8, 9, 10, 11)),
        "`" to ("a `código` b" to listOf(2, 9)),
    )

    // GER-03 AC 2: cada símbolo fora da linha do cursor fica sem cor e sem largura
    @Test
    fun eachSymbolOutsideTheCursorLineIsHidden() {
        for ((symbol, case) in symbolLines) {
            val (line, offsets) = case
            val text = "$line\ncursor aqui"
            val h = highlight(text, colors, hideSyntaxOutside = lineRange(text, 1))
            offsets.forEach { assertHidden(h.styleAt(it), "$symbol at $it") }
        }
    }

    // GER-03 AC 2: na linha do cursor os símbolos aparecem como hoje (cor de sintaxe)
    @Test
    fun eachSymbolOnTheCursorLineKeepsTheSyntaxColor() {
        for ((symbol, case) in symbolLines) {
            val (line, offsets) = case
            val text = "outra linha\n$line"
            val h = highlight(text, colors, hideSyntaxOutside = lineRange(text, 1))
            offsets.forEach { assertShownAsSyntax(h.styleAt(12 + it), "$symbol at $it") }
        }
    }

    // GER-03 AC 2: só os símbolos somem; o texto formatado segue visível
    @Test
    fun formattedTextStaysVisible() {
        val text = "a **negrito** b\n"
        val h = highlight(text, colors, hideSyntaxOutside = lineRange(text, 1))
        assertNotEquals(Color.Transparent, h.styleAt(text.indexOf("negrito")).color)
        assertNotEquals(Color.Transparent, h.styleAt(0).color)
        assertEquals(24.sp, highlight("# Título\n", colors, lineRange("# Título\n", 1)).styleAt(2).fontSize)
    }

    // Edge case: o cursor muda de linha → os símbolos da linha que ele deixou somem e os da nova aparecem
    @Test
    fun movingTheCursorSwapsWhichLineShowsItsSymbols() {
        val text = "**um**\n**dois**"
        val onFirst = highlight(text, colors, lineRange(text, 0))
        val onSecond = highlight(text, colors, lineRange(text, 1))
        assertShownAsSyntax(onFirst.styleAt(0), "line 1, cursor there")
        assertHidden(onFirst.styleAt(7), "line 2, cursor away")
        assertHidden(onSecond.styleAt(0), "line 1, cursor away")
        assertShownAsSyntax(onSecond.styleAt(7), "line 2, cursor there")
    }

    // GER-03 AC 3: só o desenho muda — o texto e o comprimento são os mesmos
    @Test
    fun lengthAndTextArePreserved() {
        val text = "# Título\n- [x] feito\na **b** _c_ ~~d~~ ==e== <u>f</u> `g` #tag\n"
        val h = highlight(text, colors, lineRange(text, 1))
        assertEquals(text.length, h.length)
        assertEquals(highlight(text, colors).text, h.text)
    }

    // Sem o parâmetro (opção desligada) a saída é a de hoje; com o cursor cobrindo tudo, também
    @Test
    fun withoutTheParameterOrWithEverythingOnTheCursorLineNothingIsHidden() {
        val text = "# Título\na **b** _c_ ~~d~~ ==e== <u>f</u> `g`"
        val today = highlight(text, colors)
        assertEquals(today, highlight(text, colors, hideSyntaxOutside = null))
        assertEquals(today, highlight(text, colors, hideSyntaxOutside = text.indices))
        assertEquals(0, today.spanStyles.count { it.item.fontSize == 0.01.sp })
    }

    // A transformação do editor leva o parâmetro adiante e mantém o mapeamento identidade
    @Test
    fun visualTransformationUsesTheCursorLine() {
        val text = "**um**\ndois"
        val out = MarkdownVisualTransformation(colors, lineRange(text, 1)).filter(AnnotatedString(text))
        assertHidden(out.text.styleAt(0), "line 1")
        assertEquals(5, out.offsetMapping.originalToTransformed(5))
        assertEquals(highlight(text, colors), MarkdownVisualTransformation(colors).filter(AnnotatedString(text)).text)
    }
}
