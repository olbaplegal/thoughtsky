package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

class SortingTest {

    private fun names(notes: List<Note>) = notes.map { it.fileName }

    // Modification and creation orders differ, and both differ from the title order.
    private val casa = Note("Casa.md", "Casa", modifiedAt = 3_000L, createdAt = 100L)
    private val arvore = Note("Árvore.md", "Árvore", modifiedAt = 1_000L, createdAt = 300L)
    private val banana = Note("banana.md", "banana", modifiedAt = 2_000L, createdAt = 200L)
    private val notes = listOf(banana, casa, arvore)

    // SORT-01 AC 4: "Data de modificação" (padrão) → mais recente primeiro
    @Test
    fun modifiedIsMostRecentlyModifiedFirst() {
        assertEquals(listOf("Casa.md", "banana.md", "Árvore.md"), names(sortNotes(notes, NoteMeta(), NoteSort.MODIFIED)))
    }

    // SORT-01 AC 4: "Data de criação" → mais recente primeiro
    @Test
    fun createdIsMostRecentlyCreatedFirst() {
        assertEquals(listOf("Árvore.md", "banana.md", "Casa.md"), names(sortNotes(notes, NoteMeta(), NoteSort.CREATED)))
    }

    // SORT-01 AC 5 + teste independente: "Árvore" < "banana" < "Casa"
    @Test
    fun titleIsAlphabeticalIgnoringCaseAndAccents() {
        assertEquals(listOf("Árvore.md", "banana.md", "Casa.md"), names(sortNotes(notes, NoteMeta(), NoteSort.TITLE)))
    }

    // SORT-01 edge case: mesmo título → a modificada mais recentemente primeiro
    @Test
    fun titleTieGoesToMostRecentlyModified() {
        val old = Note("Casa.md", "Casa\nvelha", modifiedAt = 1_000L)
        val new = Note("casa 2.md", "casa\nnova", modifiedAt = 5_000L)
        val mid = Note("CASA 3.md", "CÁSA\nmeio", modifiedAt = 3_000L)
        assertEquals(listOf("casa 2.md", "CASA 3.md", "Casa.md"), names(sortNotes(listOf(old, new, mid), NoteMeta(), NoteSort.TITLE)))
    }

    @Test
    fun createdTieGoesToMostRecentlyModified() {
        val a = Note("A.md", "A", modifiedAt = 1_000L, createdAt = 50L)
        val b = Note("B.md", "B", modifiedAt = 2_000L, createdAt = 50L)
        assertEquals(listOf("B.md", "A.md"), names(sortNotes(listOf(a, b), NoteMeta(), NoteSort.CREATED)))
    }

    // SORT-01 AC 4 + edge case: fixadas no topo em todas as ordens
    @Test
    fun pinnedStayOnTopInEverySort() {
        val meta = NoteMeta(pinned = setOf("Casa.md"))
        assertEquals(listOf("Casa.md", "banana.md", "Árvore.md"), names(sortNotes(notes, meta, NoteSort.MODIFIED)))
        assertEquals(listOf("Casa.md", "Árvore.md", "banana.md"), names(sortNotes(notes, meta, NoteSort.CREATED)))
        assertEquals(listOf("Casa.md", "Árvore.md", "banana.md"), names(sortNotes(notes, meta, NoteSort.TITLE)))
    }

    // SORT-01 AC 4: na lixeira as fixadas usam a chave `.lixeira/<nome>`
    @Test
    fun trashPinsUseThePrefixedKey() {
        val meta = NoteMeta(pinned = setOf(TRASH_PREFIX + "Casa.md", "banana.md"))
        assertEquals(listOf("Casa.md", "Árvore.md", "banana.md"), names(sortNotes(notes, meta, NoteSort.TITLE, TRASH_PREFIX)))
    }

    // SORT-01 AC 4: as listas (categorias, tags, Arquivo) usam a ordem escolhida
    @Test
    fun notesInUsesTheChosenSort() {
        val zone = ZoneId.of("UTC")
        val tagged = listOf(
            Note("Casa.md", "Casa\n#x", 3_000L),
            Note("Árvore.md", "Árvore\n#x", 1_000L),
            Note("banana.md", "banana\n#x", 2_000L),
        )
        assertEquals(listOf("Árvore.md", "banana.md", "Casa.md"), names(notesIn(tagged, ListSelection.All, NoteMeta(), 0L, zone, NoteSort.TITLE)))
        assertEquals(listOf("Árvore.md", "banana.md", "Casa.md"), names(notesIn(tagged, ListSelection.Tag("x"), NoteMeta(), 0L, zone, NoteSort.TITLE)))
        val archived = NoteMeta(archived = tagged.map { it.fileName }.toSet())
        assertEquals(listOf("Árvore.md", "banana.md", "Casa.md"), names(notesIn(tagged, ListSelection.Archived, archived, 0L, zone, NoteSort.TITLE)))
        assertEquals(listOf("Casa.md", "banana.md", "Árvore.md"), names(notesIn(tagged, ListSelection.All, NoteMeta(), 0L, zone)))
    }

    // SORT-01 AC 7: a busca mantém a ordem própria (fixadas e data de modificação)
    @Test
    fun searchKeepsItsOwnOrder() {
        val found = listOf(
            Note("Casa.md", "Casa\nfruta", 3_000L),
            Note("Árvore.md", "Árvore\nfruta", 1_000L),
            Note("banana.md", "banana\nfruta", 2_000L),
        )
        val meta = NoteMeta(pinned = setOf("Árvore.md"))
        val hits = search(found, meta, parseQuery("fruta"), SearchFilter.ALL, 0L, ZoneId.of("UTC"))
        assertEquals(listOf("Árvore.md", "Casa.md", "banana.md"), hits.map { it.note.fileName })
    }

    // VIS-06 AC 6: ordem das etiquetas em todos os níveis
    private val tagNotes = listOf(
        Note("1.md", "1 #zeta #Ásia/b", 1_000L),
        Note("2.md", "2 #zeta #Ásia/a #Ásia/c", 5_000L),
        Note("3.md", "3 #zeta #beta", 2_000L),
        Note("4.md", "4 #Ásia/c #beta", 3_000L),
    )
    private val tree = buildTagTree(tagNotes)

    private fun List<TagNode>.tagNames() = map { it.name }

    @Test
    fun tagOrderTitleIsAlphabeticalIgnoringAccentsAtEveryLevel() {
        val ordered = orderTags(tree, TagOrder.TITLE, tagNotes)
        assertEquals(listOf("Ásia", "beta", "zeta"), ordered.tagNames())
        assertEquals(listOf("a", "b", "c"), ordered[0].children.tagNames())
    }

    @Test
    fun tagOrderCountIsMostNotesFirstWithTiesByTitleAtEveryLevel() {
        val ordered = orderTags(tree, TagOrder.COUNT, tagNotes)
        // Ásia 3, zeta 3, beta 2 → Ásia and zeta tie, by title
        assertEquals(listOf("Ásia", "zeta", "beta"), ordered.tagNames())
        // c 2, a 1, b 1 → a and b tie, by title
        assertEquals(listOf("c", "a", "b"), ordered[0].children.tagNames())
    }

    @Test
    fun tagOrderRecentPutsTheTagWithTheLastModifiedNoteFirstAtEveryLevel() {
        val ordered = orderTags(tree, TagOrder.RECENT, tagNotes)
        // Ásia 5000 (2.md), zeta 5000 (2.md) tie → title; beta 3000
        assertEquals(listOf("Ásia", "zeta", "beta"), ordered.tagNames())
        // a 5000, c 5000 tie → title; b 1000
        assertEquals(listOf("a", "c", "b"), ordered[0].children.tagNames())
    }

    @Test
    fun tagOrderRecentWithoutTies() {
        val list = listOf(Note("1.md", "1 #velha", 1_000L), Note("2.md", "2 #nova", 9_000L), Note("3.md", "3 #meio", 5_000L))
        assertEquals(listOf("nova", "meio", "velha"), orderTags(buildTagTree(list), TagOrder.RECENT, list).tagNames())
    }

    // Counts and paths are kept; only the order changes.
    @Test
    fun orderTagsKeepsCountsAndPaths() {
        val ordered = orderTags(tree, TagOrder.COUNT, tagNotes)
        assertEquals(listOf("Ásia" to 3, "zeta" to 3, "beta" to 2), ordered.map { it.path to it.count })
        assertEquals(listOf("Ásia/c", "Ásia/a", "Ásia/b"), ordered[0].children.map { it.path })
    }
}
