package dev.thouthsky.app.ui.notes

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.domain.NoteSort
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val SORT_MENU_TITLE = "Ordenar por"
const val SORT_MENU_TITLE_TAG = "sort_menu:title"
const val SORT_NOTES_DESCRIPTION = "Ordenar notas"

/** Label of each note order in the "Ordenar por" menu (SORT-01 AC 3). */
val NoteSort.label: String
    get() = when (this) {
        NoteSort.MODIFIED -> "Data de modificação"
        NoteSort.CREATED -> "Data de criação"
        NoteSort.TITLE -> "Título (A–Z)"
    }

/**
 * "Ordenar por" menu, opened by ⇕ in the drawer and by the list title: the 3 note orders with
 * [current] checked; choosing one calls [onSort]. [extra] adds rows below (e.g. "Esvaziar lixeira").
 */
@Composable
fun SortMenu(
    expanded: Boolean,
    current: NoteSort,
    onDismiss: () -> Unit,
    onSort: (NoteSort) -> Unit,
    extra: @Composable ColumnScope.(close: () -> Unit) -> Unit = {},
) {
    val colors = ThouthskyTheme.colors
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = colors.surface) {
        Text(
            SORT_MENU_TITLE,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.secondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).testTag(SORT_MENU_TITLE_TAG),
        )
        NoteSort.entries.forEach { sort ->
            DrawerMenuItem(if (sort == current) ThouthskyIcons.Check else null, sort.label, checked = sort == current) {
                onDismiss()
                onSort(sort)
            }
        }
        extra(onDismiss)
    }
}
