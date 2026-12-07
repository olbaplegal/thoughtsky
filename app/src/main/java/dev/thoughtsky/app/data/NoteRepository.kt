package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.domain.NoteMeta
import dev.thoughtsky.app.domain.TRASH_PREFIX
import dev.thoughtsky.app.domain.baseFileName
import dev.thoughtsky.app.domain.isBlankNote
import dev.thoughtsky.app.domain.referencedAttachments
import dev.thoughtsky.app.domain.retargetLinks
import dev.thoughtsky.app.domain.titleOf
import dev.thoughtsky.app.domain.uniqueFileName
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

private const val MD = ".md"

/**
 * In-memory view of the notes folder. The files are the source of truth: every write goes
 * through here, serialized by a [Mutex], and the lists are re-read right after.
 * Pinned/locked/archived marks live in `.thoughtsky.json` ([MetaStore]) and follow renames, trash and restore.
 */
class NoteRepository(
    private val store: NoteFileStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val metaStore: MetaStore = MetaStore(store.storage),
    private val attachments: AttachmentStore = AttachmentStore(store.storage),
) {
    private val mutex = Mutex()

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    /** Notes in the main folder, most recently modified first. */
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    private val _trash = MutableStateFlow<List<Note>>(emptyList())
    /** Notes in `.lixeira/`, most recently modified first. */
    val trash: StateFlow<List<Note>> = _trash.asStateFlow()

    private val _meta = MutableStateFlow(NoteMeta())
    /**
     * Pinned, locked and archived notes (trashed ones as `.lixeira/<name>`). Records of notes that do not
     * exist are left out here but kept in the file.
     */
    val meta: StateFlow<NoteMeta> = _meta.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    /** True once the folder has been read for the first time: until then [notes] is empty only because nothing was read yet. */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    suspend fun refresh() = locked { reload() }

    /** When the note was created ([NoteFileStore.createdAt]); null when the file does not exist. */
    suspend fun createdAt(fileName: String): Long? =
        _notes.value.find { it.fileName == fileName }?.createdAt ?: withContext(ioDispatcher) { store.createdAt(fileName) }

    /**
     * Writes [text] to the file named after its title, renaming [currentFileName] when the title
     * changed. Returns the final file name, or null when [text] is blank ([isBlankNote]: then [currentFileName]
     * is deleted along with its pinned/locked record). Skips the write when name and content are
     * unchanged. A rename points the `[[…]]` links of every other note (folder and trash) at the new
     * name ([retargetAll]), its own text included.
     * @throws java.io.IOException when the file cannot be written.
     */
    suspend fun save(currentFileName: String?, text: String): String? = locked {
        if (isBlankNote(text)) {
            currentFileName?.let { name ->
                store.delete(name)
                updateMeta { it.removed(name) }
            }
            reload()
            return@locked null
        }
        val target = uniqueFileName(baseFileName(titleOf(text)), store.noteNames(), currentFileName)
        if (target == currentFileName && store.read(target) == text) return@locked target

        val renamed = currentFileName != null && target != currentFileName
        val oldBase = currentFileName?.removeSuffix(MD).orEmpty()
        val newBase = target.removeSuffix(MD)
        // A name with brackets cannot be a link target: such a rename leaves the links alone.
        val retarget = renamed && newBase.none { it == '[' || it == ']' }
        val saved = if (retarget) retargetLinks(text, oldBase, newBase).text else text

        if (renamed && store.read(currentFileName!!) != null) {
            store.rename(currentFileName, target)
        }
        store.write(target, saved)
        if (renamed) {
            updateMeta { it.renamed(currentFileName!!, target) }
            if (retarget) retargetAll(oldBase, newBase, target)
        }
        reload()
        target
    }

    /**
     * Rewrites the links to [oldBase] as links to [newBase] in every note of the folder (but [ownName])
     * and of the trash, keeping each rewritten file's modification time. Only notes with such a link
     * are written; a note that cannot be written keeps its old link (LINK-03 AC 5-8).
     */
    private fun retargetAll(oldBase: String, newBase: String, ownName: String) {
        val folder = store.listNotes().filter { it.fileName != ownName }.map { it.fileName to it }
        val trash = store.listTrash().map { TRASH_PREFIX + it.fileName to it }
        for ((path, note) in folder + trash) {
            val result = retargetLinks(note.text, oldBase, newBase)
            if (!result.changed) continue
            try {
                store.writeKeepingTime(path, result.text, note.modifiedAt)
            } catch (e: IOException) {
                // Best effort: this note keeps the old link.
            }
        }
    }

    /**
     * Pins or unpins a note in `.thoughtsky.json`.
     * @throws java.io.IOException when the file cannot be written.
     */
    suspend fun setPinned(fileName: String, on: Boolean) = locked {
        updateMeta { it.withPinned(fileName, on) }
        reload()
    }

    /**
     * Locks or unlocks a note in `.thoughtsky.json`; the `.md` is not touched.
     * @throws java.io.IOException when the file cannot be written.
     */
    suspend fun setLocked(fileName: String, on: Boolean) = locked {
        updateMeta { it.withLocked(fileName, on) }
        reload()
    }

    /**
     * Archives or unarchives a note in `.thoughtsky.json`; the `.md` is not touched.
     * @throws java.io.IOException when the file cannot be written.
     */
    suspend fun setArchived(fileName: String, on: Boolean) = locked {
        updateMeta { it.withArchived(fileName, on) }
        reload()
    }

    /** Moves a note to `.lixeira/` and returns its name there (needed by [undoTrash]). */
    suspend fun trash(fileName: String): String = locked {
        store.moveToTrash(fileName).also { trashed ->
            updateMeta { it.renamed(fileName, TRASH_PREFIX + trashed) }
            reload()
        }
    }

    /** Puts a just-trashed note back under its [originalName]. Returns the final name. */
    suspend fun undoTrash(trashedName: String, originalName: String): String = locked {
        store.restore(trashedName, asName = originalName).also { restored ->
            updateMeta { it.renamed(TRASH_PREFIX + trashedName, restored) }
            reload()
        }
    }

    /** Moves a note from the trash back to the folder (` 2`, ` 3`… if the name is taken). */
    suspend fun restore(fileName: String): String = locked {
        store.restore(fileName).also { restored ->
            updateMeta { it.renamed(TRASH_PREFIX + fileName, restored) }
            reload()
        }
    }

    /** Deletes a trashed note for good, and from `anexos/` the files only it cited (ANX-06). */
    suspend fun deleteForever(fileName: String) = locked {
        val cited = store.listTrash().filter { it.fileName == fileName }.flatMap { referencedAttachments(it.text) }.toSet()
        store.deleteFromTrash(fileName)
        updateMeta { it.removed(TRASH_PREFIX + fileName) }
        reload()
        deleteOrphans(cited)
    }

    /** Deletes every trashed note, and from `anexos/` the files that no remaining note cites (ANX-06). */
    suspend fun emptyTrash() = locked {
        val cited = store.listTrash().flatMap { referencedAttachments(it.text) }.toSet()
        store.emptyTrash()
        updateMeta { meta -> meta.filterNames { !it.startsWith(TRASH_PREFIX) } }
        reload()
        deleteOrphans(cited)
    }

    /** Deletes the [cited] attachments that no note of the folder or the trash cites any more. */
    private fun deleteOrphans(cited: Set<String>) {
        if (cited.isEmpty()) return
        val remaining = (store.listNotes() + store.listTrash()).flatMap { referencedAttachments(it.text) }.toSet()
        attachments.deleteUnreferenced(cited, remaining)
    }

    /**
     * Runs [block] (blocking folder I/O, e.g. restoring a backup) under the same lock as every write,
     * then re-reads the lists, also when [block] throws.
     */
    suspend fun <T> exclusive(block: () -> T): T = locked {
        try {
            block()
        } finally {
            reload()
        }
    }

    private suspend fun <T> locked(block: () -> T): T =
        mutex.withLock { withContext(ioDispatcher) { block() } }

    /**
     * Records in the marks the creation time of every note seen for the first time (AD-010): the one the storage
     * reports, or its modification time. Best effort: when the marks cannot be written, the times are still used.
     */
    private fun recordCreation(stored: NoteMeta, notes: Map<String, Note>): NoteMeta {
        val missing = notes.filterKeys { it !in stored.created }.mapValues { (_, note) -> note.createdAt }
        if (missing.isEmpty()) return stored
        val next = stored.copy(created = stored.created + missing)
        try {
            metaStore.write(next)
        } catch (e: IOException) {
            // Next reload tries again.
        }
        return next
    }

    /** Applies [change] to the stored marks and writes them only when something changed. */
    private fun updateMeta(change: (NoteMeta) -> NoteMeta) {
        val current = metaStore.read()
        val next = change(current)
        if (next != current) metaStore.write(next)
    }

    private fun reload() {
        val listed = store.listNotes()
        val listedTrash = store.listTrash()
        val existing = listed.map { it.fileName }.toSet() + listedTrash.map { TRASH_PREFIX + it.fileName }
        val stored = recordCreation(metaStore.read(), listed.associateBy { it.fileName } + listedTrash.associateBy { TRASH_PREFIX + it.fileName })
        _notes.value = listed.map { it.copy(createdAt = stored.created[it.fileName] ?: it.createdAt) }.sortedByDescending { it.modifiedAt }
        _trash.value = listedTrash.map { it.copy(createdAt = stored.created[TRASH_PREFIX + it.fileName] ?: it.createdAt) }
            .sortedByDescending { it.modifiedAt }
        _meta.value = stored.filterNames { it in existing }
        _loaded.value = true
    }
}
