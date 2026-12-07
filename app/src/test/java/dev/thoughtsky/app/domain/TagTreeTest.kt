package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TagTreeTest {

    private fun note(text: String, name: String = text) = Note(name, text, 0L)

    // dados IMP-01 AC 5: `\\#palavra` não aparece na gaveta; `#tag` normal aparece
    @Test
    fun escapedHashIsNotInTheDrawer() {
        val tree = buildTagTree(listOf(note("a \\#oculta #casa"), note("b \\#oculta")))
        assertEquals(listOf(TagNode("casa", "casa", 1, emptyList())), tree)
    }

    @Test
    fun nestedTagAppearsUnderParent() {
        val tree = buildTagTree(listOf(note("nota #ideias/app")))
        assertEquals(
            listOf(TagNode("ideias", "ideias", 1, listOf(TagNode("app", "ideias/app", 1, emptyList())))),
            tree,
        )
    }

    @Test
    fun countIncludesSubtagsWithoutCountingSameNoteTwice() {
        val tree = buildTagTree(
            listOf(
                note("a #ideias #ideias/app"),
                note("b #ideias/web"),
                note("c #leituras"),
            ),
        )
        val ideias = tree.single { it.path == "ideias" }
        assertEquals(2, ideias.count)
        assertEquals(listOf("app" to 1, "web" to 1), ideias.children.map { it.name to it.count })
        assertEquals(1, tree.single { it.path == "leituras" }.count)
    }

    @Test
    fun tagsAreSortedAlphabeticallyIgnoringCase() {
        val tree = buildTagTree(listOf(note("#zeta #Alfa #beta"), note("#ideias/web #ideias/App")))
        assertEquals(listOf("Alfa", "beta", "ideias", "zeta"), tree.map { it.name })
        assertEquals(listOf("App", "web"), tree.single { it.name == "ideias" }.children.map { it.name })
    }

    @Test
    fun tagsDifferingInCaseAreUnifiedWithFirstSpelling() {
        val tree = buildTagTree(listOf(note("um #Ideias/App"), note("dois #ideias/app"), note("tres #IDEIAS")))
        assertEquals(
            listOf(TagNode("Ideias", "Ideias", 3, listOf(TagNode("App", "Ideias/App", 2, emptyList())))),
            tree,
        )
    }

    @Test
    fun notesWithoutTagsAreNotCounted() {
        assertEquals(emptyList<TagNode>(), buildTagTree(listOf(note("sem tags aqui"))))
        val tree = buildTagTree(listOf(note("sem tags"), note("#a")))
        assertEquals(listOf(TagNode("a", "a", 1, emptyList())), tree)
    }

    @Test
    fun matchesTagForParentPath() {
        assertTrue(matchesTag(note("#ideias/app"), "ideias"))
        assertTrue(matchesTag(note("#ideias"), "ideias"))
    }

    @Test
    fun matchesTagForChildPathIgnoringCase() {
        assertTrue(matchesTag(note("#Ideias/App"), "ideias/app"))
        assertFalse(matchesTag(note("#ideias"), "ideias/app"))
    }

    @Test
    fun matchesTagRejectsUnrelatedTags() {
        assertFalse(matchesTag(note("#leituras"), "ideias"))
        assertFalse(matchesTag(note("#ideiasx"), "ideias"))
        assertFalse(matchesTag(note("sem tag"), "ideias"))
    }
}
