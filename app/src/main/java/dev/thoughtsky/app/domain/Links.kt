package dev.thoughtsky.app.domain

/**
 * `[[target]]` or `[[target|alias]]` not right after `!` (embed) or `\` (escape).
 * Neither part holds `[`, `]`, `|` or a line break; blank parts are rejected in [noteLinks].
 */
private val LINK = Regex("""(?<![!\\])\[\[([^\[\]|\n]*)(?:\|([^\[\]|\n]*))?]]""")

/**
 * A `[[…]]` link. [start]/[end] span from the first `[` to after the last `]`; [target] and [alias]
 * have no spaces at their ends; [shownStart]/[shownEnd] are the shown part: the alias, or else the target.
 */
data class NoteLink(
    val start: Int,
    val end: Int,
    val target: String,
    val alias: String?,
    val shownStart: Int,
    val shownEnd: Int,
)

/** Links of [text] in order, outside code spans and fenced code (LINK-01 AC 9, 11). */
fun noteLinks(text: String): List<NoteLink> =
    LINK.findAll(maskCode(text)).mapNotNull { match ->
        val targetGroup = match.groups[1]!!
        val aliasGroup = match.groups[2]
        val target = text.substring(targetGroup.range.first, targetGroup.range.last + 1)
        if (target.isBlank()) return@mapNotNull null
        val shownGroup = aliasGroup ?: targetGroup
        val raw = text.substring(shownGroup.range.first, shownGroup.range.last + 1)
        if (raw.isBlank()) return@mapNotNull null
        val shownStart = shownGroup.range.first + (raw.length - raw.trimStart().length)
        val shownEnd = shownGroup.range.last + 1 - (raw.length - raw.trimEnd().length)
        NoteLink(
            start = match.range.first,
            end = match.range.last + 1,
            target = target.trim(),
            alias = aliasGroup?.let { raw.trim() },
            shownStart = shownStart,
            shownEnd = shownEnd,
        )
    }.toList()

/**
 * The note [target] points at: `baseFileName(target)` against the file name without `.md`, ignoring
 * case. [notes] must already exclude the trash (LINK-01 AC 10).
 */
fun resolveLink(target: String, notes: List<Note>): Note? {
    val base = baseFileName(target.trim()).lowercase()
    return notes.firstOrNull { it.fileName.removeSuffix(".md").lowercase() == base }
}

/** The link whose shown part holds the character at [offset], or null. */
fun linkAt(text: String, offset: Int): NoteLink? =
    noteLinks(text).firstOrNull { offset >= it.shownStart && offset < it.shownEnd }

/** Text after [retargetLinks]; [changed] is false when no link pointed at the old name. */
data class Retargeted(val text: String, val changed: Boolean)

/**
 * Points every link whose `baseFileName(target)` is [oldBase] (ignoring case) at [newBase]: `[[newBase]]`,
 * or `[[newBase|alias]]` keeping the alias. Other links and links inside code stay as they are (LINK-03).
 */
fun retargetLinks(text: String, oldBase: String, newBase: String): Retargeted {
    val hits = noteLinks(text).filter { baseFileName(it.target).equals(oldBase, ignoreCase = true) }
    if (hits.isEmpty()) return Retargeted(text, changed = false)
    val out = StringBuilder()
    var last = 0
    for (link in hits) {
        out.append(text, last, link.start)
        out.append("[[").append(newBase)
        if (link.alias != null) out.append('|').append(link.alias)
        out.append("]]")
        last = link.end
    }
    out.append(text, last, text.length)
    return Retargeted(out.toString(), changed = true)
}

private const val MAX_LINK_SUGGESTIONS = 5

/** Note names to offer for the open `[[` that starts at [start]; [end] is the cursor. */
data class LinkSuggestions(val start: Int, val end: Int, val options: List<String>)

/**
 * Suggestions while the cursor's line has an open `[[` before the cursor (nothing but the typed name
 * between them, no `]]` after the cursor before the next `[[`), outside code. Up to five note names
 * (file name without `.md`) holding the typed text, ignoring case and accents: those that start with
 * it first, each group from the most recently modified. Nothing typed: the five most recent. [self]
 * (the open note's file name) is never offered. No option: null (LINK-02).
 */
fun linkSuggestions(text: String, cursor: Int, notes: List<Note>, self: String?): LinkSuggestions? {
    if (cursor !in 0..text.length) return null
    val masked = maskCode(text)
    val lineStart = masked.lastIndexOf('\n', cursor - 1) + 1
    val lineEnd = masked.indexOf('\n', cursor).let { if (it < 0) masked.length else it }
    val start = masked.lastIndexOf("[[", cursor - 2)
    if (start < lineStart) return null
    if (start > 0 && masked[start - 1] in "!\\") return null
    val typed = masked.substring(start + 2, cursor)
    if (typed.any { it in "[]|" }) return null
    val next = masked.indexOf("[[", cursor).let { if (it < 0 || it > lineEnd) lineEnd else it }
    // A `]]` right after the cursor (closed by "Pares automáticos") still lets it suggest
    if (masked.substring(cursor, next).removePrefix("]]").contains("]]")) return null

    val query = fold(typed.trim())
    val candidates = notes
        .filterNot { self != null && it.fileName.equals(self, ignoreCase = true) }
        .sortedByDescending { it.modifiedAt }
        .map { it.fileName.removeSuffix(".md") }
    val options = if (query.isEmpty()) {
        candidates
    } else {
        val matching = candidates.filter { fold(it).contains(query) }
        val (prefix, rest) = matching.partition { fold(it).startsWith(query) }
        prefix + rest
    }.take(MAX_LINK_SUGGESTIONS)
    return if (options.isEmpty()) null else LinkSuggestions(start, cursor, options)
}

/** Replaces the open `[[typed` with `[[name]]` (eating a `]]` right after the cursor) and puts the cursor after `]]`. */
fun completeLink(text: String, suggestions: LinkSuggestions, name: String): SuggestionEdit {
    val before = text.substring(0, suggestions.start) + "[[$name]]"
    val rest = text.substring(suggestions.end).removePrefix("]]")
    return SuggestionEdit(before + rest, before.length)
}

/**
 * The other [notes] with a link that resolves to [note], from the most recently modified, each once.
 * [notes] must already exclude the trash (LINK-04).
 */
fun backlinksOf(note: Note, notes: List<Note>): List<Note> =
    notes
        .filter { it.fileName != note.fileName }
        .filter { other -> noteLinks(other.text).any { resolveLink(it.target, notes)?.fileName == note.fileName } }
        .sortedByDescending { it.modifiedAt }

/**
 * Where [cursor] goes when [old] is replaced by [new] from outside (e.g. links rewritten by a rename).
 * The change is what lies between the common prefix and suffix: a cursor before it stays, after it
 * moves by the change in length, inside it goes to the end of the new part.
 */
fun mapCursor(old: String, new: String, cursor: Int): Int {
    val shortest = minOf(old.length, new.length)
    var prefix = 0
    while (prefix < shortest && old[prefix] == new[prefix]) prefix++
    var suffix = 0
    while (suffix < shortest - prefix && old[old.length - 1 - suffix] == new[new.length - 1 - suffix]) suffix++
    val mapped = when {
        cursor <= prefix -> cursor
        cursor >= old.length - suffix -> cursor + new.length - old.length
        else -> new.length - suffix
    }
    return mapped.coerceIn(0, new.length)
}
