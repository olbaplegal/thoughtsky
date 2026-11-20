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
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.thouthsky.app.platform.Authenticator
import dev.thouthsky.app.platform.ExportResult
import dev.thouthsky.app.domain.ExportFormat
import dev.thouthsky.app.ui.editor.COPIED_MESSAGE
import dev.thouthsky.app.ui.editor.CopyFormat
import dev.thouthsky.app.ui.editor.NoteOutput
import androidx.compose.ui.platform.LocalContext
import dev.thouthsky.app.platform.ComingSoonDataActions
import dev.thouthsky.app.platform.DataActions
import dev.thouthsky.app.domain.TagOrder
import dev.thouthsky.app.domain.NoteSort
import dev.thouthsky.app.platform.LockSession
import dev.thouthsky.app.ui.authenticateToUnlock
import dev.thouthsky.app.ui.openWithUnlock
import dev.thouthsky.app.ui.LocalSettings
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.domain.ListSelection
import dev.thouthsky.app.domain.Note
import dev.thouthsky.app.domain.TRASH_PREFIX
import dev.thouthsky.app.ui.trash.ConfirmDialog
import dev.thouthsky.app.ui.trash.EMPTY_TRASH_LABEL
import dev.thouthsky.app.ui.trash.EmptyTrash
import dev.thouthsky.app.ui.trash.TRASH_LIST_TAG
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.SemanticsPropertyKey
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val NOTE_LIST_TAG = "note_list"
const val TOP_TITLE_TAG = "top_title"
/** The list title with its ⌄: tapping it opens "Ordenar por". */
const val TOP_TITLE_BUTTON_TAG = "top_title_button"
const val TOP_TITLE_ARROW_TAG = "top_title_arrow"
const val NEW_NOTE_BUTTON_TAG = "new_note_button"
const val TOP_TITLE_ICON_TAG = "top_title_icon"

/** Icon drawn before the list title (# for a tag, the trash can for "Lixeira"), exposed to tests. */
val TitleIconKey = SemanticsPropertyKey<ImageVector>("TitleIcon")

/** Content description of the pin shown beside the date of a pinned note. */
const val PINNED_DESCRIPTION = "Fixada"

/** Content description of the magnifier at the right of the list title. */
const val SEARCH_DESCRIPTION = "Buscar"

/** How long "Desfazer" stays available after a note goes to the trash. */
const val UNDO_MILLIS = 4_000L

const val TRASHED_MESSAGE = "Nota movida para a lixeira"
const val ARCHIVED_MESSAGE = "Nota arquivada"

/** Key, in the list's SavedStateHandle, of what the editor just did to the note it left ([EditorResult] name). */
const val EDITOR_RESULT_KEY = "editor_result"

/** What the editor did before going back to the list, which then offers "Desfazer". */
enum class EditorResult { TRASHED, ARCHIVED }

private val SWIPE_ACTION_WIDTH = 74.dp

/** Note list of the current selection, newest first, with the tag drawer and the new note button. */
@Composable
fun NotesScreen(
    state: NotesUiState,
    onSelect: (ListSelection) -> Unit,
    onToggleTag: (path: String) -> Unit,
    onToggleNotes: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNote: (fileName: String) -> Unit,
    onNewNote: () -> Unit,
    onTrash: (fileName: String) -> Unit,
    onUndoTrash: () -> Unit,
    onTogglePin: (fileName: String) -> Unit,
    onToggleLock: (fileName: String) -> Unit,
    onToggleArchive: (fileName: String) -> Unit,
    onMessageShown: () -> Unit,
    authenticator: Authenticator,
    /** What the editor just did (shown once with "Desfazer"), then [onEditorResultShown]. */
    editorResult: EditorResult? = null,
    /** Unarchives the note the editor just archived. */
    onUndoArchive: () -> Unit = {},
    onEditorResultShown: () -> Unit = {},
    lockSession: LockSession,
    now: Long = System.currentTimeMillis(),
    /** Backup, restore and import of the drawer ⋮ menu. */
    dataActions: DataActions = ComingSoonDataActions,
    /** Saves the chosen order of the drawer tags. */
    onTagOrder: (TagOrder) -> Unit = {},
    onExpandAllTags: () -> Unit = {},
    onCollapseAllTags: () -> Unit = {},
    /** Saves the chosen order of the notes (every list). */
    onNoteSort: (NoteSort) -> Unit = {},
    /** Opens a note of the trash (read only), once any lock is cleared. */
    onOpenTrashNote: (fileName: String) -> Unit = {},
    /** Deletes every note of the trash (after the confirmation). */
    onEmptyTrash: () -> Unit = {},
    /** Saves a copy of [text] in [format] where the person chooses ("Salvar como"), as the editor does. */
    onExport: suspend (text: String, format: ExportFormat) -> ExportResult = { _, _ -> ExportResult.CANCELLED },
) {
    val colors = ThouthskyTheme.colors
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    /** Shows [message] with "Desfazer" for [UNDO_MILLIS]; tapping it calls [onUndo]. */
    fun offerUndo(message: String, onUndo: () -> Unit) {
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch {
            val result = withTimeoutOrNull(UNDO_MILLIS) {
                snackbarHostState.showSnackbar(message, "Desfazer", duration = SnackbarDuration.Indefinite)
            }
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }
    fun trash(fileName: String) {
        onTrash(fileName)
        offerUndo(TRASHED_MESSAGE, onUndoTrash)
    }
    LaunchedEffect(editorResult) {
        when (editorResult ?: return@LaunchedEffect) {
            EditorResult.TRASHED -> offerUndo(TRASHED_MESSAGE, onUndoTrash)
            EditorResult.ARCHIVED -> offerUndo(ARCHIVED_MESSAGE, onUndoArchive)
        }
        onEditorResultShown()
    }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        scope.launch { snackbarHostState.showSnackbar(message) }
        onMessageShown()
    }
    fun show(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }
    /** Asks for biometrics/PIN; without any credential on the phone, explains how to set one up. */
    suspend fun authenticate(): Boolean = authenticateToUnlock(authenticator) { show(NO_CREDENTIAL_MESSAGE) }
    fun open(fileName: String) {
        scope.openWithUnlock(fileName, state.meta.isLocked(fileName), authenticator, lockSession, { show(NO_CREDENTIAL_MESSAGE) }, onOpenNote)
    }
    /** A trashed note is keyed `.lixeira/<name>`: the same guard as the other lists, on that key (L-008, L-011). */
    fun openTrashed(fileName: String) {
        val key = TRASH_PREFIX + fileName
        scope.openWithUnlock(key, state.meta.isLocked(key), authenticator, lockSession, { show(NO_CREDENTIAL_MESSAGE) }) {
            onOpenTrashNote(fileName)
        }
    }
    val inTrash = state.selection == ListSelection.Trash
    var confirmingEmpty by rememberSaveable { mutableStateOf(false) }
    fun toggleLock(fileName: String) {
        if (state.meta.isLocked(fileName)) {
            scope.launch { if (authenticate()) onToggleLock(fileName) }
        } else if (authenticator.canAuthenticate()) {
            onToggleLock(fileName)
        } else {
            show(NO_CREDENTIAL_MESSAGE)
        }
    }
    val context = LocalContext.current
    /**
     * Compartilhar, Copiar como and Exportar of the long press (VIS-05 AC 2, 3): a locked note asks for
     * the authentication first and nothing happens when it is cancelled (L-008).
     */
    fun withNoteText(note: Note, action: (text: String) -> Unit) {
        if (!state.meta.isLocked(note.fileName)) return action(note.text)
        scope.launch { if (authenticate()) action(note.text) }
    }
    val keepTags = LocalSettings.current.keepTagsOnExport
    fun share(note: Note) = withNoteText(note) { NoteOutput.share(context, it) }
    fun copy(note: Note, format: CopyFormat) = withNoteText(note) { text ->
        NoteOutput.copy(context, text, format, keepTags)
        show(COPIED_MESSAGE)
    }
    fun export(note: Note, format: ExportFormat) = withNoteText(note) { text ->
        scope.launch { NoteOutput.exportMessage(onExport(NoteOutput.exportedText(text, keepTags), format))?.let(::show) }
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
                onOpenSettings = { closeDrawerAnd(onOpenSettings) },
                menu = DrawerMenuActions(
                    onBackup = { closeDrawerAnd { dataActions.backup(::show) } },
                    onRestore = { closeDrawerAnd { dataActions.restore(::show) } },
                    onImport = { closeDrawerAnd { dataActions.import(::show) } },
                    onTagOrder = onTagOrder,
                    onExpandAllTags = onExpandAllTags,
                    onCollapseAllTags = onCollapseAllTags,
                    onNoteSort = onNoteSort,
                ),
            )
        },
    ) {
        Scaffold(
            containerColor = colors.background,
            topBar = {
                TopBar(
                    state,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onOpenSearch = onOpenSearch,
                    onNoteSort = onNoteSort,
                    onEmptyTrash = { confirmingEmpty = true },
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                // VIS-04 AC 7: no new note from the trash (photo 3).
                // VIS-03: a 56 dp circle in the accent color with the pencil.
                if (!inTrash) FloatingActionButton(
                    onClick = onNewNote,
                    shape = CircleShape,
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                    modifier = Modifier.size(56.dp).testTag(NEW_NOTE_BUTTON_TAG),
                ) {
                    Icon(ThouthskyIcons.Pen, contentDescription = "Nova nota", modifier = Modifier.size(23.dp))
                }
            },
        ) { padding ->
            if (inTrash && state.notes.isEmpty()) {
                EmptyTrash(Modifier.padding(padding))
            } else if (inTrash) {
                LazyColumn(Modifier.padding(padding).fillMaxSize().testTag(TRASH_LIST_TAG)) {
                    items(state.notes, key = { it.fileName }) { note ->
                        val key = TRASH_PREFIX + note.fileName
                        NoteItem(note, now, state.meta.isPinned(key), state.meta.isLocked(key), onClick = { openTrashed(note.fileName) })
                    }
                }
            } else if (state.notes.isEmpty()) {
                EmptyNotes(Modifier.padding(padding))
            } else {
                LazyColumn(Modifier.padding(padding).fillMaxSize().testTag(NOTE_LIST_TAG)) {
                    items(state.notes, key = { it.fileName }) { note ->
                        val pinned = state.meta.isPinned(note.fileName)
                        val locked = state.meta.isLocked(note.fileName)
                        var menuOpen by remember { mutableStateOf(false) }
                        Box {
                            SwipeActions(pinned, onPin = { onTogglePin(note.fileName) }, onTrash = { trash(note.fileName) }) {
                                NoteItem(
                                    note, now, pinned, locked,
                                    onClick = { open(note.fileName) },
                                    onLongClick = { menuOpen = true },
                                )
                            }
                            NoteActionsMenu(
                                expanded = menuOpen,
                                pinned = pinned,
                                locked = locked,
                                archived = state.meta.isArchived(note.fileName),
                                onDismiss = { menuOpen = false },
                                onShare = { share(note) },
                                onCopy = { copy(note, it) },
                                onExport = { export(note, it) },
                                onTogglePin = { onTogglePin(note.fileName) },
                                onToggleArchive = { onToggleArchive(note.fileName) },
                                onToggleLock = { toggleLock(note.fileName) },
                                onTrash = { trash(note.fileName) },
                            )
                        }
                    }
                }
            }
        }
    }
    val restorePending by dataActions.restorePending.collectAsStateWithLifecycle()
    if (restorePending) {
        RestoreDialog(onConfirm = { dataActions.confirmRestore(::show) }, onDismiss = dataActions::cancelRestore)
    }
    if (confirmingEmpty) {
        ConfirmDialog(
            title = "Esvaziar lixeira?",
            text = "As notas da lixeira serão apagadas para sempre.",
            confirmLabel = "Esvaziar",
            onConfirm = {
                confirmingEmpty = false
                onEmptyTrash()
            },
            onDismiss = { confirmingEmpty = false },
        )
    }
}

@Composable
private fun TopBar(
    state: NotesUiState,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onNoteSort: (NoteSort) -> Unit,
    onEmptyTrash: () -> Unit,
) {
    val colors = ThouthskyTheme.colors
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(ThouthskyIcons.Menu, "Abrir tags", onOpenDrawer)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
        // The touch target is a layer over the title, so the title keeps its own semantics node.
        Box(Modifier.clip(RoundedCornerShape(10.dp))) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val titleIcon = when (state.selection) {
                is ListSelection.Tag -> ThouthskyIcons.Hash
                ListSelection.Trash -> ThouthskyIcons.Trash
                else -> null
            }
            if (titleIcon != null) {
                Icon(
                    titleIcon,
                    contentDescription = null,
                    tint = colors.secondary,
                    modifier = Modifier.size(16.dp).testTag(TOP_TITLE_ICON_TAG).semantics { this[TitleIconKey] = titleIcon },
                )
                Spacer(Modifier.size(6.dp))
            }
            Text(
                state.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).testTag(TOP_TITLE_TAG),
            )
            Spacer(Modifier.size(4.dp))
            Icon(
                ThouthskyIcons.ChevronDown,
                contentDescription = null,
                tint = colors.secondary,
                modifier = Modifier.size(14.dp).testTag(TOP_TITLE_ARROW_TAG),
            )
        }
        Box(Modifier.matchParentSize().clickable { menuOpen = true }.testTag(TOP_TITLE_BUTTON_TAG))
        }
        SortMenu(menuOpen, LocalSettings.current.noteSort, onDismiss = { menuOpen = false }, onSort = onNoteSort) { close ->
            // VIS-04 AC 3: in the trash, "Esvaziar lixeira" comes below "Ordenar por".
            if (state.selection == ListSelection.Trash) {
                DrawerMenuDivider()
                DrawerMenuItem(ThouthskyIcons.Trash, EMPTY_TRASH_LABEL) {
                    close()
                    onEmptyTrash()
                }
            }
        }
        }
        CircleIconButton(ThouthskyIcons.Search, SEARCH_DESCRIPTION, onOpenSearch)
    }
}

/** Round 44 dp button of the top bars. */
@Composable
fun CircleIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    containerColor: Color = ThouthskyTheme.colors.surface,
) {
    val colors = ThouthskyTheme.colors
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        colors = IconButtonDefaults.iconButtonColors(containerColor = containerColor, contentColor = colors.text),
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
    }
}

/**
 * Swiping the item to the left reveals [Fixar | Lixeira]; releasing past half of them keeps them
 * open. "Fixar" reads "Desafixar" on a pinned note; tapping it closes the row again.
 * SPEC_DEVIATION: the design names SwipeToDismissBox; a reveal (swipe, then tap the trash) is used instead.
 * Reason: LIX-01 AC 1 asks for "desliza … e toca em lixeira", and the approved design shows a revealed button.
 */
@Composable
private fun SwipeActions(pinned: Boolean, onPin: () -> Unit, onTrash: () -> Unit, content: @Composable () -> Unit) {
    val colors = ThouthskyTheme.colors
    val revealPx = with(LocalDensity.current) { (SWIPE_ACTION_WIDTH * 2).toPx() }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box {
        if (offset.value < 0f) {
            Row(Modifier.matchParentSize(), horizontalArrangement = Arrangement.End) {
                SwipeAction(
                    icon = if (pinned) ThouthskyIcons.Unpin else ThouthskyIcons.Pin,
                    label = if (pinned) "Desafixar" else "Fixar",
                    background = colors.pinAction,
                    onClick = {
                        onPin()
                        scope.launch { offset.animateTo(0f) }
                    },
                )
                SwipeAction(ThouthskyIcons.Trash, "Lixeira", colors.danger, onTrash, description = "Mover para lixeira")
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

/** One revealed button: icon over a short label, on a full-height colored block. */
@Composable
private fun SwipeAction(
    icon: ImageVector,
    label: String,
    background: Color,
    onClick: () -> Unit,
    description: String? = null,
) {
    Column(
        Modifier
            .width(SWIPE_ACTION_WIDTH)
            .fillMaxHeight()
            .background(background)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { if (description != null) contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        Text(label, fontSize = 12.sp, color = Color.White, modifier = Modifier.padding(top = 4.dp))
    }
}

/**
 * Row of a note: title, preview in up to 2 lines and the relative date (with a pin when pinned).
 * A locked note shows a lock beside the title and "Nota bloqueada" instead of the preview.
 */
@Composable
internal fun NoteItem(
    note: Note,
    now: Long,
    pinned: Boolean = false,
    locked: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = ThouthskyTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.background)
            .combinedClickable(onLongClick = onLongClick, onClick = onClick)
            .padding(start = 24.dp),
    ) {
        Column(
            Modifier.padding(top = 16.dp, bottom = 16.dp, end = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (locked) {
                    Icon(ThouthskyIcons.Lock, contentDescription = LOCKED_DESCRIPTION, tint = colors.secondary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    note.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val preview = if (locked) LOCKED_PREVIEW else note.preview
            if (preview.isNotEmpty()) {
                Text(
                    preview,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = colors.secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (pinned) {
                    Icon(ThouthskyIcons.Pin, contentDescription = PINNED_DESCRIPTION, tint = colors.accent, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(listDate(note.modifiedAt, now, iso = LocalSettings.current.isoDates), fontSize = 12.sp, color = colors.secondary)
            }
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
