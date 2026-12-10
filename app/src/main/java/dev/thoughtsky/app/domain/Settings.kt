package dev.thoughtsky.app.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.math.abs
import kotlin.math.roundToInt

/** Title icon style; mirrors `TitleIconStyle` of the editor so the domain does not depend on the UI. */
enum class TitleIconChoice { BARS, THIN_BARS, H1_TEXT, H_SUB_1, HASH, LETTER_T, H1_CHIP, PILCROW }

/**
 * What a new note starts with: the date of the moment in one of four formats, or nothing
 * ([EMPTY], the default). The title is plain text: there is no title-marker start.
 */
enum class NewNoteStart { DATE, DATE_ISO, DATE_TIME, DATE_TIME_ISO, EMPTY }

/** What the app shows when opened from scratch (INI-01): the list, the last note opened or a new note. */
enum class OpenAtStart { LIST, LAST_NOTE, NEW_NOTE }

/** "Nota sem título" (TITULO-01 AC 4): leaving a note without a title warns, or makes a title from the start of the body. */
enum class MissingTitle { WARN, FROM_BODY }

/** Order of the notes in every list: last modified, created, or title A–Z (pinned always on top). */
enum class NoteSort { MODIFIED, CREATED, TITLE }

/** Order of the tags of each level in the drawer: title A–Z, number of notes, or most recently used. */
enum class TagOrder { TITLE, COUNT, RECENT }

/** Font of the note text. */
enum class TextFont { LITERATA, INTER, SYSTEM_SANS, SYSTEM_SERIF, SYSTEM_MONO }

// SPEC_DEVIATION: the design puts ThemeId in ui/theme; it lives here (colors() stays in ui/theme).
// Reason: Settings (pure domain) holds the chosen theme and must not depend on the UI.
/** The app themes; the one chosen is used whatever the Android light or dark mode. */
enum class ThemeId { PAPEL, NOITE, ARDOSIA, ALTO_CONTRASTE }

/** How long an unlocked note stays unlocked after leaving it or the app going to the background. */
enum class RelockAfter(val millis: Long) {
    IMMEDIATELY(0),
    ONE_MINUTE(60_000),
    FIVE_MINUTES(5 * 60_000),
    FIFTEEN_MINUTES(15 * 60_000),
}

/**
 * The user's preferences, kept on the device. The defaults keep the app as it was before them,
 * except "Ocultar markdown", on by default since markdown vivo.
 */
data class Settings(
    val titleIcon: TitleIconChoice = TitleIconChoice.THIN_BARS,
    val newNoteStart: NewNoteStart = NewNoteStart.EMPTY,
    /** "Ocultar markdown": on by default (markdown vivo, LIVE-01). */
    val hideMarkdown: Boolean = true,
    val autocompleteTags: Boolean = true,
    /** "Pares automáticos" (PAR-01): on by default, as in Obsidian. */
    val autoPairs: Boolean = true,
    /** "Recolher seções" (DOBRA-01): on by default. */
    val foldHeadings: Boolean = true,
    val isoDates: Boolean = false,
    val moveDoneTasks: Boolean = false,
    /** "Mostrar números das linhas" (LIN-01): off by default. */
    val lineNumbers: Boolean = false,
    val font: TextFont = TextFont.LITERATA,
    /** In sp, [FONT_SIZES] in steps of 1. */
    val fontSize: Int = 17,
    /** Multiple of [fontSize], [LINE_HEIGHTS] in steps of 0.1. */
    val lineHeight: Float = 1.6f,
    /** Side margin of the editor text in dp, [MARGINS] in steps of 4. */
    val margin: Int = 16,
    /** The single theme of the app (AD-005). */
    val theme: ThemeId = ThemeId.PAPEL,
    val relockAfter: RelockAfter = RelockAfter.IMMEDIATELY,
    /** "Bloquear o app" (APP-LOCK-01): off by default. */
    val lockApp: Boolean = false,
    val noteSort: NoteSort = NoteSort.MODIFIED,
    val tagOrder: TagOrder = TagOrder.TITLE,
    /** "Manter etiquetas na exportação": on by default. */
    val keepTagsOnExport: Boolean = true,
    /** "Usar nome do arquivo como título" (Importação): off by default. */
    val importUseFileName: Boolean = false,
    /** "Evitar etiquetas involuntárias" (Importação): off by default. */
    val importAvoidAccidentalTags: Boolean = false,
    /** "Ao abrir o app" (INI-01): the list, as before it. */
    val openAtStart: OpenAtStart = OpenAtStart.LIST,
    /** "Nota sem título" (TITULO-01 AC 4): warn. */
    val missingTitle: MissingTitle = MissingTitle.WARN,
) {
    companion object {
        val FONT_SIZES = 12..24
        /** Line heights in tenths (1.2 to 2.0). */
        val LINE_HEIGHTS = 12..20
        val MARGINS = 8..48
        const val MARGIN_STEP = 4
    }
}

/** Keys of the stored values. */
object SettingsKeys {
    const val TITLE_ICON = "titleIcon"
    const val NEW_NOTE_START = "newNoteStart"
    const val HIDE_MARKDOWN = "hideMarkdown"
    const val AUTOCOMPLETE_TAGS = "autocompleteTags"
    const val AUTO_PAIRS = "autoPairs"
    const val FOLD_HEADINGS = "foldHeadings"
    const val ISO_DATES = "isoDates"
    const val MOVE_DONE_TASKS = "moveDoneTasks"
    const val LINE_NUMBERS = "lineNumbers"
    const val FONT = "font"
    const val FONT_SIZE = "fontSize"
    const val LINE_HEIGHT = "lineHeight"
    const val MARGIN = "margin"
    /** Replaces the old "lightTheme" and "darkTheme" keys, which are ignored (→ Papel). */
    const val THEME = "theme"
    const val RELOCK_AFTER = "relockAfter"
    const val LOCK_APP = "lockApp"
    const val NOTE_SORT = "noteSort"
    const val TAG_ORDER = "tagOrder"
    const val KEEP_TAGS_ON_EXPORT = "keepTagsOnExport"
    const val IMPORT_USE_FILE_NAME = "importUseFileName"
    const val IMPORT_AVOID_ACCIDENTAL_TAGS = "importAvoidAccidentalTags"
    const val OPEN_AT_START = "openAtStart"
    const val MISSING_TITLE = "missingTitle"
}

/** Stored values: enums as their name, booleans, ints and the line height as a float. */
fun Settings.toRaw(): Map<String, Any> = mapOf(
    SettingsKeys.TITLE_ICON to titleIcon.name,
    SettingsKeys.NEW_NOTE_START to newNoteStart.name,
    SettingsKeys.HIDE_MARKDOWN to hideMarkdown,
    SettingsKeys.AUTOCOMPLETE_TAGS to autocompleteTags,
    SettingsKeys.AUTO_PAIRS to autoPairs,
    SettingsKeys.FOLD_HEADINGS to foldHeadings,
    SettingsKeys.ISO_DATES to isoDates,
    SettingsKeys.MOVE_DONE_TASKS to moveDoneTasks,
    SettingsKeys.LINE_NUMBERS to lineNumbers,
    SettingsKeys.FONT to font.name,
    SettingsKeys.FONT_SIZE to fontSize,
    SettingsKeys.LINE_HEIGHT to lineHeight,
    SettingsKeys.MARGIN to margin,
    SettingsKeys.THEME to theme.name,
    SettingsKeys.RELOCK_AFTER to relockAfter.name,
    SettingsKeys.LOCK_APP to lockApp,
    SettingsKeys.NOTE_SORT to noteSort.name,
    SettingsKeys.TAG_ORDER to tagOrder.name,
    SettingsKeys.KEEP_TAGS_ON_EXPORT to keepTagsOnExport,
    SettingsKeys.IMPORT_USE_FILE_NAME to importUseFileName,
    SettingsKeys.IMPORT_AVOID_ACCIDENTAL_TAGS to importAvoidAccidentalTags,
    SettingsKeys.OPEN_AT_START to openAtStart.name,
    SettingsKeys.MISSING_TITLE to missingTitle.name,
)

/** Settings from stored values; a missing, mistyped, unknown or out-of-range value becomes its default. */
fun settingsFrom(raw: Map<String, Any?>): Settings {
    val d = Settings()
    return Settings(
        titleIcon = raw.enum(SettingsKeys.TITLE_ICON) ?: d.titleIcon,
        newNoteStart = newNoteStartFrom(raw[SettingsKeys.NEW_NOTE_START]) ?: d.newNoteStart,
        hideMarkdown = raw[SettingsKeys.HIDE_MARKDOWN] as? Boolean ?: d.hideMarkdown,
        autocompleteTags = raw[SettingsKeys.AUTOCOMPLETE_TAGS] as? Boolean ?: d.autocompleteTags,
        autoPairs = raw[SettingsKeys.AUTO_PAIRS] as? Boolean ?: d.autoPairs,
        foldHeadings = raw[SettingsKeys.FOLD_HEADINGS] as? Boolean ?: d.foldHeadings,
        isoDates = raw[SettingsKeys.ISO_DATES] as? Boolean ?: d.isoDates,
        moveDoneTasks = raw[SettingsKeys.MOVE_DONE_TASKS] as? Boolean ?: d.moveDoneTasks,
        lineNumbers = raw[SettingsKeys.LINE_NUMBERS] as? Boolean ?: d.lineNumbers,
        font = raw.enum(SettingsKeys.FONT) ?: d.font,
        fontSize = (raw[SettingsKeys.FONT_SIZE] as? Int)?.takeIf { it in Settings.FONT_SIZES } ?: d.fontSize,
        lineHeight = (raw[SettingsKeys.LINE_HEIGHT] as? Float)?.let(::validLineHeight) ?: d.lineHeight,
        margin = (raw[SettingsKeys.MARGIN] as? Int)?.takeIf(::validMargin) ?: d.margin,
        theme = raw.enum(SettingsKeys.THEME) ?: d.theme,
        relockAfter = raw.enum(SettingsKeys.RELOCK_AFTER) ?: d.relockAfter,
        lockApp = raw[SettingsKeys.LOCK_APP] as? Boolean ?: d.lockApp,
        noteSort = raw.enum(SettingsKeys.NOTE_SORT) ?: d.noteSort,
        tagOrder = raw.enum(SettingsKeys.TAG_ORDER) ?: d.tagOrder,
        keepTagsOnExport = raw[SettingsKeys.KEEP_TAGS_ON_EXPORT] as? Boolean ?: d.keepTagsOnExport,
        importUseFileName = raw[SettingsKeys.IMPORT_USE_FILE_NAME] as? Boolean ?: d.importUseFileName,
        importAvoidAccidentalTags = raw[SettingsKeys.IMPORT_AVOID_ACCIDENTAL_TAGS] as? Boolean ?: d.importAvoidAccidentalTags,
        openAtStart = raw.enum(SettingsKeys.OPEN_AT_START) ?: d.openAtStart,
        missingTitle = raw.enum(SettingsKeys.MISSING_TITLE) ?: d.missingTitle,
    )
}

/** Every option as a JSON object of its stored values ("Compartilhar dados do aplicativo", ADV-01 AC 2). */
fun Settings.toJson(): String {
    val values = toRaw().mapValues { (_, value) ->
        when (value) {
            is Boolean -> JsonPrimitive(value)
            is Number -> JsonPrimitive(value)
            else -> JsonPrimitive(value.toString())
        }
    }
    return PrettyJson.encodeToString(JsonObject.serializer(), JsonObject(values))
}

private val PrettyJson = Json { prettyPrint = true }

/** Every option back to its default ("Excluir dados do aplicativo", ADV-01 AC 3). */
fun Settings.reset(): Settings = Settings()

/**
 * The stored start of new notes. Values of before GER-07 ("TEXT") and the removed title starts
 * ("HEADING1", "H1"…"H4": the title is plain text since 2026-11-22) read as EMPTY.
 */
private fun newNoteStartFrom(value: Any?): NewNoteStart? = when (value) {
    "TEXT", "HEADING1", "H1", "H2", "H3", "H4" -> NewNoteStart.EMPTY
    is String -> NewNoteStart.entries.firstOrNull { it.name == value }
    else -> null
}

private inline fun <reified E : Enum<E>> Map<String, Any?>.enum(key: String): E? {
    val name = this[key] as? String ?: return null
    return enumValues<E>().firstOrNull { it.name == name }
}

private fun validLineHeight(value: Float): Float? {
    val tenths = (value * 10).roundToInt()
    if (abs(value * 10 - tenths) > 0.01f || tenths !in Settings.LINE_HEIGHTS) return null
    return tenths / 10f
}

private fun validMargin(value: Int) =
    value in Settings.MARGINS && (value - Settings.MARGINS.first) % Settings.MARGIN_STEP == 0

/** The three typography values with − and + buttons. */
enum class Adjustment { FONT_SIZE, LINE_HEIGHT, MARGIN }

private val Settings.lineHeightTenths get() = (lineHeight * 10).roundToInt()

fun Settings.canIncrease(adjustment: Adjustment) = when (adjustment) {
    Adjustment.FONT_SIZE -> fontSize < Settings.FONT_SIZES.last
    Adjustment.LINE_HEIGHT -> lineHeightTenths < Settings.LINE_HEIGHTS.last
    Adjustment.MARGIN -> margin < Settings.MARGINS.last
}

fun Settings.canDecrease(adjustment: Adjustment) = when (adjustment) {
    Adjustment.FONT_SIZE -> fontSize > Settings.FONT_SIZES.first
    Adjustment.LINE_HEIGHT -> lineHeightTenths > Settings.LINE_HEIGHTS.first
    Adjustment.MARGIN -> margin > Settings.MARGINS.first
}

/** Font size [steps] steps of 1 up (or down when negative), stopping at the limits. */
fun Settings.stepFontSize(steps: Int) =
    copy(fontSize = (fontSize + steps).coerceIn(Settings.FONT_SIZES))

/** Line height [steps] steps of 0.1 up (or down), stopping at the limits. */
fun Settings.stepLineHeight(steps: Int) =
    copy(lineHeight = (lineHeightTenths + steps).coerceIn(Settings.LINE_HEIGHTS) / 10f)

/** Margins [steps] steps of 4 dp up (or down), stopping at the limits. */
fun Settings.stepMargin(steps: Int) =
    copy(margin = (margin + steps * Settings.MARGIN_STEP).coerceIn(Settings.MARGINS))
