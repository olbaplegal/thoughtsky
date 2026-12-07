package dev.thoughtsky.app.ui.editor

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified

/**
 * Where a glyph of a font size sits: its top is [ascent] above the baseline, and it is [height] tall;
 * the middle of its lowercase letters (half the x-height) is [xMiddle] above the baseline. In px.
 */
data class GlyphBox(val ascent: Float, val height: Float, val xMiddle: Float = ascent / 2)

/** Font sizes under this are hidden markdown symbols (see `hiddenSyntax`), not text. */
private const val SMALLEST_TEXT_SP = 1f

/**
 * The font size at [offset] of the text of [layout]: the one of the character before it on its line
 * (or the one at it, at the start of a line), from the last span that sets a size there; else the
 * size of the field's style.
 */
fun fontSizeAt(layout: TextLayoutResult, offset: Int): TextUnit {
    val text = layout.layoutInput.text
    val lineStart = layout.getLineStart(layout.getLineForOffset(offset))
    val at = if (offset > lineStart) offset - 1 else offset
    val span = text.spanStyles.lastOrNull { range ->
        val size = range.item.fontSize
        at >= range.start && at < range.end && size.isSpecified && size.value >= SMALLEST_TEXT_SP
    }
    return span?.item?.fontSize ?: layout.layoutInput.style.fontSize
}

/**
 * The cursor at [offset] (drawn text) of [layout] (TIT-04): at the offset's x, as tall as the font
 * there ([glyph] of its size, set on the line's baseline), [width] px wide, not the whole line (the
 * title's line also holds the gap down to the body).
 */
fun cursorRect(layout: TextLayoutResult, offset: Int, width: Float, glyph: (TextUnit) -> GlyphBox): Rect {
    val at = offset.coerceIn(0, layout.layoutInput.text.length)
    val line = layout.getLineForOffset(at)
    val box = glyph(fontSizeAt(layout, at))
    val baseline = layout.getLineBaseline(line)
    val x = layout.getCursorRect(at).left.coerceAtLeast(width / 2)
    val top = (baseline - box.ascent).coerceAtLeast(layout.getLineTop(line))
    return Rect(x - width / 2, top, x + width / 2, top + box.height)
}
