package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteTest {

    @Test
    fun emptyFileIsListedAsUntitled() {
        val note = Note(fileName = "vazia.md", text = "", modifiedAt = 0L)
        assertEquals("Sem título", note.title)
        assertEquals(emptyList<String>(), note.tags)
        assertEquals("", note.preview)
    }

    @Test
    fun derivedPropertiesComeFromText() {
        val note = Note(
            fileName = "Reunião de sexta.md",
            text = "# Reunião de sexta\nPauta **importante** #trabalho/reuniões\n- [ ] enviar ata #Trabalho",
            modifiedAt = 1_700_000_000_000L,
        )
        assertEquals("Reunião de sexta", note.title)
        assertEquals(listOf("trabalho/reuniões", "Trabalho"), note.tags)
        assertEquals("Pauta importante #trabalho/reuniões enviar ata #Trabalho", note.preview)
    }

    // LINK-05: a prévia mostra o texto dos links e onde eles estão
    @Test
    fun previewLinksMarkTheShownTextOfTheLinks() {
        val note = Note("A.md", "A\nVeja [[Plano]] e [[X|meu texto]]", 0L)
        assertEquals("Veja Plano e meu texto", note.preview)
        assertEquals(listOf(5..9, 13..21), note.previewLinks)
        assertEquals(listOf("Plano", "meu texto"), note.previewLinks.map { note.preview.substring(it) })
    }

    @Test
    fun noteWithoutLinksHasNoPreviewLinks() {
        val note = Note("A.md", "A\n**texto** comum", 0L)
        assertEquals("texto comum", note.preview)
        assertEquals(emptyList<IntRange>(), note.previewLinks)
    }
}
