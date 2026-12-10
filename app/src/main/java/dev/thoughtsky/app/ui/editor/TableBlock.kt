package dev.thoughtsky.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.thoughtsky.app.domain.MarkdownTable
import dev.thoughtsky.app.domain.TableAlign
import dev.thoughtsky.app.editor.AttachmentLayout
import kotlin.math.roundToInt

const val TABLE_BLOCK_TAG = "table_block"

/** Table text is this many times the size of the editor text. */
const val TABLE_TEXT_SCALE = 0.9f

/** The cells drawn by a table block: the header, then each row (TAB-02, for tests and TalkBack). */
val TableCells = SemanticsPropertyKey<List<List<String>>>("TableCells")
private var SemanticsPropertyReceiver.tableCells by TableCells

/** Paddings and limits of the grid, in px; [margin] is the space above and below the grid. */
data class TableMetrics(val cellPaddingX: Float, val cellPaddingY: Float, val minColumn: Float, val border: Float, val margin: Float)

/**
 * Widths of the columns of a table whose texts are [natural] px wide (padding included), within
 * [maxWidth] (TAB-02 AC 3): all natural when they fit; else the columns narrower than an even share
 * keep their width and the others split what is left in proportion to theirs, none under [minColumn].
 */
fun columnWidths(natural: List<Float>, maxWidth: Float, minColumn: Float): List<Float> {
    if (natural.sum() <= maxWidth) return natural
    val widths = natural.toMutableList()
    var free = natural.indices.toList()
    var available = maxWidth
    while (free.isNotEmpty()) {
        val share = available / free.size
        val narrow = free.filter { natural[it] <= share }
        if (narrow.isEmpty()) {
            val total = free.sumOf { natural[it].toDouble() }.toFloat()
            free.forEach { widths[it] = maxOf(minColumn, available * natural[it] / total) }
            break
        }
        narrow.forEach { widths[it] = natural[it] }
        available -= narrow.sumOf { natural[it].toDouble() }.toFloat()
        free = free - narrow.toSet()
    }
    return widths
}

/** Where everything of a table grid goes, in px from its top left corner. */
class TableGeometry(
    val columnWidths: List<Float>,
    val rowHeights: List<Float>,
    /** Laid out text of each cell: the header first, then the rows. */
    val cells: List<List<TextLayoutResult>>,
    val aligns: List<TableAlign>,
    val metrics: TableMetrics,
) {
    val width = columnWidths.sum()
    val height = rowHeights.sum()

    /** Height reserved in the text: the grid and its margins. */
    val blockHeight = height + 2 * metrics.margin

    /** Baseline of the text of each row (the header first), in px from the top of the block (its margin included). */
    val rowBaselines: List<Float>
        get() {
            var top = metrics.margin
            return rowHeights.mapIndexed { row, h ->
                (top + metrics.cellPaddingY + (cells[row].firstOrNull()?.firstBaseline ?: 0f)).also { top += h }
            }
        }
}

/** Lays out [table] within [maxWidth] px: [style] for the cells, [headerStyle] for the header. */
fun measureTable(
    table: MarkdownTable,
    measurer: TextMeasurer,
    style: TextStyle,
    headerStyle: TextStyle,
    maxWidth: Float,
    metrics: TableMetrics,
): TableGeometry {
    val lines = listOf(table.header) + table.rows
    fun styleOf(row: Int) = if (row == 0) headerStyle else style
    val natural = table.header.indices.map { column ->
        lines.indices.maxOf { row -> measurer.measure(lines[row][column], styleOf(row)).size.width.toFloat() } + 2 * metrics.cellPaddingX
    }
    val widths = columnWidths(natural, maxWidth, metrics.minColumn)
    val cells = lines.mapIndexed { row, line ->
        line.mapIndexed { column, cell ->
            val inner = (widths[column] - 2 * metrics.cellPaddingX).roundToInt().coerceAtLeast(1)
            measurer.measure(
                cell,
                styleOf(row).copy(textAlign = table.aligns[column].textAlign()),
                constraints = Constraints.fixedWidth(inner),
            )
        }
    }
    val heights = cells.map { row -> row.maxOf { it.size.height } + 2 * metrics.cellPaddingY }
    return TableGeometry(widths, heights, cells, table.aligns, metrics)
}

private fun TableAlign.textAlign() = when (this) {
    TableAlign.LEFT -> TextAlign.Start
    TableAlign.CENTER -> TextAlign.Center
    TableAlign.RIGHT -> TextAlign.End
}

/** Default paddings and limits of the grid for the screen's density. */
@Composable
fun rememberTableMetrics(): TableMetrics = with(LocalDensity.current) {
    TableMetrics(cellPaddingX = 8.dp.toPx(), cellPaddingY = 5.dp.toPx(), minColumn = 40.dp.toPx(), border = 1.dp.toPx(), margin = 6.dp.toPx())
}

/**
 * Draws each closed table of [blocks] (TAB-02) as a grid at the top of its block's line in
 * [layout]: [tables] goes from a table's start to the table and its [TableGeometry]. Taps go
 * through to the field, which puts the cursor in the table.
 */
@Composable
fun TableOverlay(
    layout: TextLayoutResult,
    blocks: AttachmentLayout,
    tables: Map<Int, Pair<MarkdownTable, TableGeometry>>,
    border: Color,
    headerBackground: Color,
) {
    val shown = layout.layoutInput.text.length
    val density = LocalDensity.current
    blocks.lines.forEach { line ->
        val (table, geometry) = tables[line.start] ?: return@forEach
        val offset = blocks.blockOffset(line)
        if (offset > shown) return@forEach
        val top = layout.getLineTop(layout.getLineForOffset(offset)) + geometry.metrics.margin
        key(line.start) {
            Canvas(
                Modifier
                    .offset { IntOffset(0, top.roundToInt()) }
                    .size(with(density) { geometry.width.toDp() }, with(density) { geometry.height.toDp() })
                    .semantics { tableCells = listOf(table.header) + table.rows }
                    .testTag(TABLE_BLOCK_TAG),
            ) {
                drawRect(headerBackground, Offset.Zero, Size(geometry.width, geometry.rowHeights.first()))
                var y = 0f
                geometry.cells.forEachIndexed { row, cells ->
                    var x = 0f
                    cells.forEachIndexed { column, cell ->
                        drawText(cell, topLeft = Offset(x + geometry.metrics.cellPaddingX, y + geometry.metrics.cellPaddingY))
                        x += geometry.columnWidths[column]
                    }
                    y += geometry.rowHeights[row]
                }
                val stroke = geometry.metrics.border
                val half = stroke / 2
                // Rows: the top and bottom edges and a line under each row.
                var rowY = 0f
                (listOf(0f) + geometry.rowHeights).forEach { h ->
                    rowY += h
                    val lineY = rowY.coerceIn(half, geometry.height - half)
                    drawLine(border, Offset(0f, lineY), Offset(geometry.width, lineY), stroke)
                }
                var columnX = 0f
                (listOf(0f) + geometry.columnWidths).forEach { w ->
                    columnX += w
                    val lineX = columnX.coerceIn(half, geometry.width - half)
                    drawLine(border, Offset(lineX, 0f), Offset(lineX, geometry.height), stroke)
                }
            }
        }
    }
}
