package dev.thoughtsky.app.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownHighlighterTest {

    private val colors = EditorColors(
        text = Color(0xFF111111),
        secondary = Color(0xFF666666),
        syntax = Color(0xFFBBBBBB),
        accent = Color(0xFF3F5BD9),
        tagBackground = Color(0x143F5BD9),
    )

    /** The style that applies at [index], later spans overriding earlier ones. */
    private fun AnnotatedString.styleAt(index: Int): SpanStyle =
        spanStyles.filter { index >= it.start && index < it.end }.fold(SpanStyle()) { acc, r -> acc.merge(r.item) }

    private fun styles(text: String, range: IntRange) = highlight(text, colors).let { h -> range.map { h.styleAt(it) } }

    // EDIT-01 AC 1: #, ## e ### seguidos de espaço viram título 1, 2 e 3; os # na cor apagada
    @Test
    fun headingLevelsWithFadedHashes() {
        val text = "# Um\n## Dois\n### Três"
        val h = highlight(text, colors)

        assertEquals(colors.syntax, h.styleAt(0).color)
        assertEquals(24.sp, h.styleAt(2).fontSize)
        assertEquals(FontWeight.Bold, h.styleAt(2).fontWeight)
        assertNotEquals(colors.syntax, h.styleAt(2).color)

        val dois = text.indexOf("##")
        assertEquals(listOf(colors.syntax, colors.syntax), listOf(h.styleAt(dois).color, h.styleAt(dois + 1).color))
        assertEquals(20.sp, h.styleAt(text.indexOf("Dois")).fontSize)

        val tres = text.indexOf("###")
        assertEquals(colors.syntax, h.styleAt(tres + 2).color)
        assertEquals(18.sp, h.styleAt(text.indexOf("Três")).fontSize)
        // the heading style does not leak into the next line
        assertEquals(20.sp, h.styleAt(text.indexOf("Dois") + 3).fontSize)
        assertNotEquals(20.sp, h.styleAt(tres).fontSize)
    }

    // GER-07 AC 5: "#### " é título 4 (negrito, 17 sp), com os # na cor apagada, só na sua linha
    @Test
    fun level4Heading() {
        val text = "#### Quatro\ntexto"
        val h = highlight(text, colors)
        (0..3).forEach { assertEquals(colors.syntax, h.styleAt(it).color) }
        assertEquals(17.sp, h.styleAt(text.indexOf("Quatro")).fontSize)
        assertEquals(FontWeight.Bold, h.styleAt(text.indexOf("Quatro")).fontWeight)
        assertNotEquals(colors.syntax, h.styleAt(text.indexOf("Quatro")).color)
        assertEquals(TextUnit.Unspecified, h.styleAt(text.indexOf("texto")).fontSize)
    }

    // EDIT-01 AC 1: sem espaço, com 5 # ou fora do início da linha não é título
    // (visual-bear GER-07 AC 5: "#### " passou a ser título 4, então a amostra de "# demais" é "##### ")
    @Test
    fun notHeadings() {
        listOf("#tag", "##### Cinco", "####Quatro", "a # b").forEach { text ->
            val h = highlight(text, colors)
            text.indices.forEach { assertEquals("$text @$it", TextUnit.Unspecified, h.styleAt(it).fontSize) }
        }
    }

    // EDIT-01 AC 2: trecho entre ** em negrito, ** na cor apagada
    @Test
    fun boldWithFadedMarkers() {
        val text = "a **forte** b"
        val h = highlight(text, colors)
        styles(text, 2..3).forEach { assertEquals(colors.syntax, it.color) }
        styles(text, 9..10).forEach { assertEquals(colors.syntax, it.color) }
        styles(text, 4..8).forEach {
            assertEquals(FontWeight.Bold, it.fontWeight)
            assertNotEquals(colors.syntax, it.color)
        }
        assertNull(h.styleAt(0).fontWeight)
        assertNull(h.styleAt(12).fontWeight)
        // bold is not mistaken for italic
        styles(text, 4..8).forEach { assertNotEquals(FontStyle.Italic, it.fontStyle) }
    }

    // EDIT-01 AC 3: trecho entre _ ou * simples em itálico, símbolos na cor apagada
    @Test
    fun italicWithUnderscoreOrStar() {
        listOf("x _leve_ y", "x *leve* y").forEach { text ->
            val h = highlight(text, colors)
            assertEquals(text, colors.syntax, h.styleAt(2).color)
            assertEquals(text, colors.syntax, h.styleAt(7).color)
            (3..6).forEach { assertEquals(text, FontStyle.Italic, h.styleAt(it).fontStyle) }
            assertNull(text, h.styleAt(0).fontStyle)
            assertNull(text, h.styleAt(9).fontStyle)
        }
    }

    // EDIT-01 AC 3: _ dentro de palavra e * de lista não são itálico
    @Test
    fun notItalic() {
        listOf("nome_de_arquivo", "* item", "2 * 3 * 4").forEach { text ->
            val h = highlight(text, colors)
            text.indices.forEach { assertNull("$text @$it", h.styleAt(it).fontStyle) }
        }
    }

    // EDIT-01 AC 4: - [ ] e - [x] no início da linha viram caixa, marcada para [x]
    @Test
    fun taskBoxesReplaceTheMarker() {
        val text = "- [ ] comprar pão\n- [x] lavar"
        val h = highlight(text, colors)
        assertEquals("- ☐   comprar pão\n- ☑   lavar", h.text)
        assertEquals(colors.secondary, h.styleAt(2).color)
        val checked = text.indexOf("- [x]")
        assertEquals(colors.accent, h.styleAt(checked + 2).color)
        // the rest of the marker stays in the text but is not shown
        listOf(0, 1, 3, 4, checked, checked + 1, checked + 3, checked + 4).forEach {
            assertEquals(Color.Transparent, h.styleAt(it).color)
        }
    }

    // EDIT-01 AC 4: a caixa só aparece no início da linha e com o espaço depois
    @Test
    fun notTasks() {
        listOf("texto - [ ] meio", "- [ ]sem espaço", "- [y] outro").forEach { text ->
            assertEquals(text, highlight(text, colors).text)
        }
    }

    // EDIT-01 AC 6: [x] deixa o resto da linha riscado e na cor secundária
    @Test
    fun checkedTaskIsStruckThroughInSecondaryColor() {
        val text = "- [x] feito\n- [ ] aberto"
        val h = highlight(text, colors)
        (6..10).forEach {
            assertEquals(TextDecoration.LineThrough, h.styleAt(it).textDecoration)
            assertEquals(colors.secondary, h.styleAt(it).color)
        }
        (text.indexOf("aberto") until text.length).forEach {
            assertNull(h.styleAt(it).textDecoration)
        }
    }

    // EDIT-01 AC 7: tags com fundo de etiqueta e na cor de destaque
    @Test
    fun tagsHaveLabelBackgroundAndAccentColor() {
        val text = "ver #ideias/app hoje"
        val h = highlight(text, colors)
        (4..14).forEach {
            assertEquals(colors.accent, h.styleAt(it).color)
            assertEquals(colors.tagBackground, h.styleAt(it).background)
        }
        assertEquals(Color.Unspecified, h.styleAt(3).background)
        assertEquals(Color.Unspecified, h.styleAt(15).background)
    }

    // EDIT-01 AC 7 + TAG-01 AC 2: título e código não recebem estilo de tag
    @Test
    fun headingAndCodeAreNotTags() {
        val text = "# Título\n`#codigo`"
        val h = highlight(text, colors)
        text.indices.forEach { assertEquals(Color.Unspecified, h.styleAt(it).background) }
    }

    // EDIT-01 AC 7 + TAG-01 AC 2: "#codigo" após espaço dentro de crases não tem estilo de tag; "#fora" tem
    @Test
    fun tagAfterSpaceInsideInlineCodeHasNoTagStyle() {
        val text = "`x #codigo` #fora"
        val h = highlight(text, colors)
        (0..10).forEach { assertEquals(Color.Unspecified, h.styleAt(it).background) }
        (12..16).forEach { assertEquals(colors.tagBackground, h.styleAt(it).background) }
    }

    // dados IMP-01 AC 5: "\\#ideias" não tem realce de tag; "#fora" continua com ele
    @Test
    fun escapedHashHasNoTagStyle() {
        val text = "\\#ideias #fora"
        val h = highlight(text, colors)
        (0..7).forEach { assertEquals(Color.Unspecified, h.styleAt(it).background) }
        (9..13).forEach { assertEquals(colors.tagBackground, h.styleAt(it).background) }
    }

    // Done-when: comprimento do texto transformado == original, mapeamento identidade
    @Test
    fun transformationKeepsLengthAndIdentityMapping() {
        val text = "# Título\n**a** _b_ *c*\n- [ ] t\n- [x] u #tag\n"
        val transformed = MarkdownVisualTransformation(colors).filter(AnnotatedString(text))
        assertEquals(text.length, transformed.text.length)
        assertEquals(text.replace("[ ]", "☐  ").replace("[x]", "☑  "), transformed.text.text)
        assertSame(OffsetMapping.Identity, transformed.offsetMapping)
    }

    /** Asserts markers at [markers] are in the syntax color and [inner] has [check], nothing outside does. */
    private fun assertInline(
        text: String,
        markers: List<IntRange>,
        inner: IntRange,
        check: (SpanStyle) -> Boolean,
    ) {
        val h = highlight(text, colors)
        markers.flatten().forEach { assertEquals("$text @$it", colors.syntax, h.styleAt(it).color) }
        inner.forEach {
            assertTrue("$text @$it", check(h.styleAt(it)))
            assertNotEquals("$text @$it", colors.syntax, h.styleAt(it).color)
        }
        (text.indices - inner).forEach { assertFalse("$text @$it", check(h.styleAt(it))) }
        assertEquals(text.length, h.length)
    }

    // Barra AC 12: ~~riscado~~ riscado, ~~ na cor de sintaxe
    @Test
    fun strikeWithFadedMarkers() {
        assertInline("a ~~velho~~ b", listOf(2..3, 9..10), 4..8) { it.textDecoration == TextDecoration.LineThrough }
    }

    // Barra AC 12: <u>sublinhado</u> sublinhado, <u> e </u> na cor de sintaxe
    @Test
    fun underlineWithFadedTags() {
        assertInline("a <u>sub</u> b", listOf(2..4, 8..11), 5..7) { it.textDecoration == TextDecoration.Underline }
    }

    // Barra AC 12: `código` em fonte monoespaçada, crases na cor de sintaxe
    @Test
    fun inlineCodeWithFadedBackticks() {
        assertInline("a `x = 1` b", listOf(2..2, 8..8), 3..7) { it.fontFamily == FontFamily.Monospace }
    }

    // Barra AC 12: ==marca-texto== com fundo de marca-texto, == na cor de sintaxe
    @Test
    fun highlightWithFadedMarkers() {
        assertInline("a ==nota== b", listOf(2..3, 8..9), 4..7) { it.background == colors.highlight }
    }

    // Barra AC 12: marcadores soltos, vazios ou com espaço junto não são realçados
    // ("<u>sem fim" saiu daqui: pela LIVE-02, `<u>` sem fechamento sublinha o resto da linha — ver OpenMarkupTest)
    @Test
    fun notInlineStyles() {
        listOf("~~ x ~~", "a ~~ b", "== x ==", "a == b", "``", "a ` b", "~~~~", "====").forEach { text ->
            val h = highlight(text, colors)
            text.indices.forEach {
                val style = h.styleAt(it)
                assertNull("$text @$it", style.textDecoration)
                assertNull("$text @$it", style.fontFamily)
                assertEquals("$text @$it", Color.Unspecified, style.background)
                assertNotEquals("$text @$it", colors.syntax, style.color)
            }
        }
    }

    // Barra AC 12 + LIVE-02 AC 5: estilos novos não atravessam a quebra de linha — o símbolo de abertura
    // fica aberto só na própria linha, e nada da linha seguinte (nem o fechamento) recebe estilo ou cor de sintaxe
    @Test
    fun inlineStylesStayOnOneLine() {
        listOf("~~a\nb~~", "<u>a\nb</u>", "`a\nb`", "==a\nb==").forEach { text ->
            val h = highlight(text, colors)
            (text.indexOf('\n') + 1 until text.length).forEach {
                val style = h.styleAt(it)
                assertNotEquals("$text @$it", colors.syntax, style.color)
                assertNull("$text @$it", style.textDecoration)
                assertNull("$text @$it", style.fontFamily)
                assertEquals("$text @$it", Color.Unspecified, style.background)
            }
        }
    }

    // Done-when T10: comprimento preservado e mapeamento identidade com os estilos novos
    @Test
    fun newStylesKeepLengthAndIdentityMapping() {
        val text = "~~a~~ <u>b</u> `c` ==d==\n- [ ] t"
        val transformed = MarkdownVisualTransformation(colors).filter(AnnotatedString(text))
        assertEquals(text.replace("[ ]", "☐  "), transformed.text.text)
        assertSame(OffsetMapping.Identity, transformed.offsetMapping)
    }
}
