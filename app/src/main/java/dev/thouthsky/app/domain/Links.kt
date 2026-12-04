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
