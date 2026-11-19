package dev.thouthsky.app.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class LineIndicatorTest {

    private val text = "# Um\n## Dois\n### Três\nparágrafo\n\n#tag\n#### Quatro"

    private fun at(line: String, offset: Int = 0) = lineIndicator(text, text.indexOf(line) + offset)

    // Topo AC 3: título 1, 2 e 3 mostram "≡1", "≡2" e "≡3", com o cursor em qualquer ponto da linha
    @Test
    fun headingLinesShowTheirLevel() {
        assertEquals("≡1", at("# Um"))
        assertEquals("≡1", at("# Um", 4))
        assertEquals("≡2", at("## Dois", 1))
        assertEquals("≡2", at("## Dois", 7))
        assertEquals("≡3", at("### Três", 5))
    }

    // Topo AC 4: parágrafo e linha vazia mostram "≡"
    @Test
    fun paragraphAndEmptyLineShowPlainIndicator() {
        assertEquals("≡", at("parágrafo", 3))
        assertEquals("≡", lineIndicator(text, text.indexOf("\n\n") + 1))
        assertEquals("≡", lineIndicator("", 0))
    }

    // Topo AC 4: #tag e #### são parágrafos
    @Test
    fun tagAndFourHashesAreParagraphs() {
        assertEquals("≡", at("#tag", 2))
        assertEquals("≡", at("#### Quatro", 6))
        assertEquals("≡", lineIndicator("#", 1))
    }

    // Topo AC 3: cursor no fim do texto usa a última linha
    @Test
    fun cursorAtEndOfText() {
        assertEquals("≡", lineIndicator(text, text.length))
        assertEquals("≡2", lineIndicator("a\n## ", 5))
        assertEquals("≡", lineIndicator("# a\n", 4))
    }
}
