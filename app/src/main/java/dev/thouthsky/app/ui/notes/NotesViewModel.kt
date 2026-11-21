package dev.thouthsky.app.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thouthsky.app.data.NoteRepository
import dev.thouthsky.app.domain.ListSelection
import dev.thouthsky.app.domain.Note
import dev.thouthsky.app.domain.NoteMeta
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.domain.TRASH_PREFIX
import dev.thouthsky.app.domain.TagNode
import dev.thouthsky.app.domain.buildTagTree
import dev.thouthsky.app.domain.notesIn
import dev.thouthsky.app.domain.orderTags
import dev.thouthsky.app.domain.sortNotes
import dev.thouthsky.app.domain.visibleNotes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import dev.thouthsky.app.ui.editor.SAVE_FAILED_MESSAGE
import java.io.IOException
import java.time.Clock

const val ALL_NOTES_TITLE = "Notas"
const val UNTAGGED_TITLE = "Sem tag"
const val TASKS_TITLE = "Tarefas"
const val TODAY_TITLE = "Hoje"
const val LOCKED_TITLE = "Bloqueadas"
const val PINNED_TITLE = "Fixado"
const val ARCHIVED_TITLE = "Arquivo"
const val TRASH_TITLE = "Lixeira"

data class NotesUiState(
    val selection: ListSelection = ListSelection.All,
    /** Shown in the top bar: "Notas", "Sem tag", "Tarefas", "Hoje", "Bloqueadas", "Fixado", "Arquivo" or the tag path. */
    val title: String = ALL_NOTES_TITLE,
    /** Notes of the current selection (the trashed ones for "Lixeira"), in the order chosen, pinned first. */
    val notes: List<Note> = emptyList(),
    /** Pinned and locked notes (only notes that exist). */
    val meta: NoteMeta = NoteMeta(),
    /** Whether the 5 subcategories under "Notas" are visible in the drawer. */
    val notesExpanded: Boolean = true,
    val tagTree: List<TagNode> = emptyList(),
    /** Paths of the tags whose subtags are visible in the drawer. */
    val expandedTags: Set<String> = emptySet(),
    val trash: List<Note> = emptyList(),
    /** One-off message for the snackbar (a failed write); cleared by [NotesViewModel.messageShown]. */
    val message: String? = null,
    /**
     * Notes marked in the selection mode (SEL-01), in the order they were marked: file names of [notes]
     * (names inside `.lixeira/` for "Lixeira"). The mode is on while it is not empty.
     */
    val selected: Set<String> = emptySet(),
) {
    /** The selection mode is on. */
    val selecting: Boolean get() = selected.isNotEmpty()

    /** Every selected note is pinned: the bar shows "Desafixar" (SEL-02 AC 2). */
    val allSelectedPinned: Boolean get() = selecting && selected.all(meta::isPinned)

    /** Every selected note is archived: the ⋮ shows "Desarquivar" (SEL-03 AC 4). */
    val allSelectedArchived: Boolean get() = selecting && selected.all(meta::isArchived)

    /** Every selected note is locked: the ⋮ shows "Desbloquear" (SEL-03 AC 6). */
    val allSelectedLocked: Boolean get() = selecting && selected.all(meta::isLocked)
}

/** State of the note list and the tag drawer. */
class NotesViewModel(
    private val repository: NoteRepository,
    /** Decides what "Hoje" is (current instant and the phone's time zone). */
    private val clock: Clock = Clock.systemDefaultZone(),
    /** The preferences: the order of the notes and of the drawer tags come from here. */
    settings: Flow<Settings> = flowOf(Settings()),
) : ViewModel() {

    private val selection = MutableStateFlow<ListSelection>(ListSelection.All)
    private val expandedTags = MutableStateFlow<Set<String>>(emptySet())
    private val notesExpanded = MutableStateFlow(true)
    private val message = MutableStateFlow<String?>(null)
    /** Marked notes; [NotesUiState.selected] keeps only those still in the list shown. */
    private val selectedNames = MutableStateFlow<Set<String>>(emptySet())
    private val ui = combine(expandedTags, notesExpanded, message, settings, selectedNames, ::UiInputs)

    /** Trashed name and original name of the last notes sent to the trash together, for [undoTrash]. */
    private var lastTrashed: List<Pair<String, String>> = emptyList()

    val state: StateFlow<NotesUiState> =
        combine(repository.notes, repository.trash, repository.meta, selection, ui) { notes, trash, meta, sel, (expanded, notesOpen, msg, prefs, marked) ->
            val visible = visibleNotes(notes, meta)
            val shown = if (sel == ListSelection.Trash) {
                sortNotes(trash, meta, prefs.noteSort, TRASH_PREFIX)
            } else {
                notesIn(notes, sel, meta, clock.millis(), clock.zone, prefs.noteSort)
            }
            val shownNames = shown.mapTo(HashSet()) { it.fileName }
            NotesUiState(
                selection = sel,
                title = titleOf(sel),
                notes = shown,
                meta = meta,
                notesExpanded = notesOpen,
                tagTree = orderTags(buildTagTree(visible), prefs.tagOrder, visible),
                expandedTags = expanded,
                trash = sortNotes(trash, meta, prefs.noteSort, TRASH_PREFIX),
                message = msg,
                selected = marked.filterTo(LinkedHashSet()) { it in shownNames },
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, NotesUiState())

    init {
        // A marked note that left the list (changed elsewhere, e.g. by Syncthing) leaves the selection for good.
        viewModelScope.launch {
            state.collect { shown ->
                val names = shown.notes.mapTo(HashSet()) { it.fileName }
                selectedNames.update { marked -> marked.filterTo(LinkedHashSet()) { it in names } }
            }
        }
    }

    /** Shows another list; the selection mode ends (SEL-01 AC 7). */
    fun select(newSelection: ListSelection) {
        selectedNames.value = emptySet()
        selection.value = newSelection
    }

    /** Long press: the selection mode starts with [fileName] marked (SEL-01 AC 1, SEL-05 AC 1). */
    fun startSelection(fileName: String) {
        selectedNames.value = linkedSetOf(fileName)
    }

    /** Marks or unmarks [fileName]; unmarking the last one ends the mode (SEL-01 AC 4, 6). */
    fun toggleSelected(fileName: String) {
        selectedNames.update { if (fileName in it) it - fileName else it + fileName }
    }

    /** Leaves the selection mode with nothing marked (SEL-01 AC 6). */
    fun clearSelection() {
        selectedNames.value = emptySet()
    }

    /** The marked notes; the mode ends. */
    private fun takeSelected(): Set<String> = state.value.selected.also { selectedNames.value = emptySet() }

    /** "Fixar" pins every marked note; "Desafixar" (all pinned) unpins them (SEL-02 AC 1, 2). */
    fun pinSelected() {
        val names = takeSelected()
        val on = !names.all(repository.meta.value::isPinned)
        writeMeta { names.forEach { repository.setPinned(it, on) } }
    }

    /** Sends every marked note to the trash; [undoTrash] brings them all back (SEL-02 AC 3, 4). */
    fun trashSelected() {
        val names = takeSelected()
        viewModelScope.launch {
            lastTrashed = names.map { repository.trash(it) to it }
        }
    }

    /**
     * "Arquivar" archives every marked note ([undoArchive] unarchives them); "Desarquivar" (all archived)
     * unarchives them (SEL-03 AC 3, 4).
     */
    fun archiveSelected() {
        val names = takeSelected()
        val meta = repository.meta.value
        if (names.all(meta::isArchived)) {
            writeMeta { names.forEach { repository.setArchived(it, false) } }
        } else {
            val archiving = names.filterNot(meta::isArchived)
            lastArchived = archiving
            writeMeta { archiving.forEach { repository.setArchived(it, true) } }
        }
    }

    /** Locks the marked notes that are not locked yet (SEL-03 AC 5). The credential check is up to the caller. */
    fun lockSelected() {
        val names = takeSelected().filterNot(repository.meta.value::isLocked)
        writeMeta { names.forEach { repository.setLocked(it, true) } }
    }

    /** Unlocks every marked note (SEL-03 AC 6). Authentication is up to the caller. */
    fun unlockSelected() {
        val names = takeSelected()
        writeMeta { names.forEach { repository.setLocked(it, false) } }
    }

    /** Restores every marked note of the trash (` 2`, ` 3`… if the name is taken; marks kept) (SEL-05 AC 4). */
    fun restoreSelected() {
        val names = takeSelected()
        viewModelScope.launch { names.forEach { repository.restore(it) } }
    }

    /** Deletes every marked note of the trash and its records (SEL-05 AC 6). */
    fun deleteSelectedForever() {
        val names = takeSelected()
        viewModelScope.launch { names.forEach { repository.deleteForever(it) } }
    }

    fun toggleExpanded(path: String) {
        expandedTags.value = expandedTags.value.let { if (path in it) it - path else it + path }
    }

    /** "Expandir todas as tags": every tag with subtags shows them, at every level. */
    fun expandAllTags() {
        expandedTags.value = parentPaths(state.value.tagTree)
    }

    /** "Recolher todas as tags": every subtag is hidden. */
    fun collapseAllTags() {
        expandedTags.value = emptySet()
    }

    private fun parentPaths(nodes: List<TagNode>): Set<String> =
        nodes.filter { it.children.isNotEmpty() }.flatMap { listOf(it.path) + parentPaths(it.children) }.toSet()

    /** Collapses or expands the 5 subcategories under "Notas". */
    fun toggleNotesExpanded() {
        notesExpanded.value = !notesExpanded.value
    }

    /** Pins the note, or unpins it when already pinned. */
    fun togglePin(fileName: String) {
        writeMeta { repository.setPinned(fileName, !repository.meta.value.isPinned(fileName)) }
    }

    /** Locks the note, or unlocks it when already locked. Authentication is up to the caller. */
    fun toggleLock(fileName: String) {
        writeMeta { repository.setLocked(fileName, !repository.meta.value.isLocked(fileName)) }
    }

    /** Archives the note, or unarchives it when already archived; the `.md` is not touched. */
    fun toggleArchive(fileName: String) {
        writeMeta { repository.setArchived(fileName, !repository.meta.value.isArchived(fileName)) }
    }

    /** Names of the last notes archived by [archive] or [archiveSelected], for [undoArchive]. */
    private var lastArchived: List<String> = emptyList()

    /** Archives the note (from the editor, which then offers "Desfazer"). */
    fun archive(fileName: String) {
        lastArchived = listOf(fileName)
        writeMeta { repository.setArchived(fileName, true) }
    }

    /** Unarchives the last notes archived by [archive] or [archiveSelected]. */
    fun undoArchive() {
        val names = lastArchived
        lastArchived = emptyList()
        writeMeta { names.forEach { repository.setArchived(it, false) } }
    }

    /** Unarchives the note. */
    fun unarchive(fileName: String) {
        writeMeta { repository.setArchived(fileName, false) }
    }

    /** The snackbar showed [NotesUiState.message]. */
    fun messageShown() {
        message.value = null
    }

    /** Runs a `.thouthsky.json` write; a failure becomes the "could not save" message. */
    private fun writeMeta(write: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                write()
            } catch (e: IOException) {
                message.value = SAVE_FAILED_MESSAGE
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { repository.refresh() }
    }

    fun trash(fileName: String) {
        viewModelScope.launch { lastTrashed = listOf(repository.trash(fileName) to fileName) }
    }

    /** Puts the last trashed notes back with their original names. */
    fun undoTrash() {
        val trashed = lastTrashed
        lastTrashed = emptyList()
        viewModelScope.launch { trashed.forEach { (trashedName, originalName) -> repository.undoTrash(trashedName, originalName) } }
    }

    /** Moves a note from the trash back to the folder (` 2`, ` 3`… if the name is taken). */
    fun restore(fileName: String) {
        viewModelScope.launch { repository.restore(fileName) }
    }

    /** Deletes one note of the trash. */
    fun deleteForever(fileName: String) {
        viewModelScope.launch { repository.deleteForever(fileName) }
    }

    /** Deletes every note in the trash. */
    fun emptyTrash() {
        viewModelScope.launch { repository.emptyTrash() }
    }

    private data class UiInputs(
        val expanded: Set<String>,
        val notesOpen: Boolean,
        val message: String?,
        val settings: Settings,
        val selected: Set<String>,
    )

    private fun titleOf(selection: ListSelection) = when (selection) {
        ListSelection.All -> ALL_NOTES_TITLE
        ListSelection.Untagged -> UNTAGGED_TITLE
        is ListSelection.Tag -> selection.path
        ListSelection.Tasks -> TASKS_TITLE
        ListSelection.Today -> TODAY_TITLE
        ListSelection.Locked -> LOCKED_TITLE
        ListSelection.Pinned -> PINNED_TITLE
        ListSelection.Archived -> ARCHIVED_TITLE
        ListSelection.Trash -> TRASH_TITLE
    }
}
