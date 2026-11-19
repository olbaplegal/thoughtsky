package dev.thouthsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class FiltersTest {

    // CAT-02 / Categorias AC 3: nota com ao menos uma linha `- [ ] ` é de Tarefas
    @Test
    fun openTaskCounts() {
        assertTrue(hasOpenTask("Compras\n- [ ] leite"))
        assertTrue(hasOpenTask("- [x] feito\n- [ ] falta"))
        assertTrue(hasOpenTask("Lista\n  - [ ] indentada"))
    }

    @Test
    fun onlyDoneTasksDoNotCount() {
        assertFalse(hasOpenTask("Compras\n- [x] leite\n- [X] pão"))
    }

    @Test
    fun textWithoutTaskLineDoesNotCount() {
        assertFalse(hasOpenTask("Nota\ntexto com - [ ] no meio da linha"))
        assertFalse(hasOpenTask("Nota\n- item comum"))
        assertFalse(hasOpenTask(""))
    }

    // Design: a regra é a linha casar `^\s*- \[ \] `, inclusive dentro de bloco de código
    @Test
    fun openTaskInsideCodeBlockCountsByLineRule() {
        assertTrue(hasOpenTask("Código\n```\n- [ ] dentro do bloco\n```"))
    }

    private val zone = ZoneId.of("America/Sao_Paulo")

    private fun at(text: String) = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()

    // CAT-02 / Categorias AC 4: "Hoje" = modificada no dia atual, no fuso do celular
    @Test
    fun isTodayAtDayBoundaries() {
        val now = at("2026-11-19T12:00:00")
        assertTrue(isToday(at("2026-11-19T00:00:00"), now, zone))
        assertTrue(isToday(at("2026-11-19T23:59:59"), now, zone))
        assertFalse(isToday(at("2026-11-18T23:59:59"), now, zone))
        assertFalse(isToday(at("2026-11-20T00:00:00"), now, zone))
    }

    @Test
    fun isTodayUsesGivenZone() {
        // 2026-11-19 01:00 em São Paulo (UTC-3) é 2026-11-19 04:00 UTC, mas 2026-11-18 em Los Angeles
        val modified = at("2026-11-19T01:00:00")
        val now = at("2026-11-19T12:00:00")
        assertTrue(isToday(modified, now, zone))
        assertFalse(isToday(modified, now, ZoneId.of("America/Los_Angeles")))
    }

    // PIN-01 / Fixar AC 3 + assumption: fixadas no topo, cada grupo por data decrescente
    @Test
    fun sortForListPutsPinnedFirstAndEachGroupByDateDescending() {
        val notes = listOf(
            Note("A.md", "A", 1_000L),
            Note("B.md", "B", 5_000L),
            Note("C.md", "C", 3_000L),
            Note("D.md", "D", 2_000L),
            Note("E.md", "E", 4_000L),
        )
        val meta = NoteMeta(pinned = setOf("A.md", "D.md"))
        assertEquals(
            listOf("D.md", "A.md", "B.md", "E.md", "C.md"),
            sortForList(notes, meta).map { it.fileName },
        )
    }

    // Fixar AC 4: sem fixadas, a ordem é só por data
    @Test
    fun sortForListWithoutPinnedIsByDateDescending() {
        val notes = listOf(Note("A.md", "A", 1_000L), Note("B.md", "B", 3_000L), Note("C.md", "C", 2_000L))
        assertEquals(listOf("B.md", "C.md", "A.md"), sortForList(notes, NoteMeta()).map { it.fileName })
    }
}
