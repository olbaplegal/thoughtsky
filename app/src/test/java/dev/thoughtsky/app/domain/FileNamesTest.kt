package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileNamesTest {

    // titleOf

    @Test
    fun titleIsFirstLineWithoutLeadingHashesAndSpaces() {
        assertEquals("Reunião de sexta", titleOf("# Reunião de sexta\nPauta"))
        assertEquals("Plano", titleOf("### Plano\ncorpo"))
    }

    @Test
    fun titleSkipsEmptyLinesBefore() {
        assertEquals("Ideia", titleOf("\n   \n\nIdeia\nresto"))
    }

    @Test
    fun emptyTextHasDefaultTitle() {
        assertEquals("Sem título", titleOf(""))
        assertEquals("Sem título", titleOf("  \n\n "))
    }

    // baseFileName

    @Test
    fun eachForbiddenCharacterBecomesDash() {
        for (c in listOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')) {
            assertEquals("a-b", baseFileName("a${c}b"))
        }
        assertEquals("1-2 - 3-4", baseFileName("1/2 : 3?4"))
    }

    @Test
    fun nameIsCutAt100Characters() {
        val title = "a".repeat(150)
        assertEquals("a".repeat(100), baseFileName(title))
    }

    @Test
    fun trailingSpacesAndDotsAreRemoved() {
        assertEquals("Fim", baseFileName("Fim. . "))
    }

    @Test
    fun titleMadeOnlyOfDotsAndSpacesFallsBackToUntitled() {
        assertEquals("Sem título", baseFileName("..."))
        assertEquals("Sem título", baseFileName(". . "))
    }

    // uniqueFileName

    @Test
    fun freeNameIsUsedAsIs() {
        assertEquals("Nota.md", uniqueFileName("Nota", setOf("Outra.md"), current = null))
    }

    @Test
    fun collisionGetsNextFreeNumber() {
        assertEquals("Nota 2.md", uniqueFileName("Nota", setOf("Nota.md"), current = null))
        assertEquals(
            "Nota 3.md",
            uniqueFileName("Nota", setOf("Nota.md", "Nota 2.md"), current = null),
        )
    }

    @Test
    fun currentFileDoesNotCountAsTaken() {
        assertEquals("Nota.md", uniqueFileName("Nota", setOf("Nota.md"), current = "Nota.md"))
        assertEquals(
            "Nota 2.md",
            uniqueFileName("Nota", setOf("Nota.md", "Nota 2.md"), current = "Nota 2.md"),
        )
    }

    @Test
    fun collisionIgnoresCase() {
        assertEquals("Nota 2.md", uniqueFileName("Nota", setOf("NOTA.md"), current = null))
        assertEquals("nota.md", uniqueFileName("nota", setOf("Nota.md"), current = "Nota.md"))
    }

    // isBlankNote (GER-02 AC 5: nota nova que só tem "# " é vazia)

    @Test
    fun onlyTheTitleMarkerIsBlank() {
        assertTrue(isBlankNote("# "))
        assertTrue(isBlankNote("#"))
        assertTrue(isBlankNote("  #  "))
        assertTrue(isBlankNote("# \n\n"))
    }

    @Test
    fun blankTextIsStillBlank() {
        assertTrue(isBlankNote(""))
        assertTrue(isBlankNote("  \n "))
    }

    @Test
    fun titleWithTextIsNotBlank() {
        assertFalse(isBlankNote("# a"))
        assertFalse(isBlankNote("a"))
    }

    // Uma tag sozinha é conteúdo
    @Test
    fun tagIsNotBlank() {
        assertFalse(isBlankNote("#tag"))
        assertFalse(isBlankNote("  #ideias  "))
    }

    @Test
    fun twoMarkersAreNotTheEmptyTitle() {
        assertFalse(isBlankNote("##"))
        assertFalse(isBlankNote("# #"))
    }
}
