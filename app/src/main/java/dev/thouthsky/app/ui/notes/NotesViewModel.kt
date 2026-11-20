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
)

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
    private val ui = combine(expandedTags, notesExpanded, message, settings, ::UiInputs)

    /** Trashed name and original name of the last note sent to the trash, for [undoTrash]. */
    private var lastTrashed: Pair<String, String>? = null

    val state: StateFlow<NotesUiState> =
        combine(repository.notes, repository.trash, repository.meta, selection, ui) { notes, trash, meta, sel, (expanded, notesOpen, msg, prefs) ->
            val visible = visibleNotes(notes, meta)
            NotesUiState(
                selection = sel,
                title = titleOf(sel),
                notes = if (sel == ListSelection.Trash) {
                    sortNotes(trash, meta, prefs.noteSort, TRASH_PREFIX)
                } else {
                    notesIn(notes, sel, meta, clock.millis(), clock.zone, prefs.noteSort)
                },
                meta = meta,
                notesExpanded = notesOpen,
                tagTree = orderTags(buildTagTree(visible), prefs.tagOrder, visible),
                expandedTags = expanded,
                trash = sortNotes(trash, meta, prefs.noteSort, TRASH_PREFIX),
                message = msg,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, NotesUiState())

    fun select(newSelection: ListSelection) {
        selection.value = newSelection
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

    /** Name of the last note archived by [archive], for [undoArchive]. */
    private var lastArchived: String? = null

    /** Archives the note (from the editor, which then offers "Desfazer"). */
    fun archive(fileName: String) {
        lastArchived = fileName
        writeMeta { repository.setArchived(fileName, true) }
    }

    /** Unarchives the last note archived by [archive]. */
    fun undoArchive() {
        val name = lastArchived ?: return
        lastArchived = null
        writeMeta { repository.setArchived(name, false) }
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
        viewModelScope.launch { lastTrashed = repository.trash(fileName) to fileName }
    }

    /** Puts the last trashed note back with its original name. */
    fun undoTrash() {
        val (trashedName, originalName) = lastTrashed ?: return
        lastTrashed = null
        viewModelScope.launch { repository.undoTrash(trashedName, originalName) }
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

    private data class UiInputs(val expanded: Set<String>, val notesOpen: Boolean, val message: String?, val settings: Settings)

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
