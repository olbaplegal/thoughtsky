package dev.thoughtsky.app.domain

/** Options for the `#`/`@` term at [start] until [end] (exclusive) of the search text. */
data class Suggestions(val start: Int, val end: Int, val options: List<String>)

/** Text and cursor after applying a suggestion. */
data class SuggestionEdit(val text: String, val cursor: Int)

/**
 * Suggestions for the whitespace-delimited term around [cursor], or null when it does not start
 * with `#` or `@` (or the cursor is before the symbol). With `#`: the [tags] (full paths) that start
 * with what was typed before the cursor, alphabetically, as `#path`. With `@`: the four shortcuts
 * that start with it. Comparison ignores case and accents.
 */
fun suggestionsAt(text: String, cursor: Int, tags: List<String>): Suggestions? {
    if (cursor !in 0..text.length) return null
    var start = cursor
    while (start > 0 && !text[start - 1].isWhitespace()) start--
    var end = cursor
    while (end < text.length && !text[end].isWhitespace()) end++
    if (cursor == start) return null
    val typed = fold(text.substring(start, cursor))
    val options = when (typed[0]) {
        '#' -> tags.sortedBy { it.lowercase() }.map { "#$it" }
        '@' -> SCOPE_SHORTCUTS.keys.toList()
        else -> return null
    }.filter { fold(it).startsWith(typed) }
    return Suggestions(start, end, options)
}

/** Replaces the term with [option] followed by one space and puts the cursor after that space. */
fun Suggestions.complete(text: String, option: String): SuggestionEdit {
    val rest = text.substring(end)
    val spaced = if (rest.firstOrNull()?.isWhitespace() == true) option else "$option "
    val before = text.substring(0, start) + spaced
    val cursor = if (spaced == option) before.length + 1 else before.length
    return SuggestionEdit(before + rest, cursor)
}
