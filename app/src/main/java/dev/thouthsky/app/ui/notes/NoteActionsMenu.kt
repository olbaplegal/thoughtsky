package dev.thouthsky.app.ui.notes

import androidx.compose.runtime.Composable
import dev.thouthsky.app.domain.ExportFormat
import dev.thouthsky.app.ui.editor.CopyFormat
import dev.thouthsky.app.ui.editor.EditorMenu

/** Shown instead of the preview of a locked note. */
const val LOCKED_PREVIEW = "Nota bloqueada"

/** Content description of the lock beside the title of a locked note. */
const val LOCKED_DESCRIPTION = "Bloqueada"

/** Shown when the phone has no biometrics nor screen lock to protect a note with. */
const val NO_CREDENTIAL_MESSAGE = "Configure um bloqueio de tela no Android para bloquear notas."

/** Title of the system prompt that opens or unlocks a locked note. */
const val UNLOCK_PROMPT_TITLE = "Desbloquear nota"

/**
 * Long-press menu of a note (VIS-05 AC 1): the editor's ⋮ menu, in the same order and with the same
 * submenus: Compartilhar, Copiar como ▸, Exportar ▸; Fixar no topo/Desafixar, Arquivar/Desarquivar,
 * Bloquear/Desbloquear; Mover para lixeira.
 */
@Composable
internal fun NoteActionsMenu(
    expanded: Boolean,
    pinned: Boolean,
    locked: Boolean,
    archived: Boolean,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onCopy: (CopyFormat) -> Unit,
    onExport: (ExportFormat) -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleLock: () -> Unit,
    onTrash: () -> Unit,
) {
    EditorMenu(
        expanded = expanded,
        pinned = pinned,
        archived = archived,
        locked = locked,
        onDismiss = onDismiss,
        onShare = onShare,
        onCopy = onCopy,
        onExport = onExport,
        onTogglePin = onTogglePin,
        onToggleArchive = onToggleArchive,
        onToggleLock = onToggleLock,
        onTrash = onTrash,
    )
}
