package dev.thoughtsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

class StyleActionsTest {

    private fun value(text: String, start: Int, end: Int = start) = TextFieldValue(text, TextRange(start, end))

    private fun assertValue(text: String, selection: TextRange, actual: TextFieldValue) {
        assertEquals(text, actual.text)
        assertEquals(selection, actual.selection)
    }

    // Barra AC 10: com seleção, cada estilo envolve a seleção com o seu marcador; a seleção fica no mesmo texto
    @Test
    fun eachStyleWrapsSelection() {
        val v = value("um dois três", 3, 7)
        assertValue("um **dois** três", TextRange(5, 9), applyStyle(v, Style.BOLD))
        assertValue("um _dois_ três", TextRange(4, 8), applyStyle(v, Style.ITALIC))
        assertValue("um <u>dois</u> três", TextRange(6, 10), applyStyle(v, Style.UNDERLINE))
        assertValue("um ~~dois~~ três", TextRange(5, 9), applyStyle(v, Style.STRIKE))
        assertValue("um `dois` três", TextRange(4, 8), applyStyle(v, Style.CODE))
        assertValue("um ==dois== três", TextRange(5, 9), applyStyle(v, Style.HIGHLIGHT))
    }

    // Barra AC 11: sem seleção, cada estilo insere o par com o cursor no meio
    @Test
    fun eachStyleWithoutSelectionInsertsPairWithCursorInTheMiddle() {
        val v = value("ab", 1)
        assertValue("a****b", TextRange(3), applyStyle(v, Style.BOLD))
        assertValue("a__b", TextRange(2), applyStyle(v, Style.ITALIC))
        assertValue("a<u></u>b", TextRange(4), applyStyle(v, Style.UNDERLINE))
        assertValue("a~~~~b", TextRange(3), applyStyle(v, Style.STRIKE))
        assertValue("a``b", TextRange(2), applyStyle(v, Style.CODE))
        assertValue("a====b", TextRange(3), applyStyle(v, Style.HIGHLIGHT))
    }

    // Barra AC 10: seleção de trás para frente também é envolvida
    @Test
    fun reversedSelectionIsWrapped() {
        assertValue("<u>ab</u>c", TextRange(3, 5), applyStyle(value("abc", 2, 0), Style.UNDERLINE))
    }

    // Barra AC 11: texto vazio
    @Test
    fun emptyText() {
        assertValue("<u></u>", TextRange(3), applyStyle(value("", 0), Style.UNDERLINE))
        assertValue("~~~~", TextRange(2), applyStyle(value("", 0), Style.STRIKE))
    }

    // Design: toggleBold/toggleItalic delegam para applyStyle
    @Test
    fun boldAndItalicTogglesMatchApplyStyle() {
        val v = value("x y z", 2, 3)
        assertEquals(applyStyle(v, Style.BOLD), toggleBold(v))
        assertEquals(applyStyle(v, Style.ITALIC), toggleItalic(v))
    }
}
