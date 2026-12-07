package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class SearchTest {

    private val zone = ZoneId.of("America/Sao_Paulo")
    private val now = at("2026-11-19T12:00:00")

    private fun at(text: String) = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()

    private fun note(name: String, text: String, modifiedAt: Long = 1_000L) = Note("$name.md", text, modifiedAt)

    private fun names(
        notes: List<Note>,
        raw: String,
        meta: NoteMeta = NoteMeta(),
        filter: SearchFilter = SearchFilter.ALL,
    ) = search(notes, meta, parseQuery(raw), filter, now, zone).map { it.note.fileName }

    // SRCH-02 / Buscar AC 1: todas as palavras, em qualquer ordem e posição
    @Test
    fun requiresEveryWord() {
        val both = note("Both", "Sexta\nreunião com o time")
        val one = note("One", "Sexta\nsó isso")
        assertEquals(listOf("Both.md"), names(listOf(both, one), "time sexta"))
        assertEquals(listOf("Both.md", "One.md"), names(listOf(both, one), "sexta").sorted())
    }

    // Buscar AC 1: título ou texto
    @Test
    fun matchesTitleOrText() {
        val inTitle = note("T", "Obsidian\noutra coisa", 2_000L)
        val inText = note("X", "Plugins\nuso o obsidian", 1_000L)
        val neither = note("N", "Plugins\nnada")
        assertEquals(listOf("T.md", "X.md"), names(listOf(inTitle, inText, neither), "obsidian"))
    }

    // Buscar AC 2: sem diferenciar maiúsculas nem acentos, nos dois sentidos
    @Test
    fun ignoresAccentsAndCase() {
        val notes = listOf(note("A", "Reunião de sexta", 3_000L), note("B", "Nota\nREUNIÃO", 2_000L), note("C", "Reuniao", 1_000L))
        assertEquals(listOf("A.md", "B.md", "C.md"), names(notes, "reuniao"))
        assertEquals(listOf("A.md", "B.md", "C.md"), names(notes, "REUNIÃO"))
    }

    // SRCH-05 / Bloqueadas AC 1: nota bloqueada não casa pelo texto (casaria se não estivesse bloqueada)
    @Test
    fun lockedNoteNeverMatchesByText() {
        val secret = note("Senhas", "Senhas\nmeu segredo")
        val locked = NoteMeta(locked = setOf("Senhas.md"))
        assertEquals(emptyList<String>(), names(listOf(secret), "segredo", locked))
        assertEquals(listOf("Senhas.md"), names(listOf(secret), "segredo"))
        // nem quando o título casa uma das palavras e o texto a outra
        assertEquals(emptyList<String>(), names(listOf(secret), "senhas segredo", locked))
    }

    // Bloqueadas AC 1–2: casa pelo título e o resultado vem marcado como bloqueado
    @Test
    fun lockedNoteMatchesByTitle() {
        val secret = note("Senhas", "Senhas\nmeu segredo")
        val hits = search(listOf(secret), NoteMeta(locked = setOf("Senhas.md")), parseQuery("senhas"), SearchFilter.ALL, now, zone)
        assertEquals(listOf("Senhas.md"), hits.map { it.note.fileName })
        assertTrue(hits.single().locked)
        val open = search(listOf(secret), NoteMeta(), parseQuery("senhas"), SearchFilter.ALL, now, zone)
        assertFalse(open.single().locked)
    }

    // SRCH-06 / Filtros AC 3: "Só títulos" ignora o texto
    @Test
    fun titlesFilterIgnoresText() {
        val inText = note("X", "Plugins\nuso o obsidian", 2_000L)
        val inTitle = note("T", "Obsidian\noutra coisa", 1_000L)
        assertEquals(listOf("T.md"), names(listOf(inText, inTitle), "obsidian", filter = SearchFilter.TITLES))
    }

    // Filtros AC 4: "Tarefas" exige tarefa aberta
    @Test
    fun tasksFilterRequiresOpenTask() {
        val open = note("Open", "Compras\n- [ ] leite", 3_000L)
        val done = note("Done", "Compras\n- [x] pão", 2_000L)
        val none = note("None", "Compras\nnada", 1_000L)
        assertEquals(listOf("Open.md"), names(listOf(open, done, none), "compras", filter = SearchFilter.TASKS))
        assertEquals(listOf("Open.md", "Done.md", "None.md"), names(listOf(open, done, none), "compras"))
    }

    // SRCH-07 / Atalhos AC 1: `#tag` restringe à tag e subtags, e não é buscado como texto
    @Test
    fun tagShortcutIncludesSubtagsAndIsNotText() {
        val tag = note("Tag", "A\n#ideias", 4_000L)
        val sub = note("Sub", "B\n#Ideias/app", 3_000L)
        val longer = note("Longer", "C\n#ideiasnovas", 2_000L)
        val plain = note("Plain", "D\nideias soltas", 1_000L)
        val all = listOf(tag, sub, longer, plain)
        assertEquals(listOf("Tag.md", "Sub.md"), names(all, "#ideias"))
        assertEquals(listOf("Sub.md"), names(all, "#ideias b"))
    }

    // Edge case: `#tag` que não existe → nada
    @Test
    fun unknownTagFindsNothing() {
        assertEquals(emptyList<String>(), names(listOf(note("A", "A\n#ideias")), "#inexistente"))
    }

    // dados IMP-01 AC 5: `\\#ideias` não é tag para o atalho `#ideias`; `#ideias` normal continua
    @Test
    fun escapedHashIsNotFoundByTagShortcut() {
        val escaped = note("Escaped", "A\n\\#ideias", 2_000L)
        val tagged = note("Tagged", "B\n#ideias", 1_000L)
        assertEquals(listOf("Tagged.md"), names(listOf(escaped, tagged), "#ideias"))
    }

    // Atalhos AC 2: cada `@` restringe como a categoria da gaveta
    @Test
    fun todayShortcut() {
        val today = note("Today", "Plano", at("2026-11-19T08:00:00"))
        val yesterday = note("Yesterday", "Plano", at("2026-11-18T23:00:00"))
        assertEquals(listOf("Today.md"), names(listOf(today, yesterday), "plano @hoje"))
    }

    @Test
    fun tasksShortcut() {
        val open = note("Open", "Plano\n- [ ] fazer", 2_000L)
        val done = note("Done", "Plano\n- [x] feito", 1_000L)
        assertEquals(listOf("Open.md"), names(listOf(open, done), "plano @tarefas"))
    }

    @Test
    fun pinnedShortcut() {
        val notes = listOf(note("P", "Plano", 1_000L), note("Q", "Plano", 2_000L))
        assertEquals(listOf("P.md"), names(notes, "plano @fixadas", NoteMeta(pinned = setOf("P.md"))))
    }

    @Test
    fun lockedShortcut() {
        val notes = listOf(note("L", "Plano", 1_000L), note("M", "Plano", 2_000L))
        assertEquals(listOf("L.md"), names(notes, "plano @bloqueadas", NoteMeta(locked = setOf("L.md"))))
    }

    // Atalhos AC 7: só atalhos lista todas as notas que passam
    @Test
    fun onlyShortcutsListEverythingThatPasses() {
        val a = note("A", "A\n#ideias", 3_000L)
        val b = note("B", "B\n#ideias", 2_000L)
        val c = note("C", "C\n#outra", 1_000L)
        val meta = NoteMeta(pinned = setOf("B.md"))
        assertEquals(listOf("B.md", "A.md"), names(listOf(a, b, c), "#ideias", meta))
        assertEquals(listOf("B.md"), names(listOf(a, b, c), "@fixadas", meta))
    }

    // Buscar AC 9: consulta vazia não lista nada
    @Test
    fun emptyQueryFindsNothing() {
        val notes = listOf(note("A", "A"), note("B", "B"))
        assertEquals(emptyList<String>(), names(notes, ""))
        assertEquals(emptyList<String>(), names(notes, "   "))
    }

    // Edge case: caracteres de regex são literais
    @Test
    fun regexCharactersAreLiteral() {
        val literal = note("Lit", "Conta\n(a*.)", 2_000L)
        val regexOnly = note("Re", "Conta\naaa!", 1_000L)
        assertEquals(listOf("Lit.md"), names(listOf(literal, regexOnly), "(a*.)"))
        assertEquals(emptyList<String>(), names(listOf(regexOnly), "a.a"))
    }

    // Buscar AC 3: fixadas primeiro e cada grupo do mais recente ao mais antigo
    @Test
    fun ordersPinnedFirstThenNewest() {
        val notes = listOf(
            note("A", "Plano", 1_000L),
            note("B", "Plano", 5_000L),
            note("C", "Plano", 3_000L),
            note("D", "Plano", 2_000L),
            note("E", "Plano", 4_000L),
        )
        assertEquals(
            listOf("D.md", "A.md", "B.md", "E.md", "C.md"),
            names(notes, "plano", NoteMeta(pinned = setOf("A.md", "D.md"))),
        )
    }

    // Menu-nota ARQ-02 AC 3 (L-001): nota arquivada nunca é encontrada (seria, sem a marca)
    @Test
    fun archivedNoteIsNeverFound() {
        val old = note("Velha", "Velha\nplano antigo #trabalho", 2_000L)
        val live = note("Viva", "Viva\nplano novo #trabalho", 1_000L)
        val archived = NoteMeta(archived = setOf("Velha.md"))
        assertEquals(listOf("Viva.md"), names(listOf(old, live), "plano", archived))
        assertEquals(listOf("Viva.md"), names(listOf(old, live), "#trabalho", archived))
        assertEquals(listOf("Velha.md", "Viva.md"), names(listOf(old, live), "plano"))
    }

    // LINK-05 AC 4 e 5: a busca vê os links sem colchetes
    @Test
    fun searchFindsTheAliasOfALink() {
        val linked = note("A", "A\nVeja [[Plano|meu plano]]")
        assertEquals(listOf("A.md"), names(listOf(linked), "meu plano"))
    }

    @Test
    fun searchDoesNotFindLinkBrackets() {
        val linked = note("A", "A\nVeja [[Plano]]")
        assertEquals(emptyList<String>(), names(listOf(linked), "[["))
        assertEquals(emptyList<String>(), names(listOf(linked), "Plano]]"))
        assertEquals(listOf("A.md"), names(listOf(linked), "Plano"))
    }

    @Test
    fun searchStillFindsBracketsThatAreNotLinks() {
        val code = note("C", "C\nUse `[[x]]` assim")
        assertEquals(listOf("C.md"), names(listOf(code), "[["))
    }
}
