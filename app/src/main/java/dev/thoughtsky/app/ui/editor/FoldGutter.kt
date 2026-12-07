package dev.thoughtsky.app.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.thoughtsky.app.domain.FoldHeading
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons

const val FOLD_GUTTER_TAG = "editor:fold_gutter"

/** Test tag of the arrow of the heading [line]. */
fun foldArrowTag(line: String) = "editor:fold:$line"

/** The heading lines folded right now, on the gutter (for tests). */
val FoldedHeadings = SemanticsPropertyKey<Set<String>>("FoldedHeadings")
private var SemanticsPropertyReceiver.foldedHeadings by FoldedHeadings

/**
 * The column left of the text, as wide as the margin (DOBRA-01): an arrow on each heading of
 * [headings] that is shown ([hidden] holds the text folded away), ▾ when open and ▸ when folded.
 * The whole height of the heading's first row, across the column, is the arrow's tap target.
 */
@Composable
fun FoldGutter(
    width: Dp,
    layout: TextLayoutResult?,
    mapping: OffsetMapping,
    headings: List<FoldHeading>,
    folded: Set<String>,
    hidden: List<IntRange>,
    color: Color,
    describe: (line: String, folded: Boolean) -> String,
    onToggle: (FoldHeading) -> Unit,
) {
    val density = LocalDensity.current
    val height = with(density) { (layout?.size?.height ?: 0).toDp() }
    Box(Modifier.width(width).height(height).semantics { foldedHeadings = folded }.testTag(FOLD_GUTTER_TAG)) {
        if (layout == null) return@Box
        val shown = layout.layoutInput.text.length
        for (heading in headings) {
            if (hidden.any { heading.start - 1 in it }) continue
            val row = layout.getLineForOffset(mapping.originalToTransformed(heading.start).coerceIn(0, shown))
            val top = layout.getLineTop(row)
            val rowHeight = layout.getLineBottom(row) - top
            val isFolded = heading.line in folded
            Box(
                Modifier
                    .offset(y = with(density) { top.toDp() })
                    .size(width, with(density) { rowHeight.toDp() })
                    .clickable(role = Role.Button) { onToggle(heading) }
                    .semantics { contentDescription = describe(heading.line, isFolded) }
                    .testTag(foldArrowTag(heading.line)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (isFolded) ThoughtskyIcons.ChevronRight else ThoughtskyIcons.ChevronDown,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(minOf(width, 12.dp)),
                )
            }
        }
    }
}
