package dev.thouthsky.app.platform

import android.content.ActivityNotFoundException
import dev.thouthsky.app.data.BackupService
import dev.thouthsky.app.data.RestoreResult
import dev.thouthsky.app.data.RestoreService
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
const val BACKUP_DONE_MESSAGE = "Backup concluído"
const val BACKUP_FAILED_MESSAGE = "Não foi possível fazer o backup."
const val RESTORED_MESSAGE = "Backup restaurado"
const val NOT_A_BACKUP_MESSAGE = "Este arquivo não é um backup do Thouthsky."
const val RESTORE_FAILED_MESSAGE = "Não foi possível restaurar o backup."

/** Suggested name of a backup made on [date]: `Thouthsky-backup-AAAA-MM-DD.zip` (BKP-01 AC 1). */
fun backupFileName(date: LocalDate): String = "Thouthsky-backup-$date.zip"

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
    /** Today's date, for the backup's name. */
    private val today: () -> LocalDate,
) : DataActions {

    /** BKP-01: "Salvar como" `Thouthsky-backup-AAAA-MM-DD.zip`, then the zip; nothing when cancelled. */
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
                picker().open(listOf(BACKUP_MIME)) ?: return@launch
            } catch (e: Exception) {
                if (!e.isFileError()) throw e
                return@launch show(RESTORE_FAILED_MESSAGE)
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
                    RestoreResult.RESTORED -> RESTORED_MESSAGE
                    RestoreResult.INVALID -> NOT_A_BACKUP_MESSAGE
                    RestoreResult.FAILED -> RESTORE_FAILED_MESSAGE
                },
            )
        }
    }

    override fun cancelRestore() {
        chosen?.close()
        chosen = null
        _restorePending.value = false
    }

    override fun import(show: (String) -> Unit) = show(COMING_SOON_MESSAGE)

    private suspend fun backupMessage(): String? {
        val out = try {
            creator().create(backupFileName(today()), BACKUP_MIME) ?: return null
        } catch (e: Exception) {
            if (!e.isFileError()) throw e
            return BACKUP_FAILED_MESSAGE
        }
        return try {
            withContext(ioDispatcher) { out.use(backupService::writeBackup) }
            BACKUP_DONE_MESSAGE
        } catch (e: Exception) {
            if (!e.isFileError()) throw e
            BACKUP_FAILED_MESSAGE
        }
    }
}
