package dev.thoughtsky.app.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** ANX-01 AC 6 + AC 7: the attachment lines reserve the height of their block. */
class AttachmentTransformationTest {

    private val zw = '​'
    private val image = "![](anexos/a.png)"
    private val text = "Nota\n$image\nfim" // the line is [5, 22)
    private val start = 5
    private val end = 22

    private fun filter(source: String, blocks: Map<Int, Float>, cursor: TextRange?, inner: VisualTransformation = VisualTransformation.None) =
        AttachmentTransformation(inner, blocks, cursor).filter(AnnotatedString(source))

    // Fora do cursor: mesmo tamanho, texto oculto, parágrafo com a altura do bloco, mapeamento identidade
    @Test
    fun lineAwayFromCursorIsHiddenWithTheBlockHeight() {
        val out = filter(text, mapOf(start to 120f), TextRange(0))

        assertEquals(text.length, out.text.length)
        assertEquals("Nota$zw$image${zw}fim", out.text.text)
        assertTrue(out.text.spanStyles.any { it.item == hiddenSyntax && it.start == start && it.end >= end })
        val block = out.text.paragraphStyles.single()
        assertEquals(start, block.start)
        assertEquals(end + 1, block.end)
        assertEquals(120.sp, block.item.lineHeight)
        (0..text.length).forEach {
            assertEquals(it, out.offsetMapping.originalToTransformed(it))
            assertEquals(it, out.offsetMapping.transformedToOriginal(it))
        }
    }

    // Sem foco (cursor nulo), a linha também fica oculta
    @Test
    fun noCursorHidesTheLine() {
        val out = filter(text, mapOf(start to 80f), null)
        assertEquals(text.length, out.text.length)
        assertEquals(80.sp, out.text.paragraphStyles.single().item.lineHeight)
    }

    // Com o cursor: texto + 2 caracteres, o texto visível e o parágrafo inserido com a altura
    @Test
    fun cursorOnTheLineInsertsTheBlockParagraphBelowIt() {
        val out = filter(text, mapOf(start to 120f), TextRange(start + 3))

        assertEquals(text.length + 2, out.text.length)
        assertEquals("Nota\n$image$zw$zw${zw}fim", out.text.text)
        assertTrue(out.text.spanStyles.none { it.item == hiddenSyntax })
        val block = out.text.paragraphStyles.single()
        assertEquals(end + 1, block.start)
        assertEquals(end + 3, block.end)
        assertEquals(120.sp, block.item.lineHeight)
    }

    @Test
    fun cursorOnTheLineShiftsTheOffsetsAfterIt() {
        val map = filter(text, mapOf(start to 120f), TextRange(end)).offsetMapping
        // Antes e dentro da linha
        assertEquals(0, map.originalToTransformed(0))
        assertEquals(start + 4, map.originalToTransformed(start + 4))
        assertEquals(end, map.originalToTransformed(end))
        // Depois
        assertEquals(end + 3, map.originalToTransformed(end + 1))
        assertEquals(text.length + 2, map.originalToTransformed(text.length))
        // De volta: antes, dentro, os inseridos (voltam para o fim da linha) e depois
        assertEquals(3, map.transformedToOriginal(3))
        assertEquals(end, map.transformedToOriginal(end))
        assertEquals(end, map.transformedToOriginal(end + 1))
        assertEquals(end, map.transformedToOriginal(end + 2))
        assertEquals(end + 1, map.transformedToOriginal(end + 3))
        assertEquals(text.length, map.transformedToOriginal(text.length + 2))
    }

    // A seleção que só encosta no início da linha também a abre
    @Test
    fun selectionTouchingTheLineOpensIt() {
        assertEquals(text.length + 2, filter(text, mapOf(start to 50f), TextRange(2, start)).text.length)
        assertEquals(text.length, filter(text, mapOf(start to 50f), TextRange(2, start - 1)).text.length)
    }

    // Linha de anexo no fim do texto, com o cursor: só os 2 inseridos formam o bloco
    @Test
    fun lastLineWithTheCursor() {
        val source = "Nota\n$image"
        val out = filter(source, mapOf(start to 60f), TextRange(source.length))
        assertEquals("Nota\n$image$zw$zw", out.text.text)
        val block = out.text.paragraphStyles.single()
        assertEquals(source.length + 1, block.start)
        assertEquals(source.length + 2, block.end)
    }

    // Vários blocos: um aberto (cursor) e outro oculto depois dele
    @Test
    fun severalBlocks() {
        val second = "[c.pdf](anexos/c.pdf)"
        val source = "Nota\n$image\nmeio\n$second\nfim"
        val secondStart = source.indexOf(second)
        val secondEnd = secondStart + second.length
        val out = filter(source, mapOf(start to 100f, secondStart to 56f), TextRange(start))

        assertEquals(source.length + 2, out.text.length)
        assertEquals("Nota\n$image$zw$zw${zw}meio$zw$second${zw}fim", out.text.text)
        val (first, card) = out.text.paragraphStyles
        assertEquals(end + 1 to end + 3, first.start to first.end)
        assertEquals(100.sp, first.item.lineHeight)
        assertEquals(secondStart + 2 to secondEnd + 3, card.start to card.end)
        assertEquals(56.sp, card.item.lineHeight)
        assertTrue(out.text.spanStyles.any { it.item == hiddenSyntax && it.start == secondStart + 2 })
        assertEquals(secondStart + 2, out.offsetMapping.originalToTransformed(secondStart))
        assertEquals(secondStart, out.offsetMapping.transformedToOriginal(secondStart + 2))
    }

    // Sem blocos (ou só um bloco inválido, como o título): igual ao inner
    @Test
    fun withoutBlocksItIsTheInner() {
        val inner = MarkdownVisualTransformation(EditorColors(Color.Black, Color.Gray, Color.Gray, Color.Blue, Color.Cyan))
        val expected = inner.filter(AnnotatedString(text))
        listOf(emptyMap(), mapOf(0 to 40f), mapOf(3 to 40f)).forEach { blocks ->
            val out = filter(text, blocks, TextRange(0), inner)
            assertEquals(expected.text, out.text)
            assertSame(OffsetMapping.Identity, out.offsetMapping)
        }
    }

    // Por fora da TitleIndentTransformation: o recuo do título continua e as faixas do inner andam junto
    @Test
    fun wrapsTheTitleIndent() {
        val inner = TitleIndentTransformation(VisualTransformation.None, 20.sp)
        val out = filter(text, mapOf(start to 90f), TextRange(end), inner)
        assertEquals("Nota$TITLE_BREAK$image$zw$zw${zw}fim", out.text.text)
        val (title, block) = out.text.paragraphStyles
        assertEquals(0 to start, title.start to title.end)
        assertEquals(end + 1 to end + 3, block.start to block.end)
    }

    @Test
    fun equalityFollowsItsInputs() {
        val a = AttachmentTransformation(VisualTransformation.None, mapOf(5 to 10f), TextRange(1))
        assertEquals(a, AttachmentTransformation(VisualTransformation.None, mapOf(5 to 10f), TextRange(1)))
        assertEquals(a.hashCode(), AttachmentTransformation(VisualTransformation.None, mapOf(5 to 10f), TextRange(1)).hashCode())
        assertTrue(a != AttachmentTransformation(VisualTransformation.None, mapOf(5 to 11f), TextRange(1)))
    }

    // TAB-02 AC 2: um bloco de várias linhas (tabela) vira um parágrafo de uma linha só, com o texto oculto
    @Test
    fun blockOfSeveralLinesIsOneHiddenParagraph() {
        val table = "| a |\n|---|\n| 1 |"
        val source = "Nota\n$table\nfim"
        val start = 5
        val end = start + table.length
        val out = AttachmentTransformation(VisualTransformation.None, mapOf(start to 90f), null, mapOf(start to end))
            .filter(AnnotatedString(source))

        assertEquals(source.length, out.text.length)
        assertEquals("Nota$zw| a |$zw|---|$zw| 1 |${zw}fim", out.text.text)
        assertTrue(out.text.spanStyles.any { it.item == hiddenSyntax && it.start == start && it.end >= end })
        val block = out.text.paragraphStyles.single()
        assertEquals(start, block.start)
        assertEquals(end + 1, block.end)
        assertEquals(90.sp, block.item.lineHeight)
        (0..source.length).forEach { assertEquals(it, out.offsetMapping.originalToTransformed(it)) }
    }

    @Test
    fun layoutTakesTheEndOfABlockOfSeveralLines() {
        val source = "Nota\n| a |\n|---|\nfim"
        val line = AttachmentLayout.of(source, mapOf(5 to 50f), null, mapOf(5 to 16)).lines.single()
        assertEquals(5, line.start)
        assertEquals(16, line.end)
    }
}
