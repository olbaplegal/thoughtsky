package dev.thouthsky.app.ui.notes

import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

/** Shown instead of the preview of a locked note. */
const val LOCKED_PREVIEW = "Nota bloqueada"

/** Content description of the lock beside the title of a locked note. */
const val LOCKED_DESCRIPTION = "Bloqueada"

/** Shown when the phone has no biometrics nor screen lock to protect a note with. */
const val NO_CREDENTIAL_MESSAGE = "Configure um bloqueio de tela no Android para bloquear notas."

/** Title of the system prompt that opens or unlocks a locked note. */
const val UNLOCK_PROMPT_TITLE = "Desbloquear nota"

/** Long-press menu of a note: Fixar/Desafixar, Arquivar/Desarquivar, Bloquear/Desbloquear and Mover para lixeira. */
@Composable
internal fun NoteActionsMenu(
    expanded: Boolean,
    pinned: Boolean,
    locked: Boolean,
    archived: Boolean,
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
        MenuItem(if (pinned) ThouthskyIcons.Unpin else ThouthskyIcons.Pin, if (pinned) "Desafixar" else "Fixar") { pick(onTogglePin) }
        MenuItem(ThouthskyIcons.Archive, if (archived) "Desarquivar" else "Arquivar") { pick(onToggleArchive) }
        MenuItem(if (locked) ThouthskyIcons.Unlock else ThouthskyIcons.Lock, if (locked) "Desbloquear" else "Bloquear") { pick(onToggleLock) }
        MenuItem(ThouthskyIcons.Trash, "Mover para lixeira") { pick(onTrash) }
    }
}

@Composable
private fun MenuItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = ThouthskyTheme.colors
    DropdownMenuItem(
        text = { Text(label, fontSize = 15.sp, color = colors.text) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = colors.text, modifier = Modifier.size(20.dp)) },
        onClick = onClick,
    )
}
