package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** MULT-01..03: the text and the names that several notes are copied and zipped as. */
class SeveralNotesTest {

    private val notes = listOf(
        "# Ideia\n\n**chefe** da fase 2\n- [ ] arte\n\n",
        "Só título",
        "Compras\n- pão",
    )

    // MULT-01 AC 1: título, linha em branco, corpo, linha em branco, na ordem; nota sem corpo é só o título
    @Test
    fun markdownJoinsTitleAndBodyOfEachNote() {
        assertEquals(
            "Ideia\n\n**chefe** da fase 2\n- [ ] arte\n\nSó título\n\nCompras\n\n- pão",
            severalNotesText(notes, plain = false),
        )
    }

    // MULT-01 AC 2: em texto puro, sem markdown (a conversão em si é coberta por PlainTextTest)
    @Test
    fun plainTextDropsTheMarkdown() {
        assertEquals(
            "Ideia\n\nchefe da fase 2\n☐ arte\n\nSó título\n\nCompras\n\npão",
            severalNotesText(notes, plain = true),
        )
    }

    // MULT-02/03: o zip diz quantas notas e a data; cada nota com a extensão do formato
    @Test
    fun zipNames() {
        assertEquals("Thoughtsky-3-notas-2026-12-05.zip", severalNotesZipName(3, LocalDate.of(2026, 12, 5)))
        assertEquals("Ideia.md", zipEntryName("Ideia.md", ExportFormat.MARKDOWN))
        assertEquals("Ideia.txt", zipEntryName("Ideia.md", ExportFormat.TEXT))
        assertEquals("Ideia.pdf", zipEntryName("Ideia.md", ExportFormat.PDF))
    }
}
