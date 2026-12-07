package dev.thoughtsky.app.domain

private val HEADING = Regex("""^#{1,6}(?:\s+|$)""")
private val QUOTE = Regex("""^(?:>\s?)+""")
private val OPEN_TASK_LINE = Regex("""^[-*+] \[ ] ?""")
private val DONE_TASK_LINE = Regex("""^[-*+] \[[xX]] ?""")
private val BULLET = Regex("""^[-*+] """)
private val FENCE = Regex("""^```""")
private val RULE = Regex("""^(?:-{3,}|\*{3,}|_{3,})$""")
private val LINK = Regex("""\[([^\]\n]*)]\([^)\n]*\)""")
private val INLINE = Regex("""\*\*|~~|==|</?u>|[*_`]""")

const val OPEN_TASK_MARK = "☐ "
const val DONE_TASK_MARK = "☑ "

/**
 * The note as plain text: the title line, then the other lines, without markdown markers
 * (headings, quotes, bullets, code fences, rules, `**`, `_`, `~~`, `==`, `<u>`, `` ` ``; a link
 * keeps only its label). Tasks become [OPEN_TASK_MARK]/[DONE_TASK_MARK]. Indentation and empty
 * lines between paragraphs are kept; blank lines before the title and at the end are dropped.
 */
fun plainTextOf(text: String): String {
    val lines = text.lines().dropWhile { it.isBlank() }
    if (lines.isEmpty()) return ""
    val title = plainLine(lines.first().trimStart('#', ' ', '\t'))
    val body = lines.drop(1).filterNot { FENCE.containsMatchIn(it.trim()) || RULE.matches(it.trim()) }.map(::plainBodyLine)
    return (listOf(title) + body).joinToString("\n").trimEnd()
}

private fun plainBodyLine(line: String): String {
    val indent = line.takeWhile { it == ' ' || it == '\t' }
    var rest = line.substring(indent.length).trimEnd().replace(HEADING, "").replace(QUOTE, "")
    val mark = when {
        OPEN_TASK_LINE.containsMatchIn(rest) -> OPEN_TASK_MARK.also { rest = rest.replace(OPEN_TASK_LINE, "") }
        DONE_TASK_LINE.containsMatchIn(rest) -> DONE_TASK_MARK.also { rest = rest.replace(DONE_TASK_LINE, "") }
        else -> "".also { rest = rest.replace(BULLET, "") }
    }
    val content = plainLine(rest)
    return if (content.isEmpty() && mark.isEmpty()) "" else indent + mark + content
}

private fun plainLine(line: String): String = line.replace(LINK, "$1").replace(INLINE, "").trimEnd()
