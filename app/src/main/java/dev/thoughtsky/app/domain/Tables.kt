package dev.thoughtsky.app.domain

/** Alignment of a table column, from its delimiter cell (`:--`, `--:`, `:-:`). */
enum class TableAlign { LEFT, CENTER, RIGHT }

/**
 * A markdown (GFM) table of the text: from the start of its header line ([start]) to the end of its
 * last row ([end], exclusive, before the '\n'). The cells are as shown ([tableCellText]); every row
 * has as many cells as [header].
 */
data class MarkdownTable(
    val start: Int,
    val end: Int,
    val header: List<String>,
    val aligns: List<TableAlign>,
    val rows: List<List<String>>,
)

private val DELIMITER_CELL = Regex("""^:?-+:?$""")
private val PAIRED_MARKERS = Regex("""\*\*|__|~~|==|</?u>|`""")
private val SINGLE_MARKERS = Regex("""(?<![\w*_])[*_](?=\S)|(?<=\S)[*_](?![\w*_])""")

/**
 * The tables of [text] (TAB-01): a line with `|`, then a delimiter line with as many cells, then the
 * lines with `|` that follow, until a blank line or one without `|`. Not inside code, and never one
 * starting on the first line (the title).
 */
fun markdownTables(text: String): List<MarkdownTable> {
    val masked = maskCode(text)
    val starts = buildList {
        add(0)
        text.forEachIndexed { i, c -> if (c == '\n') add(i + 1) }
    }
    fun lineEnd(i: Int) = if (i + 1 < starts.size) starts[i + 1] - 1 else text.length
    fun line(i: Int) = text.substring(starts[i], lineEnd(i))
    fun maskedLine(i: Int) = masked.substring(starts[i], lineEnd(i))
    fun isRow(i: Int) = i < starts.size && maskedLine(i).isNotBlank() && unescapedPipes(maskedLine(i)).isNotEmpty()

    val tables = mutableListOf<MarkdownTable>()
    var i = 1
    while (i + 1 < starts.size) {
        if (!isRow(i) || !isRow(i + 1)) {
            i++
            continue
        }
        val header = cells(line(i), maskedLine(i))
        val delimiter = cells(line(i + 1), maskedLine(i + 1)).map { it.trim() }
        if (delimiter.size != header.size || delimiter.any { !DELIMITER_CELL.matches(it) }) {
            i++
            continue
        }
        var last = i + 1
        while (isRow(last + 1)) last++
        val width = header.size
        val rows = (i + 2..last).map { r ->
            val row = cells(line(r), maskedLine(r)).take(width)
            (row + List(width - row.size) { "" }).map(::tableCellText)
        }
        tables += MarkdownTable(
            start = starts[i],
            end = lineEnd(last),
            header = header.map(::tableCellText),
            aligns = delimiter.map(::alignOf),
            rows = rows,
        )
        i = last + 1
    }
    return tables
}

private fun alignOf(cell: String) = when {
    cell.startsWith(':') && cell.endsWith(':') && cell.length > 1 -> TableAlign.CENTER
    cell.endsWith(':') -> TableAlign.RIGHT
    else -> TableAlign.LEFT
}

/** Offsets of the `|` of [masked] that split cells: not escaped with `\`. */
private fun unescapedPipes(masked: String): List<Int> =
    masked.indices.filter { masked[it] == '|' && (it == 0 || masked[it - 1] != '\\') }

/** The raw cells of a row [line] (split where [masked], the same line with code blanked, has a `|`). */
private fun cells(line: String, masked: String): List<String> {
    var pipes = unescapedPipes(masked)
    var from = 0
    var to = line.length
    val first = masked.indexOfFirst { !it.isWhitespace() }
    val last = masked.indexOfLast { !it.isWhitespace() }
    // The pipes at the edges are optional and do not open a cell.
    if (pipes.firstOrNull() == first) {
        from = first + 1
        pipes = pipes.drop(1)
    }
    if (pipes.lastOrNull() == last && last >= from) {
        to = last
        pipes = pipes.dropLast(1)
    }
    val bounds = listOf(from - 1) + pipes + listOf(to)
    return bounds.zipWithNext { a, b -> line.substring(a + 1, b) }
}

/** A cell as shown: trimmed, `\|` as `|`, links as their shown part, without markdown symbols. */
fun tableCellText(raw: String): String =
    withLinksShown(raw.trim().replace("\\|", "|"))
        .replace(PAIRED_MARKERS, "")
        .replace(SINGLE_MARKERS, "")
        .trim()
