package dev.thouthsky.app.ui.notes

import androidx.compose.runtime.Composable
import dev.thouthsky.app.ui.theme.ThouthskyIcons

const val RESTORE_DESCRIPTION = "Restaurar"
const val DELETE_FOREVER_DESCRIPTION = "Apagar para sempre"

/** "Nota restaurada" for one note, "N notas restauradas" for more (SEL-05 AC 4). */
fun restoredMessage(count: Int) = if (count == 1) "Nota restaurada" else "$count notas restauradas"

/** "Apagar 1 nota para sempre?" / "Apagar N notas para sempre?" (SEL-05 AC 5). */
fun deleteForeverQuestion(count: Int) = if (count == 1) "Apagar 1 nota para sempre?" else "Apagar $count notas para sempre?"

/**
 * Selection bar of "Lixeira" (SEL-05 AC 2): "Restaurar" and "Apagar para sempre", in this order; no ⋮,
 * no magnifier and no ☰. Neither action shows or copies the text of a note (SEL-05 AC 7).
 */
@Composable
internal fun TrashSelectionBar(count: Int, onExit: () -> Unit, onRestore: () -> Unit, onDeleteForever: () -> Unit) {
    SelectionBar(count, onExit) {
        CircleIconButton(ThouthskyIcons.Restore, RESTORE_DESCRIPTION, onRestore)
        CircleIconButton(ThouthskyIcons.Trash, DELETE_FOREVER_DESCRIPTION, onDeleteForever)
    }
}
