package dev.thoughtsky.app.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** LIVE-01 (and GER-03): with "Ocultar markdown", symbols show only in the markup under the cursor. */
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

    private fun live(text: String, cursor: Int?) = highlight(text, colors, hideSyntax = true, cursor = cursor?.let { TextRange(it) })

    private fun assertHidden(style: SpanStyle, what: String) {
        assertEquals("$what: color", Color.Transparent, style.color)
        assertEquals("$what: font size", 0.01.sp, style.fontSize)
        assertEquals("$what: letter spacing", 0.sp, style.letterSpacing)
    }

    private fun assertShownAsSyntax(style: SpanStyle, what: String) {
        assertEquals("$what: color", colors.syntax, style.color)
        assertNotEquals("$what: font size", 0.01.sp, style.fontSize)
    }

    /** A line with one markup: its symbol offsets and its span, from the opening's first character to just after the closing. */
    private data class Case(val symbol: String, val line: String, val symbols: List<Int>, val span: IntRange)

    private val cases = listOf(
        Case("**", "a **negrito** b", listOf(2, 3, 11, 12), 2..13),
        Case("_", "a _itálico_ b", listOf(2, 10), 2..11),
        Case("*", "a *itálico* b", listOf(2, 10), 2..11),
        Case("~~", "a ~~riscado~~ b", listOf(2, 3, 11, 12), 2..13),
        Case("==", "a ==marcado== b", listOf(2, 3, 11, 12), 2..13),
        Case("<u></u>", "a <u>sub</u> b", listOf(2, 3, 4, 8, 9, 10, 11), 2..12),
        Case("`", "a `código` b", listOf(2, 9), 2..10),
    )

    // LIVE-01 AC 1: cada marcação fechada sem o cursor fica sem cor e sem largura (cursor em outra linha ou sem foco)
    @Test
    fun eachClosedMarkupWithoutTheCursorIsHidden() {
        for (case in cases) {
            val text = "${case.line}\ncursor aqui"
            listOf(text.length, null).forEach { cursor ->
                val h = live(text, cursor)
                case.symbols.forEach { assertHidden(h.styleAt(it), "${case.symbol} at $it, cursor $cursor") }
            }
        }
    }

    // LIVE-01 AC 2: com o cursor na marcação, contando logo antes da abertura e logo depois do fechamento, os símbolos aparecem
    @Test
    fun eachMarkupShowsItsSymbolsWhileTheCursorIsInIt() {
        for (case in cases) {
            listOf(case.span.first, case.span.first + 1, (case.span.first + case.span.last) / 2, case.span.last - 1, case.span.last)
                .forEach { cursor ->
                    val h = live(case.line, cursor)
                    case.symbols.forEach { assertShownAsSyntax(h.styleAt(it), "${case.symbol} at $it, cursor $cursor") }
                }
        }
    }

    // LIVE-01 AC 2/3: um caractere fora da marcação (antes ou depois) já a oculta
    @Test
    fun oneOffsetOutsideTheMarkupHidesIt() {
        for (case in cases) {
            listOf(case.span.first - 1, case.span.last + 1).forEach { cursor ->
                val h = live(case.line, cursor)
                case.symbols.forEach { assertHidden(h.styleAt(it), "${case.symbol} at $it, cursor $cursor") }
            }
        }
    }

    // LIVE-01 AC 3: o cursor sai de uma marcação e entra em outra → a primeira some e a segunda aparece
    @Test
    fun movingTheCursorSwapsWhichMarkupShowsItsSymbols() {
        val text = "**um** e **dois**"
        val onFirst = live(text, 3)
        val onSecond = live(text, 12)
        assertShownAsSyntax(onFirst.styleAt(0), "first, cursor there")
        assertHidden(onFirst.styleAt(9), "second, cursor away")
        assertHidden(onSecond.styleAt(0), "first, cursor away")
        assertShownAsSyntax(onSecond.styleAt(9), "second, cursor there")
    }

    // Edge case: cursor entre duas marcações vizinhas mostra os símbolos das duas
    @Test
    fun cursorBetweenNeighbouringMarkupsShowsBoth() {
        val text = "**a**_b_"
        val h = live(text, 5)
        listOf(0, 1, 3, 4).forEach { assertShownAsSyntax(h.styleAt(it), "** at $it") }
        listOf(5, 7).forEach { assertShownAsSyntax(h.styleAt(it), "_ at $it") }
    }

    // LIVE-01 AC 4: o # do título aparece só com o cursor naquela linha
    @Test
    fun headingHashesShowOnlyWithTheCursorOnTheirLine() {
        val text = "## Título\noutra"
        listOf(0, 3, 9).forEach { cursor ->
            val h = live(text, cursor)
            listOf(0, 1).forEach { assertShownAsSyntax(h.styleAt(it), "# at $it, cursor $cursor") }
        }
        listOf(10, text.length, null).forEach { cursor ->
            val h = live(text, cursor)
            listOf(0, 1).forEach { assertHidden(h.styleAt(it), "# at $it, cursor $cursor") }
        }
        assertEquals(20.sp, live(text, null).styleAt(3).fontSize)
    }

    // LIVE-01 AC 5: o # da tag aparece sempre
    @Test
    fun tagHashIsNeverHidden() {
        val text = "ver #ideia\nfim"
        listOf(null, text.length, 0).forEach { cursor ->
            val style = live(text, cursor).styleAt(4)
            assertEquals("cursor $cursor", colors.accent, style.color)
            assertNotEquals("cursor $cursor", 0.01.sp, style.fontSize)
        }
    }

    // Edge case: símbolos dentro de código são texto do código, não marcação
    @Test
    fun symbolsInsideCodeAreCodeText() {
        val text = "`**x**` fim"
        val h = live(text, text.length)
        (1..5).forEach {
            val style = h.styleAt(it)
            assertEquals("@$it", FontFamily.Monospace, style.fontFamily)
            assertNotEquals("@$it", Color.Transparent, style.color)
            assertNotEquals("@$it", colors.syntax, style.color)
            assertNotEquals("@$it", FontWeight.Bold, style.fontWeight)
        }
        assertHidden(h.styleAt(0), "opening backtick")
        assertHidden(h.styleAt(6), "closing backtick")
    }

    // LIVE-01 AC 1: só os símbolos somem; o texto formatado segue visível
    @Test
    fun formattedTextStaysVisible() {
        val text = "a **negrito** b"
        val h = live(text, null)
        assertNotEquals(Color.Transparent, h.styleAt(text.indexOf("negrito")).color)
        assertEquals(FontWeight.Bold, h.styleAt(text.indexOf("negrito")).fontWeight)
        assertNotEquals(Color.Transparent, h.styleAt(0).color)
    }

    // LIVE-01 AC 7 + edge case: só o desenho muda — o texto e o comprimento são os mesmos
    @Test
    fun lengthAndTextArePreserved() {
        val text = "# Título\n- [x] feito\na **b** _c_ *d* ~~e~~ ==f== <u>g</u> `h` #tag\n"
        listOf(null, 0, 25, text.length).forEach { cursor ->
            val h = live(text, cursor)
            assertEquals(text.length, h.length)
            assertEquals(highlight(text, colors).text, h.text)
        }
    }

    // LIVE-01 AC 6: desligada, nada é ocultado, seja qual for o cursor
    @Test
    fun withTheOptionOffNothingIsHidden() {
        val text = "# Título\na **b** _c_ *d* ~~e~~ ==f== <u>g</u> `h`"
        val off = highlight(text, colors)
        listOf(null, TextRange(0), TextRange(text.length)).forEach {
            assertEquals(off, highlight(text, colors, hideSyntax = false, cursor = it))
        }
        assertEquals(0, off.spanStyles.count { it.item.fontSize == 0.01.sp })
        assertEquals(colors.syntax, off.styleAt(text.indexOf("**")).color)
    }

    // A transformação do editor leva a opção e o cursor adiante e mantém o mapeamento identidade
    @Test
    fun visualTransformationUsesTheCursor() {
        val text = "**um** dois"
        val away = MarkdownVisualTransformation(colors, hideSyntax = true, cursor = TextRange(text.length)).filter(AnnotatedString(text))
        assertHidden(away.text.styleAt(0), "cursor away")
        val inside = MarkdownVisualTransformation(colors, hideSyntax = true, cursor = TextRange(2)).filter(AnnotatedString(text))
        assertShownAsSyntax(inside.text.styleAt(0), "cursor inside")
        assertEquals(5, away.offsetMapping.originalToTransformed(5))
        assertEquals(highlight(text, colors), MarkdownVisualTransformation(colors).filter(AnnotatedString(text)).text)
    }
}
