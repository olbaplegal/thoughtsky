package dev.thouthsky.app.domain

import java.time.ZoneId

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
 * scopes restrict like the drawer. A query with nothing in it finds nothing. Matching is literal.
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
    return sortForList(notes, meta)
        .filter { it.matches(query, filter, meta, now, zone) }
        .map { SearchHit(it, meta.isLocked(it.fileName)) }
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
    val body = if (meta.isLocked(fileName) || filter == SearchFilter.TITLES) null else fold(text)
    return query.words.all { title.contains(it) || body?.contains(it) == true }
}

private fun Note.inScope(scope: SearchScope, meta: NoteMeta, now: Long, zone: ZoneId) = when (scope) {
    SearchScope.TODAY -> isToday(modifiedAt, now, zone)
    SearchScope.TASKS -> hasOpenTask(text)
    SearchScope.PINNED -> meta.isPinned(fileName)
    SearchScope.LOCKED -> meta.isLocked(fileName)
}
