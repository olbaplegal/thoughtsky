package dev.thoughtsky.app.ui.attachments

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.IntOffset
import dev.thoughtsky.app.domain.AttachmentLine
import dev.thoughtsky.app.editor.AttachmentLayout
import kotlin.math.roundToInt

/** An attachment line of the note with the kind of its file. */
data class AttachmentEntry(val line: AttachmentLine, val kind: AttachmentKind) {
    val name: String get() = line.path.substringAfterLast('/')
}

/**
 * Draws an [AttachmentBlock] over the room each attachment line reserves in the text field
 * ([AttachmentLayout]): the line itself, or the paragraph inserted below it while the cursor is on it.
 * [layout] is the field's layout; [entries] go by the start of their line.
 */
@Composable
fun AttachmentOverlay(
    layout: TextLayoutResult,
    blocks: AttachmentLayout,
    entries: Map<Int, AttachmentEntry>,
    bitmap: suspend (entry: AttachmentEntry, targetWidthPx: Int) -> ImageBitmap?,
    onOpen: (AttachmentEntry) -> Unit,
    onRemove: ((AttachmentEntry) -> Unit)?,
) {
    val shown = layout.layoutInput.text.length
    val width = with(LocalDensity.current) { layout.size.width.toDp() }
    blocks.lines.forEach { line ->
        val entry = entries[line.start] ?: return@forEach
        val offset = blocks.blockOffset(line)
        if (offset > shown) return@forEach
        val top = layout.getLineTop(layout.getLineForOffset(offset))
        key(line.start, entry.line.path) {
            Box(Modifier.offset { IntOffset(0, top.roundToInt()) }.width(width)) {
                AttachmentBlock(
                    kind = entry.kind,
                    name = entry.name,
                    bitmap = { bitmap(entry, it) },
                    onOpen = { onOpen(entry) },
                    onRemove = onRemove?.let { remove -> { remove(entry) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
