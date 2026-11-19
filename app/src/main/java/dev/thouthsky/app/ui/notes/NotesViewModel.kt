package dev.thouthsky.app.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thouthsky.app.data.NoteRepository
import dev.thouthsky.app.domain.ListSelection
import dev.thouthsky.app.domain.Note
import dev.thouthsky.app.domain.TagNode
import dev.thouthsky.app.domain.buildTagTree
import dev.thouthsky.app.domain.matchesTag
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

const val ALL_NOTES_TITLE = "Notas"
const val UNTAGGED_TITLE = "Sem tag"

data class NotesUiState(
    val selection: ListSelection = ListSelection.All,
    /** Shown in the top bar: "Notas", "Sem tag" or the tag path. */
    val title: String = ALL_NOTES_TITLE,
    /** Notes of the current selection, most recent first. */
    val notes: List<Note> = emptyList(),
    val tagTree: List<TagNode> = emptyList(),
    /** Paths of the tags whose subtags are visible in the drawer. */
    val expandedTags: Set<String> = emptySet(),
    val trash: List<Note> = emptyList(),
)

/** State of the note list and the tag drawer. */
class NotesViewModel(private val repository: NoteRepository) : ViewModel() {

    private val selection = MutableStateFlow<ListSelection>(ListSelection.All)
    private val expandedTags = MutableStateFlow<Set<String>>(emptySet())

    /** Trashed name and original name of the last note sent to the trash, for [undoTrash]. */
    private var lastTrashed: Pair<String, String>? = null

    val state: StateFlow<NotesUiState> =
        combine(repository.notes, repository.trash, selection, expandedTags) { notes, trash, sel, expanded ->
            NotesUiState(
                selection = sel,
                title = titleOf(sel),
                notes = notes.filter { it.belongsTo(sel) },
                tagTree = buildTagTree(notes),
                expandedTags = expanded,
                trash = trash,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, NotesUiState())

    fun select(newSelection: ListSelection) {
        selection.value = newSelection
    }

    fun toggleExpanded(path: String) {
        expandedTags.value = expandedTags.value.let { if (path in it) it - path else it + path }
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

    private fun titleOf(selection: ListSelection) = when (selection) {
        ListSelection.All -> ALL_NOTES_TITLE
        ListSelection.Untagged -> UNTAGGED_TITLE
        is ListSelection.Tag -> selection.path
        ListSelection.Tasks, ListSelection.Today, ListSelection.Locked, ListSelection.Pinned ->
            TODO("editor-categorias T5")
    }

    private fun Note.belongsTo(selection: ListSelection) = when (selection) {
        ListSelection.All -> true
        ListSelection.Untagged -> tags.isEmpty()
        is ListSelection.Tag -> matchesTag(this, selection.path)
        ListSelection.Tasks, ListSelection.Today, ListSelection.Locked, ListSelection.Pinned ->
            TODO("editor-categorias T5")
    }
}
