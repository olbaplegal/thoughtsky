package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/** DOBRA-01: seções recolhidas pelos títulos. */
class FoldsTest {

    private val note = "Título\n# A\na1\n## A.1\na11\n# B\nb1"

    private fun hiddenText(text: String, folded: Set<String>) = foldedRanges(text, folded).map { text.substring(it.first, it.last + 1) }

    // AC 1: cada título do corpo com algo embaixo; a seção vai até o próximo título do mesmo nível ou maior
    @Test
    fun sectionsEndAtTheNextHeadingOfTheSameOrHigherLevel() {
        val headings = foldHeadings(note)
        assertEquals(listOf("# A", "## A.1", "# B"), headings.map { it.line })
        assertEquals(listOf("\na1\n## A.1\na11", "\na11", "\nb1"), headings.map { note.substring(it.hidden.first, it.hidden.last + 1) })
    }

    // AC 1: o título da nota, um título sem nada embaixo e `#` dentro de código não recolhem
    @Test
    fun titleEmptySectionsAndCodeAreNotFoldable() {
        assertEquals(emptyList<String>(), foldHeadings("# Título\ntexto").map { it.line })
        assertEquals(listOf("## B"), foldHeadings("T\n## A\n## B\nb").map { it.line })
        assertEquals(listOf("# A"), foldHeadings("T\n# A\n```\n# não\n```").map { it.line })
        assertEquals(emptyList<String>(), foldHeadings("T\n#tag\n#sem espaço").map { it.line })
    }

    // AC 2: uma seção dentro de outra recolhida já está escondida
    @Test
    fun nestedFoldsAreMerged() {
        assertEquals(listOf("\na1\n## A.1\na11"), hiddenText(note, setOf("# A", "## A.1")))
        assertEquals(listOf("\na11", "\nb1"), hiddenText(note, setOf("## A.1", "# B")))
        assertEquals(emptyList<String>(), hiddenText(note, setOf("# Outro")))
    }

    // AC 4: o cursor dentro do trecho escondido abre a seção; no fim da linha do título, não
    @Test
    fun aCursorInsideTheHiddenTextUnfoldsIt() {
        val folded = setOf("# A", "# B")
        val aEnd = note.indexOf("# A") + 3
        assertEquals(folded, unfoldedAround(note, folded, aEnd, aEnd))
        assertEquals(setOf("# B"), unfoldedAround(note, folded, aEnd + 1, aEnd + 1))
        assertEquals(setOf("# A"), unfoldedAround(note, folded, note.length, note.length))
        assertEquals(emptySet<String>(), unfoldedAround(note, folded, 0, note.length))
    }
}
