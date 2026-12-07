package dev.thoughtsky.app.domain

private const val MAX_PREVIEW_LENGTH = 200
private val LINE_MARKER = Regex("""^(?:#{1,6} |> |- \[[ xX]] |- )""")
private val INLINE_MARKER = Regex("""\*\*|[*_`]""")
private val IMAGE_LINK = Regex("""!\[[^\]]*]\([^)\s]+\)""")
private val FILE_LINK = Regex("""\[([^\]]*)]\($ATTACHMENTS_DIR/[^)\s]+\)""")
private val RULE_LINE = Regex("""^([-*_])(?: *\1){2,}$""")

/** Text after the title, without empty lines, divider lines or markdown markers, joined by spaces (max 200 chars). */
fun previewOf(text: String): String = plainBodyOf(text).take(MAX_PREVIEW_LENGTH)

/** Like [previewOf], without the length limit. Links show only their shown part (LINK-05). */
fun plainBodyOf(text: String): String = markedBody(text).filterNot { it == LINK_OPEN || it == LINK_CLOSE }

/** The preview ([previewOf]) and the positions of the links' shown parts in it, to paint them. */
data class PreviewText(val text: String, val links: List<IntRange>)

/** [previewOf] plus the ranges of the links in it; a range cut by the 200-char limit is truncated. */
fun previewParts(text: String): PreviewText {
    val out = StringBuilder()
    val links = mutableListOf<IntRange>()
    var open = -1
    for (c in markedBody(text)) {
        when (c) {
            LINK_OPEN -> open = out.length
            LINK_CLOSE -> {
                if (open >= 0 && out.length > open) links += open until out.length
                open = -1
            }
            else -> out.append(c)
        }
    }
    val shown = out.take(MAX_PREVIEW_LENGTH).toString()
    val clipped = links.filter { it.first < shown.length }.map { it.first..minOf(it.last, shown.length - 1) }
    return PreviewText(shown, clipped)
}

/** [text] with every `[[…]]` link replaced by its shown part (alias or target), as the search sees it. */
fun withLinksShown(text: String): String = replaceLinks(text, mark = false)

/** Private-use characters around each link's shown part while the body is cleaned. */
private const val LINK_OPEN = '\uE000'
private const val LINK_CLOSE = '\uE001'

private fun replaceLinks(text: String, mark: Boolean): String {
    val links = noteLinks(text)
    if (links.isEmpty()) return text
    val out = StringBuilder()
    var last = 0
    for (link in links) {
        out.append(text, last, link.start)
        if (mark) out.append(LINK_OPEN)
        out.append(text, link.shownStart, link.shownEnd)
        if (mark) out.append(LINK_CLOSE)
        last = link.end
    }
    return out.append(text, last, text.length).toString()
}

/** The body as [plainBodyOf] builds it, with [LINK_OPEN]/[LINK_CLOSE] around each link's shown part. */
private fun markedBody(text: String): String {
    val clean = text.filterNot { it == LINK_OPEN || it == LINK_CLOSE }
    val lines = replaceLinks(clean, mark = true).lines().dropWhile { it.isBlank() }.drop(1)
    return lines
        .filterNot { RULE_LINE.matches(it.trim()) }
        .map { it.replace(IMAGE_LINK, "").replace(FILE_LINK, "$1") }
        .map { it.trim().replace(LINE_MARKER, "").replace(INLINE_MARKER, "").trim() }
        .filter { it.any { c -> c != LINK_OPEN && c != LINK_CLOSE } }
        .joinToString(" ")
}
