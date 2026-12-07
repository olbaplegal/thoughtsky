package dev.thoughtsky.app.domain

/**
 * `#` at line start or after whitespace, then segments of letters/digits/`_`/`-` joined by `/`.
 * A `#` right after any other character is not a tag; so the escape `\#palavra` is never a tag (IMP-01 AC 5).
 */
private val TAG = Regex("""(?<!\S)#([\p{L}\p{N}_\-]+(?:/[\p{L}\p{N}_\-]+)*)""")
private val FENCED_CODE = Regex("""```[\s\S]*?(?:```|\z)""")
private val INLINE_CODE = Regex("""`[^`\n]*`""")

/** Unique tags in order of appearance; duplicates differing only in case keep the first spelling. */
fun tagsOf(text: String): List<String> =
    TAG.findAll(maskCode(text))
        .map { it.groupValues[1] }
        .distinctBy { it.lowercase() }
        .toList()

/** Positions of every tag occurrence (from `#` to the last name character). */
fun tagRanges(text: String): List<IntRange> =
    TAG.findAll(maskCode(text)).map { it.range }.toList()

/** Replaces code spans with spaces so offsets stay the same and tags inside are ignored. */
internal fun maskCode(text: String): String {
    fun blank(m: MatchResult) = " ".repeat(m.value.length)
    return text.replace(FENCED_CODE, ::blank).replace(INLINE_CODE, ::blank)
}
