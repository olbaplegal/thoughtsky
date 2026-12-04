package dev.thouthsky.app.domain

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
