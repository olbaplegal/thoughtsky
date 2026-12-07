package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchSuggestionsTest {

    private val tags = listOf("trabalho", "ideias/app", "Ideias", "idosos", "casa")

    // SRCH-08 / Atalhos AC 5: `#id` sugere as tags que começam com o digitado, em ordem alfabética
    @Test
    fun hashSuggestsTagsWithPrefixInOrder() {
        assertEquals(
            Suggestions(0, 3, listOf("#Ideias", "#ideias/app", "#idosos")),
            suggestionsAt("#id", 3, tags),
        )
        assertEquals(
            Suggestions(5, 9, listOf("#Ideias", "#ideias/app")),
            suggestionsAt("nota #IDÉ", 9, tags),
        )
    }

    @Test
    fun loneHashSuggestsEveryTag() {
        assertEquals(
            Suggestions(0, 1, listOf("#casa", "#Ideias", "#ideias/app", "#idosos", "#trabalho")),
            suggestionsAt("#", 1, tags),
        )
    }

    // Atalhos AC 6: `@fi` → `@fixadas`; `@` sozinho → as 4 na ordem
    @Test
    fun atSuggestsShortcutsWithPrefix() {
        assertEquals(Suggestions(0, 3, listOf("@fixadas")), suggestionsAt("@fi", 3, tags))
        assertEquals(Suggestions(0, 3, listOf("@fixadas")), suggestionsAt("@FÍ", 3, tags))
        assertEquals(
            Suggestions(6, 7, listOf("@hoje", "@tarefas", "@fixadas", "@bloqueadas")),
            suggestionsAt("plano @", 7, tags),
        )
        assertEquals(Suggestions(0, 3, emptyList()), suggestionsAt("@xy", 3, tags))
    }

    // Atalhos AC 5–6: fora de termo `#`/`@` → nada
    @Test
    fun cursorOutsideHashOrAtTermGivesNull() {
        assertNull(suggestionsAt("plano", 3, tags))
        assertNull(suggestionsAt("#id plano", 9, tags))
        assertNull(suggestionsAt("#id ", 4, tags))
        assertNull(suggestionsAt("", 0, tags))
        assertNull(suggestionsAt("a#id", 4, tags))
        // cursor antes do símbolo
        assertNull(suggestionsAt("#id", 0, tags))
    }

    // Cursor no meio do termo: prefixo até o cursor, termo inteiro substituído
    @Test
    fun cursorInTheMiddleOfTheTerm() {
        val s = suggestionsAt("x #idxx y", 5, tags)
        assertEquals(Suggestions(2, 7, listOf("#Ideias", "#ideias/app", "#idosos")), s)
        assertEquals(SuggestionEdit("x #idosos y", 10), s!!.complete("x #idxx y", "#idosos"))
    }

    // Atalhos AC 5–6: aplicar troca o termo e põe um espaço
    @Test
    fun applyReplacesTermAndAddsSpace() {
        val s = suggestionsAt("plano #id", 9, tags)!!
        assertEquals(SuggestionEdit("plano #ideias/app ", 18), s.complete("plano #id", "#ideias/app"))
        val at = suggestionsAt("@fi", 3, tags)!!
        assertEquals(SuggestionEdit("@fixadas ", 9), at.complete("@fi", "@fixadas"))
    }
}
