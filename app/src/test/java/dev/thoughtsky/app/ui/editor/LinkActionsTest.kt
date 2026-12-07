package dev.thoughtsky.app.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.input.OffsetMapping
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.roundToInt

/**
 * LINK-01 AC 5: which link is under a tap. The geometry is a monospace grid (10 px per character,
 * 20 px per line, lines broken at `\n`), because the Robolectric text layout has no real widths.
 */
class LinkActionsTest {

    private val w = 10f
    private val h = 20f

    private fun grid(shown: String): TapGeometry {
        val lineStarts = listOf(0) + shown.indices.filter { shown[it] == '\n' }.map { it + 1 }
        fun lineOf(i: Int) = lineStarts.indexOfLast { it <= i }
        fun box(i: Int): Rect {
            val line = lineOf(i)
            val col = i - lineStarts[line]
            return Rect(col * w, line * h, (col + 1) * w, (line + 1) * h)
        }
        fun offsetAt(p: Offset): Int {
            val line = (p.y / h).toInt().coerceIn(0, lineStarts.lastIndex)
            val start = lineStarts[line]
            val end = if (line + 1 < lineStarts.size) lineStarts[line + 1] - 1 else shown.length
            return (start + (p.x / w).roundToInt()).coerceIn(start, end)
        }
        return TapGeometry(shown.length, ::offsetAt, ::box)
    }

    private fun at(i: Int, line: Int = 0, dx: Float = 0.5f) = Offset((i + dx) * w, (line + 0.5f) * h)

    @Test
    fun tapOnTheShownTextFindsTheLink() {
        val text = "Veja [[Plano]] hoje"
        val g = grid(text)
        listOf(7, 9, 11).forEach { i ->
            listOf(0.1f, 0.5f, 0.9f).forEach { dx ->
                assertEquals("$i $dx", "Plano", linkUnderTap(at(i, dx = dx), text, g, OffsetMapping.Identity)?.target)
            }
        }
    }

    @Test
    fun tapOutsideTheLinkFindsNothing() {
        val text = "Veja [[Plano]] hoje\nfim"
        val g = grid(text)
        assertNull(linkUnderTap(at(1), text, g, OffsetMapping.Identity))
        assertNull(linkUnderTap(at(16), text, g, OffsetMapping.Identity))
        // On the marks, hidden in the editor.
        assertNull(linkUnderTap(at(5), text, g, OffsetMapping.Identity))
        assertNull(linkUnderTap(at(12), text, g, OffsetMapping.Identity))
        // In the margin right of the line, and below the text.
        assertNull(linkUnderTap(Offset(300f, 0.5f * h), text, g, OffsetMapping.Identity))
        assertNull(linkUnderTap(Offset(9 * w, 5 * h), text, g, OffsetMapping.Identity))
    }

    @Test
    fun linkAtTheEndOfTheLineIsNotHitFromTheMargin() {
        val text = "x [[Plano]]\ny"
        val g = grid(text)
        assertNull(linkUnderTap(Offset(200f, 0.5f * h), text, g, OffsetMapping.Identity))
        assertEquals("Plano", linkUnderTap(at(8), text, g, OffsetMapping.Identity)?.target)
    }

    @Test
    fun aliasCountsOnlyTheShownText() {
        val text = "[[Plano|meu plano]] x"
        val g = grid(text)
        assertNull(linkUnderTap(at(3), text, g, OffsetMapping.Identity))
        assertNull(linkUnderTap(at(7), text, g, OffsetMapping.Identity))
        assertEquals("meu plano", linkUnderTap(at(8), text, g, OffsetMapping.Identity)?.alias)
        assertEquals("meu plano", linkUnderTap(at(16), text, g, OffsetMapping.Identity)?.alias)
    }

    @Test
    fun linkOnALaterLine() {
        val text = "Título\nveja [[Bê]]"
        val g = grid(text)
        assertEquals("Bê", linkUnderTap(at(7, line = 1), text, g, OffsetMapping.Identity)?.target)
        assertNull(linkUnderTap(at(7, line = 0), text, g, OffsetMapping.Identity))
    }

    @Test
    fun shiftedMappingStillFindsTheRightLink() {
        // An attachment block before the text adds 3 characters to what is drawn.
        val text = "[[A]] e [[Bê]]"
        val g = grid("···$text")
        val shift = object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = offset + 3
            override fun transformedToOriginal(offset: Int) = (offset - 3).coerceAtLeast(0)
        }
        assertEquals("A", linkUnderTap(at(2 + 3), text, g, shift)?.target)
        assertEquals("Bê", linkUnderTap(at(11 + 3), text, g, shift)?.target)
        assertNull(linkUnderTap(at(6 + 3), text, g, shift))
        assertNull(linkUnderTap(at(2), text, g, shift))
    }

    @Test
    fun emptyTextFindsNothing() {
        assertNull(linkUnderTap(at(0), "", grid(""), OffsetMapping.Identity))
    }
}
