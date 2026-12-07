package dev.thoughtsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatActionsTest {

    private fun value(text: String, start: Int, end: Int = start) = TextFieldValue(text, TextRange(start, end))

    private fun assertValue(text: String, selection: TextRange, actual: TextFieldValue) {
        assertEquals(text, actual.text)
        assertEquals(selection, actual.selection)
    }

    // EDIT-02 AC 9: Negrito com seleção envolve a seleção em **
    @Test
    fun boldWrapsSelection() {
        assertValue("um **dois** três", TextRange(5, 9), toggleBold(value("um dois três", 3, 7)))
    }

    // EDIT-02 AC 9: seleção feita de trás para frente também é envolvida
    @Test
    fun boldWrapsReversedSelection() {
        assertValue("um **dois** três", TextRange(5, 9), toggleBold(value("um dois três", 7, 3)))
    }

    // EDIT-02 AC 10: Negrito sem seleção insere **** com o cursor no meio
    @Test
    fun boldWithoutSelectionInsertsMarkersAndCursorInTheMiddle() {
        assertValue("ab****c", TextRange(4), toggleBold(value("abc", 2)))
        assertValue("****", TextRange(2), toggleBold(value("", 0)))
    }

    // EDIT-02 (Itálico): com seleção envolve em _
    @Test
    fun italicWrapsSelection() {
        assertValue("um _dois_ três", TextRange(4, 8), toggleItalic(value("um dois três", 3, 7)))
    }

    // EDIT-02 (Itálico): sem seleção insere __ com o cursor no meio
    @Test
    fun italicWithoutSelectionInsertsMarkersAndCursorInTheMiddle() {
        assertValue("a__", TextRange(2), toggleItalic(value("a", 1)))
    }

    // EDIT-02 AC 11: Título alterna o início da linha: nada → # → ## → ### → nada
    @Test
    fun headingCyclesThroughAllLevels() {
        val text = "intro\nlinha\nfim"
        var v = value(text, 8) // inside "linha", 2 chars in
        v = cycleHeading(v)
        assertValue("intro\n# linha\nfim", TextRange(10), v)
        v = cycleHeading(v)
        assertValue("intro\n## linha\nfim", TextRange(11), v)
        v = cycleHeading(v)
        assertValue("intro\n### linha\nfim", TextRange(12), v)
        v = cycleHeading(v)
        assertValue("intro\nlinha\nfim", TextRange(8), v)
    }

    // EDIT-02 AC 11: na primeira linha e com cursor no fim do texto
    @Test
    fun headingOnFirstAndLastLine() {
        assertValue("# Título", TextRange(8), cycleHeading(value("Título", 6)))
        assertValue("a\n# b", TextRange(5), cycleHeading(value("a\nb", 3)))
    }

    // EDIT-02 AC 11: uma #tag no início da linha não é um título
    @Test
    fun headingTreatsTagAsPlainLine() {
        assertValue("# #ideia", TextRange(2), cycleHeading(value("#ideia", 0)))
    }

    // EDIT-02 AC 12: Lista insere "- " no início da linha atual
    @Test
    fun bulletIsInsertedAtLineStart() {
        assertValue("a\n- comprar", TextRange(6), insertBullet(value("a\ncomprar", 4)))
        assertValue("- x", TextRange(2), insertBullet(value("x", 0)))
    }

    // EDIT-02 AC 12: Tarefa insere "- [ ] " no início da linha atual
    @Test
    fun taskIsInsertedAtLineStart() {
        assertValue("a\n- [ ] ligar", TextRange(13), insertTask(value("a\nligar", 7)))
        assertValue("- [ ] ", TextRange(6), insertTask(value("", 0)))
    }

    // EDIT-02 AC 12: com seleção, a seleção continua nos mesmos caracteres
    @Test
    fun lineStartInsertionKeepsSelectionOnSameText() {
        assertValue("- [ ] abc", TextRange(7, 9), insertTask(value("abc", 1, 3)))
    }

    // EDIT-02 AC 13: Tag insere # na posição do cursor
    @Test
    fun tagInsertsHashAtCursor() {
        assertValue("ver #", TextRange(5), insertTag(value("ver ", 4)))
        assertValue("a #b c", TextRange(3), insertTag(value("a b c", 2)))
    }

    // EDIT-02 AC 13: com seleção, o # entra antes dela e a seleção é mantida
    @Test
    fun tagWithSelectionInsertsHashBeforeIt() {
        assertValue("ver #ideias", TextRange(5, 11), insertTag(value("ver ideias", 4, 10)))
    }

    // EDIT-01 AC 5: toggleTask alterna [ ] → [x] na linha indicada
    @Test
    fun toggleTaskChecksBox() {
        val v = value("lista\n- [ ] pão\n- [ ] leite", 3)
        assertValue("lista\n- [x] pão\n- [ ] leite", TextRange(3), toggleTask(v, 1))
    }

    // EDIT-01 AC 5: toggleTask alterna [x] → [ ]
    @Test
    fun toggleTaskUnchecksBox() {
        val v = value("- [x] pão\n- [x] leite", 0)
        assertValue("- [x] pão\n- [ ] leite", TextRange(0), toggleTask(v, 1))
    }

    // EDIT-01 AC 5: linha sem caixa ou inexistente não muda
    @Test
    fun toggleTaskIgnoresLinesWithoutBox() {
        val v = value("texto\n- item", 2)
        assertEquals(v, toggleTask(v, 0))
        assertEquals(v, toggleTask(v, 1))
        assertEquals(v, toggleTask(v, 5))
    }
}
