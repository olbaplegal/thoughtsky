package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

class SearchSnippetTest {

    private val zone = ZoneId.of("America/Sao_Paulo")

    private fun hit(text: String, raw: String, meta: NoteMeta = NoteMeta()): SearchHit =
        search(listOf(Note("N.md", text, 1_000L)), meta, parseQuery(raw), SearchFilter.ALL, 0L, zone).single()

    // SRCH-03 / Buscar AC 5: trecho começa até 30 chars antes da 1ª ocorrência, no início de uma palavra, com "…"
    @Test
    fun snippetStartsShortlyBeforeFirstHitAtWordStart() {
        val h = hit("Título\naaaaaa bbbbbb cccccc dddddd eeeeee obsidian fim", "obsidian")
        assertEquals("…bbbbbb cccccc dddddd eeeeee obsidian fim", h.snippet)
        assertEquals(listOf(29..36), h.snippetRanges)
    }

    @Test
    fun snippetIsNotCutWhenHitIsNearTheStart() {
        val h = hit("Título\ncomeço com obsidian aqui", "obsidian")
        assertEquals("começo com obsidian aqui", h.snippet)
        assertEquals(listOf(11..18), h.snippetRanges)
    }

    @Test
    fun snippetUsesTheEarliestHitOfAnyWord() {
        val h = hit("Título\naaaaaa bbbbbb cccccc dddddd eeeeee ffffff gggggg alfa zzz beta", "beta alfa")
        // alfa está no índice 49; início em 19 → avança para "dddddd" (21)
        assertEquals("…dddddd eeeeee ffffff gggggg alfa zzz beta", h.snippet)
        assertEquals(listOf(29..32, 38..41), h.snippetRanges)
    }

    // Buscar AC 5: sem símbolos markdown
    @Test
    fun snippetHasNoMarkdown() {
        val h = hit("Plugins\n## Seção\n- [ ] usar **obsidian** hoje", "obsidian")
        assertEquals("Seção usar obsidian hoje", h.snippet)
        assertEquals(listOf(11..18), h.snippetRanges)
    }

    // Design: até 200 caracteres
    @Test
    fun snippetIsAtMost200Chars() {
        val tail = "x".repeat(500)
        val h = hit("Título\n" + "palavra ".repeat(10) + "obsidian " + tail, "obsidian")
        assertEquals(200, h.snippet.length)
        assertEquals("…", h.snippet.take(1))
        assertEquals("obsidian", h.snippet.substring(h.snippetRanges.single().first, h.snippetRanges.single().last + 1))
    }

    // Buscar AC 6: só no título → prévia normal, sem destaque no trecho
    @Test
    fun titleOnlyHitShowsNormalPreview() {
        val h = hit("Obsidian\nnada **aqui**\n- item", "obsidian")
        assertEquals("nada aqui item", h.snippet)
        assertEquals(emptyList<IntRange>(), h.snippetRanges)
        assertEquals(listOf(0..7), h.titleRanges)
    }

    // Filtros AC 3 + Buscar AC 6: com "Só títulos" o corpo não é buscado → prévia normal sem destaque,
    // mesmo quando a palavra também está no texto
    @Test
    fun titlesFilterShowsNormalPreviewWithoutSnippetHighlights() {
        val text = "Obsidian\n" + "palavra ".repeat(10) + "usar **obsidian** hoje"
        val h = search(listOf(Note("N.md", text, 1_000L)), NoteMeta(), parseQuery("obsidian"), SearchFilter.TITLES, 0L, zone).single()
        assertEquals(previewOf(text), h.snippet)
        assertEquals(emptyList<IntRange>(), h.snippetRanges)
        assertEquals(listOf(0..7), h.titleRanges)
    }

    // Buscar AC 7 + edge case: todas as ocorrências destacadas no título e no trecho
    @Test
    fun everyOccurrenceIsHighlighted() {
        val h = hit("Plano do plano\no plano A e o PLANO B", "plano")
        assertEquals(listOf(0..4, 9..13), h.titleRanges)
        assertEquals("o plano A e o PLANO B", h.snippet)
        assertEquals(listOf(2..6, 14..18), h.snippetRanges)
    }

    @Test
    fun rangesOfSeveralWordsAreSortedAndMerged() {
        val h = hit("Reunião sexta\ntexto", "sexta reun reuniao")
        assertEquals(listOf(0..6, 8..12), h.titleRanges)
    }

    // Buscar AC 2 + 7: ranges certos no texto original com acentos
    @Test
    fun rangesPointAtTheAccentedOriginal() {
        val h = hit("Reunião de sexta\na REUNIÃO e a reunião", "reuniao")
        assertEquals(listOf(0..6), h.titleRanges)
        assertEquals("a REUNIÃO e a reunião", h.snippet)
        assertEquals(listOf(2..8, 14..20), h.snippetRanges)
        assertEquals("REUNIÃO", h.snippet.substring(2, 9))
    }

    // SRCH-05 / Bloqueadas AC 2: bloqueada → trecho vazio (a UI mostra "Nota bloqueada"), título destacado
    @Test
    fun lockedHitHasNoSnippet() {
        val h = hit("Senhas\nsenhas do banco", "senhas", NoteMeta(locked = setOf("N.md")))
        assertEquals("", h.snippet)
        assertEquals(emptyList<IntRange>(), h.snippetRanges)
        assertEquals(listOf(0..5), h.titleRanges)
    }

    // Atalhos AC 7: só atalhos → nada a destacar, prévia normal
    @Test
    fun shortcutOnlyHitShowsPreview() {
        val h = hit("Ideia\ntexto #ideias", "#ideias")
        assertEquals("texto #ideias", h.snippet)
        assertEquals(emptyList<IntRange>(), h.snippetRanges)
        assertEquals(emptyList<IntRange>(), h.titleRanges)
    }
}
