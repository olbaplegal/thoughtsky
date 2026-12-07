package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

/** ANX-01, ANX-02, ANX-04, ANX-06: names, links and references of the attachments. */
class AttachmentsTest {

    @Test
    fun eightImageExtensionsAreImagesAnyCase() {
        listOf("png", "jpg", "jpeg", "gif", "webp", "bmp", "heic", "heif").forEach {
            assertTrue(it, isImageName("a.$it"))
            assertTrue(it, isImageName("A.${it.uppercase()}"))
        }
    }

    @Test
    fun otherFilesAreNotImages() {
        assertFalse(isImageName("contrato.pdf"))
        assertFalse(isImageName("png"))
        assertFalse(isImageName("foto"))
        assertFalse(isImageName("a.png.zip"))
    }

    @Test
    fun markdownOfAnImageAndOfAFileEscapesSpaces() {
        assertEquals("![](anexos/praia.jpg)", attachmentMarkdown("praia.jpg"))
        assertEquals("![](anexos/minha%20foto.JPG)", attachmentMarkdown("minha foto.JPG"))
        assertEquals("[contrato.pdf](anexos/contrato.pdf)", attachmentMarkdown("contrato.pdf"))
        assertEquals("[a b.pdf](anexos/a%20b.pdf)", attachmentMarkdown("a b.pdf"))
    }

    @Test
    fun markdownRoundTripsThroughAttachmentLines() {
        listOf("minha foto.jpg", "a (1).pdf", "100%.png", "ção é.pdf").forEach { name ->
            val line = attachmentLines("T\n${attachmentMarkdown(name)}").single()
            assertEquals(name, line.path.removePrefix("anexos/"))
            assertEquals(isImageName(name), line.image)
        }
    }

    @Test
    fun aLineWithOnlyALinkIsAnAttachmentLine() {
        val text = "Título\n![](anexos/a%20b.png)\nfim"
        assertEquals(listOf(AttachmentLine(7, 28, "anexos/a b.png", true)), attachmentLines(text))
        assertEquals("![](anexos/a%20b.png)", text.substring(7, 28))
    }

    @Test
    fun fileLinkIsAFileAttachment() {
        assertEquals(
            listOf(AttachmentLine(2, 23, "anexos/a.pdf", false)),
            attachmentLines("T\n[a.pdf](anexos/a.pdf)"),
        )
    }

    @Test
    fun aLineWithTextBesideTheLinkIsNot() {
        assertEquals(emptyList<AttachmentLine>(), attachmentLines("T\nveja ![](anexos/a.png)"))
        assertEquals(emptyList<AttachmentLine>(), attachmentLines("T\n![](anexos/a.png) veja"))
        assertEquals(emptyList<AttachmentLine>(), attachmentLines("T\n- ![](anexos/a.png)"))
    }

    @Test
    fun theTitleLineIsNeverAnAttachment() {
        assertEquals(emptyList<AttachmentLine>(), attachmentLines("![](anexos/a.png)"))
        assertEquals(emptyList<AttachmentLine>(), attachmentLines("\n![](anexos/a.png)\n"))
        assertEquals(1, attachmentLines("![](anexos/a.png)\n![](anexos/b.png)").size)
    }

    @Test
    fun obsidianEmbedsAndWebLinksAreNot() {
        assertEquals(emptyList<AttachmentLine>(), attachmentLines("T\n![[x.png]]"))
        assertEquals(emptyList<AttachmentLine>(), attachmentLines("T\n![](http://a.com/x.png)"))
        assertEquals(emptyList<AttachmentLine>(), attachmentLines("T\n![](https://a.com/x.png)"))
        assertEquals(emptyList<AttachmentLine>(), attachmentLines("T\n[a](mailto:a@b.c)"))
    }

    @Test
    fun severalAttachmentLinesAreAllFound() {
        val lines = attachmentLines("T\n![](anexos/a.png)\ntexto\n[b.pdf](anexos/b.pdf)")
        assertEquals(listOf("anexos/a.png", "anexos/b.pdf"), lines.map { it.path })
        assertEquals(listOf(true, false), lines.map { it.image })
    }

    @Test
    fun referencedAttachmentsFindsLinksInTheMiddleOfTextToo() {
        val text = "T\nveja ![](anexos/a%20b.png) e [c.pdf](anexos/c.pdf) ok\n![](http://x/y.png) ![](outra/z.png)"
        assertEquals(setOf("a b.png", "c.pdf"), referencedAttachments(text))
        assertEquals(emptySet<String>(), referencedAttachments("sem links"))
    }

    @Test
    fun firstImagePathIsTheFirstImageLink() {
        assertEquals("anexos/a b.png", firstImagePath("T\n[x.pdf](anexos/x.pdf)\nveja ![](anexos/a%20b.png)\n![](anexos/c.png)"))
        assertNull(firstImagePath("T\n[x.pdf](anexos/x.pdf)"))
        assertNull(firstImagePath("T\n![](http://a/b.png)"))
    }

    @Test
    fun uniqueNameAddsTheFirstFreeNumberIgnoringCase() {
        assertEquals("praia.jpg", uniqueAttachmentName("praia.jpg", emptySet()))
        assertEquals("praia 2.jpg", uniqueAttachmentName("praia.jpg", setOf("praia.jpg")))
        assertEquals("praia 2.jpg", uniqueAttachmentName("praia.jpg", setOf("PRAIA.JPG")))
        assertEquals("praia 3.jpg", uniqueAttachmentName("praia.jpg", setOf("praia.jpg", "Praia 2.JPG")))
        assertEquals("nota 2", uniqueAttachmentName("nota", setOf("nota")))
        assertEquals("a.b 2.pdf", uniqueAttachmentName("a.b.pdf", setOf("a.b.pdf")))
    }

    @Test
    fun cameraPhotoNameUsesTheLocalTimeOfTheZone() {
        val zone = ZoneId.of("America/Sao_Paulo")
        val now = ZonedDateTime.of(2026, 11, 23, 14, 5, 33, 0, zone).toInstant().toEpochMilli()
        assertEquals("Foto 2026-11-23 14-05-33.jpg", cameraPhotoName(now, zone))
        assertEquals("Foto 2026-11-23 17-05-33.jpg", cameraPhotoName(now, ZoneId.of("UTC")))
    }
}
