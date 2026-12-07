package dev.thoughtsky.app.ui.notes

import dev.thoughtsky.app.R
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.ListSelection
import dev.thoughtsky.app.domain.NoteSort
import dev.thoughtsky.app.domain.TagNode
import dev.thoughtsky.app.domain.TagOrder
import dev.thoughtsky.app.ui.LocalSettings
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val DRAWER_ALL_TAG = "drawer:all"
const val DRAWER_UNTAGGED_TAG = "drawer:untagged"
const val DRAWER_TASKS_TAG = "drawer:tasks"
const val DRAWER_TODAY_TAG = "drawer:today"
const val DRAWER_LOCKED_TAG = "drawer:locked"
const val DRAWER_PINNED_TAG = "drawer:pinned"
const val DRAWER_ARCHIVE_TAG = "drawer:archive"
const val DRAWER_TRASH_TAG = "drawer:trash"
const val DRAWER_TAG = "drawer"
const val DRAWER_MENU_ITEM_TAG = "drawer:menu:item"
const val DRAWER_MENU_DIVIDER_TAG = "drawer:menu:divider"

/** Label of each tag order in the drawer ⋮ menu (VIS-06 AC 5). */
val TagOrder.label: String
    @Composable get() = stringResource(
        when (this) {
            TagOrder.TITLE -> R.string.tag_order_title
            TagOrder.COUNT -> R.string.tag_order_count
            TagOrder.RECENT -> R.string.tag_order_recent
        },
    )

/** Background and content colors of a drawer row, exposed to tests (VIS-02). */
val DrawerRowColorsKey = SemanticsPropertyKey<Pair<Color, Color>>("DrawerRowColors")

/** Icon drawn at the start of a drawer row, exposed to tests (it has no content description). */
val DrawerIconKey = SemanticsPropertyKey<ImageVector>("DrawerIcon")

/** Test tag of the drawer row of a tag path. */
fun drawerTagTestTag(path: String) = "drawer:tag:$path"

/** The 5 categories inside "Notas", in drawer order. */
private val NOTE_CATEGORIES = listOf(
    Category(ListSelection.Untagged, R.string.list_untagged, ThoughtskyIcons.Untagged, DRAWER_UNTAGGED_TAG),
    Category(ListSelection.Tasks, R.string.list_tasks, ThoughtskyIcons.Square, DRAWER_TASKS_TAG),
    Category(ListSelection.Today, R.string.list_today, ThoughtskyIcons.Calendar, DRAWER_TODAY_TAG),
    Category(ListSelection.Locked, R.string.list_locked, ThoughtskyIcons.Lock, DRAWER_LOCKED_TAG),
    Category(ListSelection.Pinned, R.string.list_pinned, ThoughtskyIcons.Pin, DRAWER_PINNED_TAG),
)

private data class Category(val selection: ListSelection, @StringRes val title: Int, val icon: ImageVector, val testTag: String)

/** What the drawer ⋮ menu does (VIS-01, VIS-06). */
class DrawerMenuActions(
    val onBackup: () -> Unit = {},
    val onRestore: () -> Unit = {},
    val onImport: () -> Unit = {},
    val onTagOrder: (TagOrder) -> Unit = {},
    val onExpandAllTags: () -> Unit = {},
    val onCollapseAllTags: () -> Unit = {},
    /** Order of the notes chosen with ⇕ in the "Notas" row (SORT-01). */
    val onNoteSort: (NoteSort) -> Unit = {},
)

/**
 * Side drawer: the ⋮ menu at the top, "Notas" with its collapsible categories (Sem tag, Tarefas,
 * Hoje, Bloqueadas, Fixado), then "Arquivo" and "Lixeira" (a category of the list too), then the tag tree with counts; the
 * settings button in the footer, on the right. The selected row is filled (`selected`/`onSelected`).
 */
@Composable
fun TagDrawer(
    state: NotesUiState,
    onSelect: (ListSelection) -> Unit,
    onToggleTag: (path: String) -> Unit,
    onToggleNotes: () -> Unit,
    onOpenSettings: () -> Unit,
    menu: DrawerMenuActions = DrawerMenuActions(),
) {
    val colors = ThoughtskyTheme.colors
    BoxWithConstraints(
        Modifier
            .width(312.dp)
            .fillMaxHeight()
            .background(colors.drawer)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag(DRAWER_TAG),
    ) {
        // The footer sits at the bottom of a short drawer and after the last tag of a long one.
        Column(Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight)) {
            DrawerTop(menu)
            DrawerItems(state, onSelect, onToggleTag, onToggleNotes, menu.onNoteSort)
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.End) {
                CircleIconButton(ThoughtskyIcons.Sliders, stringResource(R.string.settings_title), onOpenSettings, containerColor = colors.background)
            }
        }
    }
}

@Composable
private fun DrawerItems(
    state: NotesUiState,
    onSelect: (ListSelection) -> Unit,
    onToggleTag: (path: String) -> Unit,
    onToggleNotes: () -> Unit,
    onNoteSort: (NoteSort) -> Unit,
) {
    val colors = ThoughtskyTheme.colors
    Column(Modifier.padding(bottom = 12.dp)) {
        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            DrawerRow(
                ThoughtskyIcons.Notes, stringResource(R.string.list_all_notes),
                selected = state.selection == ListSelection.All,
                onClick = { onSelect(ListSelection.All) },
                modifier = Modifier.testTag(DRAWER_ALL_TAG),
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SortButton(onNoteSort)
                        ExpandButton(state.notesExpanded, stringResource(R.string.list_all_notes), onToggleNotes)
                    }
                },
            )
            if (state.notesExpanded) {
                NOTE_CATEGORIES.forEach { category ->
                    DrawerRow(
                        category.icon, stringResource(category.title),
                        selected = state.selection == category.selection,
                        onClick = { onSelect(category.selection) },
                        modifier = Modifier.testTag(category.testTag),
                        indent = 16.dp,
                    )
                }
            }
            DrawerRow(
                ThoughtskyIcons.Archive, stringResource(R.string.list_archived),
                selected = state.selection == ListSelection.Archived,
                onClick = { onSelect(ListSelection.Archived) },
                modifier = Modifier.testTag(DRAWER_ARCHIVE_TAG),
            )
            DrawerRow(
                ThoughtskyIcons.Trash, stringResource(R.string.list_trash),
                selected = state.selection == ListSelection.Trash,
                onClick = { onSelect(ListSelection.Trash) },
                modifier = Modifier.testTag(DRAWER_TRASH_TAG),
            )
        }
        if (state.tagTree.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(start = 26.dp, end = 26.dp, top = 14.dp, bottom = 10.dp), color = colors.divider)
            Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                state.tagTree.forEach { TagRows(it, depth = 0, state, onSelect, onToggleTag) }
            }
        }
    }
}

/** Top of the drawer: the round ⋮ button on the left and its menu (no logo nor app name). */
@Composable
private fun DrawerTop(menu: DrawerMenuActions) {
    val colors = ThoughtskyTheme.colors
    var open by remember { mutableStateOf(false) }
    // The menu opens on its main list; "Ordem da lista de etiquetas" swaps it for the orders.
    var orders by remember(open) { mutableStateOf(false) }
    val current = LocalSettings.current.tagOrder
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)) {
        Box {
            CircleIconButton(ThoughtskyIcons.More, stringResource(R.string.drawer_more), { open = true }, containerColor = colors.background)
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
                fun pick(action: () -> Unit) {
                    open = false
                    action()
                }
                if (orders) {
                    DrawerMenuItem(ThoughtskyIcons.SortArrows, stringResource(R.string.tag_order), trailing = ThoughtskyIcons.ChevronDown, bold = true) { orders = false }
                    DrawerMenuDivider()
                    TagOrder.entries.forEach { order ->
                        DrawerMenuItem(
                            if (order == current) ThoughtskyIcons.Check else null,
                            order.label,
                            checked = order == current,
                        ) { pick { menu.onTagOrder(order) } }
                    }
                    return@DropdownMenu
                }
                DrawerMenuItem(ThoughtskyIcons.Backup, stringResource(R.string.backup_all)) { pick(menu.onBackup) }
                DrawerMenuItem(ThoughtskyIcons.Restore, stringResource(R.string.restore_backup)) { pick(menu.onRestore) }
                DrawerMenuItem(ThoughtskyIcons.Import, stringResource(R.string.import_notes)) { pick(menu.onImport) }
                DrawerMenuDivider()
                DrawerMenuItem(ThoughtskyIcons.SortArrows, stringResource(R.string.tag_order), trailing = ThoughtskyIcons.ChevronRight) { orders = true }
                DrawerMenuItem(ThoughtskyIcons.ExpandAll, stringResource(R.string.expand_all_tags)) { pick(menu.onExpandAllTags) }
                DrawerMenuItem(ThoughtskyIcons.CollapseAll, stringResource(R.string.collapse_all_tags)) { pick(menu.onCollapseAllTags) }
            }
        }
    }
}

@Composable
internal fun DrawerMenuDivider() {
    HorizontalDivider(Modifier.padding(vertical = 4.dp).testTag(DRAWER_MENU_DIVIDER_TAG), color = ThoughtskyTheme.colors.divider)
}

/** One row of a drawer menu; [checked] marks the current choice of a list of options. */
@Composable
internal fun DrawerMenuItem(
    icon: ImageVector?,
    label: String,
    trailing: ImageVector? = null,
    bold: Boolean = false,
    checked: Boolean? = null,
    onClick: () -> Unit,
) {
    val colors = ThoughtskyTheme.colors
    DropdownMenuItem(
        text = { Text(label, fontSize = 15.sp, color = colors.text, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal) },
        leadingIcon = { Icon(icon ?: ThoughtskyIcons.Check, contentDescription = null, tint = if (icon == null) Color.Transparent else colors.text, modifier = Modifier.size(20.dp)) },
        trailingIcon = trailing?.let { { Icon(it, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(16.dp)) } },
        onClick = onClick,
        modifier = Modifier.testTag(DRAWER_MENU_ITEM_TAG).semantics { if (checked != null) selected = checked },
    )
}

/** ⇕ of the "Notas" row: opens "Ordenar por" (SORT-01 AC 1). */
@Composable
private fun SortButton(onNoteSort: (NoteSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(36.dp)) {
            Icon(ThoughtskyIcons.UpDown, contentDescription = stringResource(R.string.sort_notes), modifier = Modifier.size(16.dp))
        }
        SortMenu(open, LocalSettings.current.noteSort, onDismiss = { open = false }, onSort = onNoteSort)
    }
}

/** Arrow that collapses or expands what is under a drawer row. */
@Composable
private fun ExpandButton(expanded: Boolean, name: String, onToggle: () -> Unit) {
    IconButton(onClick = onToggle, modifier = Modifier.size(36.dp)) {
        Icon(
            if (expanded) ThoughtskyIcons.ChevronDown else ThoughtskyIcons.ChevronRight,
            contentDescription = stringResource(if (expanded) R.string.collapse_named else R.string.expand_named, name),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun TagRows(
    node: TagNode,
    depth: Int,
    state: NotesUiState,
    onSelect: (ListSelection) -> Unit,
    onToggleTag: (String) -> Unit,
) {
    val expanded = node.path in state.expandedTags
    DrawerRow(
        icon = ThoughtskyIcons.Hash,
        label = node.name,
        selected = (state.selection as? ListSelection.Tag)?.path.equals(node.path, ignoreCase = true),
        onClick = { onSelect(ListSelection.Tag(node.path)) },
        modifier = Modifier.testTag(drawerTagTestTag(node.path)),
        indent = 16.dp * depth,
        count = node.count,
        trailing = if (node.children.isEmpty()) null else {
            { ExpandButton(expanded, node.name) { onToggleTag(node.path) } }
        },
    )
    if (expanded) node.children.forEach { TagRows(it, depth + 1, state, onSelect, onToggleTag) }
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    indent: Dp = 0.dp,
    count: Int? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = ThoughtskyTheme.colors
    val content = if (selected) colors.onSelected else colors.text
    val background = if (selected) colors.selected else colors.drawer
    Row(
        modifier
            .semantics { this[DrawerRowColorsKey] = background to content }
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(start = 14.dp + indent, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp).semantics { this[DrawerIconKey] = icon })
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = content,
            modifier = Modifier.weight(1f),
        )
        if (count != null) {
            Text(count.toString(), fontSize = 13.sp, color = if (selected) content else colors.secondary)
        }
        if (trailing != null) {
            CompositionLocalProvider(LocalContentColor provides if (selected) content else colors.secondary) { trailing() }
        } else {
            Spacer(Modifier.width(8.dp))
        }
    }
}
