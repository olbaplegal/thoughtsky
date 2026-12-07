package dev.thoughtsky.app.ui.editor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.OffsetMapping
import dev.thoughtsky.app.domain.NoteLink
import dev.thoughtsky.app.domain.linkAt

/**
 * The link whose shown part has a character under [position], or null (a tap beside a link places the
 * cursor as usual). [mapping] goes from the offsets of [text] to the ones of [layout] (attachment
 * blocks insert characters). Hidden marks (`[[`, `target|`, `]]`) never count (LINK-01 AC 5).
 */
fun linkUnderTap(position: Offset, text: String, layout: TextLayoutResult?, mapping: OffsetMapping): NoteLink? {
    if (layout == null) return null
    return linkUnderTap(position, text, TapGeometry(layout.layoutInput.text.length, layout::getOffsetForPosition, layout::getBoundingBox), mapping)
}

/** What [linkUnderTap] needs from a text layout: the drawn length, the caret nearest a point, a character's box. */
class TapGeometry(val length: Int, val offsetAt: (Offset) -> Int, val boxOf: (Int) -> Rect)

internal fun linkUnderTap(position: Offset, text: String, geometry: TapGeometry, mapping: OffsetMapping): NoteLink? {
    if (text.isEmpty()) return null
    val near = geometry.offsetAt(position)
    // The nearest caret position is next to the tapped character: on its left or on its right.
    for (candidate in listOf(near, near - 1)) {
        if (candidate !in 0 until geometry.length) continue
        if (!geometry.boxOf(candidate).contains(position)) continue
        val original = mapping.transformedToOriginal(candidate)
        if (original !in text.indices) continue
        linkAt(text, original)?.let { return it }
    }
    return null
}
