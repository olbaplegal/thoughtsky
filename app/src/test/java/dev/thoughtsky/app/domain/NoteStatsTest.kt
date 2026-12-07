package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteStatsTest {

    // INFO-01 teste independente: "# Reunião\nlevar a pauta #trabalho" → 4 palavras, "1 min"
    @Test
    fun specExample() {
        // palavras: Reunião, levar, a, pauta; caracteres: "Reunião" (7) + "levar a pauta" (13)
        assertEquals(NoteStats(words = 4, characters = 20, paragraphs = 2, readingMinutes = 1), noteStats("# Reunião\nlevar a pauta #trabalho"))
    }

    // INFO-01 AC 2: símbolos markdown não são palavras nem caracteres (`#`, `**`, `- [ ]`)
    @Test
    fun markdownSymbolsDoNotCount() {
        // "Lista" (5) + "leite" (5) + "pão feito" (9)
        assertEquals(
            NoteStats(words = 4, characters = 19, paragraphs = 3, readingMinutes = 1),
            noteStats("## Lista\n- [ ] **leite**\n- [x] _pão_ feito"),
        )
    }

    // Premissas: palavra = sequência de letras ou dígitos; caracteres sem quebras de linha; parágrafos = linhas com texto
    @Test
    fun wordsCharactersAndParagraphs() {
        // "Nota 2" (6) + "olá, mundo! 3x4" (15); palavras: Nota, 2, olá, mundo, 3x4
        assertEquals(
            NoteStats(words = 5, characters = 21, paragraphs = 2, readingMinutes = 1),
            noteStats("Nota 2\n\n\nolá, mundo! 3x4\n   \n"),
        )
    }

    // Premissa "Tempo de leitura": palavras ÷ 200, arredondado para cima; 0 palavras → 0 min
    @Test
    fun readingTimeAtLimits() {
        fun words(n: Int) = List(n) { "p" }.joinToString(" ")
        assertEquals(0, noteStats("").readingMinutes)
        assertEquals(0, noteStats("").words)
        assertEquals(1, noteStats(words(1)).readingMinutes)
        assertEquals(1, noteStats(words(200)).readingMinutes)
        assertEquals(200, noteStats(words(200)).words)
        assertEquals(2, noteStats(words(201)).readingMinutes)
        assertEquals(201, noteStats(words(201)).words)
    }

    @Test
    fun emptyNoteHasZeroEverything() {
        assertEquals(NoteStats(0, 0, 0, 0), noteStats(""))
        assertEquals(NoteStats(0, 0, 0, 0), noteStats("#\n\n"))
    }
}
