package dev.thoughtsky.app.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thoughtsky.app.data.NoteRepository
import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.domain.NoteMeta
import dev.thoughtsky.app.domain.TitleProblem
import dev.thoughtsky.app.domain.titleProblem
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
    /** Last text adopted from the file (changed outside the editor), for the screen to apply. */
    val external: ExternalText? = null,
)

/** Text the note's file got from outside the editor (e.g. links rewritten by a rename); [serial] grows. */
data class ExternalText(val text: String, val serial: Int)

/** Editor state with auto-save 1 s after typing stops and [saveNow] when leaving. */
class EditorViewModel(
    private val repository: NoteRepository,
    fileName: String?,
    /** Called when a save gives the note a new file name (its title changed). */
    private val onRenamed: (from: String, to: String) -> Unit = { _, _ -> },
    /**
     * Text a new note ([fileName] null) starts with, e.g. the title of a broken link (LINK-01 AC 6).
     * It is content: it is saved like typed text, even if nothing else is typed.
     */
    initialText: String? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(
        EditorUiState(
            text = fileName?.let { name -> repository.notes.value.find { it.fileName == name }?.text }
                ?: initialText.orEmpty(),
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
    private var savedText = if (fileName == null) "" else _state.value.text
    private val saveMutex = Mutex()
    private var pendingSave: Job? = null
    private var externalSerial = 0

    init {
        viewModelScope.launch {
            repository.notes.collect { notes -> saveMutex.withLock { adopt(notes) } }
        }
    }

    /**
     * Takes the text of the note's file when it differs from [savedText] and nothing typed is waiting
     * to be saved, so a stale editor never writes old links back (LINK-03). Nothing is written here.
     */
    private fun adopt(notes: List<Note>) {
        val current = _state.value
        val name = current.fileName ?: return
        if (current.text != savedText || current.saveFailed) return
        val fileText = notes.find { it.fileName == name }?.text ?: return
        if (fileText == savedText) return
        savedText = fileText
        _state.update { it.copy(text = fileText, external = ExternalText(fileText, ++externalSerial)) }
    }

    fun onTextChange(text: String) {
        _state.update { it.copy(text = text) }
        pendingSave?.cancel()
        pendingSave = viewModelScope.launch {
            delay(SAVE_DEBOUNCE_MILLIS)
            // A title that repeats another note's name (TITULO-03) waits for a new one: saving now
            // would make `Nome 2.md`, a note the user never meant to keep.
            if (!repeatsAnotherNote()) save()
        }
    }

    private fun repeatsAnotherNote(): Boolean {
        val current = _state.value
        val others = repository.notes.value.map { it.fileName } - setOfNotNull(current.fileName)
        return titleProblem(current.text, others) == TitleProblem.DUPLICATE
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
            // A rename may have rewritten the note's own links while saving.
            adopt(repository.notes.value)
        } catch (e: IOException) {
            _state.update { it.copy(saveFailed = true) }
        }
    }
}
