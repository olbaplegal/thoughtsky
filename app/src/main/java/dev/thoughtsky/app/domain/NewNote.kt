package dev.thoughtsky.app.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** The text a new note starts with and where the cursor goes in it. */
data class StartText(val text: String, val cursor: Int)

// The date is the title, which names the file: no `/` or `:` (TITULO-02 AC 5).
private val DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy")
private val DATE_ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val DATE_TIME = DateTimeFormatter.ofPattern("dd-MM-yyyy HH'h'mm")
private val DATE_TIME_ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH'h'mm")

private fun NewNoteStart.dateFormat(): DateTimeFormatter? = when (this) {
    NewNoteStart.DATE -> DATE
    NewNoteStart.DATE_ISO -> DATE_ISO
    NewNoteStart.DATE_TIME -> DATE_TIME
    NewNoteStart.DATE_TIME_ISO -> DATE_TIME_ISO
    else -> null
}

private fun NewNoteStart.datePattern(): Regex? = when (this) {
    NewNoteStart.DATE -> Regex("""\d{2}-\d{2}-\d{4}""")
    NewNoteStart.DATE_ISO -> Regex("""\d{4}-\d{2}-\d{2}""")
    NewNoteStart.DATE_TIME -> Regex("""\d{2}-\d{2}-\d{4} \d{2}h\d{2}""")
    NewNoteStart.DATE_TIME_ISO -> Regex("""\d{4}-\d{2}-\d{2} \d{2}h\d{2}""")
    else -> null
}

// SPEC_DEVIATION: the design has newNoteText return a TextFieldValue; it returns a StartText.
// Reason: domain/ is pure Kotlin (AD-003) and TextFieldValue is Compose; the editor converts it.
/**
 * The start of a new note for [start] (GER-07 AC 3): the date of [now] in [zone] on the first
 * line with the cursor at the start of the next one, or nothing. The title is plain text: no
 * start puts a markdown marker in it.
 */
fun newNoteText(start: NewNoteStart, now: Long, zone: ZoneId): StartText {
    val format = start.dateFormat() ?: return StartText("", 0)
    val text = format.format(Instant.ofEpochMilli(now).atZone(zone)) + "\n"
    return StartText(text, text.length)
}

/**
 * True when [text] holds nothing but what [newNoteText] inserted for [start] (GER-07 AC 4):
 * a date in the option's format, with only spaces and line breaks around it.
 */
fun isUntouchedNewNote(text: String, start: NewNoteStart): Boolean {
    val content = text.trim()
    if (content.isEmpty()) return true
    return start.datePattern()?.matches(content) ?: false
}
