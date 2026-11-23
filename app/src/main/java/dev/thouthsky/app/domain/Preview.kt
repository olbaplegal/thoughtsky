package dev.thouthsky.app.domain

private const val MAX_PREVIEW_LENGTH = 200
private val LINE_MARKER = Regex("""^(?:#{1,6} |> |- \[[ xX]] |- )""")
private val INLINE_MARKER = Regex("""\*\*|[*_`]""")
private val IMAGE_LINK = Regex("""!\[[^\]]*]\([^)\s]+\)""")
private val FILE_LINK = Regex("""\[([^\]]*)]\($ATTACHMENTS_DIR/[^)\s]+\)""")
private val RULE_LINE = Regex("""^([-*_])(?: *\1){2,}$""")

/** Text after the title, without empty lines, divider lines or markdown markers, joined by spaces (max 200 chars). */
fun previewOf(text: String): String = plainBodyOf(text).take(MAX_PREVIEW_LENGTH)

/** Like [previewOf], without the length limit. */
fun plainBodyOf(text: String): String {
    val lines = text.lines().dropWhile { it.isBlank() }.drop(1)
    return lines
        .filterNot { RULE_LINE.matches(it.trim()) }
        .map { it.replace(IMAGE_LINK, "").replace(FILE_LINK, "$1") }
        .map { it.trim().replace(LINE_MARKER, "").replace(INLINE_MARKER, "").trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" ")
}
