package dev.thouthsky.app.platform

import dev.thouthsky.app.data.ImportResult
import org.junit.Assert.assertEquals
import org.junit.Test

/** IMP-01 AC 6 + premissa "Singular nas mensagens de importação". */
class ImportMessageTest {

    @Test
    fun oneNoteIsSingular() {
        assertEquals("1 nota importada", importMessage(ImportResult(ok = 1, failed = 0)))
    }

    @Test
    fun manyNotesArePlural() {
        assertEquals("2 notas importadas", importMessage(ImportResult(ok = 2, failed = 0)))
    }

    @Test
    fun oneWithOneErrorIsSingular() {
        assertEquals("1 nota importada, 1 com erro", importMessage(ImportResult(ok = 1, failed = 1)))
    }

    @Test
    fun zeroWithErrorsIsPlural() {
        assertEquals("0 notas importadas, 2 com erro", importMessage(ImportResult(ok = 0, failed = 2)))
    }
}
