package dev.thoughtsky.app.domain

private const val WORDS_PER_MINUTE = 200
private val WORD = Regex("""[\p{L}\p{N}]+""")

/** Numbers of the note-info panel. */
data class NoteStats(
    val words: Int,
    val characters: Int,
    val paragraphs: Int,
    /** Words ÷ 200, rounded up (0 with no words). */
    val readingMinutes: Int,
)

/**
 * Statistics of [text] over its [plainTextOf] without tags (`#trabalho` is not a word) and without
 * the task marks: words are runs of letters or digits; characters exclude line breaks and the
 * indentation; paragraphs are the lines with text.
 */
fun noteStats(text: String): NoteStats {
    val lines = plainTextOf(withoutTags(text)).lines()
        .map { it.trim().removePrefix(OPEN_TASK_MARK).removePrefix(DONE_TASK_MARK).trim() }
        .filter { it.isNotEmpty() }
    val words = lines.sumOf { WORD.findAll(it).count() }
    return NoteStats(
        words = words,
        characters = lines.sumOf { it.length },
        paragraphs = lines.size,
        readingMinutes = (words + WORDS_PER_MINUTE - 1) / WORDS_PER_MINUTE,
    )
}

/** [text] without its tags (outside code, see [tagRanges]), each with the space before it. */
private fun withoutTags(text: String): String {
    val out = StringBuilder(text)
    for (range in tagRanges(text).asReversed()) {
        val start = if (range.first > 0 && out[range.first - 1].let { it == ' ' || it == '\t' }) range.first - 1 else range.first
        out.delete(start, range.last + 1)
    }
    return out.toString()
}
