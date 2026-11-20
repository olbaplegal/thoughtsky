package dev.thouthsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import dev.thouthsky.app.domain.AddTagsAt

/** Wraps the selection in `**`, or inserts `****` with the cursor in the middle. */
fun toggleBold(value: TextFieldValue): TextFieldValue = applyStyle(value, Style.BOLD)

/** Wraps the selection in `_`, or inserts `__` with the cursor in the middle. */
fun toggleItalic(value: TextFieldValue): TextFieldValue = applyStyle(value, Style.ITALIC)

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

/**
 * The # button with "Adicionar tags em" (GER-09 AC 9): [AddTagsAt.CURSOR] as [insertTag];
 * [AddTagsAt.START] a new line with `#` right after the title (the first non-blank line);
 * [AddTagsAt.END] `#` on a new last line. The cursor goes right after the `#`. A note without a
 * title gets the `#` at its start.
 */
fun insertTagAt(value: TextFieldValue, mode: AddTagsAt): TextFieldValue {
    val text = value.text
    if (mode == AddTagsAt.CURSOR) return insertTag(value)
    if (text.isBlank()) return TextFieldValue("#$text", TextRange(1))
    val (at, insert) = when (mode) {
        AddTagsAt.START -> {
            val titleStart = text.indexOfFirst { !it.isWhitespace() }.let { lineStartOf(text, it) }
            val titleEnd = text.indexOf('\n', titleStart).let { if (it < 0) text.length else it }
            titleEnd to "\n#"
        }
        else -> text.length to (if (text.endsWith('\n')) "#" else "\n#")
    }
    return TextFieldValue(text.replaceRange(at, at, insert), TextRange(at + insert.length))
}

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
