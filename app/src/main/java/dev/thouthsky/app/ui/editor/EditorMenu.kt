package dev.thouthsky.app.ui.editor

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val EDITOR_MENU_ITEM_TAG = "editor_menu:item"
const val EDITOR_MENU_DIVIDER_TAG = "editor_menu:divider"

/** Color of the label of an editor menu item, exposed to tests ("Mover para lixeira" is in the danger color). */
val MenuLabelColorKey = SemanticsPropertyKey<Color>("MenuLabelColor")

/**
 * ⋮ menu of the editor: Compartilhar, Copiar como, Exportar; a divider; Fixar no topo/Desafixar,
 * Arquivar/Desarquivar, Bloquear/Desbloquear; a divider; Mover para lixeira (danger color).
 */
@Composable
fun EditorMenu(
    expanded: Boolean,
    pinned: Boolean,
    archived: Boolean,
    locked: Boolean,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleLock: () -> Unit,
    onTrash: () -> Unit,
) {
    val colors = ThouthskyTheme.colors
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = colors.surface) {
        fun pick(action: () -> Unit) {
            onDismiss()
            action()
        }
        EditorMenuItem(ThouthskyIcons.Share, "Compartilhar") { onDismiss() }
        EditorMenuItem(ThouthskyIcons.Copy, "Copiar como", submenu = true) { onDismiss() }
        EditorMenuItem(ThouthskyIcons.Export, "Exportar", submenu = true) { onDismiss() }
        MenuDivider()
        EditorMenuItem(if (pinned) ThouthskyIcons.Unpin else ThouthskyIcons.Pin, if (pinned) "Desafixar" else "Fixar no topo") { pick(onTogglePin) }
        EditorMenuItem(ThouthskyIcons.Archive, if (archived) "Desarquivar" else "Arquivar") { pick(onToggleArchive) }
        EditorMenuItem(if (locked) ThouthskyIcons.Unlock else ThouthskyIcons.Lock, if (locked) "Desbloquear" else "Bloquear") { pick(onToggleLock) }
        MenuDivider()
        EditorMenuItem(ThouthskyIcons.Trash, "Mover para lixeira", color = colors.danger) { pick(onTrash) }
    }
}

@Composable
private fun MenuDivider() {
    HorizontalDivider(Modifier.padding(vertical = 4.dp).testTag(EDITOR_MENU_DIVIDER_TAG), color = ThouthskyTheme.colors.divider)
}

@Composable
internal fun EditorMenuItem(
    icon: ImageVector?,
    label: String,
    color: Color = ThouthskyTheme.colors.text,
    submenu: Boolean = false,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label, fontSize = 15.sp, color = color) },
        leadingIcon = icon?.let { { Icon(it, contentDescription = null, tint = color, modifier = Modifier.size(20.dp)) } },
        trailingIcon = if (submenu) {
            { Icon(ThouthskyIcons.ChevronRight, contentDescription = null, tint = ThouthskyTheme.colors.secondary, modifier = Modifier.size(16.dp)) }
        } else {
            null
        },
        onClick = onClick,
        modifier = Modifier.testTag(EDITOR_MENU_ITEM_TAG).semantics { this[MenuLabelColorKey] = color },
    )
}
