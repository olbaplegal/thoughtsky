package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** TAB-01: markdown tables in the text. */
class TablesTest {

    private val table = "| Nome | Preço |\n|---|--:|\n| Café | 12 |\n| Pão | 5 |"

    // TAB-01 AC 1: cabeçalho, separador e as linhas seguintes com |, do começo do cabeçalho ao fim da última linha
    @Test
    fun findsTheTableWithItsRangeHeaderAndRows() {
        val text = "Compras\n$table\n\ndepois"
        val found = markdownTables(text).single()
        assertEquals(text.indexOf("| Nome"), found.start)
        assertEquals(text.indexOf("\n\ndepois"), found.end)
        assertEquals(listOf("Nome", "Preço"), found.header)
        assertEquals(listOf(listOf("Café", "12"), listOf("Pão", "5")), found.rows)
    }

    @Test
    fun tableEndsAtALineWithoutPipe() {
        val text = "T\n$table\nfim sem barra\n| solta |"
        assertEquals(text.indexOf("\nfim"), markdownTables(text).single().end)
    }

    @Test
    fun tableAtTheEndOfTheText() {
        val text = "T\n$table"
        assertEquals(text.length, markdownTables(text).single().end)
    }

    @Test
    fun headerAndDelimiterAloneAreATable() {
        val found = markdownTables("T\n| a | b |\n|---|---|").single()
        assertEquals(listOf("a", "b"), found.header)
        assertTrue(found.rows.isEmpty())
    }

    @Test
    fun edgePipesAreOptional() {
        val found = markdownTables("T\na | b\n--- | ---\n1 | 2").single()
        assertEquals(listOf("a", "b"), found.header)
        assertEquals(listOf(listOf("1", "2")), found.rows)
    }

    @Test
    fun twoTablesSeparatedByABlankLine() {
        val text = "T\n$table\n\n| x |\n|---|\n| y |"
        val found = markdownTables(text)
        assertEquals(2, found.size)
        assertEquals(listOf("x"), found[1].header)
        assertEquals(listOf(listOf("y")), found[1].rows)
    }

    // TAB-01 AC 1: sem a linha separadora (ou com outro número de colunas) não é tabela
    @Test
    fun withoutAValidDelimiterLineItIsText() {
        assertTrue(markdownTables("T\n| a | b |\n| 1 | 2 |").isEmpty())
        assertTrue(markdownTables("T\n| a | b |\n|---|").isEmpty())
        assertTrue(markdownTables("T\n| a | b |\n|---|-x-|").isEmpty())
        assertTrue(markdownTables("T\nsó texto\n---").isEmpty())
    }

    // TAB-01 AC 2
    @Test
    fun alignmentsComeFromTheDelimiterLine() {
        val found = markdownTables("T\n| a | b | c | d |\n|---|:--|--:|:-:|").single()
        assertEquals(listOf(TableAlign.LEFT, TableAlign.LEFT, TableAlign.RIGHT, TableAlign.CENTER), found.aligns)
    }

    // TAB-01 AC 3
    @Test
    fun shortRowsArePaddedAndLongRowsCut() {
        val found = markdownTables("T\n| a | b |\n|---|---|\n| 1 |\n| 1 | 2 | 3 |").single()
        assertEquals(listOf(listOf("1", ""), listOf("1", "2")), found.rows)
    }

    // TAB-01 AC 4
    @Test
    fun notInsideFencedCode() {
        assertTrue(markdownTables("T\n```\n| a | b |\n|---|---|\n```").isEmpty())
    }

    @Test
    fun notStartingOnTheTitleLine() {
        assertTrue(markdownTables("| a | b |\n|---|---|\n| 1 | 2 |").isEmpty())
    }

    @Test
    fun pipeInsideInlineCodeDoesNotSplit() {
        val found = markdownTables("T\n| cmd | uso |\n|---|---|\n| `a | b` | x |").single()
        assertEquals(listOf(listOf("a | b", "x")), found.rows)
    }

    // TAB-01 AC 5
    @Test
    fun escapedPipeIsACharacterOfTheCell() {
        val found = markdownTables("T\n| a | b |\n|---|---|\n| x \\| y | z |").single()
        assertEquals(listOf(listOf("x | y", "z")), found.rows)
    }

    @Test
    fun cellsLoseTheirMarkdownSymbols() {
        assertEquals("forte", tableCellText(" **forte** "))
        assertEquals("ita e lico", tableCellText("_ita_ e *lico*"))
        assertEquals("riscado marcado sub cod", tableCellText("~~riscado~~ ==marcado== <u>sub</u> `cod`"))
        assertEquals("texto", tableCellText("[[Nota\\|texto]]"))
        assertEquals("snake_case", tableCellText("snake_case"))
        assertEquals("2 * 3", tableCellText("2 * 3"))
    }
}
