package dev.thouthsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** Wraps the selection in `**`, or inserts `****` with the cursor in the middle. */
fun toggleBold(value: TextFieldValue): TextFieldValue = wrap(value, "**")

/** Wraps the selection in `_`, or inserts `__` with the cursor in the middle. */
fun toggleItalic(value: TextFieldValue): TextFieldValue = wrap(value, "_")

/** Cycles the start of the cursor's line: nothing → `# ` → `## ` → `### ` → nothing. */
fun cycleHeading(value: TextFieldValue): TextFieldValue {
    val start = lineStartOf(value.text, value.selection.min)
    val current = HEADING_PREFIX.find(value.text.substring(start))?.value.orEmpty()
    val next = when (current) {
        "" -> "# "
        "# " -> "## "
        "## " -> "### "
        else -> ""
    }
    return replace(value, start, start + current.length, next)
}

/** Inserts `- ` at the start of the cursor's line. */
fun insertBullet(value: TextFieldValue): TextFieldValue = insertAtLineStart(value, "- ")

/** Inserts `- [ ] ` at the start of the cursor's line. */
fun insertTask(value: TextFieldValue): TextFieldValue = insertAtLineStart(value, "- [ ] ")

/** Inserts `#` at the cursor (before the selection, if any). */
fun insertTag(value: TextFieldValue): TextFieldValue = replace(value, value.selection.min, value.selection.min, "#")

/** Switches line [lineIndex] between `- [ ] ` and `- [x] `; other lines are left as they are. */
fun toggleTask(value: TextFieldValue, lineIndex: Int): TextFieldValue {
    val lines = value.text.split('\n')
    val line = lines.getOrNull(lineIndex) ?: return value
    val box = TASK.find(line)?.groups?.get(1) ?: return value
    val offset = lines.take(lineIndex).sumOf { it.length + 1 } + box.range.first
    val mark = if (box.value == "x") " " else "x"
    return value.copy(text = value.text.replaceRange(offset, offset + 1, mark))
}

private val HEADING_PREFIX = Regex("""^#{1,3} """)

internal fun lineStartOf(text: String, offset: Int) = text.lastIndexOf('\n', offset - 1) + 1

private fun wrap(value: TextFieldValue, marker: String): TextFieldValue {
    val sel = value.selection
    val text = value.text.substring(0, sel.min) + marker + value.text.substring(sel.min, sel.max) + marker +
        value.text.substring(sel.max)
    return TextFieldValue(text, TextRange(sel.min + marker.length, sel.max + marker.length))
}

private fun insertAtLineStart(value: TextFieldValue, prefix: String): TextFieldValue {
    val start = lineStartOf(value.text, value.selection.min)
    return replace(value, start, start, prefix)
}

/** Replaces [start, end) with [with], keeping the selection on the same characters. */
internal fun replace(value: TextFieldValue, start: Int, end: Int, with: String): TextFieldValue {
    val text = value.text.replaceRange(start, end, with)
    fun shift(offset: Int) = when {
        offset >= end -> offset + with.length - (end - start)
        offset > start -> start + with.length
        else -> offset
    }
    return TextFieldValue(text, TextRange(shift(value.selection.start), shift(value.selection.end)))
}
