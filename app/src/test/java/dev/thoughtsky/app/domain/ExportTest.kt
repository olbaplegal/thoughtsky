package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ExportTest {

    // EXP-01 AC 2: nome sugerido <título>.md / .txt / .pdf
    @Test
    fun suggestedNamesPerFormat() {
        assertEquals("Reunião de sexta.md", exportFileName("Reunião de sexta", ExportFormat.MARKDOWN))
        assertEquals("Reunião de sexta.txt", exportFileName("Reunião de sexta", ExportFormat.TEXT))
        assertEquals("Reunião de sexta.pdf", exportFileName("Reunião de sexta", ExportFormat.PDF))
    }

    // Edge case: caracteres proibidos trocados por `-`, como no nome do .md
    @Test
    fun forbiddenCharactersBecomeDashes() {
        assertEquals("a-b-c-d-e-f-g-h-i.pdf", exportFileName("""a/b\c:d*e?f"g<h>i""", ExportFormat.PDF))
        assertEquals("Plano- 2026-27.txt", exportFileName("Plano: 2026/27", ExportFormat.TEXT))
        assertEquals("$UNTITLED.md", exportFileName("...", ExportFormat.MARKDOWN))
    }

    // Design: mimes de cada formato
    @Test
    fun mimeTypes() {
        assertEquals("text/markdown", ExportFormat.MARKDOWN.mime)
        assertEquals("text/plain", ExportFormat.TEXT.mime)
        assertEquals("application/pdf", ExportFormat.PDF.mime)
        assertEquals(listOf(ExportFormat.MARKDOWN, ExportFormat.TEXT, ExportFormat.PDF), ExportFormat.entries.toList())
    }

    private fun lines(n: Int) = List(n) { "linha ${it + 1}" }

    // Edge case "texto muito longo": quebra de página nos limites exatos
    @Test
    fun paginationAtLimits() {
        assertEquals(listOf(emptyList<String>()), paginate(emptyList(), 3))
        assertEquals(listOf(lines(1)), paginate(lines(1), 3))
        assertEquals(listOf(lines(3)), paginate(lines(3), 3))
        assertEquals(listOf(lines(3), listOf("linha 4")), paginate(lines(4), 3))
    }

    // Edge case: texto longo em várias páginas, sem perder nem reordenar linhas
    @Test
    fun longTextKeepsEveryLineInOrder() {
        val all = lines(1000)
        val pages = paginate(all, 52)
        assertEquals(20, pages.size)
        assertEquals(List(19) { 52 } + 12, pages.map { it.size })
        assertEquals(all, pages.flatten())
    }

    @Test
    fun linesPerPageMustBePositive() {
        assertThrows(IllegalArgumentException::class.java) { paginate(lines(2), 0) }
    }
}
