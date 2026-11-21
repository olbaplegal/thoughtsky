package dev.thouthsky.app.ui.editor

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
import dev.thouthsky.app.domain.ExportFormat
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val EDITOR_MENU_ITEM_TAG = "editor_menu:item"
const val EDITOR_MENU_DIVIDER_TAG = "editor_menu:divider"

/** Formats of "Copiar como". */
enum class CopyFormat(val label: String) { MARKDOWN("Markdown"), PLAIN("Texto puro") }

/** Second list shown in place of the main one, with "‹ Voltar" on top. */
private enum class Submenu { COPY, EXPORT }

/** Label of each format under "Exportar". */
val ExportFormat.label: String
    get() = when (this) {
        ExportFormat.MARKDOWN -> "Markdown (.md)"
        ExportFormat.TEXT -> "Texto (.txt)"
        ExportFormat.PDF -> "PDF"
    }

/** Color of the label of an editor menu item, exposed to tests ("Mover para lixeira" is in the danger color). */
val MenuLabelColorKey = SemanticsPropertyKey<Color>("MenuLabelColor")

/**
 * ⋮ menu of the editor: Compartilhar, Copiar como, Exportar; a divider; Fixar no topo/Desafixar,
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
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleLock: () -> Unit,
    onTrash: () -> Unit,
) {
    val colors = ThouthskyTheme.colors
    // Every opening starts on the main list.
    var submenu by remember(expanded) { mutableStateOf<Submenu?>(null) }
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = colors.surface) {
        fun pick(action: () -> Unit) {
            onDismiss()
            action()
        }
        when (submenu) {
            Submenu.COPY -> {
                EditorMenuItem(null, BACK_LABEL) { submenu = null }
                CopyFormat.entries.forEach { format -> EditorMenuItem(null, format.label) { pick { onCopy(format) } } }
                return@DropdownMenu
            }
            Submenu.EXPORT -> {
                EditorMenuItem(null, BACK_LABEL) { submenu = null }
                ExportFormat.entries.forEach { format -> EditorMenuItem(null, format.label) { pick { onExport(format) } } }
                return@DropdownMenu
            }
            null -> Unit
        }
        EditorMenuItem(ThouthskyIcons.Share, "Compartilhar") { pick(onShare) }
        EditorMenuItem(ThouthskyIcons.Copy, "Copiar como", submenu = true) { submenu = Submenu.COPY }
        EditorMenuItem(ThouthskyIcons.Export, "Exportar", submenu = true) { submenu = Submenu.EXPORT }
        MenuDivider()
        EditorMenuItem(if (pinned) ThouthskyIcons.Unpin else ThouthskyIcons.Pin, if (pinned) "Desafixar" else "Fixar no topo") { pick(onTogglePin) }
        EditorMenuItem(ThouthskyIcons.Archive, if (archived) "Desarquivar" else "Arquivar") { pick(onToggleArchive) }
        EditorMenuItem(if (locked) ThouthskyIcons.Unlock else ThouthskyIcons.Lock, if (locked) "Desbloquear" else "Bloquear") { pick(onToggleLock) }
        MenuDivider()
        EditorMenuItem(ThouthskyIcons.Trash, "Mover para lixeira", color = colors.danger) { pick(onTrash) }
    }
}

/** First row of a submenu: goes back to the main list. */
const val BACK_LABEL = "‹ Voltar"

@Composable
internal fun MenuDivider() {
    HorizontalDivider(Modifier.padding(vertical = 4.dp).testTag(EDITOR_MENU_DIVIDER_TAG), color = ThouthskyTheme.colors.divider)
}

@Composable
internal fun EditorMenuItem(
    icon: ImageVector?,
    label: String,
    color: Color = ThouthskyTheme.colors.text,
    submenu: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val shown = if (enabled) color else ThouthskyTheme.colors.syntax
    DropdownMenuItem(
        text = { Text(label, fontSize = 15.sp, color = shown) },
        leadingIcon = icon?.let { { Icon(it, contentDescription = null, tint = shown, modifier = Modifier.size(20.dp)) } },
        trailingIcon = if (submenu) {
            { Icon(ThouthskyIcons.ChevronRight, contentDescription = null, tint = ThouthskyTheme.colors.secondary, modifier = Modifier.size(16.dp)) }
        } else {
            null
        },
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.testTag(EDITOR_MENU_ITEM_TAG).semantics { this[MenuLabelColorKey] = color },
    )
}
