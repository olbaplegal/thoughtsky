package dev.thoughtsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import dev.thoughtsky.app.domain.AttachmentLine

/**
 * Puts [markdown] (an attachment link) on a line of its own: the cursor's line when it is empty,
 * otherwise a new line right below it. The cursor goes to the start of the line after the link,
 * which is created when the link is the last line.
 */
fun insertAttachmentLink(value: TextFieldValue, markdown: String): TextFieldValue {
    val text = value.text
    val cursor = value.selection.max.coerceIn(0, text.length)
    val lineStart = lineStartOf(text, cursor)
    val lineEnd = lineEndOf(text, cursor)
    val head: String
    val tail: String
    if (lineStart == lineEnd) {
        head = text.substring(0, lineStart) + markdown
        tail = text.substring(lineEnd)
    } else {
        head = text.substring(0, lineEnd) + "\n" + markdown
        tail = text.substring(lineEnd)
    }
    // The line after the link: its break is already in [tail], or it is created.
    val newText = if (tail.isEmpty()) "$head\n" else head + tail
    return TextFieldValue(newText, TextRange(head.length + 1))
}

/** Deletes the line of [line] and the line break that goes with it (the one before it, for the last line). */
fun removeAttachmentLine(value: TextFieldValue, line: AttachmentLine): TextFieldValue {
    val text = value.text
    return if (line.end < text.length) {
        replace(value, line.start, line.end + 1, "")
    } else {
        replace(value, maxOf(line.start - 1, 0), line.end, "")
    }
}
