package dev.thouthsky.app.platform

import android.content.ActivityNotFoundException
import dev.thouthsky.app.data.BackupService
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate

const val BACKUP_MIME = "application/zip"
const val BACKUP_DONE_MESSAGE = "Backup concluído"
const val BACKUP_FAILED_MESSAGE = "Não foi possível fazer o backup."

/** Suggested name of a backup made on [date]: `Thouthsky-backup-AAAA-MM-DD.zip` (BKP-01 AC 1). */
fun backupFileName(date: LocalDate): String = "Thouthsky-backup-$date.zip"

/** A file could not be chosen, opened or written: the provider failed, refused it or there is no app for it. */
private fun Exception.isFileError() = this is IOException || this is SecurityException || this is ActivityNotFoundException

/**
 * The drawer ⋮ data flows over the notes folder. Each flow runs in [scope] (the app's, so it outlives the
 * screen) and reports with the `show` it was started with. [creator] is read when a flow starts, so the
 * activity that is showing can provide it.
 */
class RealDataActions(
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val creator: () -> DocumentCreator,
    private val backupService: BackupService,
    /** Today's date, for the backup's name. */
    private val today: () -> LocalDate,
) : DataActions {

    /** BKP-01: "Salvar como" `Thouthsky-backup-AAAA-MM-DD.zip`, then the zip; nothing when cancelled. */
    override fun backup(show: (String) -> Unit) {
        scope.launch { backupMessage()?.let(show) }
    }

    override fun restore(show: (String) -> Unit) = show(COMING_SOON_MESSAGE)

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
