package dev.thoughtsky.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import dev.thoughtsky.app.ui.notes.DRAWER_TRASH_TAG
import dev.thoughtsky.app.ui.notes.TOP_TITLE_TAG
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import dev.thoughtsky.app.AppContainer
import dev.thoughtsky.app.data.fileCreationTime
import dev.thoughtsky.app.platform.DataActions
import dev.thoughtsky.app.platform.FakeAttachmentPicker
import dev.thoughtsky.app.platform.FakeAuthenticator
import dev.thoughtsky.app.platform.FakeFileOpener
import dev.thoughtsky.app.platform.FolderAccess
import dev.thoughtsky.app.data.FileStorage
import dev.thoughtsky.app.ui.attachments.FakeAttachmentImages
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.thoughtsky.app.platform.ExportResult
import dev.thoughtsky.app.ui.editor.EditorScreen
import dev.thoughtsky.app.ui.editor.EditorViewModel
import java.io.File
import dev.thoughtsky.app.appTexts
import dev.thoughtsky.app.platform.AppLanguage
import dev.thoughtsky.app.platform.LanguageChanger

class FakeLanguageChanger : LanguageChanger {
    val changes = mutableListOf<AppLanguage>()
    override fun change(language: AppLanguage) {
        changes += language
    }
}

private object GrantedFolder : FolderAccess {
    override fun isGranted() = true
    override fun pick(onPicked: () -> Unit) = onPicked()
    override fun folderName() = "Thoughtsky"
}

/** The whole app UI over a real temporary notes folder, with the permission granted. */
class TestApp(private val rule: AndroidComposeTestRule<*, ComponentActivity>, val root: File) {
    lateinit var navController: NavHostController
    lateinit var container: AppContainer

    /** Milliseconds of the lock session's clock; advance it to let the "lock notes after" time pass. */
    var clock = 1_000_000L

    /** Creation time the file system reports for a note file; set it before [launch]. */
    var creationTimeOf: (File) -> Long? = ::fileCreationTime

    /** Replaces the drawer's backup/restore/import when set before [launch]. */
    var dataActions: DataActions? = null

    /** Biometric/PIN prompt seen by the app; configure it before or after [launch]. */
    val authenticator = FakeAuthenticator()

    /** Gallery, document picker and camera seen by the app; script `result` before tapping an "Anexar" item. */
    val attachmentPicker = FakeAttachmentPicker()

    /** Types and sizes of the attachments seen by the app; replace it before [launch] to set sizes. */
    var attachmentImages = FakeAttachmentImages()

    /** The languages chosen in Perfil, in order (the real change recreates the activity). */
    val languageChanger = FakeLanguageChanger()

    /** Opens attachments for the app: records the files and answers `opens`. */
    val fileOpener = FakeFileOpener()

    /**
     * Stand-in for the whole app's lifecycle (ProcessLifecycleOwner is not started by Robolectric).
     * Drive it with [goToBackground] and [comeBack].
     */
    private val process = object : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle get() = registry
    }

    fun goToBackground() = process.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)

    fun comeBack() = process.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    val trashDir get() = File(root, ".lixeira")

    /** Device preferences of this app, next to (not inside) the notes folder. */
    val settingsFile get() = File(root.parentFile, "thoughtsky_settings.preferences_pb")

    init {
        trashDir.mkdirs()
    }

    fun note(name: String, text: String, modified: Long = System.currentTimeMillis()) {
        File(root, name).apply { writeText(text) }.setLastModified(modified)
    }

    fun trashedNote(name: String, text: String, modified: Long = System.currentTimeMillis()) {
        File(trashDir, name).apply { writeText(text) }.setLastModified(modified)
    }

    /** [keyboard], when given, replaces the software keyboard controller seen by the app. */
    fun launch(keyboard: SoftwareKeyboardController? = null) {
        container = AppContainer(
            FileStorage(root, creationTimeOf), GrantedFolder, Dispatchers.Unconfined, process.lifecycle, Dispatchers.Unconfined,
            settingsFile = settingsFile,
            clock = { clock },
            texts = appTexts(),
        )
        container.languageChanger = languageChanger
        container.authenticator = authenticator
        container.attachmentPicker = attachmentPicker
        container.fileOpener = fileOpener
        container.attachmentImages = attachmentImages
        dataActions?.let { container.dataActions = it }
        rule.setContent {
            navController = rememberNavController()
            val content = @Composable {
                ProvideSettings(container.settingsStore) {
                    val settings = LocalSettings.current
                    ThoughtskyTheme(settings.theme) { AppNavHost(container, navController) }
                }
            }
            if (keyboard == null) content() else CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard, content)
        }
        rule.waitForIdle()
    }

    /**
     * Shows only the editor of [fileName] (no navigation), with [onOpenLink] as the link callback,
     * to test the editor's own side of a feature wired later in the nav host.
     */
    fun launchEditor(fileName: String?, onOpenLink: (fileName: String?, title: String) -> Unit) {
        container = AppContainer(
            FileStorage(root, creationTimeOf), GrantedFolder, Dispatchers.Unconfined, process.lifecycle, Dispatchers.Unconfined,
            settingsFile = settingsFile,
            clock = { clock },
            texts = appTexts(),
        )
        container.languageChanger = languageChanger
        container.authenticator = authenticator
        container.attachmentPicker = attachmentPicker
        container.fileOpener = fileOpener
        container.attachmentImages = attachmentImages
        runBlocking { container.repository.refresh() }
        rule.setContent {
            ProvideSettings(container.settingsStore) {
                ThoughtskyTheme(LocalSettings.current.theme) {
                    val vm: EditorViewModel = viewModel { EditorViewModel(container.repository, fileName) }
                    EditorScreen(
                        vm,
                        focusOnOpen = false,
                        onBack = {},
                        lockSession = container.lockSession,
                        authenticator = container.authenticator,
                        isLocked = { container.repository.meta.value.isLocked(it) },
                        onTogglePin = {},
                        onToggleLock = {},
                        onTrash = {},
                        onArchive = {},
                        onUnarchive = {},
                        onExport = { _, _ -> ExportResult.CANCELLED },
                        attachments = container.attachments,
                        attachmentPicker = container.attachmentPicker,
                        fileOpener = container.fileOpener,
                        attachmentImages = container.attachmentImages,
                        io = container.ioDispatcher,
                        onOpenLink = onOpenLink,
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    val route get() = navController.currentBackStackEntry?.destination?.route

    fun argument(name: String) = navController.currentBackStackEntry?.arguments?.getString(name)

    fun count(text: String) = rule.onAllNodes(hasText(text)).fetchSemanticsNodes().size

    /** Opens "Lixeira" from the drawer, as the user does (VIS-04: it is a category of the list). */
    fun openTrash() {
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(DRAWER_TRASH_TAG).performClick()
        rule.waitForIdle()
        assertOnTrashList()
    }

    /** The note list is showing "Lixeira" (where the old `trash` route used to be). */
    fun assertOnTrashList() {
        assertEquals(Routes.NOTES, route)
        rule.onNodeWithTag(TOP_TITLE_TAG).assertTextEquals("Lixeira")
    }
}
