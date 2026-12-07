package dev.thoughtsky.app.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/**
 * EXP-01 AC 3 + edge case: the real A4 layout (Android's text measuring). Drawing with PdfDocument
 * is not available under Robolectric and is checked on the device.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class A4PdfLayoutTest {

    // Edge case: um texto longo continua em novas páginas sem cortar texto
    @Test
    fun longTextContinuesOnNewPagesWithoutLosingLines() {
        val lines = (1..150).map { "linha $it" }
        val layout = A4PdfWriter.layout("Longa", lines.joinToString("\n"))
        assertEquals(listOf("Longa"), layout.titleLines)
        assertTrue("pages: ${layout.pages.size}", layout.pages.size >= 2)
        assertEquals(lines, layout.pages.flatten())
        // the first page holds fewer body lines (the title is on it); the others are full except the last
        assertTrue(layout.pages[0].size < layout.pages[1].size)
    }

    // AC 3: o corpo quebra na largura da página (595 − 2×56 pt) sem perder caracteres
    @Test
    fun longLineWrapsToThePageWidthKeepingEveryCharacter() {
        val line = (1..60).joinToString(" ") { "palavra$it" }
        val layout = A4PdfWriter.layout("Título", line)
        val wrapped = layout.pages.flatten()
        assertTrue("lines: ${wrapped.size}", wrapped.size > 1)
        assertEquals(line, wrapped.joinToString(""))
    }

    @Test
    fun shortNoteIsOnePageWithTheTitle() {
        val layout = A4PdfWriter.layout("Título", "negrito e itálico\n☐ pão\n☑ leite")
        assertEquals(listOf("Título"), layout.titleLines)
        assertEquals(listOf(listOf("negrito e itálico", "☐ pão", "☑ leite")), layout.pages)
    }
}
