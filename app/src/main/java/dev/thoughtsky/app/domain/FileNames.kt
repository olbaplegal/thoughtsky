package dev.thoughtsky.app.domain

const val UNTITLED = "Sem título"

private const val MAX_NAME_LENGTH = 100
private val FORBIDDEN_CHARS = Regex("""[/\\:*?"<>|]""")

/** First non-blank line without leading `#` and spaces; [UNTITLED] if there is none. */
fun titleOf(text: String): String {
    val line = text.lineSequence().firstOrNull { it.isNotBlank() } ?: return UNTITLED
    return line.trimStart('#', ' ', '\t').trimEnd().ifEmpty { UNTITLED }
}

/**
 * True when [text] is blank or only a title marker `#` with spaces around it (a new note started
 * with "Título 1" and left without typing): such a note is not kept. `#tag` or `# a` is content.
 */
fun isBlankNote(text: String): Boolean {
    val content = text.trim()
    return content.isEmpty() || content == "#"
}

/** File-system-safe name (without extension) for a [title]; [UNTITLED] if nothing is left. */
fun baseFileName(title: String): String =
    title.replace(FORBIDDEN_CHARS, "-")
        .take(MAX_NAME_LENGTH)
        .trimEnd(' ', '.')
        .ifEmpty { UNTITLED }

/**
 * `base.md`, or `base 2.md`, `base 3.md`… when the name is in [taken].
 * [current] (the note's own file) never counts as taken. Comparison ignores case.
 */
fun uniqueFileName(base: String, taken: Set<String>, current: String?): String {
    val occupied = taken.map { it.lowercase() }.toSet() - setOfNotNull(current?.lowercase())
    var candidate = "$base.md"
    var n = 2
    while (candidate.lowercase() in occupied) {
        candidate = "$base $n.md"
        n++
    }
    return candidate
}
