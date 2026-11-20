package dev.thouthsky.app.ui.notes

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import dev.thouthsky.app.domain.ListSelection
import dev.thouthsky.app.domain.TagNode
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val DRAWER_ALL_TAG = "drawer:all"
const val DRAWER_UNTAGGED_TAG = "drawer:untagged"
const val DRAWER_TASKS_TAG = "drawer:tasks"
const val DRAWER_TODAY_TAG = "drawer:today"
const val DRAWER_LOCKED_TAG = "drawer:locked"
const val DRAWER_PINNED_TAG = "drawer:pinned"
const val DRAWER_ARCHIVE_TAG = "drawer:archive"
const val DRAWER_TRASH_TAG = "drawer:trash"
const val DRAWER_TAG = "drawer"
const val SETTINGS_DESCRIPTION = "Configurações"

/** Icon drawn at the start of a drawer row, exposed to tests (it has no content description). */
val DrawerIconKey = SemanticsPropertyKey<ImageVector>("DrawerIcon")

/** Test tag of the drawer row of a tag path. */
fun drawerTagTestTag(path: String) = "drawer:tag:$path"

/** The 5 categories inside "Notas", in drawer order. */
private val NOTE_CATEGORIES = listOf(
    Category(ListSelection.Untagged, UNTAGGED_TITLE, ThouthskyIcons.Untagged, DRAWER_UNTAGGED_TAG),
    Category(ListSelection.Tasks, TASKS_TITLE, ThouthskyIcons.Square, DRAWER_TASKS_TAG),
    Category(ListSelection.Today, TODAY_TITLE, ThouthskyIcons.Calendar, DRAWER_TODAY_TAG),
    Category(ListSelection.Locked, LOCKED_TITLE, ThouthskyIcons.Lock, DRAWER_LOCKED_TAG),
    Category(ListSelection.Pinned, PINNED_TITLE, ThouthskyIcons.Pin, DRAWER_PINNED_TAG),
)

private data class Category(val selection: ListSelection, val title: String, val icon: ImageVector, val testTag: String)

/**
 * Side drawer: "Notas" with its collapsible categories (Sem tag, Tarefas, Hoje, Bloqueadas,
 * Fixado), then "Arquivo" and "Lixeira", then the tag tree with counts; the settings button in the footer, on the right.
 */
@Composable
fun TagDrawer(
    state: NotesUiState,
    onSelect: (ListSelection) -> Unit,
    onToggleTag: (path: String) -> Unit,
    onToggleNotes: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = ThouthskyTheme.colors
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
            DrawerItems(state, onSelect, onToggleTag, onToggleNotes, onOpenTrash)
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.End) {
                CircleIconButton(ThouthskyIcons.Sliders, SETTINGS_DESCRIPTION, onOpenSettings, containerColor = colors.background)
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
    onOpenTrash: () -> Unit,
) {
    val colors = ThouthskyTheme.colors
    Column(Modifier.padding(bottom = 12.dp)) {
        Row(Modifier.padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(ThouthskyIcons.Cloud, contentDescription = null, tint = colors.accent, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(10.dp))
            Text("Thouthsky", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.text)
        }
        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            DrawerRow(
                ThouthskyIcons.Notes, ALL_NOTES_TITLE,
                selected = state.selection == ListSelection.All,
                onClick = { onSelect(ListSelection.All) },
                modifier = Modifier.testTag(DRAWER_ALL_TAG),
                trailing = { ExpandButton(state.notesExpanded, ALL_NOTES_TITLE, onToggleNotes) },
            )
            if (state.notesExpanded) {
                NOTE_CATEGORIES.forEach { category ->
                    DrawerRow(
                        category.icon, category.title,
                        selected = state.selection == category.selection,
                        onClick = { onSelect(category.selection) },
                        modifier = Modifier.testTag(category.testTag),
                        indent = 16.dp,
                    )
                }
            }
            DrawerRow(
                ThouthskyIcons.Archive, ARCHIVED_TITLE,
                selected = state.selection == ListSelection.Archived,
                onClick = { onSelect(ListSelection.Archived) },
                modifier = Modifier.testTag(DRAWER_ARCHIVE_TAG),
            )
            DrawerRow(
                ThouthskyIcons.Trash, "Lixeira",
                selected = false,
                onClick = onOpenTrash,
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

/** Arrow that collapses or expands what is under a drawer row. */
@Composable
private fun ExpandButton(expanded: Boolean, name: String, onToggle: () -> Unit) {
    IconButton(onClick = onToggle, modifier = Modifier.size(36.dp)) {
        Icon(
            if (expanded) ThouthskyIcons.ChevronDown else ThouthskyIcons.ChevronRight,
            contentDescription = (if (expanded) "Recolher " else "Expandir ") + name,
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
        icon = ThouthskyIcons.Hash,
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
    val colors = ThouthskyTheme.colors
    val content = if (selected) colors.onSelected else colors.text
    Row(
        modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.selected else colors.drawer)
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
