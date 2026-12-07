package dev.thoughtsky.app.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Folder of the templates, inside the notes folder (MOD-01): the one to choose in Obsidian too. */
const val TEMPLATES_FOLDER = "Modelos"

/** A template: a `.md` of [TEMPLATES_FOLDER], by its file [name] without `.md`. */
data class NoteTemplate(val name: String, val text: String)

private val VARIABLE = Regex("""\{\{\s*(date|time|title)\s*\}\}""", RegexOption.IGNORE_CASE)
private val DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val DATE_ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val TIME = DateTimeFormatter.ofPattern("HH:mm")

/**
 * The text of a new note made from [template] (MOD-02): `{{date}}` becomes the date of [now] in [zone]
 * (`dd/MM/yyyy`, or `yyyy-MM-dd` when [iso], "Usar datas ISO 8601"), `{{time}}` the time (`HH:mm`)
 * and `{{title}}` the template's name, as in Obsidian; any spacing and case inside the braces.
 */
fun fillTemplate(template: NoteTemplate, now: Long, zone: ZoneId, iso: Boolean): String {
    val at = Instant.ofEpochMilli(now).atZone(zone)
    return VARIABLE.replace(template.text) { match ->
        when (match.groupValues[1].lowercase()) {
            "date" -> (if (iso) DATE_ISO else DATE).format(at)
            "time" -> TIME.format(at)
            else -> template.name
        }
    }
}
