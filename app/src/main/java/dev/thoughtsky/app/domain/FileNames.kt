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

/** What keeps a note's title from naming its file (TITULO-01, TITULO-02). */
enum class TitleProblem { MISSING, FORBIDDEN_CHARS, DOT, TOO_LONG, DUPLICATE }

/** The characters a title cannot have (TITULO-02): Android and Windows refuse them, `[ ]` break `[[links]]`. */
const val TITLE_FORBIDDEN_CHARS = "\\/:*?\"<>|[]"

/**
 * What is wrong with the title of [text], or null when it is fine. The title is the first line of
 * the text (not the first non-blank one), without the leading `#` and spaces. A blank note
 * ([isBlankNote]) is not kept, so it has no problem. [others] are the file names of the other notes
 * of the folder: a title whose file name is one of them (ignoring case) is [TitleProblem.DUPLICATE].
 */
fun titleProblem(text: String, others: Collection<String> = emptyList()): TitleProblem? {
    if (isBlankNote(text)) return null
    val title = text.substringBefore('\n').trimStart('#', ' ', '\t').trimEnd()
    return when {
        title.isEmpty() -> TitleProblem.MISSING
        title.any { it in TITLE_FORBIDDEN_CHARS } -> TitleProblem.FORBIDDEN_CHARS
        title.startsWith('.') || title.endsWith('.') -> TitleProblem.DOT
        title.length > MAX_NAME_LENGTH -> TitleProblem.TOO_LONG
        others.any { it.equals("${baseFileName(title)}.md", ignoreCase = true) } -> TitleProblem.DUPLICATE
        else -> null
    }
}

/**
 * The title warning the editor shows under the title, or null (TITULO-01 AC 3, TITULO-02 AC 1):
 * only for a note [edited] in this opening; a missing title only after a blocked exit ([warned]).
 */
fun shownTitleProblem(problem: TitleProblem?, edited: Boolean, warned: Boolean): TitleProblem? = when {
    problem == null || !edited -> null
    problem == TitleProblem.MISSING && !warned -> null
    else -> problem
}

/** How many words of the body [titleFromBody] takes at most. */
const val TITLE_FROM_BODY_WORDS = 5

// List, quote, task and heading markers at the start of a line: not words of the title.
private val LINE_MARKERS = Regex("""^(\s*(#{1,6}\s+|[-*+]\s+(\[[ xX]]\s+)?|\d+[.)]\s+|>\s?))*""")
// Inline markdown that is dropped from the words: emphasis, code and the brackets of links.
private val INLINE_MARKUP = Regex("""[*~`\[\]]""")
// Punctuation (and the rest of the forbidden characters) where the title stops.
private val TITLE_STOP = Regex("""[.,;:!?…\\/"<>|]""")

/**
 * The title "Usar o começo do texto" makes for [text] (TITULO-01 AC 5): the first line of the body
 * (below the title's line) that has text, without its list, quote, task or heading marker and
 * without inline markdown; from it, the words before the first punctuation mark, at most
 * [TITLE_FROM_BODY_WORDS]. Empty when nothing is left.
 */
fun titleFromBody(text: String): String {
    val line = text.substringAfter('\n', "").lineSequence().firstOrNull { it.isNotBlank() } ?: return ""
    val plain = line.replace(LINE_MARKERS, "").replace(INLINE_MARKUP, "")
    val beforeStop = plain.split(TITLE_STOP, limit = 2).first()
    return beforeStop.split(' ', '\t').filter { it.isNotEmpty() }.take(TITLE_FROM_BODY_WORDS).joinToString(" ")
}

/** [text] with its title's line replaced by [titleFromBody], the body kept as it is; null when that title is empty. */
fun withTitleFromBody(text: String): String? {
    val title = titleFromBody(text).ifEmpty { return null }
    return if ('\n' in text) title + "\n" + text.substringAfter('\n') else title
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
