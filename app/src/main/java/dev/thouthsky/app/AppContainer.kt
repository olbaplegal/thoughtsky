package dev.thouthsky.app

import dev.thouthsky.app.domain.TEMPLATES_FOLDER
import dev.thouthsky.app.data.TemplateStore
import dev.thouthsky.app.data.FoldStore
import dev.thouthsky.app.data.LastNoteStore
import android.app.Application
import android.os.SystemClock
import android.os.Environment
import dev.thouthsky.app.data.AttachmentStore
import dev.thouthsky.app.data.BackupService
import dev.thouthsky.app.data.ImportOptions
import dev.thouthsky.app.data.ImportService
import dev.thouthsky.app.data.resolveNotesFolder
import dev.thouthsky.app.data.NoteFileStore
import dev.thouthsky.app.data.NoteRepository
import dev.thouthsky.app.data.RestoreService
import dev.thouthsky.app.data.SettingsStore
import dev.thouthsky.app.data.fileCreationTime
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import dev.thouthsky.app.platform.AndroidStoragePermission
import dev.thouthsky.app.platform.Authenticator
import dev.thouthsky.app.platform.DataActions
import dev.thouthsky.app.platform.DocumentCreator
import dev.thouthsky.app.platform.AttachmentPicker
import dev.thouthsky.app.platform.DocumentPicker
import dev.thouthsky.app.platform.FileOpener
import dev.thouthsky.app.platform.NoAttachmentPicker
import dev.thouthsky.app.platform.NoFileOpener
import dev.thouthsky.app.platform.NoDocumentPicker
import dev.thouthsky.app.platform.RealDataActions
import dev.thouthsky.app.platform.NoDocumentCreator
import dev.thouthsky.app.platform.A4PdfWriter
import dev.thouthsky.app.platform.PdfWriter
import dev.thouthsky.app.platform.LockSession
import dev.thouthsky.app.platform.NoAuthenticator
import dev.thouthsky.app.platform.StoragePermission
import dev.thouthsky.app.platform.AndroidTexts
import dev.thouthsky.app.platform.LanguageChanger
import dev.thouthsky.app.platform.NoLanguageChanger
import dev.thouthsky.app.platform.Texts
import dev.thouthsky.app.ui.attachments.AttachmentImages
import dev.thouthsky.app.ui.attachments.BitmapAttachmentImages
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId

/** Manual dependency injection: one instance per app, created by [ThouthskyApplication]. */
class AppContainer(
    root: File,
    val permission: StoragePermission,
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
    /** Reads a file's creation time (for "Criada em"). */
    creationTimeOf: (File) -> Long? = ::fileCreationTime,
    /** The app's texts for messages made outside the screens, in the language in use. */
    val texts: Texts,
) {
    /** "Idioma" of Perfil; set by the activity that can apply it. */
    var languageChanger: LanguageChanger = NoLanguageChanger

    private val store = NoteFileStore(root, creationTimeOf)
    val repository = NoteRepository(store, ioDispatcher)

    /** The `anexos/` folder inside the notes folder. */
    val attachments = AttachmentStore(root)

    /** The user's preferences; read once here so the first frame already uses them. */
    val settingsStore = SettingsStore(settingsFile, CoroutineScope(ioDispatcher + SupervisorJob()))

    /** The note opened last, for "Ao abrir o app" › "Abrir a última nota" (INI-01). */
    val lastNote = LastNoteStore(File(settingsFile.parentFile, "thouthsky_last_note"))

    /** The folded headings of each note (DOBRA-01). */
    val folds = FoldStore(File(settingsFile.parentFile, "thouthsky_folds.json"))

    /** The templates, in `Modelos/` inside the notes folder (MOD-01). */
    val templates = TemplateStore(File(root, TEMPLATES_FOLDER))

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
        backupService = BackupService(root),
        restoreService = RestoreService(repository, store),
        importService = ImportService(repository, store),
        importOptions = { settingsStore.settings.value.let { ImportOptions(it.importUseFileName, it.importAvoidAccidentalTags) } },
        today = { Instant.ofEpochMilli(wallClock()).atZone(zone()).toLocalDate() },
        texts = texts,
    )

    /** Draws the PDF exports (A4 with Android's PdfDocument). */
    var pdfWriter: PdfWriter = A4PdfWriter

    /** Creates the notes folder when missing and re-reads it. Call only with the permission granted. */
    suspend fun openFolder() {
        withContext(ioDispatcher) { store.ensureRoot() }
        repository.refresh()
    }
}

open class ThouthskyApplication : Application() {
    val container: AppContainer by lazy {
        val root = resolveNotesFolder(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS))
        AppContainer(
            root,
            AndroidStoragePermission(this, root),
            settingsFile = preferencesDataStoreFile("thouthsky_settings"),
            texts = AndroidTexts(this),
        )
    }
}
