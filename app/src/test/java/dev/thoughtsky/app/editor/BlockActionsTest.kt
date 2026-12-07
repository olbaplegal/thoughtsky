package dev.thoughtsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

class BlockActionsTest {

    private fun value(text: String, start: Int, end: Int = start) = TextFieldValue(text, TextRange(start, end))

    private fun assertValue(text: String, selection: TextRange, actual: TextFieldValue) {
        assertEquals(text, actual.text)
        assertEquals(selection, actual.selection)
    }

    // Barra AC 8: Título 1, 2 e 3 põem # , ## e ### no início da linha atual, cursor no mesmo caractere
    @Test
    fun headingsPutMarkerAtLineStart() {
        assertValue("a\n# linha\nb", TextRange(5), applyBlock(value("a\nlinha\nb", 3), Block.H1))
        assertValue("a\n## linha\nb", TextRange(6), applyBlock(value("a\nlinha\nb", 3), Block.H2))
        assertValue("a\n### linha\nb", TextRange(7), applyBlock(value("a\nlinha\nb", 3), Block.H3))
    }

    // Barra AC 8: Lista, Lista numerada, Tarefa e Citação põem - , 1. , - [ ] e > no início da linha
    @Test
    fun listTaskAndQuotePutMarkerAtLineStart() {
        assertValue("- item", TextRange(6), applyBlock(value("item", 4), Block.BULLET))
        assertValue("1. item", TextRange(7), applyBlock(value("item", 4), Block.NUMBERED))
        assertValue("- [ ] item", TextRange(10), applyBlock(value("item", 4), Block.TASK))
        assertValue("> item", TextRange(6), applyBlock(value("item", 4), Block.QUOTE))
    }

    // Barra AC 8: linha vazia e texto vazio recebem o marcador com o cursor depois dele
    @Test
    fun markerOnEmptyLine() {
        assertValue("## ", TextRange(3), applyBlock(value("", 0), Block.H2))
        assertValue("a\n- [ ] ", TextRange(8), applyBlock(value("a\n", 2), Block.TASK))
    }

    // Design: o marcador novo substitui o que já existe (## sobre #, - [ ] sobre -)
    @Test
    fun markerReplacesExistingBlockMarker() {
        assertValue("## Título", TextRange(5), applyBlock(value("# Título", 4), Block.H2))
        assertValue("# Título", TextRange(3), applyBlock(value("### Título", 5), Block.H1))
        assertValue("- [ ] pão", TextRange(8), applyBlock(value("- pão", 4), Block.TASK))
        assertValue("- pão", TextRange(4), applyBlock(value("- [x] pão", 8), Block.BULLET))
        assertValue("> nota", TextRange(4), applyBlock(value("12. nota", 6), Block.QUOTE))
        assertValue("1. citação", TextRange(5), applyBlock(value("> citação", 4), Block.NUMBERED))
    }

    // Design: cursor dentro do marcador antigo vai para depois do novo; no início da linha fica lá
    @Test
    fun cursorInsideOrBeforeOldMarker() {
        assertValue("## a", TextRange(3), applyBlock(value("# a", 1), Block.H2))
        assertValue("## a", TextRange(0), applyBlock(value("# a", 0), Block.H2))
    }

    // Design: #tag e #### não são marcadores de bloco e ficam no texto
    @Test
    fun tagAndFourHashesAreNotReplaced() {
        assertValue("# #ideia", TextRange(2), applyBlock(value("#ideia", 0), Block.H1))
        assertValue("- #### x", TextRange(8), applyBlock(value("#### x", 6), Block.BULLET))
    }

    // Barra AC 8: com seleção, a seleção continua nos mesmos caracteres
    @Test
    fun markerKeepsSelectionOnSameText() {
        assertValue("x\n## abc", TextRange(5, 7), applyBlock(value("x\n# abc", 4, 6), Block.H2))
    }

    // Barra AC 8: Bloco de código envolve a linha atual em ```
    @Test
    fun codeWrapsCurrentLine() {
        assertValue("a\n```\nval x\n```\nb", TextRange(9), applyBlock(value("a\nval x\nb", 5), Block.CODE))
        // cursor at line end stays inside the block
        assertValue("```\nabc\n```", TextRange(7), applyBlock(value("abc", 3), Block.CODE))
        assertValue("```\n\n```", TextRange(4), applyBlock(value("", 0), Block.CODE))
    }

    // Barra AC 8: Bloco de código com seleção mantém a seleção nos mesmos caracteres
    @Test
    fun codeKeepsSelection() {
        assertValue("```\nabc\n```\nd", TextRange(5, 13), applyBlock(value("abc\nd", 1, 5), Block.CODE))
    }

    // Barra AC 8: Linha divisória insere --- numa linha nova (linha em branco antes se a anterior tem texto)
    @Test
    fun dividerGoesOnNewLine() {
        // under text, a blank line keeps "abc" from becoming a heading
        assertValue("abc\n\n---\n", TextRange(9), applyBlock(value("abc", 1), Block.DIVIDER))
        assertValue("abc\n\n---\n\nfim", TextRange(9), applyBlock(value("abc\nfim", 2), Block.DIVIDER))
        assertValue("---\n", TextRange(4), applyBlock(value("", 0), Block.DIVIDER))
        assertValue("a\n\n---\n", TextRange(7), applyBlock(value("a\n", 2), Block.DIVIDER))
        assertValue("a\n\n---\n\nb", TextRange(7), applyBlock(value("a\n\nb", 2), Block.DIVIDER))
    }

    // Barra AC 8: Link insere [texto](url) com "texto" selecionado
    @Test
    fun linkInsertsTemplateWithTextSelected() {
        assertValue("ver [texto](url) já", TextRange(5, 10), applyBlock(value("ver  já", 4), Block.LINK))
        assertValue("[texto](url)", TextRange(1, 6), applyBlock(value("", 0), Block.LINK))
    }

    // Barra AC 8: Link com seleção usa a seleção como texto e seleciona "url"
    @Test
    fun linkWithSelectionUsesItAsText() {
        assertValue("ver [site](url)", TextRange(11, 14), applyBlock(value("ver site", 4, 8), Block.LINK))
    }
}
