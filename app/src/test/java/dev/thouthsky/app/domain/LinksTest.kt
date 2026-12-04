package dev.thouthsky.app.domain

import org.junit.Assert.assertEquals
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
}
