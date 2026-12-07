package dev.thoughtsky.app.ui.notes

import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.thoughtsky.app.domain.ExportFormat
import dev.thoughtsky.app.ui.editor.CopyFormat
import dev.thoughtsky.app.ui.editor.EditorMenuItem
import dev.thoughtsky.app.ui.editor.MenuDivider
import dev.thoughtsky.app.ui.editor.label
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme





/** Second list shown in place of the main one, with "‹ Voltar" on top. */
private enum class Submenu { COPY, EXPORT }

/**
 * "Mais opções" of the selection mode (SEL-03 AC 1, 2): Arquivar/Desarquivar, Bloquear/Desbloquear, a divider,
 * Compartilhar, Copiar como ▸ and Exportar ▸ (of one note or, together, of several: MULT-01..03).
 * "Copiar como" and "Exportar" swap the menu's content for their formats, under "‹ Voltar", as in the editor.
 */
@Composable
internal fun SelectionMenu(
    expanded: Boolean,
    archived: Boolean,
    locked: Boolean,
    onDismiss: () -> Unit,
    onArchive: () -> Unit,
    onLock: () -> Unit,
    onShare: () -> Unit,
    onCopy: (CopyFormat) -> Unit,
    onExport: (ExportFormat) -> Unit,
) {
    // Every opening starts on the main list.
    var submenu by remember(expanded) { mutableStateOf<Submenu?>(null) }
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = ThoughtskyTheme.colors.surface) {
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
        EditorMenuItem(ThoughtskyIcons.Archive, if (archived) stringResource(R.string.unarchive) else stringResource(R.string.archive)) { pick(onArchive) }
        EditorMenuItem(if (locked) ThoughtskyIcons.Unlock else ThoughtskyIcons.Lock, if (locked) stringResource(R.string.unlock) else stringResource(R.string.lock)) { pick(onLock) }
        MenuDivider()
        EditorMenuItem(ThoughtskyIcons.Share, stringResource(R.string.share)) { pick(onShare) }
        EditorMenuItem(ThoughtskyIcons.Copy, stringResource(R.string.copy_as), submenu = true) { submenu = Submenu.COPY }
        EditorMenuItem(ThoughtskyIcons.Export, stringResource(R.string.export), submenu = true) { submenu = Submenu.EXPORT }
    }
}
