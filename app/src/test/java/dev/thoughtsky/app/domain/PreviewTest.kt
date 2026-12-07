package dev.thoughtsky.app.domain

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

    @Test
    fun imageLinksDisappear() {
        assertEquals("antes depois", previewOf("T\nantes\n![](anexos/a.jpg)\ndepois"))
        assertEquals("", previewOf("T\n![](anexos/a.jpg)"))
    }

    @Test
    fun fileLinksShowTheirText() {
        assertEquals("contrato.pdf", previewOf("T\n[contrato.pdf](anexos/contrato.pdf)"))
        assertEquals("veja contrato.pdf agora", plainBodyOf("T\nveja [contrato.pdf](anexos/contrato.pdf) agora"))
    }

    // LINK-05: links na prévia
    @Test
    fun linkShowsItsTargetWithARange() {
        assertEquals(PreviewText("Veja Plano", listOf(5..9)), previewParts("T\nVeja [[Plano]]"))
        assertEquals("Veja Plano", previewOf("T\nVeja [[Plano]]"))
    }

    @Test
    fun aliasLinkShowsTheAlias() {
        assertEquals(PreviewText("meu plano", listOf(0..8)), previewParts("T\n[[Plano|meu plano]]"))
    }

    @Test
    fun brokenLinkFollowsTheSameRule() {
        // previewParts knows no notes: a link that finds no note is shown the same way.
        assertEquals(PreviewText("Ideia nova!", listOf(0..9)), previewParts("T\n[[Ideia nova]]!"))
    }

    @Test
    fun twoLinksHaveTheirOwnRanges() {
        val parts = previewParts("T\n- [[A]] e [[B|bê]]\n> [[Cê]]")
        assertEquals("A e bê Cê", parts.text)
        assertEquals(listOf(0..0, 4..5, 7..8), parts.links)
    }

    @Test
    fun rangeCutByTheLimitIsTruncatedOrDropped() {
        val cut = previewParts("T\n" + "a".repeat(195) + " [[Planejamento]] [[Depois]]")
        assertEquals(200, cut.text.length)
        assertEquals(listOf(196..199), cut.links)
    }

    @Test
    fun markersAroundALinkAreRemoved() {
        assertEquals(PreviewText("A", listOf(0..0)), previewParts("T\n**[[A]]**"))
        assertEquals(PreviewText("x A y", listOf(2..2)), previewParts("T\nx _[[A]]_ y"))
    }

    @Test
    fun titleLinkAndCodeLinkAreNotRanges() {
        val parts = previewParts("# Sobre [[Plano]]\nveja `[[x]]` e ![[y]]")
        assertEquals("veja [[x]] e ![[y]]", parts.text)
        assertEquals(emptyList<IntRange>(), parts.links)
    }

    @Test
    fun textWithoutLinksHasNoRanges() {
        val text = "T\n**negrito** e [contrato.pdf](anexos/contrato.pdf)"
        assertEquals(PreviewText(previewOf(text), emptyList()), previewParts(text))
    }

    @Test
    fun plainBodyShowsLinksWithoutBrackets() {
        assertEquals("ver Plano e meu texto", plainBodyOf("T\nver [[Plano]] e [[X|meu texto]]"))
    }

    @Test
    fun withLinksShownKeepsEverythingElse() {
        assertEquals("# T\n**Plano** e texto", withLinksShown("# T\n**[[Plano]]** e [[X|texto]]"))
        assertEquals("sem links", withLinksShown("sem links"))
    }
}
