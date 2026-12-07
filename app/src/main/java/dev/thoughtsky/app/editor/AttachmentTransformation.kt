package dev.thoughtsky.app.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

/** Characters inserted below an attachment line under the cursor: they hold the block's height. */
const val ATTACHMENT_INSERT_LENGTH = 2

private const val ZWSP = '​'

/**
 * Reserves the height of the attachment blocks drawn over the text. [blocks] goes from the start of
 * an attachment line (never the title) to the block's height in sp. A block that spans several lines
 * (a table, TAB-02) has its end in [ends]; while closed, its inner line breaks are drawn as ZWSP, so
 * the whole block is a single line of the reserved height.
 *
 * - A line away from [cursor] keeps its text, drawn with [hiddenSyntax], in a paragraph of the block's
 *   height. The mapping stays the identity.
 * - A line touched by [cursor] keeps its text visible; two characters are inserted after its end,
 *   forming a paragraph of the block's height below it. Offsets after the line end move by 2.
 *
 * Each block paragraph is its own paragraph. On Android a paragraph that ends or starts with '\n'
 * gets an extra empty line, so the line breaks at the edges of a block paragraph are drawn as a
 * zero-width character (same length), as the title's break is (see [withTitleIndent]).
 *
 * SPEC_DEVIATION: the design inserts `"\n" + ZWSP`; this inserts two ZWSP and draws the line's own
 * '\n' as ZWSP. Reason: a paragraph next to a '\n' gets an extra empty line on Android, which would
 * double the reserved height. The length and the mapping are the ones of the design.
 */
class AttachmentTransformation(
    private val inner: VisualTransformation,
    private val blocks: Map<Int, Float>,
    private val cursor: TextRange?,
    private val ends: Map<Int, Int> = emptyMap(),
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val styled = inner.filter(text)
        val layout = AttachmentLayout.of(text.text, blocks, cursor, ends)
        if (layout.lines.isEmpty()) return styled
        val raw = text.text
        val source = styled.text
        val mapping = layout.mapping
        val shown = StringBuilder(source.text)
        val breaks = mutableSetOf<Int>() // original offsets of '\n' drawn as ZWSP
        val spans = source.spanStyles.map(layout::moved).toMutableList()
        val paragraphs = source.paragraphStyles.map(layout::moved).toMutableList()
        for (line in layout.lines) {
            val style = blockStyle(line.heightSp)
            if (line.start > 0 && raw[line.start - 1] == '\n' && !line.open) breaks += line.start - 1
            if (line.end < raw.length) breaks += line.end
            if (line.open) {
                val at = mapping.originalToTransformed(line.end)
                paragraphs += AnnotatedString.Range(style, at + 1, at + ATTACHMENT_INSERT_LENGTH + if (line.end < raw.length) 1 else 0)
            } else {
                (line.start until line.end).filterTo(breaks) { raw[it] == '\n' }
                val start = mapping.originalToTransformed(line.start)
                val end = mapping.originalToTransformed(line.end) + if (line.end < raw.length) 1 else 0
                spans += AnnotatedString.Range(hiddenSyntax, start, end)
                paragraphs += AnnotatedString.Range(style, start, end)
            }
        }
        breaks.forEach { if (shown[it] == '\n') shown.setCharAt(it, ZWSP) }
        // Insert from the last line up, so earlier offsets stay valid.
        layout.lines.filter { it.open }.sortedByDescending { it.end }.forEach { line ->
            shown.insert(line.end, "$ZWSP$ZWSP")
        }
        return TransformedText(AnnotatedString(shown.toString(), spans, paragraphs.sortedBy { it.start }), mapping)
    }

    override fun equals(other: Any?) =
        other is AttachmentTransformation && other.inner == inner && other.blocks == blocks && other.cursor == cursor &&
            other.ends == ends

    override fun hashCode() = ((31 * inner.hashCode() + blocks.hashCode()) * 31 + cursor.hashCode()) * 31 + ends.hashCode()
}

private fun blockStyle(heightSp: Float) = ParagraphStyle(
    lineHeight = heightSp.sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/**
 * Where the attachment blocks of a text go: its lines (with the ones under the cursor "open") and
 * the offset mapping of [AttachmentTransformation].
 */
class AttachmentLayout private constructor(val lines: List<Line>) {

    /** An attachment line [start, end) of the original text; [open] when the cursor touches it. */
    data class Line(val start: Int, val end: Int, val heightSp: Float, val open: Boolean)

    /** Original line ends after which two characters are inserted. */
    private val insertions = lines.filter { it.open }.map { it.end }.sorted()

    val mapping: OffsetMapping = object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = offset + ATTACHMENT_INSERT_LENGTH * insertions.count { it < offset }

        override fun transformedToOriginal(offset: Int): Int {
            var shift = 0
            for (point in insertions) {
                if (offset <= point + shift) return offset - shift
                if (offset <= point + shift + ATTACHMENT_INSERT_LENGTH) return point
                shift += ATTACHMENT_INSERT_LENGTH
            }
            return offset - shift
        }
    }

    /** [range] of the original text over the same characters of the transformed one. */
    internal fun <T> moved(range: AnnotatedString.Range<T>): AnnotatedString.Range<T> {
        if (insertions.isEmpty()) return range
        val end = mapping.originalToTransformed(range.end)
        val start = range.start + ATTACHMENT_INSERT_LENGTH * insertions.count { it <= range.start }
        return range.copy(start = minOf(start, end), end = end)
    }

    /** Transformed offset of the character that holds the block of [line]; its layout line is the block's. */
    fun blockOffset(line: Line): Int =
        if (line.open) mapping.originalToTransformed(line.end) + 1 else line.start

    companion object {
        /**
         * The [blocks] (line start → height in sp) that start a line of [text] after the first one. A
         * block ends at the end of its line, or at its entry in [ends] (a block of several lines).
         */
        fun of(text: String, blocks: Map<Int, Float>, cursor: TextRange?, ends: Map<Int, Int> = emptyMap()): AttachmentLayout {
            val lines = blocks.entries
                .filter { (start, _) -> start in 1..text.length && text[start - 1] == '\n' }
                .sortedBy { it.key }
                .map { (start, height) ->
                    val end = ends[start]?.coerceIn(start, text.length) ?: text.indexOf('\n', start).let { if (it < 0) text.length else it }
                    val open = cursor != null && cursor.min <= end && cursor.max >= start
                    Line(start, end, height, open)
                }
            return AttachmentLayout(lines)
        }
    }
}
