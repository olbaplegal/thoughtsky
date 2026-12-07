package dev.thoughtsky.app.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/** Drawn in place of the line break that ends a folded heading (DOBRA-01 AC 2). */
const val FOLD_MARK = '…'

private const val ZWSP = '​'

/**
 * [inner] with each of [ranges] (from [dev.thoughtsky.app.domain.foldedRanges]) hidden: its first
 * character, the heading's line break, is drawn as [FOLD_MARK] in [markColor]; the rest is drawn
 * invisible and tiny, its line breaks as zero-width characters, so it takes no line of its own.
 * Same length: the mapping is the one of [inner]. Nothing in [ranges] may be drawn as a block
 * (attachments and tables there are left out of the blocks).
 */
data class FoldTransformation(
    private val inner: VisualTransformation,
    private val ranges: List<IntRange>,
    private val markColor: Color,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val styled = inner.filter(text)
        if (ranges.isEmpty()) return styled
        val mapping = styled.offsetMapping
        val source = styled.text
        val shown = StringBuilder(source.text)
        val spans = source.spanStyles.toMutableList()
        for (range in ranges) {
            val first = mapping.originalToTransformed(range.first)
            val end = mapping.originalToTransformed(range.last + 1)
            if (first >= shown.length) continue
            shown.setCharAt(first, FOLD_MARK)
            spans += AnnotatedString.Range(SpanStyle(color = markColor), first, first + 1)
            for (i in first + 1 until end) if (shown[i] == '\n') shown.setCharAt(i, ZWSP)
            if (end > first + 1) spans += AnnotatedString.Range(hiddenSyntax, first + 1, end)
        }
        return TransformedText(AnnotatedString(shown.toString(), spans, source.paragraphStyles), mapping)
    }
}
