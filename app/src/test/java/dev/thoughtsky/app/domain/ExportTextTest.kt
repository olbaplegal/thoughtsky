package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ExportTextTest {

    // GER-08 AC 7: as tags saem do texto
    @Test
    fun tagsAreRemovedFromTheText() {
        assertEquals("Compras\nleite e pão", stripTags("Compras\nleite #casa e pão"))
        assertEquals("Compras\nleite", stripTags("Compras\nleite #casa/mercado"))
        assertEquals("Compras\nleite", stripTags("Compras\n#casa leite"))
    }

    // GER-08 AC 7: linhas que só tinham tags somem
    @Test
    fun linesWithOnlyTagsAreDropped() {
        assertEquals("Título\ntexto", stripTags("Título\n#a #b/c\ntexto"))
        assertEquals("Título\ntexto", stripTags("Título\ntexto\n  #fim  "))
    }

    // GER-08 AC 7: o resto fica: título, linhas em branco, código e # que não são tags
    @Test
    fun everythingElseStays() {
        val text = "# Título\n\nsem tags\n`#codigo` e a#b\n```\n#bloco\n```\n- [ ] item"
        assertEquals(text, stripTags(text))
        assertEquals("# Título\n\nfim", stripTags("# Título\n\nfim #tag"))
    }

    @Test
    fun textWithoutTagsIsUnchanged() {
        assertEquals("", stripTags(""))
        assertEquals("a\n\nb\n", stripTags("a\n\nb\n"))
    }

    // dados IMP-01 AC 5: sem etiquetas na exportação, `\\#palavra` fica (não é tag) e `#tag` sai
    @Test
    fun escapedHashStaysWhenTagsAreStripped() {
        assertEquals("Título\nver \\#ideias", stripTags("Título\nver \\#ideias #casa"))
    }
}
