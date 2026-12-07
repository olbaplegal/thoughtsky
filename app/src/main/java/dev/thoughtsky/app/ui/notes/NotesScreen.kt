package dev.thoughtsky.app.ui.notes

import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Surface
import dev.thoughtsky.app.domain.NoteTemplate
import dev.thoughtsky.app.R
import dev.thoughtsky.app.ui.text
import dev.thoughtsky.app.platform.Texts
import dev.thoughtsky.app.ui.rememberTexts
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Image
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import dev.thoughtsky.app.data.AttachmentStore
import dev.thoughtsky.app.domain.firstImagePath
import dev.thoughtsky.app.ui.attachments.AttachmentImages
import dev.thoughtsky.app.ui.attachments.AttachmentKind
import androidx.compose.foundation.layout.width
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.foundation.combinedClickable
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.thoughtsky.app.platform.Authenticator
import dev.thoughtsky.app.platform.ExportResult
import dev.thoughtsky.app.domain.ExportFormat
import dev.thoughtsky.app.domain.severalNotesText
import dev.thoughtsky.app.domain.severalNotesZipName
import dev.thoughtsky.app.platform.NoteSharer
import java.time.LocalDate
import dev.thoughtsky.app.ui.editor.CopyFormat
import dev.thoughtsky.app.ui.editor.NoteOutput
import androidx.compose.ui.platform.LocalContext
import dev.thoughtsky.app.platform.ComingSoonDataActions
import dev.thoughtsky.app.platform.DataActions
import dev.thoughtsky.app.domain.TagOrder
import dev.thoughtsky.app.domain.NoteSort
import dev.thoughtsky.app.platform.LockSession
import dev.thoughtsky.app.ui.authenticateToUnlock
import dev.thoughtsky.app.ui.openWithUnlock
import dev.thoughtsky.app.ui.LocalSettings
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import kotlinx.coroutines.withTimeoutOrNull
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.ListSelection
import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.domain.TRASH_PREFIX
import dev.thoughtsky.app.ui.trash.ConfirmDialog
import dev.thoughtsky.app.ui.trash.EmptyTrash
import dev.thoughtsky.app.ui.trash.TRASH_LIST_TAG
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.SemanticsPropertyKey
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val NOTE_LIST_TAG = "note_list"
const val TOP_TITLE_TAG = "top_title"
/** The list title with its ⌄: tapping it opens "Ordenar por". */
const val TOP_TITLE_BUTTON_TAG = "top_title_button"
const val TOP_TITLE_ARROW_TAG = "top_title_arrow"
const val NEW_NOTE_BUTTON_TAG = "new_note_button"
const val TOP_TITLE_ICON_TAG = "top_title_icon"

/** Icon drawn before the list title (# for a tag, the trash can for "Lixeira"), exposed to tests. */
val TitleIconKey = SemanticsPropertyKey<ImageVector>("TitleIcon")

/** Background of a note row (the theme's selection color when the note is selected), exposed to tests. */
val NoteBackgroundKey = SemanticsPropertyKey<Color>("NoteBackground")



/** How long "Desfazer" stays available after a note goes to the trash. */
const val UNDO_MILLIS = 4_000L


/** "Nota arquivada" for one note, "N notas arquivadas" for more (SEL-03 AC 3). */
fun archivedMessage(count: Int, texts: Texts) = texts.count(R.plurals.archived, count)

/** "Nota movida para a lixeira" for one note, "N notas movidas para a lixeira" for more (SEL-02 AC 3). */
fun trashedMessage(count: Int, texts: Texts) = texts.count(R.plurals.trashed, count)

/** Key, in the list's SavedStateHandle, of what the editor just did to the note it left ([EditorResult] name). */
const val EDITOR_RESULT_KEY = "editor_result"

/** What the editor did before going back to the list, which then offers "Desfazer". */
enum class EditorResult { TRASHED, ARCHIVED }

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
    /** The templates of "Novo a partir de modelo" (holding ✎, MOD-02), a new note from one, and deleting one (MOD-03). */
    onListTemplates: suspend () -> List<NoteTemplate> = { emptyList() },
    onNewNoteFromTemplate: (NoteTemplate) -> Unit = {},
    onDeleteTemplate: suspend (NoteTemplate) -> Unit = {},
    onUndoTrash: () -> Unit,
    onMessageShown: () -> Unit,
    authenticator: Authenticator,
    /** Folder and decoder of the attachments, for the thumbnail of the first image. */
    attachments: AttachmentStore,
    attachmentImages: AttachmentImages,
    /** What the editor just did (shown once with "Desfazer"), then [onEditorResultShown]. */
    editorResult: EditorResult? = null,
    /** Unarchives the notes just archived (by the editor or the selection's "Arquivar"). */
    onUndoArchive: () -> Unit = {},
    onEditorResultShown: () -> Unit = {},
    lockSession: LockSession,
    now: Long = System.currentTimeMillis(),
    /** Backup, restore and import of the drawer ⋮ menu. */
    dataActions: DataActions = ComingSoonDataActions(rememberTexts()),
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
    /** Saves several notes (file name to text) as the zip `name`, one file per note in the format (MULT-03). */
    onExportNotes: suspend (notes: List<Pair<String, String>>, format: ExportFormat, name: String) -> ExportResult =
        { _, _, _ -> ExportResult.CANCELLED },
    /** Long press: the selection mode starts with this note (SEL-01 AC 1). */
    onStartSelection: (fileName: String) -> Unit = {},
    /** A tap in the selection mode marks or unmarks the note (SEL-01 AC 4). */
    onToggleSelected: (fileName: String) -> Unit = {},
    /** Leaves the selection mode (SEL-01 AC 6, 7). */
    onClearSelection: () -> Unit = {},
    /** "Fixar"/"Desafixar" of the selection bar. */
    onPinSelected: () -> Unit = {},
    /** "Mover para lixeira" of the selection bar. */
    onTrashSelected: () -> Unit = {},
    /** "Arquivar"/"Desarquivar" of the selection ⋮. */
    onArchiveSelected: () -> Unit = {},
    /** "Bloquear" of the selection ⋮ (once the phone has a credential). */
    onLockSelected: () -> Unit = {},
    /** "Desbloquear" of the selection ⋮ (once authenticated). */
    onUnlockSelected: () -> Unit = {},
    /** "Restaurar" of the trash selection bar. */
    onRestoreSelected: () -> Unit = {},
    /** "Apagar para sempre" of the trash selection bar, once confirmed. */
    onDeleteSelected: () -> Unit = {},
) {
    val texts = rememberTexts()
    val colors = ThoughtskyTheme.colors
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // "Novo a partir de modelo" (MOD-02): open, and its templates (null while they load).
    var templatesOpen by remember { mutableStateOf(false) }
    var templates by remember { mutableStateOf<List<NoteTemplate>?>(null) }
    LaunchedEffect(templatesOpen) {
        templates = if (templatesOpen) onListTemplates() else null
    }
    if (templatesOpen) {
        TemplatePicker(
            templates = templates,
            onChoose = { template ->
                templatesOpen = false
                onNewNoteFromTemplate(template)
            },
            onDelete = { template ->
                scope.launch {
                    onDeleteTemplate(template)
                    templates = onListTemplates()
                }
            },
            onDismiss = { templatesOpen = false },
        )
    }
    /** Shows [message] with "Desfazer" for [UNDO_MILLIS]; tapping it calls [onUndo]. */
    fun offerUndo(message: String, onUndo: () -> Unit) {
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch {
            val result = withTimeoutOrNull(UNDO_MILLIS) {
                snackbarHostState.showSnackbar(message, texts.get(R.string.undo), duration = SnackbarDuration.Indefinite)
            }
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }
    /** SEL-02 AC 3, 4: every selected note goes to the trash; "Desfazer" brings them all back. */
    fun trashSelected() {
        val count = state.selected.size
        onTrashSelected()
        offerUndo(trashedMessage(count, texts), onUndoTrash)
    }
    LaunchedEffect(editorResult) {
        when (editorResult ?: return@LaunchedEffect) {
            EditorResult.TRASHED -> offerUndo(trashedMessage(1, texts), onUndoTrash)
            EditorResult.ARCHIVED -> offerUndo(archivedMessage(1, texts), onUndoArchive)
        }
        onEditorResultShown()
    }
    LaunchedEffect(state.message) {
        val message = state.message?.resolve { texts.get(it) } ?: return@LaunchedEffect
        scope.launch { snackbarHostState.showSnackbar(message) }
        onMessageShown()
    }
    fun show(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }
    /** Asks for biometrics/PIN; without any credential on the phone, explains how to set one up. */
    suspend fun authenticate(): Boolean = authenticateToUnlock(authenticator, texts) { show(texts.get(R.string.no_credential)) }
    fun open(fileName: String) {
        scope.openWithUnlock(fileName, state.meta.isLocked(fileName), authenticator, lockSession, texts, { show(texts.get(R.string.no_credential)) }, onOpenNote)
    }
    /** A trashed note is keyed `.lixeira/<name>`: the same guard as the other lists, on that key (L-008, L-011). */
    fun openTrashed(fileName: String) {
        val key = TRASH_PREFIX + fileName
        scope.openWithUnlock(key, state.meta.isLocked(key), authenticator, lockSession, texts, { show(texts.get(R.string.no_credential)) }) {
            onOpenTrashNote(fileName)
        }
    }
    val inTrash = state.selection == ListSelection.Trash
    var confirmingEmpty by rememberSaveable { mutableStateOf(false) }
    /** SEL-03 AC 3, 4: "Arquivar" offers "Desfazer" for every archived note; "Desarquivar" just unarchives. */
    fun archiveSelected() {
        val count = state.selected.size
        val archiving = !state.allSelectedArchived
        onArchiveSelected()
        if (archiving) offerUndo(archivedMessage(count, texts), onUndoArchive)
    }
    /**
     * SEL-03 AC 5, 6: "Bloquear" locks without asking (not at all without a credential on the phone);
     * "Desbloquear" asks for the authentication once for every note, and a cancel changes nothing.
     */
    fun lockSelected() {
        if (state.allSelectedLocked) {
            scope.launch { if (authenticate()) onUnlockSelected() }
        } else if (authenticator.canAuthenticate()) {
            onLockSelected()
        } else {
            show(texts.get(R.string.no_credential))
        }
    }
    val context = LocalContext.current
    /**
     * Compartilhar, Copiar como and Exportar of the selection ⋮ (SEL-03 AC 7): a locked note asks for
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
        show(texts.get(R.string.copied))
    }
    fun export(note: Note, format: ExportFormat) = withNoteText(note) { text ->
        scope.launch { NoteOutput.exportMessage(onExport(NoteOutput.exportedText(text, keepTags), format), texts)?.let(::show) }
    }
    /** Several notes (MULT-04): when any is locked, one authentication before; cancelled, nothing happens. */
    fun withNotes(notes: List<Note>, action: () -> Unit) {
        if (notes.none { state.meta.isLocked(it.fileName) }) return action()
        scope.launch { if (authenticate()) action() }
    }
    val zipName = { count: Int -> severalNotesZipName(count, LocalDate.now()) }
    // MULT-02: the `.md` of each note as it is, in a zip.
    fun shareAll(notes: List<Note>) = withNotes(notes) {
        NoteSharer.shareZip(context, zipName(notes.size), notes.map { it.fileName to it.text })
    }
    // MULT-01: title, blank line, body, blank line... (without tags unless kept, as one note).
    fun copyAll(notes: List<Note>, format: CopyFormat) = withNotes(notes) {
        val bodies = notes.map { NoteOutput.exportedText(it.text, keepTags) }
        NoteSharer.copy(context, zipName(notes.size).removeSuffix(".zip"), severalNotesText(bodies, plain = format == CopyFormat.PLAIN))
        show(texts.get(R.string.copied))
    }
    // MULT-03: one zip with a file per note in the format.
    fun exportAll(notes: List<Note>, format: ExportFormat) = withNotes(notes) {
        val files = notes.map { it.fileName to NoteOutput.exportedText(it.text, keepTags) }
        scope.launch { NoteOutput.exportMessage(onExportNotes(files, format, zipName(notes.size)), texts)?.let(::show) }
    }
    val selecting = state.selecting && !inTrash
    val selectingTrash = state.selecting && inTrash
    /** Count of the notes "Apagar para sempre" is asking about; null when not asking. */
    var confirmingDelete by rememberSaveable { mutableStateOf<Int?>(null) }
    /** SEL-05 AC 4: restores every selected note (no authentication: nothing is shown). */
    fun restoreSelected() {
        val count = state.selected.size
        onRestoreSelected()
        show(restoredMessage(count, texts))
    }
    // SEL-01 AC 6: Android's back leaves the selection mode (of the lists and of the trash).
    BackHandler(enabled = state.selecting, onBack = onClearSelection)
    // SEL-01 AC 7: opening the drawer (by any gesture) leaves the selection mode.
    val clearSelection by rememberUpdatedState(onClearSelection)
    LaunchedEffect(drawerState) {
        snapshotFlow { drawerState.targetValue }.collect { if (it == DrawerValue.Open) clearSelection() }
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
                if (selectingTrash) {
                    TrashSelectionBar(
                        state.selected.size,
                        onExit = onClearSelection,
                        onRestore = ::restoreSelected,
                        onDeleteForever = { confirmingDelete = state.selected.size },
                    )
                } else if (selecting) {
                    var moreOpen by remember { mutableStateOf(false) }
                    NotesSelectionBar(
                        state,
                        onExit = onClearSelection,
                        onPin = onPinSelected,
                        onTrash = ::trashSelected,
                        onMore = { moreOpen = true },
                    ) {
                        // One note: as in the editor (SEL-03 AC 7); more: together, in the list's order (MULT-01..03).
                        val notes = state.notes.filter { it.fileName in state.selected }
                        val note = notes.singleOrNull()
                        SelectionMenu(
                            expanded = moreOpen,
                            archived = state.allSelectedArchived,
                            locked = state.allSelectedLocked,
                            onDismiss = { moreOpen = false },
                            onArchive = ::archiveSelected,
                            onLock = ::lockSelected,
                            onShare = { if (note != null) share(note) else shareAll(notes) },
                            onCopy = { format -> if (note != null) copy(note, format) else copyAll(notes, format) },
                            onExport = { format -> if (note != null) export(note, format) else exportAll(notes, format) },
                        )
                    }
                } else {
                    TopBar(
                        state,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenSearch = onOpenSearch,
                        onNoteSort = onNoteSort,
                        onEmptyTrash = { confirmingEmpty = true },
                    )
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                // VIS-04 AC 7: no new note from the trash (photo 3).
                // VIS-03: a 56 dp circle in the accent color with the pencil.
                // SEL-01 AC 3: no new note while selecting.
                // MOD-02: holding it opens "Novo a partir de modelo".
                if (!inTrash && !selecting) Surface(
                    shape = CircleShape,
                    color = colors.accent,
                    contentColor = colors.onAccent,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .combinedClickable(
                            role = Role.Button,
                            onLongClickLabel = texts.get(R.string.choose_template),
                            onLongClick = { templatesOpen = true },
                            onClick = onNewNote,
                        )
                        .testTag(NEW_NOTE_BUTTON_TAG),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(ThoughtskyIcons.Pen, contentDescription = texts.get(R.string.new_note), modifier = Modifier.size(23.dp))
                    }
                }
            },
        ) { padding ->
            if (inTrash && state.notes.isEmpty()) {
                EmptyTrash(Modifier.padding(padding))
            } else if (inTrash) {
                LazyColumn(Modifier.padding(padding).fillMaxSize().testTag(TRASH_LIST_TAG)) {
                    items(state.notes, key = { it.fileName }) { note ->
                        val key = TRASH_PREFIX + note.fileName
                        // SEL-05 AC 1, 3: the long press selects; while selecting, a tap marks or unmarks
                        // the note (never opening it, so no locked text shows).
                        NoteItem(
                            note, now, state.meta.isPinned(key), state.meta.isLocked(key),
                            selected = note.fileName in state.selected,
                            onClick = { if (selectingTrash) onToggleSelected(note.fileName) else openTrashed(note.fileName) },
                            onLongClick = { if (selectingTrash) onToggleSelected(note.fileName) else onStartSelection(note.fileName) },
                            thumbnail = if (state.meta.isLocked(key)) null else ({ NoteThumbnail(note.text, attachments, attachmentImages) }),
                        )
                    }
                }
            } else if (state.notes.isEmpty()) {
                EmptyNotes(Modifier.padding(padding))
            } else {
                LazyColumn(Modifier.padding(padding).fillMaxSize().testTag(NOTE_LIST_TAG)) {
                    items(state.notes, key = { it.fileName }) { note ->
                        val pinned = state.meta.isPinned(note.fileName)
                        val locked = state.meta.isLocked(note.fileName)
                        // SEL-04: swiping a note does nothing. SEL-01: the long press selects; while
                        // selecting, a tap marks or unmarks the note instead of opening it.
                        NoteItem(
                            note, now, pinned, locked,
                            selected = note.fileName in state.selected,
                            onClick = { if (selecting) onToggleSelected(note.fileName) else open(note.fileName) },
                            onLongClick = { if (selecting) onToggleSelected(note.fileName) else onStartSelection(note.fileName) },
                            thumbnail = if (locked) null else ({ NoteThumbnail(note.text, attachments, attachmentImages) }),
                        )
                    }
                }
            }
        }
    }
    val restorePending by dataActions.restorePending.collectAsStateWithLifecycle()
    if (restorePending) {
        RestoreDialog(onConfirm = { dataActions.confirmRestore(::show) }, onDismiss = dataActions::cancelRestore)
    }
    confirmingDelete?.let { count ->
        // SEL-05 AC 5, 6: cancelling keeps the selection mode.
        ConfirmDialog(
            title = deleteForeverQuestion(count, texts),
            text = null,
            confirmLabel = texts.get(R.string.delete_confirm),
            onConfirm = {
                confirmingDelete = null
                onDeleteSelected()
            },
            onDismiss = { confirmingDelete = null },
        )
    }
    if (confirmingEmpty) {
        ConfirmDialog(
            title = texts.get(R.string.empty_trash_title),
            text = texts.get(R.string.empty_trash_text),
            confirmLabel = texts.get(R.string.empty_trash_confirm),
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
    val texts = rememberTexts()
    val colors = ThoughtskyTheme.colors
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(ThoughtskyIcons.Menu, texts.get(R.string.open_tags), onOpenDrawer)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
        // The touch target is a layer over the title, so the title keeps its own semantics node.
        Box(Modifier.clip(RoundedCornerShape(10.dp))) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val titleIcon = when (state.selection) {
                is ListSelection.Tag -> ThoughtskyIcons.Hash
                ListSelection.Trash -> ThoughtskyIcons.Trash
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
                state.title.text(),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).testTag(TOP_TITLE_TAG),
            )
            Spacer(Modifier.size(4.dp))
            Icon(
                ThoughtskyIcons.ChevronDown,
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
                DrawerMenuItem(ThoughtskyIcons.Trash, texts.get(R.string.empty_trash)) {
                    close()
                    onEmptyTrash()
                }
            }
        }
        }
        CircleIconButton(ThoughtskyIcons.Search, texts.get(R.string.search), onOpenSearch)
    }
}

/** Round 44 dp button of the top bars. */
@Composable
fun CircleIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    containerColor: Color = ThoughtskyTheme.colors.surface,
) {
    val colors = ThoughtskyTheme.colors
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        colors = IconButtonDefaults.iconButtonColors(containerColor = containerColor, contentColor = colors.text),
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
    }
}

/**
 * Row of a note: title, preview in up to 2 lines and the relative date (with a pin when pinned).
 * A locked note shows a lock beside the title and "Nota bloqueada" instead of the preview.
 * A [selected] note has only the theme's selection color behind it, no ✓ (SEL-01 AC 5).
 */
@Composable
internal fun NoteItem(
    note: Note,
    now: Long,
    pinned: Boolean = false,
    locked: Boolean = false,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    thumbnail: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val texts = rememberTexts()
    val colors = ThoughtskyTheme.colors
    val background = if (selected) colors.selected else colors.background
    Column(
        Modifier
            .fillMaxWidth()
            .background(background)
            .combinedClickable(onLongClick = onLongClick, onClick = onClick)
            .semantics {
                this[NoteBackgroundKey] = background
                this.selected = selected
            }
            .padding(start = 24.dp),
    ) {
        Row(Modifier.padding(end = 24.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier.weight(1f).padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (locked) {
                    Icon(ThoughtskyIcons.Lock, contentDescription = texts.get(R.string.locked_description), tint = colors.secondary, modifier = Modifier.size(15.dp))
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
            // Links show their text in the link color, without brackets (LINK-05); a locked note shows none.
            val preview = if (locked) AnnotatedString(texts.get(R.string.locked_preview)) else previewWithLinks(note, colors.link)
            if (preview.isNotEmpty()) {
                Text(
                    preview,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = colors.secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag(NOTE_PREVIEW_TAG),
                )
            }
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (pinned) {
                    Icon(ThoughtskyIcons.Pin, contentDescription = texts.get(R.string.pinned_note), tint = colors.accent, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(listDate(note.modifiedAt, now, iso = LocalSettings.current.isoDates, texts = rememberTexts()), fontSize = 12.sp, color = colors.secondary)
            }
        }
        if (thumbnail != null) {
            Spacer(Modifier.width(12.dp))
            thumbnail()
        }
        }
        HorizontalDivider(color = colors.divider)
    }
}

const val NOTE_THUMBNAIL_TAG = "note_thumbnail"
const val NOTE_PREVIEW_TAG = "note_preview"

/** The [Note.preview] of [note] with its links in [linkColor]. */
internal fun previewWithLinks(note: Note, linkColor: Color): AnnotatedString = buildAnnotatedString {
    append(note.preview)
    note.previewLinks.forEach { addStyle(SpanStyle(color = linkColor), it.first, it.last + 1) }
}

/** Side of the square thumbnail of the first image of a note (ANX-05). */
val NOTE_THUMBNAIL_SIZE = 48.dp

/** The first image of [text] as a 48dp square, center-cropped; nothing when it is missing or cannot be decoded. */
@Composable
internal fun NoteThumbnail(text: String, attachments: AttachmentStore, images: AttachmentImages) {
    val path = remember(text) { firstImagePath(text) } ?: return
    val sizePx = with(LocalDensity.current) { NOTE_THUMBNAIL_SIZE.roundToPx() }
    val bitmap by produceState<ImageBitmap?>(null, path, sizePx) {
        val file = attachments.file(path)
        value = if (images.kind(file, true) is AttachmentKind.Image) images.bitmap(file, sizePx * 2) else null
    }
    bitmap?.let {
        Image(
            it,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(NOTE_THUMBNAIL_SIZE).clip(RoundedCornerShape(6.dp)).testTag(NOTE_THUMBNAIL_TAG),
        )
    }
}

@Composable
private fun EmptyNotes(modifier: Modifier) {
    val texts = rememberTexts()
    val colors = ThoughtskyTheme.colors
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(texts.get(R.string.no_notes_yet), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
            Text(texts.get(R.string.no_notes_hint), fontSize = 14.sp, color = colors.secondary)
        }
    }
}
