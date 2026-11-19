package dev.thouthsky.app.ui.notes

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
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

/** How long "Desfazer" stays available after a note goes to the trash. */
const val UNDO_MILLIS = 4_000L

private val TRASH_ACTION_WIDTH = 74.dp

/** Note list of the current selection, newest first, with the tag drawer and the new note button. */
@Composable
fun NotesScreen(
    state: NotesUiState,
    onSelect: (ListSelection) -> Unit,
    onToggleTag: (path: String) -> Unit,
    onToggleNotes: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenNote: (fileName: String) -> Unit,
    onNewNote: () -> Unit,
    onTrash: (fileName: String) -> Unit,
    onUndoTrash: () -> Unit,
    now: Long = System.currentTimeMillis(),
) {
    val colors = ThouthskyTheme.colors
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun trash(fileName: String) {
        onTrash(fileName)
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch {
            val result = withTimeoutOrNull(UNDO_MILLIS) {
                snackbarHostState.showSnackbar("Nota movida para a lixeira", "Desfazer", duration = SnackbarDuration.Indefinite)
            }
            if (result == SnackbarResult.ActionPerformed) onUndoTrash()
        }
    }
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
                onToggleNotes = onToggleNotes,
                onOpenTrash = { closeDrawerAnd(onOpenTrash) },
            )
        },
    ) {
        Scaffold(
            containerColor = colors.background,
            topBar = { TopBar(state, onOpenDrawer = { scope.launch { drawerState.open() } }) },
            snackbarHost = { SnackbarHost(snackbarHostState) },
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
                        SwipeToTrash(onTrash = { trash(note.fileName) }) {
                            NoteItem(note, now, onClick = { onOpenNote(note.fileName) })
                        }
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

/**
 * Swiping the item to the left reveals the trash button; releasing past half of it keeps it open.
 * SPEC_DEVIATION: the design names SwipeToDismissBox; a reveal (swipe, then tap the trash) is used instead.
 * Reason: LIX-01 AC 1 asks for "desliza … e toca em lixeira", and the approved design shows a revealed button.
 */
@Composable
private fun SwipeToTrash(onTrash: () -> Unit, content: @Composable () -> Unit) {
    val colors = ThouthskyTheme.colors
    val revealPx = with(LocalDensity.current) { TRASH_ACTION_WIDTH.toPx() }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box {
        if (offset.value < 0f) {
            Box(
                Modifier.matchParentSize(),
                contentAlignment = Alignment.CenterEnd,
            ) {
                IconButton(
                    onClick = onTrash,
                    shape = RectangleShape,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = colors.danger, contentColor = Color.White),
                    modifier = Modifier.width(TRASH_ACTION_WIDTH).fillMaxHeight(),
                ) {
                    Icon(ThouthskyIcons.Trash, contentDescription = "Mover para lixeira", modifier = Modifier.size(20.dp))
                }
            }
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch { offset.snapTo((offset.value + delta).coerceIn(-revealPx, 0f)) }
                    },
                    onDragStopped = { velocity ->
                        val open = offset.value < -revealPx / 2 || velocity < -1_000f
                        offset.animateTo(if (open) -revealPx else 0f)
                    },
                ),
        ) { content() }
    }
}

/** Row of a note: title, preview in up to 2 lines and the relative date. */
@Composable
internal fun NoteItem(note: Note, now: Long, onClick: () -> Unit) {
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
