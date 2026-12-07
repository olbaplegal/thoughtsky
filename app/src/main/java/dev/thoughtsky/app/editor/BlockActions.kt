package dev.thoughtsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** Items of the blocks panel. */
enum class Block { H1, H2, H3, BULLET, NUMBERED, TASK, QUOTE, CODE, DIVIDER, LINK }

/** A block marker already at the start of a line (heading, task, list, numbered list or quote). */
private val BLOCK_MARKER = Regex("""^(?:#{1,3} |- \[[ x]] |- |\d+\. |> )""")

/**
 * Applies [block] to the cursor's line (the line where the selection starts):
 * - headings, lists, task and quote put their marker at the line start, replacing the block
 *   marker already there (`## ` over `# `, `- [ ] ` over `- `);
 * - CODE wraps the line in ```` ``` ```` lines;
 * - DIVIDER puts `---` on a new line after the current one, with a blank line above it when
 *   needed (right under text, `---` would turn that text into a heading), and the cursor on
 *   the line after it;
 * - LINK inserts `[texto](url)` at the cursor with `texto` selected; with a selection, the
 *   selection becomes the link text and `url` is selected.
 * Markers and wraps keep the selection on the same characters.
 */
fun applyBlock(value: TextFieldValue, block: Block): TextFieldValue = when (block) {
    Block.H1 -> setLineMarker(value, "# ")
    Block.H2 -> setLineMarker(value, "## ")
    Block.H3 -> setLineMarker(value, "### ")
    Block.BULLET -> setLineMarker(value, "- ")
    Block.NUMBERED -> setLineMarker(value, "1. ")
    Block.TASK -> setLineMarker(value, "- [ ] ")
    Block.QUOTE -> setLineMarker(value, "> ")
    Block.CODE -> wrapLineInCode(value)
    Block.DIVIDER -> insertDivider(value)
    Block.LINK -> insertLink(value)
}

private fun setLineMarker(value: TextFieldValue, marker: String): TextFieldValue {
    val start = lineStartOf(value.text, value.selection.min)
    val current = BLOCK_MARKER.find(value.text.substring(start))?.value.orEmpty()
    return replace(value, start, start + current.length, marker)
}

private fun wrapLineInCode(value: TextFieldValue): TextFieldValue {
    val start = lineStartOf(value.text, value.selection.min)
    val end = lineEndOf(value.text, start)
    val text = value.text.substring(0, start) + "```\n" + value.text.substring(start, end) + "\n```" +
        value.text.substring(end)
    fun shift(offset: Int) = if (offset > end) offset + 8 else offset + 4
    return TextFieldValue(text, TextRange(shift(value.selection.start), shift(value.selection.end)))
}

private fun insertDivider(value: TextFieldValue): TextFieldValue {
    val end = lineEndOf(value.text, value.selection.min)
    val head = value.text.substring(0, end)
    val gap = when {
        head.isEmpty() || head.endsWith("\n\n") -> ""
        head.endsWith('\n') -> "\n"
        else -> "\n\n"
    }
    val inserted = "$gap---\n"
    return TextFieldValue(value.text.replaceRange(end, end, inserted), TextRange(end + inserted.length))
}

private fun insertLink(value: TextFieldValue): TextFieldValue {
    val sel = value.selection
    val selected = value.text.substring(sel.min, sel.max)
    val label = selected.ifEmpty { "texto" }
    val text = value.text.replaceRange(sel.min, sel.max, "[$label](url)")
    val selection = if (selected.isEmpty()) {
        TextRange(sel.min + 1, sel.min + 1 + label.length)
    } else {
        val url = sel.min + label.length + 3
        TextRange(url, url + 3)
    }
    return TextFieldValue(text, selection)
}

internal fun lineEndOf(text: String, offset: Int) = text.indexOf('\n', offset).let { if (it == -1) text.length else it }
