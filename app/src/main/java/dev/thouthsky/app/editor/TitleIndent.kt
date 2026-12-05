package dev.thouthsky.app.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** Drawn in place of the title's line break; the paragraph boundary already breaks the line. */
const val TITLE_BREAK = '​'

/** The title is this many times the size of the text (TIT-01 AC 1). */
const val TITLE_SCALE = 1.25f

/**
 * Line height of the title, in times its size: tighter than the body's (TIT-01 AC 6), or the body's
 * when that one is tighter still.
 */
const val TITLE_LINE_HEIGHT = 1.15f

/** Space below the title, in lines of the body (TIT-01 AC 3). */
const val TITLE_GAP = 0.5f

/**
 * How the title (the first line) is drawn: [fontSize], in the weight and color of the body, each of its lines [lineHeight] tall
 * with the text at the top, so the last [gap] of the line is the space down to the body.
 */
data class TitleLook(val fontSize: TextUnit, val lineHeight: TextUnit, val gap: TextUnit) {
    companion object {
        /** The look for a body of [fontSize] sp with lines [lineHeight] times as tall. */
        fun of(fontSize: Int, lineHeight: Float): TitleLook {
            val gap = fontSize * lineHeight * TITLE_GAP
            val titleSize = fontSize * TITLE_SCALE
            return TitleLook(titleSize.sp, (titleSize * minOf(lineHeight, TITLE_LINE_HEIGHT) + gap).sp, gap.sp)
        }
    }
}

/**
 * Indents only the first line of the note's first paragraph (the title) by [indent], leaving room
 * for the title icon; every other line, and the wrapped rest of the title, starts at the left edge.
 *
 * The title becomes its own paragraph. On Android a paragraph that ends with '\n', or one that
 * starts with it, gets an extra empty line, so the title's '\n' is drawn as [TITLE_BREAK]
 * (zero width, same length: the offset mapping stays the identity). When nothing follows the
 * title's '\n' (Enter just typed after the title), it stays a real line break, so the cursor is
 * drawn on the new line right below the title.
 *
 * With [look], the title line is also larger (before the other spans, so the size of a
 * `#` heading wins) and its paragraph gets the line height of [look], text at the top.
 */
fun withTitleIndent(text: AnnotatedString, indent: TextUnit, look: TitleLook? = null): AnnotatedString {
    if (text.isEmpty()) return text
    val newline = text.text.indexOf('\n')
    val end = if (newline < 0) text.length else newline + 1
    val shown = if (newline < 0 || newline == text.length - 1) text.text else text.text.replaceRange(newline, newline + 1, TITLE_BREAK.toString())
    return AnnotatedString(
        shown,
        spanStyles = if (look == null) text.spanStyles else
            listOf(AnnotatedString.Range(SpanStyle(fontSize = look.fontSize), 0, if (newline < 0) text.length else newline)) +
                text.spanStyles,
        paragraphStyles = text.paragraphStyles + AnnotatedString.Range(titleParagraph(indent, look), 0, end),
    )
}

private fun titleParagraph(indent: TextUnit, look: TitleLook?): ParagraphStyle {
    val textIndent = TextIndent(firstLine = indent, restLine = 0.sp)
    if (look == null) return ParagraphStyle(textIndent = textIndent)
    return ParagraphStyle(
        textIndent = textIndent,
        lineHeight = look.lineHeight,
        // The text at the top of the line: the extra height is the gap below it, kept on the last line.
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Top, LineHeightStyle.Trim.None),
    )
}

/** [inner] (the markdown highlight) plus [withTitleIndent] with [look]; same text length, identity mapping. */
class TitleIndentTransformation(
    private val inner: VisualTransformation,
    private val indent: TextUnit,
    private val look: TitleLook? = null,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val styled = inner.filter(text)
        return TransformedText(withTitleIndent(styled.text, indent, look), OffsetMapping.Identity)
    }

    override fun equals(other: Any?) =
        other is TitleIndentTransformation && other.inner == inner && other.indent == indent && other.look == look
    override fun hashCode() = (31 * inner.hashCode() + indent.hashCode()) * 31 + look.hashCode()
}
