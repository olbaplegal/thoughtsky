package dev.thoughtsky.app.platform

import dev.thoughtsky.app.R
import android.content.ActivityNotFoundException
import dev.thoughtsky.app.data.BackupService
import dev.thoughtsky.app.data.ImportOptions
import dev.thoughtsky.app.data.ImportResult
import dev.thoughtsky.app.data.ImportService
import dev.thoughtsky.app.data.RestoreResult
import dev.thoughtsky.app.data.RestoreService
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.time.LocalDate

const val BACKUP_MIME = "application/zip"

/** What the restore picker offers: some apps label a zip as x-zip-compressed or octet-stream. */
val RESTORE_MIMES = listOf(BACKUP_MIME, "application/x-zip-compressed", "application/octet-stream")

/**
 * What the import picker offers (IMP-01 AC 1): `.md` and `.txt`, which some providers only label as any text
 * type or as octet-stream; the import keeps only `.md` and `.txt` names.
 */
val IMPORT_MIMES = listOf("text/markdown", "text/plain", "text/*", "application/octet-stream")

/** IMP-01 AC 6: "N notas importadas" ("1 nota importada"), plus ", M com erro" when some files failed. */
fun importMessage(result: ImportResult, texts: Texts): String {
    val imported = texts.count(R.plurals.imported, result.ok)
    return if (result.failed == 0) imported else texts.get(R.string.import_errors, imported, result.failed)
}

/** Suggested name of a backup made on [date]: `Thoughtsky-backup-AAAA-MM-DD.zip` (BKP-01 AC 1). */
fun backupFileName(date: LocalDate): String = "Thoughtsky-backup-$date.zip"

/** A file could not be chosen, opened or written: the provider failed, refused it or there is no app for it. */
private fun Exception.isFileError() = this is IOException || this is SecurityException || this is ActivityNotFoundException

/**
 * The drawer ⋮ data flows over the notes folder. Each flow runs in [scope] (the app's, so it outlives the
 * screen) and reports with the `show` it was started with. [creator] and [picker] are read when a flow
 * starts, so the activity that is showing can provide them.
 */
class RealDataActions(
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val creator: () -> DocumentCreator,
    private val picker: () -> DocumentPicker,
    private val backupService: BackupService,
    private val restoreService: RestoreService,
    private val importService: ImportService,
    /** The current "Importação" switches. */
    private val importOptions: () -> ImportOptions,
    /** Today's date, for the backup's name. */
    private val today: () -> LocalDate,
    /** The messages' texts, in the language in use. */
    private val texts: Texts,
) : DataActions {

    /** BKP-01: "Salvar como" `Thoughtsky-backup-AAAA-MM-DD.zip`, then the zip; nothing when cancelled. */
    override fun backup(show: (String) -> Unit) {
        scope.launch { backupMessage()?.let(show) }
    }

    private val _restorePending = MutableStateFlow(false)
    override val restorePending: StateFlow<Boolean> = _restorePending.asStateFlow()

    /** The backup chosen in the picker, waiting for the confirmation. */
    private var chosen: InputStream? = null

    /** BKP-02 AC 1, 2: the picker for `.zip`, then the confirmation (shown by the UI from [restorePending]). */
    override fun restore(show: (String) -> Unit) {
        scope.launch {
            val input = try {
                picker().open(RESTORE_MIMES) ?: return@launch
            } catch (e: Exception) {
                if (!e.isFileError()) throw e
                return@launch show(texts.get(R.string.restore_failed))
            }
            chosen?.close()
            chosen = input
            _restorePending.value = true
        }
    }

    /** BKP-02 AC 3-6: restores the chosen backup (the lists are re-read) and says how it went. */
    override fun confirmRestore(show: (String) -> Unit) {
        val input = chosen ?: return
        chosen = null
        _restorePending.value = false
        scope.launch {
            val result = try {
                input.use { restoreService.restore(it) }
            } catch (e: Exception) {
                if (!e.isFileError()) throw e
                RestoreResult.FAILED
            }
            show(
                when (result) {
                    RestoreResult.RESTORED -> texts.get(R.string.backup_restored)
                    RestoreResult.INVALID -> texts.get(R.string.not_a_backup)
                    RestoreResult.FAILED -> texts.get(R.string.restore_failed)
                },
            )
        }
    }

    override fun cancelRestore() {
        chosen?.close()
        chosen = null
        _restorePending.value = false
    }

    /**
     * IMP-01 AC 1, 2, 6: the picker for several `.md`/`.txt`, then one note per file (the lists are re-read).
     * Nothing chosen, or no picker to choose with, ends without a message.
     */
    override fun import(show: (String) -> Unit) {
        scope.launch {
            val files = try {
                picker().openMany(IMPORT_MIMES)
            } catch (e: Exception) {
                if (!e.isFileError()) throw e
                return@launch
            }
            if (files.isEmpty()) return@launch
            show(importMessage(importService.import(files, importOptions()), texts))
        }
    }

    private suspend fun backupMessage(): String? {
        val out = try {
            creator().create(backupFileName(today()), BACKUP_MIME) ?: return null
        } catch (e: Exception) {
            if (!e.isFileError()) throw e
            return texts.get(R.string.backup_failed)
        }
        return try {
            withContext(ioDispatcher) { out.use(backupService::writeBackup) }
            texts.get(R.string.backup_done)
        } catch (e: Exception) {
            if (!e.isFileError()) throw e
            texts.get(R.string.backup_failed)
        }
    }
}
