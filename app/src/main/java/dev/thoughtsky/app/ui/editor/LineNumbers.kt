package dev.thoughtsky.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

const val LINE_NUMBERS_TAG = "line_numbers"

/** The numbers are this many times the size of the text (LIN-01 AC 3). */
const val LINE_NUMBER_SCALE = 0.7f

/** Space between the numbers and the text. */
val LINE_NUMBER_PADDING: Dp = 8.dp

/** Start offset of each line of [text] (split at '\n'): line 1 starts at 0. */
fun lineStarts(text: String): List<Int> = buildList {
    add(0)
    text.forEachIndexed { i, c -> if (c == '\n') add(i + 1) }
}

/**
 * The baseline, in [layout], of each line of the body of [text] (every line but the first, the
 * title, LIN-01 AC 4); [mapping] goes from the text to the drawn text.
 */
fun lineBaselines(text: String, layout: TextLayoutResult, mapping: OffsetMapping): List<Float> {
    val shown = layout.layoutInput.text.length
    return lineStarts(text).drop(1).map { start ->
        layout.getLineBaseline(layout.getLineForOffset(mapping.originalToTransformed(start).coerceIn(0, shown)))
    }
}

/** Whether the body line ([index] from 0) starting at [start] is folded away: its line break is in [hidden] (DOBRA-01). */
private fun isHiddenLine(start: Int, hidden: List<IntRange>) = hidden.any { start - 1 in it }

/** Baselines (in px, from the top of the column) of the numbers drawn, in order: 1, 2, 3… (the body's lines). */
val LineNumberBaselines = SemanticsPropertyKey<List<Float>>("LineNumberBaselines")
private var SemanticsPropertyReceiver.lineNumberBaselines by LineNumberBaselines

/**
 * The column of line numbers left of the editor (LIN-01): one number per line of the body of [text]
 * (the title has none; the body's first line is 1), not per wrapped row, on the baseline of the line's first row in [layout], right-aligned, in [color] at
 * [fontSize]. As wide as the largest number.
 */
@Composable
fun LineNumbers(
    text: String,
    layout: TextLayoutResult?,
    mapping: OffsetMapping,
    fontSize: TextUnit,
    color: Color,
    /** Text folded away (DOBRA-01): its lines get no number; the others keep theirs. */
    hidden: List<IntRange> = emptyList(),
) {
    val measurer = rememberTextMeasurer()
    val style = TextStyle(fontSize = fontSize, fontFamily = FontFamily.Monospace, color = color)
    val count = lineStarts(text).size - 1
    val digitsWidth = remember(count, fontSize) { measurer.measure("0".repeat(maxOf(count, 1).toString().length), style).size.width }
    val numbers = remember(count, fontSize, color) { (1..count).map { measurer.measure(it.toString(), style) } }
    val shownLines = lineStarts(text).drop(1).map { !isHiddenLine(it, hidden) }
    val baselines = if (layout == null) emptyList() else lineBaselines(text, layout, mapping).filterIndexed { i, _ -> shownLines[i] }
    val numberOf = shownLines.indices.filter { shownLines[it] }
    val density = LocalDensity.current
    val width = with(density) { digitsWidth.toDp() } + LINE_NUMBER_PADDING
    val height = with(density) { (layout?.size?.height ?: 0).toDp() }
    Canvas(
        Modifier
            .width(width)
            .height(height)
            .semantics { lineNumberBaselines = baselines }
            .testTag(LINE_NUMBERS_TAG),
    ) {
        baselines.forEachIndexed { i, baseline ->
            val number = numbers[numberOf[i]]
            drawText(number, topLeft = Offset(digitsWidth - number.size.width.toFloat(), baseline - number.firstBaseline))
        }
    }
}
