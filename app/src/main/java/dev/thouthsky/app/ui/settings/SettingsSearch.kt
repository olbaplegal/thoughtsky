package dev.thouthsky.app.ui.settings

import dev.thouthsky.app.domain.Adjustment
import dev.thouthsky.app.domain.NewNoteStart
import dev.thouthsky.app.domain.RelockAfter
import dev.thouthsky.app.domain.TextFont
import dev.thouthsky.app.domain.ThemeId
import dev.thouthsky.app.domain.fold
import dev.thouthsky.app.ui.editor.TitleIconStyle

// Labels shown on the settings screens and found by "Localizar configurações" (CFG-03): one constant
// for both, so renaming a setting renames its search result.
const val HIDE_MARKDOWN_LABEL = "Ocultar markdown"
const val AUTOCOMPLETE_TAGS_LABEL = "Autocompletar tags"
const val MOVE_DONE_TASKS_LABEL = "Mover tarefas concluídas para o fim"
const val LINE_NUMBERS_LABEL = "Mostrar números das linhas"
const val NEW_NOTE_START_LABEL = "Criar novas notas com"
const val KEEP_TAGS_LABEL = "Manter etiquetas na exportação"
const val TITLE_ICON_LABEL = "Ícone de título"
const val ISO_DATES_LABEL = "Usar datas ISO 8601"
const val TEXT_FONT_LABEL = "Fonte do texto"
const val RELOCK_LABEL = "Bloquear notas depois de"
const val IMPORT_FILE_NAME_LABEL = "Usar nome do arquivo como título"
const val IMPORT_ACCIDENTAL_TAGS_LABEL = "Evitar etiquetas involuntárias"

/**
 * A setting that "Localizar configurações" finds (CFG-03): its [label] as on its screen, the [section]
 * and the [group] it is in, and [options] (the names of its choices) that also find it.
 */
data class SettingEntry(
    val label: String,
    val section: SettingsSection,
    val group: String? = null,
    val options: List<String> = emptyList(),
) {
    /** Where it is: "Geral › Editor". */
    val path: String get() = listOfNotNull(section.title, group).joinToString(" › ")
}

/** Every setting of every section, in screen order. */
val SETTING_ENTRIES: List<SettingEntry> = buildList {
    val general = SettingsSection.GENERAL
    listOf(HIDE_MARKDOWN_LABEL, AUTOCOMPLETE_TAGS_LABEL, MOVE_DONE_TASKS_LABEL, LINE_NUMBERS_LABEL)
        .forEach { add(SettingEntry(it, general, "Editor")) }
    add(SettingEntry(NEW_NOTE_START_LABEL, general, options = NewNoteStart.entries.map { it.label }))
    add(SettingEntry(KEEP_TAGS_LABEL, general, "Etiquetas"))
    add(SettingEntry(TITLE_ICON_LABEL, general, options = TitleIconStyle.entries.map { it.label }))
    add(SettingEntry(ISO_DATES_LABEL, general, "Lista"))
    val typography = SettingsSection.TYPOGRAPHY
    add(SettingEntry(TEXT_FONT_LABEL, typography, options = TextFont.entries.map { it.label }))
    Adjustment.entries.forEach { add(SettingEntry(it.label, typography, "Tamanho e espaçamento")) }
    add(SettingEntry(RESTORE_DEFAULTS, typography))
    ThemeId.entries.forEach { add(SettingEntry(it.label, SettingsSection.THEMES)) }
    add(SettingEntry(RELOCK_LABEL, SettingsSection.PRIVACY, options = RelockAfter.entries.map { it.label }))
    listOf(IMPORT_FILE_NAME_LABEL, IMPORT_ACCIDENTAL_TAGS_LABEL, IMPORT_NOTES_LABEL)
        .forEach { add(SettingEntry(it, SettingsSection.IMPORT)) }
    listOf(SHARE_APP_DATA_LABEL, DELETE_APP_DATA_LABEL).forEach { add(SettingEntry(it, SettingsSection.ADVANCED)) }
}

/**
 * The settings that [query] finds, ignoring accents and case (CFG-03 AC 2): first those whose name
 * has it, then those found by an option, their group or their section; each part in screen order.
 * A blank query finds nothing.
 */
fun searchSettings(query: String, entries: List<SettingEntry> = SETTING_ENTRIES): List<SettingEntry> {
    val q = fold(query.trim())
    if (q.isEmpty()) return emptyList()
    fun has(text: String?) = text != null && q in fold(text)
    val byName = entries.filter { has(it.label) }
    val byPlace = entries.filter { it !in byName && (it.options.any(::has) || has(it.group) || has(it.section.title)) }
    return byName + byPlace
}
