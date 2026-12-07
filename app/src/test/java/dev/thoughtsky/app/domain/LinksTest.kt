package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** LINK-01: finding `[[…]]` links in the text. */
class LinksTest {

    @Test
    fun plainLinkHasExactOffsets() {
        val text = "Veja [[Plano]] hoje"
        assertEquals(listOf(NoteLink(5, 14, "Plano", null, 7, 12)), noteLinks(text))
        assertEquals("Plano", text.substring(7, 12))
    }

    @Test
    fun aliasLinkShowsTheAlias() {
        val text = "Veja [[Plano|meu plano]]"
        assertEquals(listOf(NoteLink(5, 24, "Plano", "meu plano", 13, 22)), noteLinks(text))
        assertEquals("meu plano", text.substring(13, 22))
    }

    @Test
    fun spacesAtTheEndsOfTargetAndAliasAreIgnored() {
        val text = "[[  Plano  |  meu plano ]]"
        val link = noteLinks(text).single()
        assertEquals("Plano", link.target)
        assertEquals("meu plano", link.alias)
        assertEquals("meu plano", text.substring(link.shownStart, link.shownEnd))
        assertEquals(0, link.start)
        assertEquals(text.length, link.end)

        val plain = noteLinks("[[ Plano ]]").single()
        assertEquals("Plano", plain.target)
        assertEquals(3 to 8, plain.shownStart to plain.shownEnd)
    }

    @Test
    fun invalidFormsAreNotLinks() {
        listOf("[[]]", "[[ ]]", "[[a|]]", "[[a| ]]", "[[a|b|c]]", "[[a", "[[a\nb]]", "[[a]", "[[|b]]", "[[ |b]]")
            .forEach { assertTrue(it, noteLinks("x $it y").isEmpty()) }
    }

    @Test
    fun linksInsideCodeAreIgnored() {
        assertTrue(noteLinks("Use `[[Plano]]` assim").isEmpty())
        assertTrue(noteLinks("Antes\n```\n[[Plano]]\n```\nDepois").isEmpty())
        assertTrue(noteLinks("```\n[[Plano]]").isEmpty())
    }

    @Test
    fun linkNextToCodeStillCounts() {
        val text = "`código` [[Plano]] ```\nx\n```"
        assertEquals(listOf("Plano"), noteLinks(text).map { it.target })
    }

    @Test
    fun linkInsideCodeWouldMatchWithoutTheMask() {
        // "`[[a]]`" holds a valid link: only maskCode keeps it out.
        val text = "`[[a]]`"
        assertTrue(noteLinks(text).isEmpty())
        assertEquals(1, noteLinks(text.replace("`", " ")).size)
    }

    @Test
    fun embedAndEscapeAreNotLinks() {
        assertTrue(noteLinks("![[x]]").isEmpty())
        assertTrue(noteLinks("antes \\[[x]] depois").isEmpty())
        assertTrue(noteLinks("antes ![[x|y]] depois").isEmpty())
    }

    @Test
    fun twoLinksOnTheSameLine() {
        val text = "[[A]] e [[B|bê]]"
        val links = noteLinks(text)
        assertEquals(listOf("A", "B"), links.map { it.target })
        assertEquals(listOf("A", "bê"), links.map { text.substring(it.shownStart, it.shownEnd) })
        assertEquals(listOf(0 until 5, 8 until 16), links.map { it.start until it.end })
    }

    @Test
    fun linkInTheTitleLine() {
        val text = "# Sobre [[Plano]]\ncorpo"
        val link = noteLinks(text).single()
        assertEquals("Plano", link.target)
        assertEquals(8, link.start)
        assertEquals(17, link.end)
    }

    @Test
    fun accentedTargetKeepsItsSpelling() {
        assertEquals("Ação: já", noteLinks("[[Ação: já]]").single().target)
    }

    private val notes = listOf(
        Note("Plano.md", "Plano", 1),
        Note("A- b.md", "A: b", 2),
        Note("Plano 2.md", "Plano", 3),
    )

    @Test
    fun targetIsResolvedIgnoringCase() {
        assertEquals("Plano.md", resolveLink("plano", notes)?.fileName)
        assertEquals("Plano.md", resolveLink(" PLANO ", notes)?.fileName)
    }

    @Test
    fun targetIsResolvedByTheSanitizedName() {
        assertEquals("A- b.md", resolveLink("A: b", notes)?.fileName)
    }

    @Test
    fun repeatedNameSuffixResolvesToItsOwnNote() {
        assertEquals("Plano 2.md", resolveLink("Plano 2", notes)?.fileName)
        assertEquals("Plano.md", resolveLink("Plano", notes)?.fileName)
    }

    @Test
    fun missingTargetResolvesToNull() {
        assertNull(resolveLink("Ideia nova", notes))
        assertNull(resolveLink("Plan", notes))
    }

    @Test
    fun noteOnlyInTheTrashIsNotFound() {
        // The caller passes the notes outside the trash; a note that is only in the trash is absent.
        val outside = notes.filterNot { it.fileName == "A- b.md" }
        assertNull(resolveLink("A: b", outside))
    }

    @Test
    fun linkAtFindsTheShownPart() {
        val text = "Veja [[Plano]] hoje"
        val link = noteLinks(text).single()
        assertEquals(link, linkAt(text, 7))
        assertEquals(link, linkAt(text, 9))
        assertEquals(link, linkAt(text, 11))
        assertNull(linkAt(text, 12))
        assertNull(linkAt(text, 6))
        assertNull(linkAt(text, 2))
        assertNull(linkAt(text, 16))
    }

    @Test
    fun withAliasOnlyTheAliasIsShown() {
        val text = "[[Plano|meu plano]]"
        val link = noteLinks(text).single()
        assertNull(linkAt(text, 2))
        assertNull(linkAt(text, 6))
        assertNull(linkAt(text, 7))
        assertEquals(link, linkAt(text, 8))
        assertEquals(link, linkAt(text, 16))
        assertNull(linkAt(text, 17))
    }

    @Test
    fun retargetChangesThePlainLink() {
        assertEquals(Retargeted("Veja [[Novo]].", true), retargetLinks("Veja [[Velho]].", "Velho", "Novo"))
    }

    @Test
    fun retargetKeepsTheAlias() {
        assertEquals("[[Novo|meu texto]]", retargetLinks("[[Velho|meu texto]]", "Velho", "Novo").text)
    }

    @Test
    fun retargetIgnoresCase() {
        assertEquals("[[Novo]]", retargetLinks("[[velho]]", "Velho", "Novo").text)
    }

    @Test
    fun retargetUsesTheSanitizedTarget() {
        assertEquals("[[Novo]]", retargetLinks("[[A: b]]", "A- b", "Novo").text)
    }

    @Test
    fun otherLinksStay() {
        val text = "[[Outro]] [[Velho 2]] [[Velh]]"
        assertEquals(Retargeted(text, false), retargetLinks(text, "Velho", "Novo"))
    }

    @Test
    fun linkInsideCodeDoesNotChange() {
        val text = "`[[Velho]]`\n```\n[[Velho]]\n```"
        assertEquals(Retargeted(text, false), retargetLinks(text, "Velho", "Novo"))
    }

    @Test
    fun textWithoutLinksIsUnchanged() {
        val text = "Só texto [ e ] aqui"
        val result = retargetLinks(text, "Velho", "Novo")
        assertFalse(result.changed)
        assertSame(text, result.text)
    }

    @Test
    fun manyLinksInTheSameText() {
        val text = "# T\n[[Velho]] e [[Outro]]\n- [[VELHO|v]] fim [[Velho]]"
        assertEquals(
            "# T\n[[Novo]] e [[Outro]]\n- [[Novo|v]] fim [[Novo]]",
            retargetLinks(text, "Velho", "Novo").text,
        )
    }

    @Test
    fun newNameWithRepeatSuffixLeavesTheOtherNoteAlone() {
        assertEquals(
            "[[Plano 2]] e [[Plano]]",
            retargetLinks("[[Velho]] e [[Plano]]", "Velho", "Plano 2").text,
        )
    }

    private val seven = listOf(
        Note("Plano.md", "", 70),
        Note("Explicação.md", "", 60),
        Note("Ação.md", "", 50),
        Note("Meu plano.md", "", 40),
        Note("Compras.md", "", 30),
        Note("Planilha.md", "", 20),
        Note("Diário.md", "", 10),
    )

    private fun options(text: String, cursor: Int = text.length, self: String? = null) =
        linkSuggestions(text, cursor, seven, self)?.options

    @Test
    fun emptyOpenLinkListsTheFiveMostRecent() {
        assertEquals(listOf("Plano", "Explicação", "Ação", "Meu plano", "Compras"), options("Veja [["))
        assertEquals(LinkSuggestions(5, 7, options("Veja [[")!!), linkSuggestions("Veja [[", 7, seven, null))
    }

    @Test
    fun typedTextIsFoundIgnoringCaseAndAccents() {
        val pla = options("[[pla")!!
        assertTrue("Plano" in pla)
        assertFalse("Explicação" in pla)
        // "Explicação" folds to "explicacao", which contains "acao" but does not start with it.
        assertEquals(listOf("Ação", "Explicação"), options("[[acao"))
        assertEquals(listOf("Ação", "Explicação"), options("[[AÇÃO"))
    }

    @Test
    fun startsWithComesBeforeContainsEachByRecency() {
        assertEquals(listOf("Plano", "Planilha", "Meu plano"), options("[[pla"))
    }

    @Test
    fun theOpenNoteIsNeverOffered() {
        assertEquals(listOf("Planilha", "Meu plano"), options("[[pla", self = "Plano.md"))
        assertFalse("Plano" in options("[[", self = "plano.md")!!)
    }

    @Test
    fun noMatchIsNull() {
        assertNull(options("[[xyz"))
        assertNull(linkSuggestions("[[", 2, emptyList(), null))
    }

    @Test
    fun closedLinkIsNull() {
        assertNull(options("[[Plano]]"))
        assertNull(options("[[Plano]] e mais"))
    }

    @Test
    fun closingAfterTheCursorIsNull() {
        // PAR-01: um `]]` logo depois do cursor (o par fechado sozinho) não impede as sugestões
        assertEquals(options("[[pla"), options("[[pla]] fim", cursor = 5))
        assertNull(options("[[pla e ]]", cursor = 5))
    }

    @Test
    fun anotherLinkLaterOnTheLineDoesNotClose() {
        assertEquals(listOf("Plano", "Planilha", "Meu plano"), options("[[pla e [[Compras]]", cursor = 5))
    }

    @Test
    fun insideCodeIsNull() {
        assertNull(options("`[[pla`", cursor = 6))
        assertNull(options("```\n[[pla"))
    }

    @Test
    fun cursorOnAnotherLineIsNull() {
        assertNull(options("[[pla\nfim"))
        assertNull(options("[[pla\n"))
    }

    @Test
    fun embedEscapeAndAliasAreNull() {
        assertNull(options("![[pla"))
        assertNull(options("\\[[pla"))
        assertNull(options("[[Plano|meu"))
    }

    @Test
    fun completeLinkReplacesTheOpenPart() {
        val text = "Veja [[pla hoje"
        val s = linkSuggestions(text, 10, seven, null)!!
        assertEquals(SuggestionEdit("Veja [[Plano]] hoje", 14), completeLink(text, s, "Plano"))
    }

    // PAR-01: com o `]]` fechado pelos pares automáticos logo depois do cursor, continua sugerindo
    @Test
    fun suggestsWithTheAutoClosedPairRightAfter() {
        assertEquals(LinkSuggestions(5, 10, listOf("Plano")), linkSuggestions("Veja [[pla]]", 10, listOf(Note("Plano.md", "Plano", 1)), null))
    }

    @Test
    fun completeLinkDoesNotDuplicateAClosingRightAfter() {
        val text = "Veja [[pla]] hoje"
        val s = LinkSuggestions(5, 10, listOf("Plano"))
        assertEquals(SuggestionEdit("Veja [[Plano]] hoje", 14), completeLink(text, s, "Plano"))
    }

    private val b = Note("B.md", "B\ncorpo", 5)

    @Test
    fun noteCitingIsABacklink() {
        val a = Note("A.md", "A\nVeja [[B]]", 1)
        assertEquals(listOf(a), backlinksOf(b, listOf(a, b)))
    }

    @Test
    fun twoLinksToTheSameNoteCountOnce() {
        val a = Note("A.md", "A\n[[B]] e [[b|bê]]", 1)
        assertEquals(listOf(a), backlinksOf(b, listOf(a, b)))
    }

    @Test
    fun selfCitationIsNotABacklink() {
        val self = Note("B.md", "B\n[[B]]", 5)
        assertEquals(emptyList<Note>(), backlinksOf(self, listOf(self)))
    }

    @Test
    fun backlinksComeFromTheMostRecent() {
        val old = Note("Velha.md", "[[B]]", 1)
        val new = Note("Nova.md", "[[B]]", 9)
        val mid = Note("Meio.md", "[[B]]", 4)
        assertEquals(listOf(new, mid, old), backlinksOf(b, listOf(old, b, new, mid)))
    }

    @Test
    fun noteCitingAnotherNoteIsNotABacklink() {
        val a = Note("A.md", "[[Outro]] [[Bê]]", 1)
        val outro = Note("Outro.md", "Outro", 2)
        assertEquals(emptyList<Note>(), backlinksOf(b, listOf(a, b, outro)))
    }

    @Test
    fun aliasLinkCounts() {
        val a = Note("A.md", "[[B|o bê]]", 1)
        assertEquals(listOf(a), backlinksOf(b, listOf(a, b)))
    }

    @Test
    fun noCitationIsAnEmptyList() {
        val a = Note("A.md", "A\nsem links", 1)
        assertEquals(emptyList<Note>(), backlinksOf(b, listOf(a, b)))
    }

    @Test
    fun changeAfterTheCursorDoesNotMoveIt() {
        assertEquals(3, mapCursor("abc [[Velho]]", "abc [[Novo]]", 3))
        assertEquals(4, mapCursor("abc [[Velho]]", "abc [[Novo]]", 4))
    }

    @Test
    fun changeBeforeTheCursorMovesItByTheDifference() {
        assertEquals(12, mapCursor("[[Velho]] fim", "[[Novo]] fim", 13))
        assertEquals(10, mapCursor("[[Velho]] fim", "[[Novo]] fim", 11))
        assertEquals(17, mapCursor("[[A]] fim", "[[Ab cd e f]] fim", 9))
    }

    @Test
    fun cursorInsideTheChangeGoesToTheEndOfTheNewPart() {
        // "Velho" -> "Novo": the change is "Velh" -> "Nov" (common suffix "o]]")
        val old = "x [[Velho]] y"
        val new = "x [[Novo]] y"
        assertEquals(7, mapCursor(old, new, 6))
        assertEquals("o]] y", new.substring(7))
    }

    @Test
    fun equalTextsKeepTheCursor() {
        assertEquals(5, mapCursor("igual texto", "igual texto", 5))
        assertEquals(0, mapCursor("", "", 0))
    }

    @Test
    fun resultStaysInsideTheNewText() {
        listOf(
            Triple("abcdef", "", 3),
            Triple("", "abc", 0),
            Triple("aaaa", "aa", 4),
            Triple("aa", "aaaa", 2),
            Triple("abc", "xyz", 3),
            Triple("abc", "ab", 99),
        ).forEach { (old, new, cursor) ->
            assertTrue("$old -> $new", mapCursor(old, new, cursor) in 0..new.length)
        }
        assertEquals(2, mapCursor("aaaa", "aa", 4))
        // Ambiguous insertion: it counts as made after the common prefix, so the cursor stays.
        assertEquals(2, mapCursor("aa", "aaaa", 2))
    }
}
