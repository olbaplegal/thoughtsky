package dev.thouthsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewTest {

    @Test
    fun titleLineIsRemoved() {
        assertEquals("Corpo da nota", previewOf("# Título\nCorpo da nota"))
        assertEquals("Corpo", previewOf("\n\nTítulo\nCorpo"))
    }

    @Test
    fun headingMarkersAreRemoved() {
        assertEquals("Sub Outra Mais", previewOf("T\n# Sub\n## Outra\n### Mais"))
    }

    @Test
    fun inlineMarkersAreRemoved() {
        assertEquals("negrito itálico outro código", previewOf("T\n**negrito** _itálico_ *outro* `código`"))
    }

    @Test
    fun taskBulletAndQuoteMarkersAreRemoved() {
        assertEquals(
            "aberta feita item citação",
            previewOf("T\n- [ ] aberta\n- [x] feita\n- item\n> citação"),
        )
    }

    @Test
    fun emptyLinesAreIgnoredAndLinesJoinedBySpace() {
        assertEquals("um dois", previewOf("T\n\n\num\n   \ndois\n"))
    }

    @Test
    fun previewIsLimitedTo200Characters() {
        assertEquals("a".repeat(200), previewOf("T\n" + "a".repeat(300)))
    }

    @Test
    fun noteWithOnlyTitleHasEmptyPreview() {
        assertEquals("", previewOf("# Só o título"))
        assertEquals("", previewOf("Só o título\n\n"))
        assertEquals("", previewOf(""))
    }

    // Ajuste de uso 2026-11-22: a linha divisória não aparece como traços na prévia
    @Test
    fun dividerLinesAreLeftOut() {
        assertEquals("acima abaixo", previewOf("Divisor\nacima\n\n---\nabaixo\n***\n- - -"))
    }
}
