package dev.thoughtsky.app.domain

import java.time.ZoneId

private const val SNIPPET_LEAD = 30
private const val MAX_SNIPPET_LENGTH = 200
private const val ELLIPSIS = "…"

/** The search chips: everything, titles only, or notes with an open task. */
enum class SearchFilter { ALL, TITLES, TASKS }

/**
 * One result. [titleRanges] mark the words in [Note.title]; [snippet] is the text shown under the
 * title (empty for a locked note) and [snippetRanges] mark the words in it.
 */
data class SearchHit(
    val note: Note,
    val locked: Boolean,
    val titleRanges: List<IntRange> = emptyList(),
    val snippet: String = "",
    val snippetRanges: List<IntRange> = emptyList(),
)

/**
 * Notes matching [query], in list order (pinned first, then newest). Every word must be in the
 * title or, unless the note is locked or [filter] is [SearchFilter.TITLES], in the text; tags and
 * scopes restrict like the drawer. Archived notes are never found. A query with nothing in it finds
 * nothing. Matching is literal.
 */
fun search(
    notes: List<Note>,
    meta: NoteMeta,
    query: SearchQuery,
    filter: SearchFilter,
    now: Long,
    zone: ZoneId,
): List<SearchHit> {
    if (query.isEmpty) return emptyList()
    return sortForList(visibleNotes(notes, meta), meta)
        .filter { it.matches(query, filter, meta, now, zone) }
        .map { it.toHit(query.words, meta.isLocked(it.fileName), filter) }
}

/** With [SearchFilter.TITLES] the body was not searched: the snippet is the normal preview. */
private fun Note.toHit(words: List<String>, locked: Boolean, filter: SearchFilter): SearchHit {
    val titleRanges = occurrences(fold(title), words)
    if (locked) return SearchHit(this, locked = true, titleRanges = titleRanges)
    if (filter == SearchFilter.TITLES) return SearchHit(this, locked = false, titleRanges = titleRanges, snippet = preview)
    val body = plainBodyOf(text)
    val foldedBody = fold(body)
    val first = words.mapNotNull { w -> foldedBody.indexOf(w).takeIf { it >= 0 } }.minOrNull()
        ?: return SearchHit(this, locked = false, titleRanges = titleRanges, snippet = preview)
    val start = snippetStart(body, first)
    val prefix = if (start > 0) ELLIPSIS else ""
    val shown = body.substring(start, minOf(body.length, start + MAX_SNIPPET_LENGTH - prefix.length))
    val ranges = occurrences(fold(shown), words).map { (it.first + prefix.length)..(it.last + prefix.length) }
    return SearchHit(this, locked = false, titleRanges = titleRanges, snippet = prefix + shown, snippetRanges = ranges)
}

/** At most [SNIPPET_LEAD] chars before [first], moved forward to the start of a word. */
private fun snippetStart(body: String, first: Int): Int {
    var start = maxOf(0, first - SNIPPET_LEAD)
    if (start == 0) return 0
    while (start < first && !body[start - 1].isWhitespace()) start++
    while (start < first && body[start].isWhitespace()) start++
    return start
}

/** Every occurrence of each of [words] in [folded], sorted, with overlapping ones merged. */
private fun occurrences(folded: String, words: List<String>): List<IntRange> {
    val found = words.flatMap { word ->
        generateSequence(folded.indexOf(word).takeIf { it >= 0 }) {
            folded.indexOf(word, it + word.length).takeIf { i -> i >= 0 }
        }
            .map { it until it + word.length }
            .toList()
    }.sortedBy { it.first }
    val merged = mutableListOf<IntRange>()
    for (range in found) {
        val last = merged.lastOrNull()
        if (last != null && range.first <= last.last) {
            merged[merged.lastIndex] = last.first..maxOf(last.last, range.last)
        } else {
            merged += range
        }
    }
    return merged
}

private fun Note.matches(
    query: SearchQuery,
    filter: SearchFilter,
    meta: NoteMeta,
    now: Long,
    zone: ZoneId,
): Boolean {
    if (filter == SearchFilter.TASKS && !hasOpenTask(text)) return false
    if (!query.tags.all { matchesTag(this, it) }) return false
    if (!query.scopes.all { inScope(it, meta, now, zone) }) return false
    val title = fold(title)
    val body = if (meta.isLocked(fileName) || filter == SearchFilter.TITLES) null else fold(withLinksShown(text))
    return query.words.all { title.contains(it) || body?.contains(it) == true }
}

private fun Note.inScope(scope: SearchScope, meta: NoteMeta, now: Long, zone: ZoneId) = when (scope) {
    SearchScope.TODAY -> isToday(modifiedAt, now, zone)
    SearchScope.TASKS -> hasOpenTask(text)
    SearchScope.PINNED -> meta.isPinned(fileName)
    SearchScope.LOCKED -> meta.isLocked(fileName)
}
