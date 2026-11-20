package dev.thouthsky.app.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thouthsky.app.data.NoteRepository
import dev.thouthsky.app.domain.Note
import dev.thouthsky.app.domain.NoteMeta
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException

const val SAVE_DEBOUNCE_MILLIS = 1_000L

data class EditorUiState(
    val text: String = "",
    /** File of this note, or null while it has not been saved. */
    val fileName: String? = null,
    /** True after a failed write; the next save tries again. */
    val saveFailed: Boolean = false,
)

/** Editor state with auto-save 1 s after typing stops and [saveNow] when leaving. */
class EditorViewModel(
    private val repository: NoteRepository,
    fileName: String?,
    /** Called when a save gives the note a new file name (its title changed). */
    private val onRenamed: (from: String, to: String) -> Unit = { _, _ -> },
) : ViewModel() {

    private val _state = MutableStateFlow(
        EditorUiState(
            text = fileName?.let { name -> repository.notes.value.find { it.fileName == name }?.text }.orEmpty(),
            fileName = fileName,
        ),
    )
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    /** Every note in the folder, for the tag suggestions. */
    val notes: StateFlow<List<Note>> = repository.notes

    /** When the note's file was created, or null when there is no such file. */
    suspend fun createdAt(fileName: String): Long? = repository.createdAt(fileName)

    /** Pinned, locked and archived marks, for the ⋮ menu. */
    val meta: StateFlow<NoteMeta> = repository.meta

    /** Text last written to (or read from) the file; unchanged text is never rewritten. */
    private var savedText = _state.value.text
    private val saveMutex = Mutex()
    private var pendingSave: Job? = null

    fun onTextChange(text: String) {
        _state.update { it.copy(text = text) }
        pendingSave?.cancel()
        pendingSave = viewModelScope.launch {
            delay(SAVE_DEBOUNCE_MILLIS)
            save()
        }
    }

    /** Saves right away; runs to the end even if the screen is closed meanwhile. */
    fun saveNow() {
        pendingSave?.cancel()
        viewModelScope.launch(NonCancellable) { save() }
    }

    /**
     * Saves right away and returns the note's file name after the save (it changes with the title),
     * or null when the note has no file (blank). Runs to the end even if the caller is cancelled.
     */
    suspend fun flush(): String? {
        pendingSave?.cancel()
        withContext(NonCancellable) { save() }
        return _state.value.fileName
    }

    private suspend fun save() = saveMutex.withLock {
        val current = _state.value
        if (current.text == savedText && !current.saveFailed) return@withLock
        try {
            val name = repository.save(current.fileName, current.text)
            savedText = current.text
            if (current.fileName != null && name != null && name != current.fileName) onRenamed(current.fileName, name)
            _state.update { it.copy(fileName = name, saveFailed = false) }
        } catch (e: IOException) {
            _state.update { it.copy(saveFailed = true) }
        }
    }
}
