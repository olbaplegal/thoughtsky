package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchQueryTest {

    // SRCH-02 / Buscar AC 1–2: palavras separadas por espaço, já sem acento e em minúsculas
    @Test
    fun wordsAreSplitAndFolded() {
        assertEquals(SearchQuery(words = listOf("reuniao", "sexta")), parseQuery("Reunião SEXTA"))
    }

    @Test
    fun extraSpacesAreIgnored() {
        assertEquals(SearchQuery(words = listOf("a", "b")), parseQuery("   a \t  b\n "))
    }

    // Buscar AC 9: vazio ou só espaços
    @Test
    fun emptyOrBlankQueryHasNothing() {
        assertEquals(SearchQuery(), parseQuery(""))
        assertEquals(SearchQuery(), parseQuery("    "))
    }

    // SRCH-07 / Atalhos AC 1: `#tag` vai para tags, sem o `#`, e não é palavra
    @Test
    fun hashTermsAreTags() {
        assertEquals(
            SearchQuery(words = listOf("plano"), tags = listOf("ideias/App", "trabalho")),
            parseQuery("#ideias/App plano #trabalho"),
        )
    }

    // Atalhos AC 2: os 4 `@`, sem diferenciar maiúsculas e acentos
    @Test
    fun theFourShortcutsAreScopes() {
        assertEquals(
            SearchQuery(scopes = setOf(SearchScope.TODAY, SearchScope.TASKS, SearchScope.PINNED, SearchScope.LOCKED)),
            parseQuery("@hoje @tarefas @fixadas @bloqueadas"),
        )
        assertEquals(
            SearchQuery(scopes = setOf(SearchScope.TODAY, SearchScope.LOCKED)),
            parseQuery("@HOJE @Bloqueádas"),
        )
    }

    // Atalhos AC 3: outro `@` é palavra comum
    @Test
    fun otherAtTermIsAWord() {
        assertEquals(SearchQuery(words = listOf("@outro", "@fixada")), parseQuery("@Outro @fixada"))
    }

    @Test
    fun loneHashIsIgnored() {
        assertEquals(SearchQuery(words = listOf("nota")), parseQuery("nota #"))
    }
}
