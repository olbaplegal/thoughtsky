package dev.thoughtsky.app.domain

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

    // Menu-nota ARQ-02 AC 3, 5 (L-001): cada seleção tem uma nota arquivada que apareceria nela se
    // não estivesse arquivada; só "Arquivo" a mostra.

    private val listNow = at("2026-11-19T12:00:00")

    /** Matches every selection: no tag, open task, modified today, locked and pinned. */
    private val archivedEverywhere = Note("Velha.md", "Velha\n- [ ] tarefa", listNow)
    private val archivedTagged = Note("Casa antiga.md", "Casa antiga\n#casa", listNow)
    private val visible = Note("Viva.md", "Viva\n- [ ] tarefa", listNow - 1_000L)
    private val visibleTagged = Note("Casa.md", "Casa\n#casa/compras", listNow - 2_000L)
    private val allNotes = listOf(archivedEverywhere, archivedTagged, visible, visibleTagged)
    private val listMeta = NoteMeta(
        pinned = setOf("Velha.md", "Viva.md"),
        locked = setOf("Velha.md", "Viva.md"),
        archived = setOf("Velha.md", "Casa antiga.md"),
    )

    private fun listed(selection: ListSelection, meta: NoteMeta = listMeta) =
        notesIn(allNotes, selection, meta, listNow, zone).map { it.fileName }

    @Test
    fun isVisibleIsFalseOnlyForArchived() {
        assertFalse(isVisible(archivedEverywhere, listMeta))
        assertTrue(isVisible(visible, listMeta))
        assertEquals(listOf("Viva.md", "Casa.md"), visibleNotes(allNotes, listMeta).map { it.fileName })
    }

    @Test
    fun archivedNotInAll() {
        assertEquals(listOf("Viva.md", "Casa.md"), listed(ListSelection.All))
        assertEquals(4, listed(ListSelection.All, NoteMeta()).size)
    }

    @Test
    fun archivedNotInUntagged() {
        assertEquals(listOf("Viva.md"), listed(ListSelection.Untagged))
        assertEquals(listOf("Velha.md", "Viva.md"), listed(ListSelection.Untagged, NoteMeta()))
    }

    @Test
    fun archivedNotInTasks() {
        assertEquals(listOf("Viva.md"), listed(ListSelection.Tasks))
        assertEquals(listOf("Velha.md", "Viva.md"), listed(ListSelection.Tasks, NoteMeta()))
    }

    @Test
    fun archivedNotInToday() {
        assertEquals(listOf("Viva.md", "Casa.md"), listed(ListSelection.Today))
        assertEquals(4, listed(ListSelection.Today, NoteMeta()).size)
    }

    @Test
    fun archivedNotInLocked() {
        assertEquals(listOf("Viva.md"), listed(ListSelection.Locked))
        assertEquals(listOf("Velha.md", "Viva.md"), listed(ListSelection.Locked, listMeta.copy(archived = emptySet())))
    }

    // Edge case: arquivada e fixada continua fora de "Fixado" até ser desarquivada
    @Test
    fun archivedAndPinnedNotInPinned() {
        assertEquals(listOf("Viva.md"), listed(ListSelection.Pinned))
        val unarchived = listMeta.withArchived("Velha.md", false)
        assertEquals(listOf("Velha.md", "Viva.md"), listed(ListSelection.Pinned, unarchived))
    }

    @Test
    fun archivedNotInTag() {
        assertEquals(listOf("Casa.md"), listed(ListSelection.Tag("casa")))
        assertEquals(listOf("Casa antiga.md", "Casa.md"), listed(ListSelection.Tag("casa"), NoteMeta()))
    }

    // ARQ-02 AC 5: "Arquivo" lista só as arquivadas (fixadas primeiro, depois as mais recentes)
    @Test
    fun archivedSelectionListsOnlyArchived() {
        assertEquals(listOf("Velha.md", "Casa antiga.md"), listed(ListSelection.Archived))
        assertEquals(emptyList<String>(), listed(ListSelection.Archived, NoteMeta()))
    }
}
