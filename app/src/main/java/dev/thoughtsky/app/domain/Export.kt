package dev.thoughtsky.app.domain

/** Formats of "Exportar", with the extension of the suggested name and the mime type. */
enum class ExportFormat(val extension: String, val mime: String) {
    MARKDOWN(".md", "text/markdown"),
    TEXT(".txt", "text/plain"),
    PDF(".pdf", "application/pdf"),
}

/** Suggested name of the exported file: `<title><ext>`, with the same rule as the `.md` name ([baseFileName]). */
fun exportFileName(title: String, format: ExportFormat): String = baseFileName(title) + format.extension

/**
 * Splits [lines] (already wrapped to the page width) into pages of at most [linesPerPage] lines,
 * in order and without dropping any. No lines still make one empty page.
 */
fun paginate(lines: List<String>, linesPerPage: Int): List<List<String>> {
    require(linesPerPage > 0) { "linesPerPage must be positive: $linesPerPage" }
    return if (lines.isEmpty()) listOf(emptyList()) else lines.chunked(linesPerPage)
}
