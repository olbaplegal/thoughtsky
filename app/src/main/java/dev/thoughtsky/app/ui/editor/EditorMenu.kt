package dev.thoughtsky.app.ui.editor

import androidx.annotation.StringRes
import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.ExportFormat
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val EDITOR_MENU_ITEM_TAG = "editor_menu:item"
const val EDITOR_MENU_DIVIDER_TAG = "editor_menu:divider"

/** Formats of "Copiar como". */
enum class CopyFormat(@StringRes val labelId: Int) { MARKDOWN(R.string.format_markdown), PLAIN(R.string.format_plain) }

val CopyFormat.label: String
    @Composable get() = stringResource(labelId)

/** Second list shown in place of the main one, with "‹ Voltar" on top. */
private enum class Submenu { COPY, EXPORT }

/** Label of each format under "Exportar". */
val ExportFormat.label: String
    @Composable get() = stringResource(
        when (this) {
            ExportFormat.MARKDOWN -> R.string.format_md
            ExportFormat.TEXT -> R.string.format_txt
            ExportFormat.PDF -> R.string.format_pdf
        },
    )

/** Color of the label of an editor menu item, exposed to tests ("Mover para lixeira" is in the danger color). */
val MenuLabelColorKey = SemanticsPropertyKey<Color>("MenuLabelColor")

/**
 * ⋮ menu of the editor: Compartilhar, Copiar como, Exportar, Salvar como modelo (MOD-01); a divider; Fixar no topo/Desafixar,
 * Arquivar/Desarquivar, Bloquear/Desbloquear; a divider; Mover para lixeira (danger color).
 * "Copiar como" and "Exportar" swap the menu's content for their formats, under a "‹ Voltar" row.
 */
@Composable
fun EditorMenu(
    expanded: Boolean,
    pinned: Boolean,
    archived: Boolean,
    locked: Boolean,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onCopy: (CopyFormat) -> Unit,
    onExport: (ExportFormat) -> Unit,
    onSaveAsTemplate: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleLock: () -> Unit,
    onTrash: () -> Unit,
) {
    val colors = ThoughtskyTheme.colors
    // Every opening starts on the main list.
    var submenu by remember(expanded) { mutableStateOf<Submenu?>(null) }
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = colors.surface) {
        fun pick(action: () -> Unit) {
            onDismiss()
            action()
        }
        when (submenu) {
            Submenu.COPY -> {
                EditorMenuItem(null, stringResource(R.string.back_label)) { submenu = null }
                CopyFormat.entries.forEach { format -> EditorMenuItem(null, format.label) { pick { onCopy(format) } } }
                return@DropdownMenu
            }
            Submenu.EXPORT -> {
                EditorMenuItem(null, stringResource(R.string.back_label)) { submenu = null }
                ExportFormat.entries.forEach { format -> EditorMenuItem(null, format.label) { pick { onExport(format) } } }
                return@DropdownMenu
            }
            null -> Unit
        }
        EditorMenuItem(ThoughtskyIcons.Share, stringResource(R.string.share)) { pick(onShare) }
        EditorMenuItem(ThoughtskyIcons.Copy, stringResource(R.string.copy_as), submenu = true) { submenu = Submenu.COPY }
        EditorMenuItem(ThoughtskyIcons.Export, stringResource(R.string.export), submenu = true) { submenu = Submenu.EXPORT }
        EditorMenuItem(ThoughtskyIcons.Document, stringResource(R.string.save_as_template)) { pick(onSaveAsTemplate) }
        MenuDivider()
        EditorMenuItem(if (pinned) ThoughtskyIcons.Unpin else ThoughtskyIcons.Pin, if (pinned) stringResource(R.string.unpin) else stringResource(R.string.pin_to_top)) { pick(onTogglePin) }
        EditorMenuItem(ThoughtskyIcons.Archive, if (archived) stringResource(R.string.unarchive) else stringResource(R.string.archive)) { pick(onToggleArchive) }
        EditorMenuItem(if (locked) ThoughtskyIcons.Unlock else ThoughtskyIcons.Lock, if (locked) stringResource(R.string.unlock) else stringResource(R.string.lock)) { pick(onToggleLock) }
        MenuDivider()
        EditorMenuItem(ThoughtskyIcons.Trash, stringResource(R.string.move_to_trash), color = colors.danger) { pick(onTrash) }
    }
}


@Composable
internal fun MenuDivider() {
    HorizontalDivider(Modifier.padding(vertical = 4.dp).testTag(EDITOR_MENU_DIVIDER_TAG), color = ThoughtskyTheme.colors.divider)
}

@Composable
internal fun EditorMenuItem(
    icon: ImageVector?,
    label: String,
    color: Color = ThoughtskyTheme.colors.text,
    submenu: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val shown = if (enabled) color else ThoughtskyTheme.colors.syntax
    DropdownMenuItem(
        text = { Text(label, fontSize = 15.sp, color = shown) },
        leadingIcon = icon?.let { { Icon(it, contentDescription = null, tint = shown, modifier = Modifier.size(20.dp)) } },
        trailingIcon = if (submenu) {
            { Icon(ThoughtskyIcons.ChevronRight, contentDescription = null, tint = ThoughtskyTheme.colors.secondary, modifier = Modifier.size(16.dp)) }
        } else {
            null
        },
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.testTag(EDITOR_MENU_ITEM_TAG).semantics { this[MenuLabelColorKey] = color },
    )
}
