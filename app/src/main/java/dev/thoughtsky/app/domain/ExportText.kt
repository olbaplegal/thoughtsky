package dev.thoughtsky.app.domain

/**
 * [text] without its `#tags` ("Manter etiquetas na exportação" off, GER-08 AC 7). Each tag goes
 * with the spaces before it (or after it, at the start of a line); a line left blank only because
 * its tags went away is dropped. Everything else, including blank lines and code, stays.
 */
fun stripTags(text: String): String {
    val ranges = tagRanges(text)
    if (ranges.isEmpty()) return text
    val out = mutableListOf<String>()
    var lineStart = 0
    for (line in text.split('\n')) {
        val lineEnd = lineStart + line.length
        val tags = ranges.filter { it.first >= lineStart && it.last < lineEnd }.map { it.first - lineStart..it.last - lineStart }
        if (tags.isEmpty()) {
            out += line
        } else {
            val stripped = removeTags(line, tags)
            if (stripped.isNotBlank()) out += stripped
        }
        lineStart = lineEnd + 1
    }
    return out.joinToString("\n")
}

private fun isSpace(c: Char) = c == ' ' || c == '\t'

private fun removeTags(line: String, tags: List<IntRange>): String {
    val remove = BooleanArray(line.length)
    for (tag in tags) {
        var first = tag.first
        while (first > 0 && isSpace(line[first - 1])) first--
        var last = tag.last
        if (first == 0) while (last + 1 < line.length && isSpace(line[last + 1])) last++
        for (i in first..last) remove[i] = true
    }
    return line.filterIndexed { i, _ -> !remove[i] }
}
