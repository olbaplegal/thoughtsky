package dev.thouthsky.app.editor

private val HEADING_MARKER = Regex("""^(#{1,3}) """)

/** Indicator of the cursor's line: "≡1", "≡2" or "≡3" on a heading 1–3, "≡" on any other line. */
fun lineIndicator(text: String, cursor: Int): String {
    val line = text.substring(lineStartOf(text, cursor))
    val level = HEADING_MARKER.find(line)?.groupValues?.get(1)?.length ?: return "≡"
    return "≡$level"
}
