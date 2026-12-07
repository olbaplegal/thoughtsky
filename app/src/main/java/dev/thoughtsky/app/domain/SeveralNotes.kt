package dev.thoughtsky.app.domain

import java.time.LocalDate

/**
 * "Copiar como" of several notes (MULT-01): each note as its title, a blank line and its body, the
 * notes [texts] in order and apart by a blank line. [plain] drops the markdown ([plainTextOf]).
 * The body is what follows the title's line, without the blank lines around it; a note without body
 * is only its title.
 */
fun severalNotesText(texts: List<String>, plain: Boolean): String = texts.joinToString("\n\n") { text ->
    val lines = (if (plain) plainTextOf(text) else text).lines().dropWhile { it.isBlank() }
    val title = if (plain) lines.firstOrNull().orEmpty() else titleOf(text)
    val body = lines.drop(1).dropWhile { it.isBlank() }.dropLastWhile { it.isBlank() }.joinToString("\n")
    if (body.isEmpty()) title else "$title\n\n$body"
}

/** Name of the zip that Compartilhar and Exportar make of [count] notes on [date] (MULT-02, MULT-03). */
fun severalNotesZipName(count: Int, date: LocalDate): String = "Thoughtsky-$count-notas-$date.zip"

/** Name in the zip of the note saved as [fileName], exported as [format]: its file name with the format's extension. */
fun zipEntryName(fileName: String, format: ExportFormat): String = fileName.removeSuffix(".md") + format.extension

const val ZIP_MIME = "application/zip"
