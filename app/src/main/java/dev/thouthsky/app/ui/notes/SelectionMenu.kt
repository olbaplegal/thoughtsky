package dev.thouthsky.app.ui.notes

import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.thouthsky.app.domain.ExportFormat
import dev.thouthsky.app.ui.editor.BACK_LABEL
import dev.thouthsky.app.ui.editor.CopyFormat
import dev.thouthsky.app.ui.editor.EditorMenuItem
import dev.thouthsky.app.ui.editor.MenuDivider
import dev.thouthsky.app.ui.editor.label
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

/** Second list shown in place of the main one, with "‹ Voltar" on top. */
private enum class Submenu { COPY, EXPORT }

/**
 * "Mais opções" of the selection mode (SEL-03 AC 1, 2): Arquivar/Desarquivar, Bloquear/Desbloquear, a divider,
 * Compartilhar, Copiar como ▸ and Exportar ▸. The last three act on one note: disabled unless [single].
 * "Copiar como" and "Exportar" swap the menu's content for their formats, under "‹ Voltar", as in the editor.
 */
@Composable
internal fun SelectionMenu(
    expanded: Boolean,
    archived: Boolean,
    locked: Boolean,
    single: Boolean,
    onDismiss: () -> Unit,
    onArchive: () -> Unit,
    onLock: () -> Unit,
    onShare: () -> Unit,
    onCopy: (CopyFormat) -> Unit,
    onExport: (ExportFormat) -> Unit,
) {
    // Every opening starts on the main list.
    var submenu by remember(expanded) { mutableStateOf<Submenu?>(null) }
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = ThouthskyTheme.colors.surface) {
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
        EditorMenuItem(ThouthskyIcons.Archive, if (archived) "Desarquivar" else "Arquivar") { pick(onArchive) }
        EditorMenuItem(if (locked) ThouthskyIcons.Unlock else ThouthskyIcons.Lock, if (locked) "Desbloquear" else "Bloquear") { pick(onLock) }
        MenuDivider()
        EditorMenuItem(ThouthskyIcons.Share, "Compartilhar", enabled = single) { pick(onShare) }
        EditorMenuItem(ThouthskyIcons.Copy, "Copiar como", submenu = true, enabled = single) { submenu = Submenu.COPY }
        EditorMenuItem(ThouthskyIcons.Export, "Exportar", submenu = true, enabled = single) { submenu = Submenu.EXPORT }
    }
}
