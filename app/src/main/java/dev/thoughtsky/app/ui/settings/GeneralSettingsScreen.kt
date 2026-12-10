package dev.thoughtsky.app.ui.settings

import dev.thoughtsky.app.domain.OpenAtStart
import dev.thoughtsky.app.domain.MissingTitle
import dev.thoughtsky.app.R
import dev.thoughtsky.app.ui.text
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.NewNoteStart
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.ui.editor.TitleIcon
import dev.thoughtsky.app.ui.editor.TitleIconStyle
import dev.thoughtsky.app.ui.editor.choice
import dev.thoughtsky.app.ui.editor.style
import dev.thoughtsky.app.ui.editor.titleIconStyle
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

/** Test tag of the option of [style] in "Ícone de título". */
fun titleIconOptionTag(style: TitleIconStyle) = "settings:titleIcon:${style.name}"

/**
 * "Geral": the editor switches, what new notes start with, keeping tags on export, the title icon (its 8 drawings) and the list dates. Each change is saved right away with [onUpdate].
 */
const val NEW_NOTE_START_TAG = "settings:new_note_start"

/** Test tag of [start] in the list that "Criar novas notas com" opens. */
fun newNoteStartOptionTag(start: NewNoteStart) = "settings:new_note_start:${start.name}"

const val OPEN_AT_START_TAG = "settings:open_at_start"

/** Test tag of [option] in the list that "Ao abrir o app" opens. */
fun openAtStartOptionTag(option: OpenAtStart) = "settings:open_at_start:${option.name}"

const val MISSING_TITLE_TAG = "settings:missing_title"

/** Test tag of [option] in the list that "Nota sem título" opens. */
fun missingTitleOptionTag(option: MissingTitle) = "settings:missing_title:${option.name}"

@Composable
fun GeneralSettingsScreen(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    SettingsScaffold(SettingsSection.GENERAL.title.text(), onBack, onClose) {
        SettingsGroup {
            val title = stringResource(R.string.open_at_start)
            Column(Modifier.findable(title).padding(bottom = 16.dp)) {
                Heading(title, stringResource(R.string.open_at_start_description))
                ChoiceButton(
                    options = OpenAtStart.entries,
                    selected = settings.openAtStart,
                    label = { it.label.text() },
                    onChoose = { option -> onUpdate { it.copy(openAtStart = option) } },
                    buttonTag = OPEN_AT_START_TAG,
                    optionTag = ::openAtStartOptionTag,
                )
            }
        }
        SettingsGroup(stringResource(R.string.group_editor)) {
            SwitchRow(stringResource(R.string.hide_markdown), settings.hideMarkdown) { on -> onUpdate { it.copy(hideMarkdown = on) } }
            GroupDivider()
            SwitchRow(stringResource(R.string.autocomplete_tags), settings.autocompleteTags) { on -> onUpdate { it.copy(autocompleteTags = on) } }
            GroupDivider()
            SwitchRow(stringResource(R.string.auto_pairs), settings.autoPairs) { on -> onUpdate { it.copy(autoPairs = on) } }
            GroupDivider()
            SwitchRow(stringResource(R.string.fold_headings), settings.foldHeadings) { on -> onUpdate { it.copy(foldHeadings = on) } }
            GroupDivider()
            SwitchRow(stringResource(R.string.move_done_tasks), settings.moveDoneTasks) { on -> onUpdate { it.copy(moveDoneTasks = on) } }
            GroupDivider()
            SwitchRow(stringResource(R.string.line_numbers), settings.lineNumbers) { on -> onUpdate { it.copy(lineNumbers = on) } }
            GroupDivider()
            val title = stringResource(R.string.new_note_start)
            Column(Modifier.findable(title).padding(bottom = 16.dp)) {
                Heading(title, stringResource(R.string.new_note_start_description))
                ChoiceButton(
                    options = NewNoteStart.entries,
                    selected = settings.newNoteStart,
                    label = { it.label.text() },
                    onChoose = { start -> onUpdate { it.copy(newNoteStart = start) } },
                    buttonTag = NEW_NOTE_START_TAG,
                    optionTag = ::newNoteStartOptionTag,
                )
            }
            GroupDivider()
            val checkTitle = stringResource(R.string.missing_title)
            Column(Modifier.findable(checkTitle).padding(bottom = 16.dp)) {
                Heading(checkTitle, stringResource(R.string.missing_title_description))
                ChoiceButton(
                    options = MissingTitle.entries,
                    selected = settings.missingTitle,
                    label = { it.label.text() },
                    onChoose = { option -> onUpdate { it.copy(missingTitle = option) } },
                    buttonTag = MISSING_TITLE_TAG,
                    optionTag = ::missingTitleOptionTag,
                )
            }
        }
        SettingsGroup(stringResource(R.string.group_tags)) {
            SwitchRow(stringResource(R.string.keep_tags), settings.keepTagsOnExport) { on -> onUpdate { it.copy(keepTagsOnExport = on) } }
        }
        SettingsGroup(stringResource(R.string.title_icon)) {
            val chosen = settings.titleIcon.style()
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TitleIconStyle.entries.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { style ->
                            TitleIconOption(style, style == chosen, Modifier.weight(1f)) {
                                onUpdate { it.copy(titleIcon = style.choice()) }
                            }
                        }
                    }
                }
            }
        }
        SettingsGroup(stringResource(R.string.group_list)) {
            SwitchRow(stringResource(R.string.iso_dates), settings.isoDates) { on -> onUpdate { it.copy(isoDates = on) } }
        }
    }
}

/** A tile with the drawing of [style] and its name; the chosen one has an accent border. */
@Composable
private fun TitleIconOption(style: TitleIconStyle, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = ThoughtskyTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .clip(shape)
            .background(colors.background)
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.accent else colors.divider, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp)
            .testTag(titleIconOptionTag(style)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(24.dp).semantics { titleIconStyle = style }, contentAlignment = Alignment.Center) {
            TitleIcon(style, if (selected) colors.accent else colors.text)
        }
        Text(
            style.label.text(),
            fontSize = 11.sp,
            lineHeight = 13.sp,
            color = if (selected) colors.accent else colors.secondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
    }
}
