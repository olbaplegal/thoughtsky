package dev.thoughtsky.app.domain

/** A `#` heading of the body (never the title line) that hides something when folded (DOBRA-01). */
data class FoldHeading(
    /** Offset where the heading line starts. */
    val start: Int,
    /** Offset of the end of the heading line (its '\n'). */
    val end: Int,
    /** Number of `#`. */
    val level: Int,
    /** The whole heading line: what is kept to remember the fold. */
    val line: String,
    /** End of the section: the '\n' before the next heading of the same or a higher level, or the end of the text. */
    val sectionEnd: Int,
) {
    /** What folding it hides: from the end of its line to the end of the section. */
    val hidden: IntRange get() = end until sectionEnd
}

private val HEADING = Regex("""(?m)^(#{1,6}) +\S.*$""")

/**
 * The foldable headings of [text], in order: `#` to `######` lines of the body (outside code) with
 * something under them before the next heading of the same or a higher level (DOBRA-01 AC 1).
 */
fun foldHeadings(text: String): List<FoldHeading> {
    val titleEnd = text.indexOf('\n').let { if (it < 0) return emptyList() else it }
    val found = HEADING.findAll(maskHeadingCode(text)).filter { it.range.first > titleEnd }.toList()
    return found.mapIndexedNotNull { i, m ->
        val level = m.groupValues[1].length
        val end = m.range.last + 1
        val next = found.drop(i + 1).firstOrNull { it.groupValues[1].length <= level }
        val sectionEnd = next?.range?.first?.minus(1) ?: text.length
        if (sectionEnd <= end) null else FoldHeading(m.range.first, end, level, text.substring(m.range.first, end), sectionEnd)
    }
}

/**
 * The ranges [folded] (heading lines) hide in [text], in order and without overlaps: a section inside
 * another folded one is already hidden by it (DOBRA-01 AC 2).
 */
fun foldedRanges(text: String, folded: Set<String>): List<IntRange> {
    if (folded.isEmpty()) return emptyList()
    val ranges = mutableListOf<IntRange>()
    for (heading in foldHeadings(text)) {
        if (heading.line !in folded) continue
        if (ranges.lastOrNull()?.let { heading.start <= it.last } == true) continue
        ranges += heading.hidden
    }
    return ranges
}

/**
 * [folded] without the sections a cursor from [min] to [max] would be inside (after the end of the
 * heading line, up to the end of the section): the cursor never stays in hidden text (DOBRA-01 AC 4).
 */
fun unfoldedAround(text: String, folded: Set<String>, min: Int, max: Int): Set<String> {
    if (folded.isEmpty()) return folded
    val touched = foldHeadings(text).filter { it.line in folded }
        .filter { h -> (h.end + 1..h.sectionEnd).let { min in it || max in it || (min < h.end + 1 && max > h.sectionEnd) } }
        .map { it.line }
    return if (touched.isEmpty()) folded else folded - touched.toSet()
}

/** [text] with fenced code blanked (same offsets and line breaks), so a `#` line inside code is no heading. */
private fun maskHeadingCode(text: String): String {
    val out = StringBuilder(text)
    var inFence = false
    var lineStart = 0
    while (lineStart <= text.length) {
        val lineEnd = text.indexOf('\n', lineStart).let { if (it < 0) text.length else it }
        val fence = text.startsWith("```", lineStart)
        if (inFence || fence) for (i in lineStart until lineEnd) out.setCharAt(i, ' ')
        if (fence) inFence = !inFence
        lineStart = lineEnd + 1
    }
    return out.toString()
}
