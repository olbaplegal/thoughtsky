package dev.thoughtsky.app.ui.notes

import dev.thoughtsky.app.platform.Texts
import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons


/** "Nota restaurada" for one note, "N notas restauradas" for more (SEL-05 AC 4). */
fun restoredMessage(count: Int, texts: Texts) = texts.count(R.plurals.restored, count)

/** "Apagar 1 nota para sempre?" / "Apagar N notas para sempre?" (SEL-05 AC 5). */
fun deleteForeverQuestion(count: Int, texts: Texts) = texts.count(R.plurals.delete_forever_question, count)

/**
 * Selection bar of "Lixeira" (SEL-05 AC 2): "Restaurar" and "Apagar para sempre", in this order; no ⋮,
 * no magnifier and no ☰. Neither action shows or copies the text of a note (SEL-05 AC 7).
 */
@Composable
internal fun TrashSelectionBar(count: Int, onExit: () -> Unit, onRestore: () -> Unit, onDeleteForever: () -> Unit) {
    SelectionBar(count, onExit) {
        BarIconButton(ThoughtskyIcons.Restore, stringResource(R.string.restore), onRestore)
        BarIconButton(ThoughtskyIcons.Trash, stringResource(R.string.delete_forever), onDeleteForever)
    }
}
