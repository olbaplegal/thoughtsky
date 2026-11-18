package dev.thouthsky.app.domain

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
}
