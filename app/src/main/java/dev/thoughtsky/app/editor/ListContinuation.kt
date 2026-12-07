package dev.thoughtsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

private val LIST_MARKER = Regex("""^- (?:\[[ x]] )?""")

/**
 * Applied to each edit of the editor. When [new] is [old] plus an Enter typed at the end of a
 * list (`- `) or task (`- [ ] `/`- [x] `) line, the next line starts with the same marker
 * (always unchecked). When that line had only the marker, the marker is removed instead and the
 * list ends. Any other edit is returned unchanged.
 */
fun continueList(old: TextFieldValue, new: TextFieldValue): TextFieldValue {
    val at = old.selection.min
    val typedEnter = old.selection.collapsed &&
        new.selection == TextRange(at + 1) &&
        new.text.length == old.text.length + 1 &&
        new.text[at] == '\n' &&
        new.text.startsWith(old.text.substring(0, at)) &&
        new.text.endsWith(old.text.substring(at))
    val atLineEnd = at == old.text.length || old.text[at] == '\n'
    if (!typedEnter || !atLineEnd) return new

    val start = lineStartOf(old.text, at)
    val line = old.text.substring(start, at)
    val marker = LIST_MARKER.find(line)?.value ?: return new

    if (line.substring(marker.length).isBlank()) {
        val text = old.text.removeRange(start, at)
        return TextFieldValue(text, TextRange(start))
    }
    val next = if (marker.length > 2) "- [ ] " else "- "
    val text = new.text.substring(0, at + 1) + next + new.text.substring(at + 1)
    return TextFieldValue(text, TextRange(at + 1 + next.length))
}
