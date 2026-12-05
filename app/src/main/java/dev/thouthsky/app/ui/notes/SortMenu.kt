package dev.thouthsky.app.ui.notes

import dev.thouthsky.app.R
import androidx.compose.ui.res.stringResource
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

const val SORT_MENU_TITLE_TAG = "sort_menu:title"

/** Label of each note order in the "Ordenar por" menu (SORT-01 AC 3). */
val NoteSort.label: String
    @Composable get() = stringResource(
        when (this) {
            NoteSort.MODIFIED -> R.string.sort_modified
            NoteSort.CREATED -> R.string.sort_created
            NoteSort.TITLE -> R.string.sort_title
        },
    )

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
            stringResource(R.string.sort_by),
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
