package dev.thoughtsky.app.editor

private val DONE_TASK = Regex("""^- \[x] """)

/**
 * Moves line [line] (a done task, `- [x] `) to the end of the block of consecutive task lines
 * (`- [ ] ` or `- [x] `) it is in. Already the last one, not a done task or out of range: [text]
 * comes back unchanged. Everything outside the block stays as it was.
 */
fun moveDoneTaskToEnd(text: String, line: Int): String {
    val lines = text.split('\n')
    if (line !in lines.indices || !DONE_TASK.containsMatchIn(lines[line])) return text
    var last = line
    while (last + 1 < lines.size && TASK.containsMatchIn(lines[last + 1])) last++
    if (last == line) return text
    val moved = lines.toMutableList()
    moved.add(last, moved.removeAt(line))
    return moved.joinToString("\n")
}
