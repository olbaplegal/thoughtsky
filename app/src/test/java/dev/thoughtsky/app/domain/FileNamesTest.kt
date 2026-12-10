package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    // titleProblem (TITULO-01, TITULO-02)

    // TITULO-01 AC 2: o título é a linha 1; vazia, ou só com # e espaços, falta título
    @Test
    fun emptyFirstLineIsAMissingTitle() {
        assertEquals(TitleProblem.MISSING, titleProblem("\ncorpo"))
        assertEquals(TitleProblem.MISSING, titleProblem("   \nTítulo na linha 2"))
        assertEquals(TitleProblem.MISSING, titleProblem("## \ncorpo"))
    }

    // TITULO-01 AC 2: uma nota vazia não é guardada, então não tem problema
    @Test
    fun blankNoteHasNoTitleProblem() {
        assertNull(titleProblem(""))
        assertNull(titleProblem("#\n\n"))
    }

    @Test
    fun plainTitleHasNoProblem() {
        assertNull(titleProblem("Reunião #trabalho ^1\ncorpo"))
        assertNull(titleProblem("# Plano"))
        assertNull(titleProblem("a".repeat(100)))
    }

    // TITULO-02 AC 1: cada caractere proibido, sozinho
    @Test
    fun eachForbiddenCharacterIsAProblem() {
        for (c in "\\/:*?\"<>|[]") assertEquals("$c", TitleProblem.FORBIDDEN_CHARS, titleProblem("a${c}b\ncorpo"))
    }

    // TITULO-02 AC 1: ponto no começo ou no fim do título
    @Test
    fun dotAtEitherEndIsAProblem() {
        assertEquals(TitleProblem.DOT, titleProblem(".config"))
        assertEquals(TitleProblem.DOT, titleProblem("Fim."))
        assertNull(titleProblem("v1.2"))
    }

    // TITULO-02 AC 1: mais de 100 caracteres
    @Test
    fun titleLongerThan100IsAProblem() {
        assertEquals(TitleProblem.TOO_LONG, titleProblem("a".repeat(101)))
    }

    // TITULO-03 AC 1: o nome de arquivo de outra nota, sem diferenciar maiúsculas; o caractere trocado por - conta
    @Test
    fun nameOfAnotherNoteIsADuplicate() {
        assertEquals(TitleProblem.DUPLICATE, titleProblem("ideia\ncorpo", listOf("Ideia.md")))
        assertEquals(TitleProblem.DUPLICATE, titleProblem("# Plano\ncorpo", listOf("Livro.md", "plano.md")))
        assertNull(titleProblem("Ideia nova\ncorpo", listOf("Ideia.md")))
    }

    // firstLineAsTitle

    // TITULO-01 AC 5: as linhas vazias (ou só com # e espaços) antes do texto saem; a primeira linha de texto vira o título
    @Test
    fun firstLineOfTextBecomesTheTitle() {
        assertEquals("guardar\nmais", firstLineAsTitle("\n  \n# \nguardar\nmais"))
        assertEquals("Ideia\ncorpo", firstLineAsTitle("Ideia\ncorpo"))
    }

    // shownTitleProblem

    // TITULO-01 AC 3: a falta de título só aparece depois da saída barrada
    @Test
    fun missingTitleShowsAfterABlockedExit() {
        val missing = TitleProblem.MISSING
        assertNull(shownTitleProblem(missing, edited = true, warned = false))
        assertEquals(missing, shownTitleProblem(missing, edited = true, warned = true))
    }

    // TITULO-02 AC 1: o caractere proibido aparece na hora, em qualquer opção
    @Test
    fun forbiddenCharsShowAtOnce() {
        assertEquals(TitleProblem.FORBIDDEN_CHARS, shownTitleProblem(TitleProblem.FORBIDDEN_CHARS, edited = true, warned = false))
    }

    // TITULO-01 AC 6: uma nota aberta e não mexida não mostra nada
    @Test
    fun uneditedNoteShowsNothing() {
        assertNull(shownTitleProblem(TitleProblem.FORBIDDEN_CHARS, edited = false, warned = true))
    }
}
