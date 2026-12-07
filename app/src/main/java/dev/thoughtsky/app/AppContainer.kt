package dev.thoughtsky.app

import dev.thoughtsky.app.data.TemplateStore
import dev.thoughtsky.app.data.FoldStore
import dev.thoughtsky.app.data.LastNoteStore
import android.app.Application
import android.os.SystemClock
import dev.thoughtsky.app.data.AttachmentStore
import dev.thoughtsky.app.data.BackupService
import dev.thoughtsky.app.data.ImportOptions
import dev.thoughtsky.app.data.ImportService
import dev.thoughtsky.app.data.SafStorage
import dev.thoughtsky.app.data.Storage
import dev.thoughtsky.app.data.NoteFileStore
import dev.thoughtsky.app.data.NoteRepository
import dev.thoughtsky.app.data.RestoreService
import dev.thoughtsky.app.data.SettingsStore
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import dev.thoughtsky.app.platform.FolderAccess
import dev.thoughtsky.app.platform.SafFolderAccess
import dev.thoughtsky.app.platform.Authenticator
import dev.thoughtsky.app.platform.DataActions
import dev.thoughtsky.app.platform.DocumentCreator
import dev.thoughtsky.app.platform.AttachmentPicker
import dev.thoughtsky.app.platform.DocumentPicker
import dev.thoughtsky.app.platform.FileOpener
import dev.thoughtsky.app.platform.NoAttachmentPicker
import dev.thoughtsky.app.platform.NoFileOpener
import dev.thoughtsky.app.platform.NoDocumentPicker
import dev.thoughtsky.app.platform.RealDataActions
import dev.thoughtsky.app.platform.NoDocumentCreator
import dev.thoughtsky.app.platform.A4PdfWriter
import dev.thoughtsky.app.platform.PdfWriter
import dev.thoughtsky.app.platform.LockSession
import dev.thoughtsky.app.platform.NoAuthenticator
import dev.thoughtsky.app.platform.AndroidTexts
import dev.thoughtsky.app.platform.LanguageChanger
import dev.thoughtsky.app.platform.NoLanguageChanger
import dev.thoughtsky.app.platform.Texts
import dev.thoughtsky.app.ui.attachments.AttachmentImages
import dev.thoughtsky.app.ui.attachments.BitmapAttachmentImages
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId

/** Manual dependency injection: one instance per app, created by [ThoughtskyApplication]. */
class AppContainer(
    /** The notes folder ([SafStorage] in the app). */
    storage: Storage,
    /** The folder the user picked; without it the app shows the screen that asks for it. */
    val folder: FolderAccess,
    /** Where file I/O runs. */
    val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    /** Lifecycle whose ON_STOP locks every note again (the whole app going to the background). */
    processLifecycle: Lifecycle = ProcessLifecycleOwner.get().lifecycle,
    /** Where search results are computed (off the main thread). */
    val searchDispatcher: CoroutineDispatcher = Dispatchers.Default,
    /** The device preferences file (outside the notes folder). */
    settingsFile: File,
    /** Monotonic clock (ms) that counts the time to lock notes again. */
    clock: () -> Long = SystemClock::elapsedRealtime,
    /** The app's texts for messages made outside the screens, in the language in use. */
    val texts: Texts,
) {
    /** "Idioma" of Perfil; set by the activity that can apply it. */
    var languageChanger: LanguageChanger = NoLanguageChanger

    private val store = NoteFileStore(storage)
    val repository = NoteRepository(store, ioDispatcher)

    /** The `anexos/` folder inside the notes folder. */
    val attachments = AttachmentStore(storage)

    /** The user's preferences; read once here so the first frame already uses them. */
    val settingsStore = SettingsStore(settingsFile, CoroutineScope(ioDispatcher + SupervisorJob()))

    /** The note opened last, for "Ao abrir o app" › "Abrir a última nota" (INI-01). */
    val lastNote = LastNoteStore(File(settingsFile.parentFile, "thoughtsky_last_note"))

    /** The folded headings of each note (DOBRA-01). */
    val folds = FoldStore(File(settingsFile.parentFile, "thoughtsky_folds.json"))

    /** The templates, in `Modelos/` inside the notes folder (MOD-01). */
    val templates = TemplateStore(storage)

    /** Locked notes (and the app, with "Bloquear o app") unlocked right now; they lock again after the time chosen in Privacidade (read live). */
    val lockSession = LockSession(
        clock,
        relockAfter = { settingsStore.settings.value.relockAfter },
        lockAppOn = { settingsStore.settings.value.lockApp },
    )
        .apply { lockAllOnStop(processLifecycle) }

    /** Biometric/PIN prompt; set by the activity that can show it (guarded by [lockSession]). */
    var authenticator: Authenticator = NoAuthenticator
        set(value) {
            field = lockSession.guarding(value)
        }

    /** "Salvar como" of the exports; set by the activity that can show it. */
    var documentCreator: DocumentCreator = NoDocumentCreator

    /** File picker of restore and import; set by the activity that can show it. */
    var documentPicker: DocumentPicker = NoDocumentPicker

    /** Gallery, document picker and camera of "Anexar"; set by the activity that can show them. */
    var attachmentPicker: AttachmentPicker = NoAttachmentPicker

    /** Opens an attachment in the system app for its type; set by the activity. */
    var fileOpener: FileOpener = NoFileOpener

    /** Type, size and bitmap of the attachments shown in the editor and the lists. */
    var attachmentImages: AttachmentImages = BitmapAttachmentImages(ioDispatcher)

    /** Wall clock (ms) and time zone of the date a new note may start with ("Criar novas notas com") and of the backup's name. */
    var wallClock: () -> Long = System::currentTimeMillis
    var zone: () -> ZoneId = ZoneId::systemDefault

    /** Runs the data flows; it outlives the screens (main thread, the I/O moves to [ioDispatcher]). */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Backup, restore and import of the drawer ⋮ menu (feature `dados`). */
    var dataActions: DataActions = RealDataActions(
        appScope,
        ioDispatcher,
        creator = { documentCreator },
        picker = { documentPicker },
        backupService = BackupService(storage),
        restoreService = RestoreService(repository, store),
        importService = ImportService(repository, store),
        importOptions = { settingsStore.settings.value.let { ImportOptions(it.importUseFileName, it.importAvoidAccidentalTags) } },
        today = { Instant.ofEpochMilli(wallClock()).atZone(zone()).toLocalDate() },
        texts = texts,
    )

    /** Draws the PDF exports (A4 with Android's PdfDocument). */
    var pdfWriter: PdfWriter = A4PdfWriter

    /** Creates the trash folder when missing and re-reads the notes folder. Call only with a folder picked. */
    suspend fun openFolder() {
        withContext(ioDispatcher) { store.ensureRoot() }
        repository.refresh()
    }
}

open class ThoughtskyApplication : Application() {
    /** The folder picked with the system folder picker (AD-011); the activity attaches its picker. */
    val folderAccess: SafFolderAccess by lazy { SafFolderAccess(this) }

    val container: AppContainer by lazy { createContainer() }

    /** The app's container: over the picked folder; the Robolectric app uses a plain one. */
    protected open fun createContainer() = AppContainer(
        SafStorage(contentResolver) { folderAccess.current },
        folderAccess,
        settingsFile = preferencesDataStoreFile("thoughtsky_settings"),
        texts = AndroidTexts(this),
    )
}
