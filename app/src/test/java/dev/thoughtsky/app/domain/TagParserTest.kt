package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TagParserTest {

    @Test
    fun simpleTagAfterSpaceAndAtLineStart() {
        assertEquals(listOf("ideias", "leituras"), tagsOf("texto #ideias\n#leituras fim"))
    }

    @Test
    fun tagAcceptsLettersDigitsUnderscoreAndDash() {
        assertEquals(listOf("a_b-1"), tagsOf("#a_b-1"))
    }

    @Test
    fun nestedTagKeepsFullPath() {
        assertEquals(listOf("ideias/app"), tagsOf("nota #ideias/app aqui"))
    }

    @Test
    fun accentedTag() {
        assertEquals(listOf("café", "ação"), tagsOf("#café e #ação"))
    }

    @Test
    fun hashFollowedBySpaceIsTitleNotTag() {
        assertEquals(emptyList<String>(), tagsOf("# Título\n## Sub"))
    }

    @Test
    fun hashGluedToWordIsNotTag() {
        assertEquals(emptyList<String>(), tagsOf("palavra#tag e C#"))
    }

    @Test
    fun tagInsideInlineCodeIsIgnored() {
        assertEquals(listOf("fora"), tagsOf("use `#dentro` e #fora"))
    }

    // TAG-01 AC 2: # precedido de espaço, mas dentro de crases, não é tag
    @Test
    fun tagAfterSpaceInsideInlineCodeIsIgnored() {
        assertEquals(listOf("fora"), tagsOf("use `a #dentro` e #fora"))
    }

    @Test
    fun tagInsideFencedBlockIsIgnored() {
        val text = "antes\n```\n#dentro\ncodigo #tambem\n```\n#depois"
        assertEquals(listOf("depois"), tagsOf(text))
    }

    @Test
    fun trailingSlashIsDropped() {
        assertEquals(listOf("ideias"), tagsOf("#ideias/ fim"))
    }

    @Test
    fun duplicatesIgnoreCaseAndKeepFirstSpelling() {
        assertEquals(listOf("Ideias", "x"), tagsOf("#Ideias #x #ideias #IDEIAS"))
    }

    @Test
    fun rangesCoverHashAndNameOfEachOccurrence() {
        val text = "Olá #ideias/app e `#x` #fim/"
        // "#ideias/app" = 4..14, "#fim" = 23..26 (trailing "/" excluded), code ignored
        assertEquals(listOf(4..14, 23..26), tagRanges(text))
        assertEquals("#ideias/app", text.substring(4..14))
        assertEquals("#fim", text.substring(23..26))
    }

    // TAG-01 AC 2: só "#fora" (18..22) tem posição; "#dentro" está em código inline
    @Test
    fun rangesSkipTagAfterSpaceInsideInlineCode() {
        val text = "use `a #dentro` e #fora"
        assertEquals(listOf(18..22), tagRanges(text))
        assertEquals("#fora", text.substring(18..22))
    }

    @Test
    fun rangesIncludeRepeatedTags() {
        assertEquals(listOf(0..1, 3..4), tagRanges("#a #A"))
    }

    // dados IMP-01 AC 5: `\#palavra` não é tag; um `#tag` normal na mesma nota continua tag
    @Test
    fun escapedHashIsNotTag() {
        assertEquals(emptyList<String>(), tagsOf("\\#ideias"))
        assertEquals(listOf("fora"), tagsOf("texto \\#ideias e #fora\n\\#casa/compras"))
    }

    @Test
    fun rangesSkipEscapedHash() {
        val text = "a \\#x #y"
        // "\#x" = 2..4 is not a tag; "#y" = 6..7 is
        assertEquals(listOf(6..7), tagRanges(text))
        assertEquals("#y", text.substring(6..7))
    }
}
