package dev.thouthsky.app.ui.settings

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
import dev.thouthsky.app.domain.AddTagsAt
import dev.thouthsky.app.domain.NewNoteStart
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.ui.editor.TitleIcon
import dev.thouthsky.app.ui.editor.TitleIconStyle
import dev.thouthsky.app.ui.editor.choice
import dev.thouthsky.app.ui.editor.style
import dev.thouthsky.app.ui.editor.titleIconStyle
import dev.thouthsky.app.ui.theme.ThouthskyTheme

/** Label of each option of "Criar novas notas com" (GER-07 AC 1), in the order of the list. */
val NewNoteStart.label: String
    get() = when (this) {
        NewNoteStart.H1 -> "Título 1"
        NewNoteStart.H2 -> "Título 2"
        NewNoteStart.H3 -> "Título 3"
        NewNoteStart.H4 -> "Título 4"
        NewNoteStart.DATE -> "Data"
        NewNoteStart.DATE_ISO -> "Data (ISO 8601)"
        NewNoteStart.DATE_TIME -> "Data e hora"
        NewNoteStart.DATE_TIME_ISO -> "Data e hora (ISO 8601)"
        NewNoteStart.EMPTY -> "Vazio"
    }

/** Label of each option of "Adicionar tags em" (GER-09 AC 8). */
val AddTagsAt.label: String
    get() = when (this) {
        AddTagsAt.CURSOR -> "No cursor"
        AddTagsAt.START -> "No início da nota"
        AddTagsAt.END -> "No final da nota"
    }

/** Test tag of the option of [style] in "Ícone de título". */
fun titleIconOptionTag(style: TitleIconStyle) = "settings:titleIcon:${style.name}"

/**
 * "Geral": the editor switches, what new notes start with, keeping tags on export, where the #
 * button adds a tag, the title icon (its 8 drawings) and the list dates. Each change is saved right away with [onUpdate].
 */
@Composable
fun GeneralSettingsScreen(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    SettingsScaffold(SettingsSection.GENERAL.title, onBack, onClose) {
        SettingsGroup("Editor") {
            SwitchRow("Ocultar markdown", settings.hideMarkdown) { on -> onUpdate { it.copy(hideMarkdown = on) } }
            GroupDivider()
            SwitchRow("Autocompletar tags", settings.autocompleteTags) { on -> onUpdate { it.copy(autocompleteTags = on) } }
            GroupDivider()
            SwitchRow("Mover tarefas concluídas para o fim", settings.moveDoneTasks) { on -> onUpdate { it.copy(moveDoneTasks = on) } }
        }
        SettingsGroup("Criar novas notas com") {
            NewNoteStart.entries.forEachIndexed { index, start ->
                if (index > 0) GroupDivider()
                ChoiceRow(start.label, settings.newNoteStart == start, { onUpdate { it.copy(newNoteStart = start) } })
            }
        }
        SettingsGroup("Etiquetas") {
            SwitchRow("Manter etiquetas na exportação", settings.keepTagsOnExport) { on -> onUpdate { it.copy(keepTagsOnExport = on) } }
        }
        SettingsGroup("Adicionar tags em") {
            AddTagsAt.entries.forEachIndexed { index, place ->
                if (index > 0) GroupDivider()
                ChoiceRow(place.label, settings.addTagsAt == place, { onUpdate { it.copy(addTagsAt = place) } })
            }
        }
        SettingsGroup("Ícone de título") {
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
        SettingsGroup("Lista") {
            SwitchRow("Usar datas ISO 8601", settings.isoDates) { on -> onUpdate { it.copy(isoDates = on) } }
        }
    }
}

/** A tile with the drawing of [style] and its name; the chosen one has an accent border. */
@Composable
private fun TitleIconOption(style: TitleIconStyle, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = ThouthskyTheme.colors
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
            style.label,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            color = if (selected) colors.accent else colors.secondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
    }
}
