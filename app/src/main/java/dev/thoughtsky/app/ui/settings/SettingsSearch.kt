package dev.thoughtsky.app.ui.settings

import dev.thoughtsky.app.domain.OpenAtStart
import dev.thoughtsky.app.domain.MissingTitle
import dev.thoughtsky.app.R
import dev.thoughtsky.app.domain.Adjustment
import dev.thoughtsky.app.domain.NewNoteStart
import dev.thoughtsky.app.domain.RelockAfter
import dev.thoughtsky.app.domain.TextFont
import dev.thoughtsky.app.domain.ThemeId
import dev.thoughtsky.app.domain.fold
import dev.thoughtsky.app.ui.Txt
import dev.thoughtsky.app.ui.editor.TitleIconStyle

/**
 * A setting that "Localizar configurações" finds (CFG-03): its [label] (the same text its screen
 * shows, CFG-03 AC 5), the [section] and the [group] it is in, and [options] (the names of its
 * choices) that also find it.
 */
data class SettingEntry(
    val label: Txt,
    val section: SettingsSection,
    val group: Txt? = null,
    val options: List<Txt> = emptyList(),
) {
    /** Where it is: "Geral › Editor". */
    fun path(get: (Int) -> String): String = listOfNotNull(section.title, group).joinToString(" › ") { it.resolve(get) }
}

private fun res(id: Int) = Txt.res(id)

/** Every setting of every section, in screen order. */
val SETTING_ENTRIES: List<SettingEntry> = buildList {
    val profile = SettingsSection.PROFILE
    listOf(R.string.language, R.string.get_help, R.string.share_app_data).forEach { add(SettingEntry(res(it), profile)) }
    val general = SettingsSection.GENERAL
    add(SettingEntry(res(R.string.open_at_start), general, options = OpenAtStart.entries.map { it.label }))
    val editor = res(R.string.group_editor)
    listOf(R.string.hide_markdown, R.string.autocomplete_tags, R.string.auto_pairs, R.string.fold_headings, R.string.move_done_tasks, R.string.line_numbers)
        .forEach { add(SettingEntry(res(it), general, editor)) }
    add(SettingEntry(res(R.string.new_note_start), general, editor, options = NewNoteStart.entries.map { it.label }))
    add(SettingEntry(res(R.string.missing_title), general, editor, options = MissingTitle.entries.map { it.label }))
    add(SettingEntry(res(R.string.keep_tags), general, res(R.string.group_tags)))
    add(SettingEntry(res(R.string.title_icon), general, options = TitleIconStyle.entries.map { it.label }))
    add(SettingEntry(res(R.string.iso_dates), general, res(R.string.group_list)))
    val typography = SettingsSection.TYPOGRAPHY
    add(SettingEntry(res(R.string.text_font), typography, options = TextFont.entries.map { it.label }))
    Adjustment.entries.forEach { add(SettingEntry(it.label, typography, res(R.string.group_size_spacing))) }
    add(SettingEntry(res(R.string.restore_defaults), typography))
    ThemeId.entries.forEach { add(SettingEntry(it.label, SettingsSection.THEMES)) }
    add(SettingEntry(res(R.string.lock_app), SettingsSection.PRIVACY))
    add(SettingEntry(res(R.string.relock), SettingsSection.PRIVACY, options = RelockAfter.entries.map { it.label }))
    listOf(R.string.import_file_name, R.string.import_accidental_tags, R.string.import_notes)
        .forEach { add(SettingEntry(res(it), SettingsSection.IMPORT)) }
    add(SettingEntry(res(R.string.notes_folder), SettingsSection.ADVANCED))
    add(SettingEntry(res(R.string.delete_app_data), SettingsSection.ADVANCED))
}

/**
 * The settings that [query] finds, ignoring accents and case (CFG-03 AC 2): first those whose name
 * has it, then those found by an option, their group or their section; each part in screen order.
 * A blank query finds nothing. [get] reads the texts in the app's language.
 */
fun searchSettings(query: String, get: (Int) -> String, entries: List<SettingEntry> = SETTING_ENTRIES): List<SettingEntry> {
    val q = fold(query.trim())
    if (q.isEmpty()) return emptyList()
    fun has(text: Txt?) = text != null && q in fold(text.resolve(get))
    val byName = entries.filter { has(it.label) }
    val byPlace = entries.filter { it !in byName && (it.options.any(::has) || has(it.group) || has(it.section.title)) }
    return byName + byPlace
}
