package dev.thouthsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class NewNoteTest {

    private val zone = ZoneId.of("America/Sao_Paulo")
    private val now = LocalDateTime.parse("2026-11-20T15:21:42").atZone(zone).toInstant().toEpochMilli()

    private fun start(s: NewNoteStart) = newNoteText(s, now, zone)

    // GER-07 AC 2: título → marcador e cursor depois dele
    @Test
    fun titleStartsHaveTheMarkerAndTheCursorAfterIt() {
        assertEquals(StartText("# ", 2), start(NewNoteStart.H1))
        assertEquals(StartText("## ", 3), start(NewNoteStart.H2))
        assertEquals(StartText("### ", 4), start(NewNoteStart.H3))
        assertEquals(StartText("#### ", 5), start(NewNoteStart.H4))
    }

    // GER-07 AC 3: data do momento na primeira linha e cursor no início da seguinte
    @Test
    fun dateStartsHaveTheDateOnTheFirstLineAndTheCursorOnTheNext() {
        assertEquals(StartText("20/11/2026\n", 11), start(NewNoteStart.DATE))
        assertEquals(StartText("2026-11-20\n", 11), start(NewNoteStart.DATE_ISO))
        assertEquals(StartText("20/11/2026 15:21\n", 17), start(NewNoteStart.DATE_TIME))
        assertEquals(StartText("2026-11-20 15:21\n", 17), start(NewNoteStart.DATE_TIME_ISO))
    }

    // GER-07 AC 1: "Vazio" (padrão) → nada
    @Test
    fun emptyStartIsNothing() {
        assertEquals(StartText("", 0), start(NewNoteStart.EMPTY))
        assertEquals(StartText("", 0), newNoteText(Settings().newNoteStart, now, zone))
    }

    // GER-07 AC 3: a data é a do fuso dado (em UTC já é dia 20 18:21)
    @Test
    fun dateUsesTheGivenZone() {
        assertEquals(StartText("2026-11-20 18:21\n", 17), newNoteText(NewNoteStart.DATE_TIME_ISO, now, ZoneId.of("UTC")))
        val lateNight = LocalDateTime.parse("2026-11-20T23:30:00").atZone(zone).toInstant().toEpochMilli()
        assertEquals(StartText("21/11/2026\n", 11), newNoteText(NewNoteStart.DATE, lateNight, ZoneId.of("UTC")))
    }

    // GER-07 AC 4: o texto inserido sozinho é descartável, para cada início
    @Test
    fun theInsertedTextAloneIsUntouched() {
        NewNoteStart.entries.forEach { s ->
            assertTrue(s.name, isUntouchedNewNote(start(s).text, s))
            assertTrue(s.name, isUntouchedNewNote("", s))
        }
    }

    // GER-07 AC 4: qualquer coisa digitada além disso não é descartável
    @Test
    fun anythingTypedIsTouched() {
        assertFalse(isUntouchedNewNote("# a", NewNoteStart.H1))
        assertFalse(isUntouchedNewNote("#### Quatro", NewNoteStart.H4))
        assertFalse(isUntouchedNewNote("x", NewNoteStart.EMPTY))
        assertFalse(isUntouchedNewNote("2026-11-20\nx", NewNoteStart.DATE_ISO))
        assertFalse(isUntouchedNewNote("20/11/2026 15:21 a", NewNoteStart.DATE_TIME))
    }

    // L-001: o texto de outro início não conta como intocado (cada regra sozinha)
    @Test
    fun anotherStartsTextIsTouched() {
        assertFalse(isUntouchedNewNote("## ", NewNoteStart.H1))
        assertFalse(isUntouchedNewNote("# ", NewNoteStart.H2))
        assertFalse(isUntouchedNewNote("2026-11-20\n", NewNoteStart.DATE))
        assertFalse(isUntouchedNewNote("20/11/2026\n", NewNoteStart.DATE_TIME))
        assertFalse(isUntouchedNewNote("20/11/2026 15:21\n", NewNoteStart.DATE))
        assertFalse(isUntouchedNewNote("#", NewNoteStart.EMPTY))
    }

    // GER-07 AC 4: espaços e quebras de linha depois do inserido continuam intocados
    @Test
    fun spacesAroundTheInsertedTextAreUntouched() {
        assertTrue(isUntouchedNewNote("##  \n\n", NewNoteStart.H2))
        assertTrue(isUntouchedNewNote("2026-11-20 15:21\n  \n", NewNoteStart.DATE_TIME_ISO))
    }

    // SPEC_DEVIATION (StartText em vez de TextFieldValue): o editor recebe texto e cursor
    @Test
    fun startTextCarriesTextAndCursor() {
        val s = start(NewNoteStart.DATE)
        assertEquals("20/11/2026\n", s.text)
        assertEquals(s.text.length, s.cursor)
    }
}
