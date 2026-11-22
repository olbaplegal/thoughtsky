package dev.thouthsky.app.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** Drawn in place of the title's line break; the paragraph boundary already breaks the line. */
const val TITLE_BREAK = '​'

/**
 * Indents only the first line of the note's first paragraph (the title) by [indent], leaving room
 * for the title icon; every other line, and the wrapped rest of the title, starts at the left edge.
 *
 * The title becomes its own paragraph. On Android a paragraph that ends with '\n', or one that
 * starts with it, gets an extra empty line, so the title's '\n' is drawn as [TITLE_BREAK]
 * (zero width, same length: the offset mapping stays the identity). When nothing follows the
 * title's '\n' (Enter just typed after the title), it stays a real line break, so the cursor is
 * drawn on the new line right below the title.
 */
fun withTitleIndent(text: AnnotatedString, indent: TextUnit): AnnotatedString {
    if (text.isEmpty()) return text
    val newline = text.text.indexOf('\n')
    val end = if (newline < 0) text.length else newline + 1
    val shown = if (newline < 0 || newline == text.length - 1) text.text else text.text.replaceRange(newline, newline + 1, TITLE_BREAK.toString())
    return AnnotatedString(
        shown,
        spanStyles = text.spanStyles,
        paragraphStyles = text.paragraphStyles +
            AnnotatedString.Range(ParagraphStyle(textIndent = TextIndent(firstLine = indent, restLine = 0.sp)), 0, end),
    )
}

/** [inner] (the markdown highlight) plus [withTitleIndent]; same text length, identity mapping. */
class TitleIndentTransformation(private val inner: VisualTransformation, private val indent: TextUnit) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val styled = inner.filter(text)
        return TransformedText(withTitleIndent(styled.text, indent), OffsetMapping.Identity)
    }

    override fun equals(other: Any?) = other is TitleIndentTransformation && other.inner == inner && other.indent == indent
    override fun hashCode() = 31 * inner.hashCode() + indent.hashCode()
}
