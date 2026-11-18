package dev.thouthsky.app.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.launch
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.domain.ListSelection
import dev.thouthsky.app.domain.Note
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val NOTE_LIST_TAG = "note_list"
const val TOP_TITLE_TAG = "top_title"

/** Note list of the current selection, newest first, with the tag drawer and the new note button. */
@Composable
fun NotesScreen(
    state: NotesUiState,
    onSelect: (ListSelection) -> Unit,
    onToggleTag: (path: String) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenNote: (fileName: String) -> Unit,
    onNewNote: () -> Unit,
    now: Long = System.currentTimeMillis(),
) {
    val colors = ThouthskyTheme.colors
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    fun closeDrawerAnd(action: () -> Unit) {
        action()
        scope.launch { drawerState.close() }
    }
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            TagDrawer(
                state,
                onSelect = { closeDrawerAnd { onSelect(it) } },
                onToggleTag = onToggleTag,
                onOpenTrash = { closeDrawerAnd(onOpenTrash) },
            )
        },
    ) {
        Scaffold(
            containerColor = colors.background,
            topBar = { TopBar(state, onOpenDrawer = { scope.launch { drawerState.open() } }) },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onNewNote,
                    shape = RoundedCornerShape(20.dp),
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                    modifier = Modifier.size(58.dp),
                ) {
                    Icon(ThouthskyIcons.Pen, contentDescription = "Nova nota", modifier = Modifier.size(23.dp))
                }
            },
        ) { padding ->
            if (state.notes.isEmpty()) {
                EmptyNotes(Modifier.padding(padding))
            } else {
                LazyColumn(Modifier.padding(padding).fillMaxSize().testTag(NOTE_LIST_TAG)) {
                    items(state.notes, key = { it.fileName }) { note ->
                        NoteItem(note, now, onClick = { onOpenNote(note.fileName) })
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(state: NotesUiState, onOpenDrawer: () -> Unit) {
    val colors = ThouthskyTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(ThouthskyIcons.Menu, "Abrir tags", onOpenDrawer)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (state.selection is ListSelection.Tag) {
                Icon(ThouthskyIcons.Hash, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
            }
            Text(
                state.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag(TOP_TITLE_TAG),
            )
        }
        Spacer(Modifier.size(44.dp))
    }
}

/** Round 44 dp button of the top bars. */
@Composable
fun CircleIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val colors = ThouthskyTheme.colors
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        colors = IconButtonDefaults.iconButtonColors(containerColor = colors.surface, contentColor = colors.text),
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun NoteItem(note: Note, now: Long, onClick: () -> Unit) {
    val colors = ThouthskyTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.background)
            .clickable(onClick = onClick)
            .padding(start = 24.dp),
    ) {
        Column(
            Modifier.padding(top = 16.dp, bottom = 16.dp, end = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                note.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (note.preview.isNotEmpty()) {
                Text(
                    note.preview,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = colors.secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                relativeDate(note.modifiedAt, now),
                fontSize = 12.sp,
                color = colors.secondary,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        HorizontalDivider(color = colors.divider)
    }
}

@Composable
private fun EmptyNotes(modifier: Modifier) {
    val colors = ThouthskyTheme.colors
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Nenhuma nota ainda", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
            Text("Toque no lápis para escrever a primeira.", fontSize = 14.sp, color = colors.secondary)
        }
    }
}
