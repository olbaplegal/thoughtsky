package dev.thouthsky.app.data

import dev.thouthsky.app.domain.Note
import dev.thouthsky.app.domain.baseFileName
import dev.thouthsky.app.domain.titleOf
import dev.thouthsky.app.domain.uniqueFileName
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * In-memory view of the notes folder. The files are the source of truth: every write goes
 * through here, serialized by a [Mutex], and the lists are re-read right after.
 */
class NoteRepository(
    private val store: NoteFileStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val mutex = Mutex()

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    /** Notes in the main folder, most recently modified first. */
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    private val _trash = MutableStateFlow<List<Note>>(emptyList())
    /** Notes in `.lixeira/`, most recently modified first. */
    val trash: StateFlow<List<Note>> = _trash.asStateFlow()

    suspend fun refresh() = locked { reload() }

    /**
     * Writes [text] to the file named after its title, renaming [currentFileName] when the title
     * changed. Returns the final file name, or null when [text] is blank (then [currentFileName]
     * is deleted). Skips the write when name and content are unchanged.
     * @throws java.io.IOException when the file cannot be written.
     */
    suspend fun save(currentFileName: String?, text: String): String? = locked {
        if (text.isBlank()) {
            currentFileName?.let(store::delete)
            reload()
            return@locked null
        }
        val target = uniqueFileName(baseFileName(titleOf(text)), store.noteNames(), currentFileName)
        if (target == currentFileName && store.read(target) == text) return@locked target

        if (currentFileName != null && target != currentFileName && store.read(currentFileName) != null) {
            store.rename(currentFileName, target)
        }
        store.write(target, text)
        reload()
        target
    }

    /** Moves a note to `.lixeira/` and returns its name there (needed by [undoTrash]). */
    suspend fun trash(fileName: String): String = locked { store.moveToTrash(fileName).also { reload() } }

    /** Puts a just-trashed note back under its [originalName]. Returns the final name. */
    suspend fun undoTrash(trashedName: String, originalName: String): String =
        locked { store.restore(trashedName, asName = originalName).also { reload() } }

    /** Moves a note from the trash back to the folder (` 2`, ` 3`… if the name is taken). */
    suspend fun restore(fileName: String): String = locked { store.restore(fileName).also { reload() } }

    suspend fun deleteForever(fileName: String) = locked {
        store.deleteFromTrash(fileName)
        reload()
    }

    suspend fun emptyTrash() = locked {
        store.emptyTrash()
        reload()
    }

    private suspend fun <T> locked(block: () -> T): T =
        mutex.withLock { withContext(ioDispatcher) { block() } }

    private fun reload() {
        _notes.value = store.listNotes().sortedByDescending { it.modifiedAt }
        _trash.value = store.listTrash().sortedByDescending { it.modifiedAt }
    }
}
