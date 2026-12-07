package dev.thoughtsky.app.ui

import dev.thoughtsky.app.domain.fillTemplate
import kotlinx.coroutines.CoroutineScope
import dev.thoughtsky.app.R
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import dev.thoughtsky.app.domain.OpenAtStart
import androidx.compose.ui.platform.LocalResources
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.thoughtsky.app.ui.settings.LocalSettingTarget
import dev.thoughtsky.app.ui.settings.SettingTarget
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.thoughtsky.app.AppContainer
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.domain.TRASH_PREFIX
import dev.thoughtsky.app.platform.NoteExporter
import dev.thoughtsky.app.platform.ExportResult
import dev.thoughtsky.app.domain.ExportFormat
import dev.thoughtsky.app.ui.editor.EditorScreen
import dev.thoughtsky.app.ui.editor.EditorViewModel
import dev.thoughtsky.app.ui.notes.EDITOR_RESULT_KEY
import dev.thoughtsky.app.ui.notes.EditorResult
import dev.thoughtsky.app.ui.notes.NotesScreen
import dev.thoughtsky.app.ui.notes.NotesViewModel
import dev.thoughtsky.app.ui.search.SearchScreen
import dev.thoughtsky.app.ui.settings.GeneralSettingsScreen
import dev.thoughtsky.app.ui.settings.PrivacyScreen
import dev.thoughtsky.app.ui.settings.ImportSettingsScreen
import dev.thoughtsky.app.ui.settings.AdvancedSettingsScreen
import dev.thoughtsky.app.ui.settings.SETTINGS_FILE_NAME
import dev.thoughtsky.app.platform.NoteSharer
import dev.thoughtsky.app.domain.reset
import dev.thoughtsky.app.domain.toJson
import dev.thoughtsky.app.ui.settings.SettingsScreen
import dev.thoughtsky.app.ui.settings.ProfileScreen
import dev.thoughtsky.app.ui.settings.appVersion
import dev.thoughtsky.app.ui.settings.openHelp
import dev.thoughtsky.app.ui.settings.SettingsSection
import dev.thoughtsky.app.ui.settings.ThemesScreen
import dev.thoughtsky.app.ui.settings.TypographyScreen
import dev.thoughtsky.app.ui.search.SearchViewModel
import dev.thoughtsky.app.ui.trash.TrashNoteScreen
import kotlinx.coroutines.launch

object Routes {
    const val PERMISSION = "permission"
    const val NOTES = "notes"
    const val EDITOR = "editor?file={file}&title={title}"
    const val TRASH_NOTE = "trash/{file}"
    const val SEARCH = "search"
    const val SETTINGS = "settings"

    fun settings(section: SettingsSection) = "settings/${section.path}"

    fun trashNote(fileName: String) = "trash/${Uri.encode(fileName)}"

    /**
     * Editor of [fileName], or of a new note when null; a new note starts with [title] when given
     * (a broken link, LINK-01 AC 6).
     */
    fun editor(fileName: String? = null, title: String? = null): String {
        val query = listOfNotNull(
            fileName?.let { "file=${Uri.encode(it)}" },
            title?.let { "title=${Uri.encode(it)}" },
        )
        return if (query.isEmpty()) "editor" else "editor?" + query.joinToString("&")
    }
}

/**
 * App navigation. Every time the app is resumed it checks the notes folder: without one picked the screen
 * that asks for it is shown; with it the folder is re-read (its trash created when missing).
 */
@Composable
fun AppNavHost(container: AppContainer, navController: NavHostController = rememberNavController()) {
    val permission = container.folder
    val startDestination = remember { if (permission.isGranted()) Routes.NOTES else Routes.PERMISSION }
    val notesViewModel: NotesViewModel = viewModel { NotesViewModel(container.repository, settings = container.settingsStore.settings) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current
    /** The setting a search result of "Configurações" opened, until its screen has shown it (CFG-03 AC 4). */
    var settingTarget by rememberSaveable { mutableStateOf<String?>(null) }
    /** "Ao abrir o app" (INI-01) runs once per opening from scratch: a recreated screen stays where it was. */
    var started by rememberSaveable { mutableStateOf(false) }
    /** "Salvar como" of Exportar, the same from the editor and from the list's long press. */
    val export: suspend (String, ExportFormat) -> ExportResult = { text, format ->
        NoteExporter(container.documentCreator, container.ioDispatcher, container.pdfWriter).export(text, format)
    }
    /** "Exportar" of several selected notes: one zip (MULT-03). */
    val exportNotes: suspend (List<Pair<String, String>>, ExportFormat, String) -> ExportResult = { notes, format, name ->
        NoteExporter(container.documentCreator, container.ioDispatcher, container.pdfWriter).exportZip(notes, format, name)
    }

    LifecycleResumeEffect(Unit) {
        val onPermissionScreen = navController.currentDestination?.route.let { it == null || it == Routes.PERMISSION }
        if (permission.isGranted()) {
            val opening = !started
            started = true
            scope.launch {
                container.openFolder()
                if (opening && navController.currentDestination?.route == Routes.NOTES) openAtStart(container, navController, scope)
            }
            if (onPermissionScreen && navController.currentDestination != null) {
                navController.navigate(Routes.NOTES) { popUpTo(Routes.PERMISSION) { inclusive = true } }
            }
        } else if (!onPermissionScreen) {
            navController.navigate(Routes.PERMISSION) { popUpTo(navController.graph.id) { inclusive = true } }
        }
        onPauseOrDispose { }
    }

    AppLockGate(container.lockSession, container.authenticator) {
        NavHost(
            navController,
            startDestination = startDestination,
            enterTransition = AppTransitions.enter,
            exitTransition = AppTransitions.exit,
            popEnterTransition = AppTransitions.popEnter,
            popExitTransition = AppTransitions.popExit,
        ) {
            composable(Routes.PERMISSION) {
                PermissionScreen(onAllow = { permission.pick() })
            }
            composable(Routes.NOTES) { entry ->
                val state by notesViewModel.state.collectAsStateWithLifecycle()
                val editorResult by entry.savedStateHandle.getStateFlow<String?>(EDITOR_RESULT_KEY, null).collectAsStateWithLifecycle()
                NotesScreen(
                    state,
                    onSelect = notesViewModel::select,
                    onToggleTag = notesViewModel::toggleExpanded,
                    onToggleNotes = notesViewModel::toggleNotesExpanded,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenSearch = { navController.navigate(Routes.SEARCH) },
                    onOpenNote = { navController.navigate(Routes.editor(it)) },
                    onNewNote = { navController.navigate(Routes.editor()) },
                    onListTemplates = { withContext(container.ioDispatcher) { container.templates.list() } },
                    onNewNoteFromTemplate = { template ->
                        val text = fillTemplate(template, container.wallClock(), container.zone(), container.settingsStore.settings.value.isoDates)
                        navController.navigate(Routes.editor(title = text))
                    },
                    onDeleteTemplate = { template -> withContext(container.ioDispatcher) { container.templates.delete(template.name) } },
                    onUndoTrash = notesViewModel::undoTrash,
                    onMessageShown = notesViewModel::messageShown,
                    authenticator = container.authenticator,
                    attachments = container.attachments,
                    attachmentImages = container.attachmentImages,
                    lockSession = container.lockSession,
                    editorResult = editorResult?.let(EditorResult::valueOf),
                    onEditorResultShown = { entry.savedStateHandle[EDITOR_RESULT_KEY] = null },
                    onUndoArchive = notesViewModel::undoArchive,
                    dataActions = container.dataActions,
                    onTagOrder = { order -> scope.launch { container.settingsStore.update { it.copy(tagOrder = order) } } },
                    onExpandAllTags = notesViewModel::expandAllTags,
                    onCollapseAllTags = notesViewModel::collapseAllTags,
                    onNoteSort = { sort -> scope.launch { container.settingsStore.update { it.copy(noteSort = sort) } } },
                    onOpenTrashNote = { navController.navigate(Routes.trashNote(it)) },
                    onEmptyTrash = notesViewModel::emptyTrash,
                    onExport = export,
                    onExportNotes = exportNotes,
                    onStartSelection = notesViewModel::startSelection,
                    onToggleSelected = notesViewModel::toggleSelected,
                    onClearSelection = notesViewModel::clearSelection,
                    onPinSelected = notesViewModel::pinSelected,
                    onTrashSelected = notesViewModel::trashSelected,
                    onArchiveSelected = notesViewModel::archiveSelected,
                    onLockSelected = notesViewModel::lockSelected,
                    onUnlockSelected = notesViewModel::unlockSelected,
                    onRestoreSelected = notesViewModel::restoreSelected,
                    onDeleteSelected = notesViewModel::deleteSelectedForever,
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onOpen = { navController.navigate(Routes.settings(it)) },
                    onOpenSetting = {
                        settingTarget = it.label.resolve(resources::getString)
                        navController.navigate(Routes.settings(it.section))
                    },
                    onClose = { navController.popBackStack(Routes.NOTES, inclusive = false) },
                )
            }
            SettingsSection.entries.forEach { section ->
                composable(Routes.settings(section)) {
                    val onBack: () -> Unit = { navController.popBackStack() }
                    val onClose: () -> Unit = { navController.popBackStack(Routes.NOTES, inclusive = false) }
                    val settings = LocalSettings.current
                    val onUpdate: ((Settings) -> Settings) -> Unit = { change -> scope.launch { container.settingsStore.update(change) } }
                    val target = settingTarget?.let { label -> SettingTarget(label) { settingTarget = null } }
                    CompositionLocalProvider(LocalSettingTarget provides target) { when (section) {
                        SettingsSection.GENERAL -> GeneralSettingsScreen(settings, onUpdate, onBack, onClose)
                        SettingsSection.TYPOGRAPHY -> TypographyScreen(settings, onUpdate, onBack, onClose)
                        SettingsSection.THEMES -> ThemesScreen(settings, onUpdate, onBack, onClose)
                        SettingsSection.PRIVACY -> PrivacyScreen(
                        settings, onUpdate, onBack, onClose,
                        canLockApp = remember { container.authenticator.canAuthenticate() },
                        onLockApp = { on ->
                            scope.launch {
                                // Turning it on asks first: nobody locks the app without being able to open it.
                                if (on && !container.authenticator.authenticate(resources.getString(R.string.app_unlock_prompt_title))) return@launch
                                if (on) container.lockSession.unlockApp()
                                container.settingsStore.update { it.copy(lockApp = on) }
                            }
                        },
                    )
                        SettingsSection.IMPORT -> ImportSettingsScreen(settings, onUpdate, container.dataActions::import, onBack, onClose)
                        SettingsSection.PROFILE -> ProfileScreen(
                            version = remember { appVersion(context) },
                            onLanguage = { container.languageChanger.change(it) },
                            onHelp = { openHelp(context) },
                            onShare = { NoteSharer.shareFile(context, SETTINGS_FILE_NAME, "application/json", settings.toJson()) },
                            onBack = onBack,
                            onClose = onClose,
                        )
                        SettingsSection.ADVANCED -> {
                            var folderName by remember { mutableStateOf<String?>(null) }
                            LaunchedEffect(Unit) { folderName = withContext(container.ioDispatcher) { container.folder.folderName() } }
                            AdvancedSettingsScreen(
                                onReset = { onUpdate { it.reset() } },
                                onBack = onBack,
                                onClose = onClose,
                                folderName = folderName,
                                // Another folder: its notes are read at once (AD-011).
                                onChangeFolder = {
                                    container.folder.pick {
                                        scope.launch {
                                            container.openFolder()
                                            folderName = withContext(container.ioDispatcher) { container.folder.folderName() }
                                        }
                                    }
                                },
                            )
                        }
                    } }
                }
            }
            composable(Routes.SEARCH) {
                // Scoped to this destination: every opening starts with an empty search.
                val searchViewModel: SearchViewModel = viewModel {
                    SearchViewModel(container.repository, dispatcher = container.searchDispatcher)
                }
                val state by searchViewModel.state.collectAsStateWithLifecycle()
                SearchScreen(
                    state,
                    onQueryChange = searchViewModel::setQuery,
                    onFilterChange = searchViewModel::setFilter,
                    onCancel = { navController.popBackStack() },
                    onOpenNote = { navController.navigate(Routes.editor(it)) },
                    authenticator = container.authenticator,
                    lockSession = container.lockSession,
                )
            }
            composable(Routes.TRASH_NOTE) { entry ->
                val fileName = entry.arguments?.getString("file").orEmpty()
                val state by notesViewModel.state.collectAsStateWithLifecycle()
                // Leaving a trashed note locks every locked note again (now or after the chosen time), as leaving the editor does.
                fun leave() {
                    container.lockSession.left()
                    navController.popBackStack()
                }
                BackHandler(onBack = ::leave)
                LockedNoteGate(
                    key = TRASH_PREFIX + fileName,
                    isLocked = { container.repository.meta.value.isLocked(it) },
                    lockSession = container.lockSession,
                    authenticator = container.authenticator,
                    onRefused = ::leave,
                ) {
                    TrashNoteScreen(
                        note = state.trash.find { it.fileName == fileName },
                        attachments = container.attachments,
                        attachmentImages = container.attachmentImages,
                        fileOpener = container.fileOpener,
                        onBack = ::leave,
                        onRestore = {
                            container.lockSession.left()
                            notesViewModel.restore(fileName)
                            navController.popBackStack(Routes.NOTES, inclusive = false)
                        },
                        onDeleteForever = {
                            container.lockSession.left()
                            notesViewModel.deleteForever(fileName)
                            navController.popBackStack()
                        },
                    )
                }
            }
            composable(
                Routes.EDITOR,
                arguments = listOf(
                    navArgument("file") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("title") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) { entry ->
                val fileName = entry.arguments?.getString("file")
                val title = entry.arguments?.getString("title")
                val editorViewModel: EditorViewModel = viewModel {
                    EditorViewModel(container.repository, fileName, container.lockSession::renamed, initialText = title)
                }
                LaunchedEffect(editorViewModel) {
                    editorViewModel.state.map { it.fileName }.filterNotNull().distinctUntilChanged().collect { name ->
                        withContext(container.ioDispatcher) { container.lastNote.write(name) }
                    }
                }
                EditorScreen(
                    editorViewModel,
                    focusOnOpen = fileName == null,
                    onBack = { navController.popBackStack() },
                    lockSession = container.lockSession,
                    authenticator = container.authenticator,
                    isLocked = { container.repository.meta.value.isLocked(it) },
                    onTogglePin = notesViewModel::togglePin,
                    onToggleLock = notesViewModel::toggleLock,
                    onTrash = { name ->
                        notesViewModel.trash(name)
                        backToList(navController, EditorResult.TRASHED)
                    },
                    onArchive = { name ->
                        notesViewModel.archive(name)
                        backToList(navController, EditorResult.ARCHIVED)
                    },
                    onUnarchive = notesViewModel::unarchive,
                    onExport = export,
                    now = { container.wallClock() },
                    zone = { container.zone() },
                    attachments = container.attachments,
                    attachmentPicker = container.attachmentPicker,
                    fileOpener = container.fileOpener,
                    attachmentImages = container.attachmentImages,
                    io = container.ioDispatcher,
                    // A link opens on top of this note: Back comes back here (LINK-01 AC 5).
                    foldsOf = container.folds::read,
                    onSaveAsTemplate = { text -> withContext(container.ioDispatcher) { container.templates.save(text) } },
                    onFoldsChange = container.folds::write,
                    onOpenLink = { file, linkTitle -> navController.navigate(Routes.editor(file, if (file == null) linkTitle else null)) },
                )
            }
        }
    }
}

/**
 * What "Ao abrir o app" (INI-01) shows on top of the list: the last note opened, when it still exists
 * (a locked one only after unlocking, as a tap on the list; refused, the list stays), or a new note.
 */
private fun openAtStart(container: AppContainer, navController: NavHostController, scope: CoroutineScope) {
    when (container.settingsStore.settings.value.openAtStart) {
        OpenAtStart.LIST -> Unit
        OpenAtStart.LAST_NOTE -> {
            val name = container.lastNote.read()?.takeIf { name -> container.repository.notes.value.any { it.fileName == name } } ?: return
            val locked = container.repository.meta.value.isLocked(name)
            scope.openWithUnlock(name, locked, container.authenticator, container.lockSession, container.texts, onNoCredential = {}) {
                navController.navigate(Routes.editor(it))
            }
        }
        OpenAtStart.NEW_NOTE -> navController.navigate(Routes.editor())
    }
}

/** Goes back to the note list (from wherever the editor was opened) and tells it what the editor did. */
private fun backToList(navController: NavHostController, result: EditorResult) {
    navController.getBackStackEntry(Routes.NOTES).savedStateHandle[EDITOR_RESULT_KEY] = result.name
    navController.popBackStack(Routes.NOTES, inclusive = false)
}
