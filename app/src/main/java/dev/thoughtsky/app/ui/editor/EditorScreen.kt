package dev.thoughtsky.app.ui.editor

import dev.thoughtsky.app.editor.FoldTransformation
import dev.thoughtsky.app.domain.unfoldedAround
import dev.thoughtsky.app.domain.foldedRanges
import dev.thoughtsky.app.domain.foldHeadings
import dev.thoughtsky.app.editor.autoPair
import dev.thoughtsky.app.R
import dev.thoughtsky.app.ui.rememberTexts
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import kotlin.math.abs
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import dev.thoughtsky.app.editor.TitleIndentTransformation
import dev.thoughtsky.app.editor.TitleLook
import dev.thoughtsky.app.domain.markdownTables
import dev.thoughtsky.app.domain.MarkdownTable
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.domain.backlinksOf
import dev.thoughtsky.app.ui.openWithUnlock
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import dev.thoughtsky.app.domain.NoteLink
import dev.thoughtsky.app.domain.noteLinks
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import dev.thoughtsky.app.domain.completeLink
import dev.thoughtsky.app.domain.mapCursor
import dev.thoughtsky.app.domain.resolveLink
import dev.thoughtsky.app.editor.brokenLinkRanges
import dev.thoughtsky.app.editor.dividersToDraw
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import android.os.SystemClock
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.thoughtsky.app.editor.EditHistory
import dev.thoughtsky.app.editor.applyBlock
import dev.thoughtsky.app.editor.applyStyle
import dev.thoughtsky.app.editor.EditorColors
import dev.thoughtsky.app.editor.MarkdownVisualTransformation
import dev.thoughtsky.app.editor.TASK
import dev.thoughtsky.app.editor.continueList
import dev.thoughtsky.app.editor.lineStartOf
import dev.thoughtsky.app.editor.moveDoneTaskToEnd
import dev.thoughtsky.app.editor.toggleTask
import dev.thoughtsky.app.ui.search.applySuggestion
import androidx.compose.runtime.rememberUpdatedState
import dev.thoughtsky.app.platform.Authenticator
import dev.thoughtsky.app.platform.LockSession
import dev.thoughtsky.app.ui.authenticateToUnlock
import androidx.compose.ui.platform.LocalContext
import dev.thoughtsky.app.platform.ExportResult
import dev.thoughtsky.app.domain.ExportFormat
import kotlinx.coroutines.launch
import dev.thoughtsky.app.domain.isUntouchedNewNote
import dev.thoughtsky.app.domain.TitleCheck
import dev.thoughtsky.app.domain.shownTitleProblem
import dev.thoughtsky.app.domain.titleProblem
import dev.thoughtsky.app.domain.newNoteText
import java.time.ZoneId
import dev.thoughtsky.app.ui.LocalSettings
import dev.thoughtsky.app.ui.theme.family
import androidx.compose.ui.text.TextRange
import dev.thoughtsky.app.ui.theme.NoiteColors
import dev.thoughtsky.app.ui.theme.ThoughtskyColors
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import dev.thoughtsky.app.data.AttachmentStore
import dev.thoughtsky.app.domain.attachmentMarkdown
import dev.thoughtsky.app.domain.cameraPhotoName
import dev.thoughtsky.app.editor.insertAttachmentLink
import dev.thoughtsky.app.editor.removeAttachmentLine
import dev.thoughtsky.app.platform.AttachmentPicker
import dev.thoughtsky.app.platform.AttachmentSource
import dev.thoughtsky.app.platform.FileOpener
import dev.thoughtsky.app.platform.PickResult
import dev.thoughtsky.app.ui.attachments.AttachmentImages
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.input.OffsetMapping
import dev.thoughtsky.app.domain.attachmentLines
import dev.thoughtsky.app.editor.AttachmentLayout
import dev.thoughtsky.app.editor.AttachmentTransformation
import dev.thoughtsky.app.ui.attachments.AttachmentEntry
import dev.thoughtsky.app.ui.attachments.AttachmentKind
import dev.thoughtsky.app.ui.attachments.AttachmentOverlay
import dev.thoughtsky.app.ui.attachments.attachmentBlockHeight

const val EDITOR_FIELD_TAG = "editor_field"

/**
 * Note editor in the chosen typography (Settings) with quiet markdown. Saves through [viewModel] 1 s after typing
 * stops, and right away when leaving (back) or when the app goes to the background (ON_STOP).
 * The formatting bar shows while the text is focused; closing the keyboard drops the focus.
 *
 * SPEC_DEVIATION: the design gates the bar on `WindowInsets.isImeVisible`; it is gated on focus.
 * Reason: the IME is not real in the Robolectric UI tests. Dropping the focus when the keyboard
 * closes keeps EDIT-02 AC 8 ("enquanto o teclado está aberto") on a device. That bridge is
 * tested with simulated IME insets (EditorScreenTest.toolbarHidesWhenKeyboardCloses).
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    focusOnOpen: Boolean,
    onBack: () -> Unit,
    lockSession: LockSession,
    authenticator: Authenticator,
    /** Whether the note of this file name is locked (in `.thoughtsky.json`). */
    isLocked: (fileName: String) -> Boolean,
    /** Pins or unpins the note, as in the list. */
    onTogglePin: (fileName: String) -> Unit,
    /** Locks or unlocks the note, as in the list (authentication is done here). */
    onToggleLock: (fileName: String) -> Unit,
    /** Sends the saved note to the trash and goes back to the list, which offers "Desfazer". */
    onTrash: (fileName: String) -> Unit,
    /** Archives the saved note and goes back to the list, which offers "Desfazer". */
    onArchive: (fileName: String) -> Unit,
    /** Unarchives the note; the editor stays open. */
    onUnarchive: (fileName: String) -> Unit,
    /** Saves a copy of [text] in [format] where the person chooses ("Salvar como"). */
    onExport: suspend (text: String, format: ExportFormat) -> ExportResult,
    /** Wall clock (ms) and time zone of the date a new note may start with ("Criar novas notas com"). */
    now: () -> Long = System::currentTimeMillis,
    zone: () -> ZoneId = ZoneId::systemDefault,
    /** The `anexos/` folder where "Anexar" copies the chosen files. */
    attachments: AttachmentStore,
    /** Gallery, document picker and camera of "Anexar". */
    attachmentPicker: AttachmentPicker,
    /** Opens an attachment in the system app for its type. */
    fileOpener: FileOpener,
    /** Type, size and bitmap of the attachments drawn in the text. */
    attachmentImages: AttachmentImages,
    /** Where the attachment files are copied. */
    io: CoroutineDispatcher = Dispatchers.IO,
    /**
     * Opens the note a link points at, on top of this one ([fileName]), or a new note titled [title]
     * when the link finds none (LINK-01 AC 5, 6). The current note is saved first.
     */
    onOpenLink: (fileName: String?, title: String) -> Unit = { _, _ -> },
    /** The heading lines folded in a note, and where a change of them is kept (DOBRA-01 AC 3). */
    foldsOf: (fileName: String) -> Set<String> = { emptySet() },
    /** "Salvar como modelo" (MOD-01): saves the text as a template; its name, or null when it failed. */
    onSaveAsTemplate: suspend (text: String) -> String? = { null },
    onFoldsChange: (fileName: String, folded: Set<String>) -> Unit = { _, _ -> },
) {
    val texts = rememberTexts()
    val colors = ThoughtskyTheme.colors
    val settings = LocalSettings.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val meta by viewModel.meta.collectAsStateWithLifecycle()
    var menuOpen by remember { mutableStateOf(false) }
    var infoOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val moveDoneTasks by rememberUpdatedState(settings.moveDoneTasks)
    val scope = rememberCoroutineScope()
    /** True while this is a locked note that the current session has not unlocked. */
    fun needsAuthentication() = viewModel.state.value.fileName?.let { isLocked(it) && !lockSession.isUnlocked(it) } ?: false
    // A locked note opened without authentication (e.g. a direct route) is never shown.
    val refused = remember { needsAuthentication() }
    var hidden by remember { mutableStateOf(refused) }
    // "Criar novas notas com" (GER-07): a new note starts with the chosen marker or date. While it
    // holds nothing else, the view model gets an empty text, so leaving it saves nothing (AC 4).
    val newNote = remember { viewModel.state.value.let { it.fileName == null && it.text.isEmpty() } }
    val newNoteStart = remember { settings.newNoteStart }
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        val opened = viewModel.state.value
        val start = if (newNote) newNoteText(newNoteStart, now(), zone()) else null
        // A new note with a text of its own (the title of a broken link) starts with the cursor at its end.
        val cursorAtEnd = opened.fileName == null
        mutableStateOf(
            when {
                start != null -> TextFieldValue(start.text, TextRange(start.cursor))
                cursorAtEnd -> TextFieldValue(opened.text, TextRange(opened.text.length))
                else -> TextFieldValue(opened.text)
            },
        )
    }
    // The title (TITULO-01, TITULO-02): checked only in a note edited in this opening (a new one counts as
    // edited); a missing title shows its warning with "Enquanto escrevo" or after a blocked exit.
    val openedText = remember { value.text }
    val openedWithoutFile = remember { viewModel.state.value.fileName == null }
    var titleWarned by rememberSaveable { mutableStateOf(false) }
    val edited = openedWithoutFile || value.text != openedText
    val keptText = if (newNote && isUntouchedNewNote(value.text, newNoteStart)) "" else value.text
    val titleTrouble = if (edited) titleProblem(keptText, notes.map { it.fileName } - setOfNotNull(state.fileName)) else null
    val shownTitleTrouble = shownTitleProblem(titleTrouble, edited, settings.titleCheck, titleWarned)
    var focused by remember { mutableStateOf(false) }
    // "Recolher seções" (DOBRA-01): the heading lines folded in this note, kept on the device.
    var folded by remember { mutableStateOf(viewModel.state.value.fileName?.let(foldsOf).orEmpty()) }
    fun setFolded(new: Set<String>) {
        folded = new
        viewModel.state.value.fileName?.let { onFoldsChange(it, new) }
    }
    val activeFolds = if (settings.foldHeadings) folded else emptySet()
    val hiddenRanges = remember(value.text, activeFolds) { foldedRanges(value.text, activeFolds) }
    fun hidden(offset: Int) = hiddenRanges.any { offset in it }
    // The cursor never stays in folded text: the section opens (AC 4).
    LaunchedEffect(value.selection, focused, hiddenRanges) {
        if (!focused || hiddenRanges.isEmpty()) return@LaunchedEffect
        val kept = unfoldedAround(value.text, folded, value.selection.min, value.selection.max)
        if (kept != folded) setFolded(kept)
    }
    // When the last tap landed on the title's line(s), with a body below: its uptime, else null.
    var titleTapAt by remember { mutableStateOf<Long?>(null) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    // The text [layout] was made from.
    var layoutText by remember { mutableStateOf("") }
    var panel by remember { mutableStateOf<EditorPanel?>(null) }
    // A new history per opening: undo starts empty every time the note is (re)opened.
    val history = remember { EditHistory() }
    var canUndo by remember { mutableStateOf(false) }
    var canRedo by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val gutterSp = with(LocalDensity.current) { INDICATOR_GUTTER.toSp() }
    // "Ocultar markdown": the symbols show only in the markup under the cursor, none while the
    // editor is not focused. Off, the selection does not matter, so the transformation is kept.
    val cursor = if (settings.hideMarkdown && focused) value.selection else null
    // Attachments (ANX-01..03): the lines that are only a link, with the kind of their file (loaded
    // off the main thread; until it is known the line is plain text). Each one reserves the height
    // of its block in the text, and the overlay draws the block there.
    val density = LocalDensity.current
    var fieldWidthPx by remember { mutableIntStateOf(0) }
    val attachmentLines = remember(value.text) { attachmentLines(value.text) }
    val attachmentKeys = attachmentLines.map { it.path to it.image }.distinct()
    val kinds by produceState(emptyMap<Pair<String, Boolean>, AttachmentKind>(), attachmentKeys) {
        this.value = attachmentKeys.associateWith { (path, image) -> attachmentImages.kind(attachments.file(path), image) }
    }
    // A folded attachment is no block: its line is hidden with the rest of the section.
    val attachmentEntries = attachmentLines.filterNot { hidden(it.start) }.mapNotNull { line ->
        kinds[line.path to line.image]?.let { line.start to AttachmentEntry(line, it) }
    }.toMap()
    // The markup of an attachment line, or of a table, shows while the cursor is on it ("Ocultar markdown" or not).
    val attachmentCursor = if (focused) value.selection else null
    // Tables (TAB-02): each one away from the cursor is drawn as a grid, in a block of its height.
    val tables = remember(value.text) { markdownTables(value.text) }
    val closedTables = tables.filter { table -> !hidden(table.start) }.filter { table ->
        attachmentCursor == null || attachmentCursor.max < table.start || attachmentCursor.min > table.end
    }
    val tableMeasurer = rememberTextMeasurer()
    val tableMetrics = rememberTableMetrics()
    val tableStyle = TextStyle(fontFamily = settings.font.family(), fontSize = (settings.fontSize * TABLE_TEXT_SCALE).sp, color = colors.text)
    val tableGeometries = remember(closedTables, fieldWidthPx, tableStyle, tableMetrics) {
        if (fieldWidthPx == 0) emptyMap() else closedTables.associate { table ->
            table.start to (table to measureTable(table, tableMeasurer, tableStyle, tableStyle.copy(fontWeight = FontWeight.Bold), fieldWidthPx.toFloat(), tableMetrics))
        }
    }
    val tableEnds = closedTables.associate { it.start to it.end }
    val blockHeights = if (fieldWidthPx == 0) emptyMap() else with(density) {
        val width = fieldWidthPx.toDp()
        attachmentEntries.mapValues { (_, entry) -> attachmentBlockHeight(entry.kind, width).value / fontScale } +
            tableGeometries.mapValues { (_, table) -> table.second.blockHeight.toSp().value }
    }
    val attachmentLayout = remember(value.text, blockHeights, attachmentCursor, tableEnds) {
        AttachmentLayout.of(value.text, blockHeights, attachmentCursor, tableEnds)
    }
    // The layout below was made with this one: offsets of the text go through its mapping.
    var layoutAttachments by remember { mutableStateOf(attachmentLayout) }
    // The title is larger, with a gap down to the body (TIT-01).
    val titleLook = TitleLook.of(settings.fontSize, settings.lineHeight)
    val transformation = remember(colors, gutterSp, titleLook, settings.hideMarkdown, cursor, blockHeights, attachmentCursor, tableEnds, hiddenRanges) {
        FoldTransformation(
            AttachmentTransformation(
                TitleIndentTransformation(MarkdownVisualTransformation(colors.toEditorColors(), settings.hideMarkdown, cursor), gutterSp, titleLook),
                blockHeights,
                attachmentCursor,
                tableEnds,
            ),
            hiddenRanges,
            colors.syntax,
        )
    }
    // Read by the tap handler, which outlives this composition.
    val currentClosedTables by rememberUpdatedState(closedTables)

    /** Whether [offset] is in a table drawn as a grid (its markdown hidden). */
    fun inGrid(offset: Int) = currentClosedTables.any { offset in it.start..it.end }

    /** The table whose grid is under [position] of the field, if any. */
    fun gridAt(position: Offset): MarkdownTable? {
        val textLayout = layout ?: return null
        val shown = textLayout.layoutInput.text.length
        return currentClosedTables.firstOrNull { table ->
            val line = layoutAttachments.lines.find { it.start == table.start } ?: return@firstOrNull false
            val offset = layoutAttachments.blockOffset(line)
            if (offset > shown) return@firstOrNull false
            val row = textLayout.getLineForOffset(offset)
            position.y in textLayout.getLineTop(row)..textLayout.getLineBottom(row)
        }
    }

    // A link hidden in a grid has no dashes (TAB-02 AC 7).
    val brokenLinks = remember(value.text, notes, tableEnds) {
        brokenLinkRanges(value.text) { resolveLink(it.target, notes) != null }.filterNot { range -> tableEnds.any { (start, end) -> range.first in start..end } }
    }

    // The cursor (TIT-04): as tall as the font where it is, blinking while the editor has the focus.
    val cursorMeasurer = rememberTextMeasurer()
    val fontResolver = LocalFontFamilyResolver.current
    val glyphs = remember(settings.font) { mutableMapOf<TextUnit, GlyphBox>() }
    fun glyph(size: TextUnit): GlyphBox = glyphs.getOrPut(size) {
        val style = TextStyle(fontFamily = settings.font.family(), fontSize = size)
        val measured = cursorMeasurer.measure("Hg", style)
        // The ink of an "x" (from the baseline up to the x-height), measured by Android in the same typeface.
        val ink = android.graphics.Rect()
        android.graphics.Paint().apply {
            typeface = fontResolver.resolve(settings.font.family()).value as? android.graphics.Typeface
            textSize = with(density) { size.toPx() }
        }.getTextBounds("x", 0, 1, ink)
        val xMiddle = if (ink.isEmpty) measured.firstBaseline / 2 else -ink.exactCenterY()
        GlyphBox(measured.firstBaseline, measured.size.height.toFloat(), xMiddle)
    }
    val cursorWidth = with(LocalDensity.current) { CURSOR_WIDTH.toPx() }
    val titleGapPx = with(LocalDensity.current) { titleLook.gap.toPx() }
    /**
     * The title's line without the gap down to the body (the icon's tap area), and the height (px, in the
     * field) of the middle of the title's lowercase letters, where the icon's middle goes (TIT-01 AC 4).
     */
    fun titleBoxes(textLayout: TextLayoutResult): Pair<Rect, Float> {
        val line = Rect(0f, textLayout.getLineTop(0), 0f, textLayout.getLineBottom(0) - titleGapPx)
        // The end of the title's first line; past the title's break the offset is already on the next line.
        val end = textLayout.getLineEnd(0, visibleEnd = true).let { if (it > 0 && textLayout.getLineForOffset(it) != 0) it - 1 else it }
        return line to textLayout.getLineBaseline(0) - glyph(fontSizeAt(textLayout, end)).xMiddle
    }
    /**
     * The cursor's rect in the current layout, or null. Typing changes the text before the field lays it
     * out again: until then the layout is the old text's (an offset there can fall on the next line), so
     * no cursor is drawn.
     */
    fun currentCursor(): Rect? {
        val textLayout = layout ?: return null
        if (!focused || !value.selection.collapsed || layoutText != value.text) return null
        return cursorRect(textLayout, layoutAttachments.mapping.originalToTransformed(value.selection.start), cursorWidth, ::glyph)
    }
    var cursorOn by remember { mutableStateOf(true) }
    LaunchedEffect(focused, value.selection, value.text) {
        cursorOn = true
        if (!focused) return@LaunchedEffect
        while (true) {
            delay(CURSOR_BLINK_MS)
            cursorOn = !cursorOn
        }
    }


    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    /** Saves first (the title may rename the file), then runs [action] on the note's file; a blank note has none. */
    fun withSavedNote(action: suspend (fileName: String) -> Unit) {
        scope.launch { viewModel.flush()?.let { action(it) } }
    }

    /**
     * Saves, then opens [fileName] on top of this note; a locked note asks for biometrics/PIN first,
     * as from the list (LINK-01 AC 8).
     */
    fun openNote(fileName: String, title: String) {
        scope.launch {
            viewModel.flush()
            openWithUnlock(fileName, isLocked(fileName), authenticator, lockSession, texts, { notify(texts.get(R.string.no_credential)) }) {
                onOpenLink(it, title)
            }
        }
    }

    /** Saves, then opens the note [link] points at; a link to this very note does nothing (LINK-01 AC 7). */
    fun openLink(link: NoteLink) {
        val target = resolveLink(link.target, notes)
        if (target != null && target.fileName == state.fileName) return
        if (target == null) {
            scope.launch {
                viewModel.flush()
                onOpenLink(null, link.target)
            }
        } else {
            openNote(target.fileName, link.target)
        }
    }

    /** The same rules as the list: unlocking asks for biometrics/PIN; without a credential, explains how to set one. */
    fun toggleLock() = withSavedNote { name ->
        if (meta.isLocked(name)) {
            if (authenticateToUnlock(authenticator, texts) { notify(texts.get(R.string.no_credential)) }) onToggleLock(name)
        } else if (authenticator.canAuthenticate()) {
            onToggleLock(name)
        } else {
            notify(texts.get(R.string.no_credential))
        }
    }

    /** Copies the editor's current text (a new note may have no file yet) and confirms with "Copiado". */
    fun copy(format: CopyFormat) {
        NoteOutput.copy(context, value.text, format, settings.keepTagsOnExport)
        notify(texts.get(R.string.copied))
    }

    /** Exports the editor's current text; cancelling says nothing. */
    fun export(format: ExportFormat) {
        val text = NoteOutput.exportedText(value.text, settings.keepTagsOnExport)
        scope.launch { NoteOutput.exportMessage(onExport(text, format), texts)?.let(::notify) }
    }

    /**
     * True when the title keeps the note open (TITULO-01 AC 1, TITULO-02 AC 2): then the warning
     * shows and the cursor goes to the end of the title's line, with the keyboard.
     */
    fun titleBlocksLeaving(): Boolean {
        if (titleTrouble == null) return false
        titleWarned = true
        val titleEnd = value.text.indexOf('\n').let { if (it < 0) value.text.length else it }
        value = value.copy(selection = TextRange(titleEnd))
        focusRequester.requestFocus()
        keyboard?.show()
        return true
    }

    /** Saves, then runs [action] on the note's file and leaves; a note without a file just leaves. */
    fun saveAndLeaveWith(action: (fileName: String) -> Unit) {
        scope.launch {
            val name = viewModel.flush()
            lockSession.left()
            if (name != null) action(name) else onBack()
        }
    }

    /** "Arquivar" leaves for the list (with "Desfazer"); "Desarquivar" keeps the note open. */
    fun toggleArchive() {
        val name = state.fileName
        if (name != null && meta.isArchived(name)) withSavedNote { onUnarchive(it) } else if (!titleBlocksLeaving()) saveAndLeaveWith(onArchive)
    }

    fun show(new: TextFieldValue) {
        val changed = new.text != value.text
        value = new
        canUndo = history.canUndo
        canRedo = history.canRedo
        if (changed) viewModel.onTextChange(if (newNote && isUntouchedNewNote(new.text, newNoteStart)) "" else new.text)
    }

    /** Applies [new] as an edit; [action] marks a bar or panel action, which is its own undo step. */
    fun update(new: TextFieldValue, action: Boolean = false) {
        history.record(value, new, action)
        show(new)
    }

    /**
     * "Anexar" → [source]: copies the chosen file into `anexos/` and puts its link on a line of its own,
     * as one undo step. Cancelling changes nothing; a failed copy changes nothing and says so.
     */
    fun attach(source: AttachmentSource) {
        panel = null
        scope.launch {
            when (val picked = attachmentPicker.pick(source)) {
                PickResult.Cancelled -> Unit
                PickResult.NoApp -> notify(if (source == AttachmentSource.CAMERA) texts.get(R.string.no_camera) else texts.get(R.string.attach_failed))
                is PickResult.Picked -> try {
                    val name = picked.displayName ?: cameraPhotoName(now(), zone())
                    val path = withContext(io) { attachments.copyIn(name, picked.open) }
                    update(insertAttachmentLink(value, attachmentMarkdown(path.substringAfter('/'))), action = true)
                    viewModel.saveNow()
                } catch (e: IOException) {
                    notify(texts.get(R.string.attach_failed))
                } finally {
                    picked.cleanup()
                }
            }
        }
    }

    fun undo() {
        history.undo(value)?.let(::show)
    }

    fun redo() {
        history.redo(value)?.let(::show)
    }

    /** Leaving a note locks every locked note again (now or after the chosen time). */
    fun exit() {
        viewModel.saveNow()
        lockSession.left()
        onBack()
    }

    /** Back and ←: leaves, unless the title keeps the note open (TITULO-01, TITULO-02). */
    fun leave() {
        if (!titleBlocksLeaving()) exit()
    }
    // Text the file got from outside (links rewritten by a rename, LINK-03): shown with the cursor
    // kept in place, and undo starts over so it cannot bring the old links back.
    LaunchedEffect(state.external) {
        val external = state.external ?: return@LaunchedEffect
        if (external.text == value.text) return@LaunchedEffect
        val old = value.text
        val selection = TextRange(
            mapCursor(old, external.text, value.selection.start),
            mapCursor(old, external.text, value.selection.end),
        )
        value = TextFieldValue(external.text, selection)
        history.clear()
        canUndo = false
        canRedo = false
    }
    BackHandler(onBack = ::leave)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.saveNow() }
    LaunchedEffect(Unit) { if (refused) exit() }
    // Back from the background (which locked everything): a locked note asks again before showing.
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        // Coming back from the PIN screen of a prompt still open is not a new opening.
        if (refused || lockSession.isAuthenticating) return@LifecycleEventEffect
        // The app's lock screen covers the note and asks instead: unlocking the app opens the note too (APP-LOCK-01).
        if (lockSession.appNeedsUnlock() || !needsAuthentication()) return@LifecycleEventEffect
        hidden = true
        scope.launch {
            val name = viewModel.state.value.fileName
            if (name != null && authenticator.canAuthenticate() && authenticator.authenticate(texts.get(R.string.unlock_prompt_title))) {
                lockSession.unlock(name)
                hidden = false
            } else {
                exit()
            }
        }
    }
    if (hidden) {
        Box(Modifier.fillMaxSize().background(colors.background))
        return
    }
    LaunchedEffect(state.saveFailed) {
        if (state.saveFailed) snackbarHostState.showSnackbar(texts.get(R.string.save_failed))
    }
    LaunchedEffect(Unit) {
        if (focusOnOpen) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    val imeVisible = WindowInsets.isImeVisible
    var imeWasVisible by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            imeWasVisible = true
        } else if (imeWasVisible) {
            imeWasVisible = false
            focusManager.clearFocus()
        }
    }
    // The screen follows the cursor while typing: after each change of the text, the cursor or the
    // keyboard, the line under the cursor (and a line below it) is scrolled above the keyboard.
    // Not while a range is selected: dragging a selection handle would scroll the text away from the
    // finger (SELTXT-01).
    val cursorView = remember { BringIntoViewRequester() }
    LaunchedEffect(layout, value.selection, focused, imeVisible) {
        val textLayout = layout ?: return@LaunchedEffect
        if (!focused || !value.selection.collapsed) return@LaunchedEffect
        val offset = layoutAttachments.mapping.originalToTransformed(value.selection.end)
        val rect = textLayout.getCursorRect(offset.coerceIn(0, textLayout.layoutInput.text.length))
        cursorView.bringIntoView(rect.copy(bottom = rect.bottom + rect.height))
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            EditorTopBar(onBack = ::leave, onInfo = { infoOpen = true }, onMore = { menuOpen = true }) {
                val name = state.fileName
                EditorMenu(
                    expanded = menuOpen,
                    pinned = name != null && meta.isPinned(name),
                    archived = name != null && meta.isArchived(name),
                    locked = name != null && meta.isLocked(name),
                    onDismiss = { menuOpen = false },
                    onShare = { NoteOutput.share(context, value.text) },
                    onCopy = ::copy,
                    onExport = ::export,
                    onSaveAsTemplate = {
                        scope.launch {
                            val name = onSaveAsTemplate(value.text)
                            notify(if (name != null) texts.get(R.string.template_saved, name) else texts.get(R.string.template_save_failed))
                        }
                    },
                    onTogglePin = { withSavedNote { onTogglePin(it) } },
                    onToggleArchive = ::toggleArchive,
                    onToggleLock = ::toggleLock,
                    onTrash = { saveAndLeaveWith(onTrash) },
                )
            }
        },
        bottomBar = {
            if (focused) Column(Modifier.navigationBarsPadding().imePadding()) {
                if (panel == EditorPanel.BLOCKS) {
                    BlockPanel { block ->
                        update(applyBlock(value, block), action = true)
                        panel = null
                    }
                }
                if (panel == EditorPanel.STYLES) {
                    StylePanel { style ->
                        update(applyStyle(value, style), action = true)
                        panel = null
                    }
                }
                if (panel == EditorPanel.ATTACH) AttachPanel(::attach)
                val suggestions = if (settings.autocompleteTags) editorTagSuggestions(value, notes, state.fileName, meta) else null
                if (suggestions != null) {
                    TagSuggestionsBar(suggestions.options) { option ->
                        update(applySuggestion(value, suggestions, option), action = true)
                    }
                }
                // Links (LINK-02) do not depend on "Autocompletar tags".
                val links = editorLinkSuggestions(value, notes, state.fileName)
                if (links != null) {
                    LinkSuggestionsBar(links.options) { name ->
                        val edit = completeLink(value.text, links, name)
                        update(TextFieldValue(edit.text, TextRange(edit.cursor)), action = true)
                    }
                }
                EditorToolbar(
                    canUndo = canUndo,
                    canRedo = canRedo,
                    onUndo = ::undo,
                    onRedo = ::redo,
                    onAttach = { panel = if (panel == EditorPanel.ATTACH) null else EditorPanel.ATTACH },
                    onBlocks = { panel = if (panel == EditorPanel.BLOCKS) null else EditorPanel.BLOCKS },
                    onStyles = { panel = if (panel == EditorPanel.STYLES) null else EditorPanel.STYLES },
                )
            }
        },
    ) { padding ->
        if (infoOpen) {
            val name = state.fileName
            val createdAt by produceState<Long?>(null, name) { this.value = name?.let { viewModel.createdAt(it) } }
            NoteInfoSheet(
                text = value.text,
                fileName = name,
                createdAt = createdAt,
                modifiedAt = notes.find { it.fileName == name }?.modifiedAt,
                onDismiss = { infoOpen = false },
                // The notes outside the trash that link to this one (LINK-04).
                citedBy = name?.let { backlinksOf(Note(it, value.text, 0), notes) }.orEmpty(),
                onOpenNote = { file ->
                    infoOpen = false
                    openNote(file, notes.find { it.fileName == file }?.title.orEmpty())
                },
            )
        }
        BoxWithConstraints(
            Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .fillMaxSize(),
        ) {
        // The field fills the screen at least: a tap below the text writes in the body (TIT-03).
        val minFieldHeight = maxHeight - EDITOR_VERTICAL_PADDING * 2
        // A font taller than the title's line height (1.0) puts the title's text below the middle of its
        // line. The note goes up by that much, so the title's text is centered on the icon where the icon
        // always was: the icon stays put on the screen (TIT-01 AC 4). At most the top padding, never cut.
        val titleShift = layout?.let { titleBoxes(it) }?.let { (line, middle) -> middle - line.center.y } ?: 0f
        Column(
            Modifier
                .fillMaxSize()
                // Pulling the note down with the finger (back towards its start) hides the keyboard
                // (ROLTEC-01). Watched, not consumed: the scroll and the field still get the gesture.
                // A drag after a long press selects text, so it does not count.
                .pointerInput(keyboard) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        while (true) {
                            val change = awaitPointerEvent(PointerEventPass.Initial).changes
                                .firstOrNull { it.id == down.id }?.takeIf { it.pressed } ?: break
                            val pull = pullDown(
                                change.position - down.position, change.uptimeMillis - down.uptimeMillis,
                                viewConfiguration.touchSlop, viewConfiguration.longPressTimeoutMillis,
                            ) ?: continue
                            if (pull && focused) keyboard?.hide()
                            break
                        }
                    }
                }
                .verticalScroll(rememberScrollState())
                // The left margin is the column of the fold arrows (DOBRA-01).
                .padding(end = settings.margin.dp, top = EDITOR_VERTICAL_PADDING, bottom = EDITOR_VERTICAL_PADDING),
        ) {
            Row(Modifier.fillMaxWidth().offset { IntOffset(0, -titleShift.roundToInt()) }) {
            FoldGutter(
                width = settings.margin.dp,
                layout = layout,
                mapping = layoutAttachments.mapping,
                headings = if (settings.foldHeadings) foldHeadings(layoutText) else emptyList(),
                folded = activeFolds,
                hidden = foldedRanges(layoutText, activeFolds),
                color = colors.syntax,
                describe = { line, isFolded -> texts.get(if (isFolded) R.string.unfold_heading else R.string.fold_heading, line) },
                onToggle = { heading ->
                    if (heading.line in folded) {
                        setFolded(folded - heading.line)
                    } else {
                        // Folding with the cursor inside: it goes to the end of the heading line, which stays shown.
                        val sel = value.selection
                        if (sel.max > heading.end && sel.min <= heading.sectionEnd) show(value.copy(selection = TextRange(heading.end)))
                        setFolded(folded + heading.line)
                    }
                },
            )
            // "Mostrar números das linhas" (LIN-01): one number per line, left of the text.
            if (settings.lineNumbers) {
                // The text the layout was made from: while typing, the new text comes before its layout.
                LineNumbers(
                    text = layoutText,
                    layout = layout,
                    mapping = layoutAttachments.mapping,
                    hidden = foldedRanges(layoutText, activeFolds),
                    fontSize = (settings.fontSize * LINE_NUMBER_SCALE).sp,
                    color = colors.syntax,
                )
            }
            Box(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth()) {
                    BasicTextField(
                        value = value,
                        onValueChange = { new ->
                            val placed = placeOnTitle(value, new, titleTapAt)
                            update(continueList(value, if (settings.autoPairs) autoPair(value, placed) else placed))
                        },
                        textStyle = TextStyle(
                            fontFamily = settings.font.family(),
                            fontSize = settings.fontSize.sp,
                            lineHeight = (settings.fontSize * settings.lineHeight).sp,
                            color = colors.text,
                            // An empty note has no paragraph to indent: keep the cursor clear of the icon.
                            textIndent = if (value.text.isEmpty()) TextIndent(firstLine = gutterSp) else null,
                        ).let { style ->
                            // An empty note is drawn as its title will be, so the icon does not move on the first letter (TIT-01 AC 4).
                            if (value.text.isNotEmpty()) style else style.copy(
                                fontSize = titleLook.fontSize,
                                lineHeight = titleLook.lineHeight,
                                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Top, LineHeightStyle.Trim.None),
                            )
                        },
                        // The cursor is drawn below as tall as the font, not the line (TIT-04).
                        cursorBrush = SolidColor(Color.Transparent),
                        visualTransformation = transformation,
                        onTextLayout = {
                            layout = it
                            layoutAttachments = attachmentLayout
                            layoutText = value.text
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = minFieldHeight)
                            .onSizeChanged { fieldWidthPx = it.width }
                            .focusRequester(focusRequester)
                            .bringIntoViewRequester(cursorView)
                            // Dividers (`---`) are drawn as a thin line across the text (their dashes are invisible).
                            .drawWithContent {
                                drawContent()
                                // Read while drawing: the layout of this frame, not the one of the last composition.
                                val rect = currentCursor() ?: return@drawWithContent
                                if (cursorOn) drawRect(colors.accent, rect.topLeft, rect.size)
                            }
                            .drawBehind {
                                val textLayout = layout ?: return@drawBehind
                                // "Enquanto escrevo" (TITULO-01 AC 5): an empty title line shows "Título" in gray.
                                if (settings.titleCheck == TitleCheck.WHILE_TYPING && value.text.substringBefore('\n').isEmpty()) {
                                    val hint = cursorMeasurer.measure(
                                        texts.get(R.string.title_placeholder),
                                        TextStyle(fontFamily = settings.font.family(), fontSize = titleLook.fontSize, color = colors.syntax),
                                    )
                                    val left = textLayout.getCursorRect(layoutAttachments.mapping.originalToTransformed(0)).left
                                    drawText(hint, topLeft = Offset(left, textLayout.getLineBaseline(0) - hint.firstBaseline))
                                }
                                val shown = textLayout.layoutInput.text.length
                                val mapping = layoutAttachments.mapping
                                dividersToDraw(value.text, cursor).map(mapping::originalToTransformed).filter { it <= shown }.forEach { start ->
                                    val line = textLayout.getLineForOffset(start)
                                    val y = (textLayout.getLineTop(line) + textLayout.getLineBottom(line)) / 2
                                    drawLine(colors.syntax, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                                }
                                // A link whose target finds no note is underlined with dashes (LINK-01 AC 4).
                                val dashes = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))
                                brokenLinks.forEach { range ->
                                    linkUnderlines(textLayout, range, mapping).forEach { (from, to) ->
                                        drawLine(colors.link, from, to, strokeWidth = 1.dp.toPx(), pathEffect = dashes)
                                    }
                                }
                            }
                            .onFocusChanged {
                                focused = it.isFocused
                                if (!it.isFocused) panel = null
                            }
                            .pointerInput(Unit) {
                                val slop = 12.dp.toPx()
                                awaitEachGesture {
                                    val down = awaitFirstDown(pass = PointerEventPass.Initial)
                                    titleTapAt = SystemClock.uptimeMillis().takeIf { isOnTitle(down.position, value.text, layout) }
                                    val line = taskLineAt(down.position, value.text, layout, layoutAttachments.mapping, slop)
                                    // A quick tap below the text goes to the body: to its end, or to a new line
                                    // under a note that has only its title (TIT-03). A quick tap on a grid puts
                                    // the cursor at the end of its table, which shows the markdown (TAB-02 AC 4):
                                    // the hidden text is too small to aim at.
                                    val below = line == null && isBelowText(down.position, layout)
                                    val grid = if (line == null && !below) gridAt(down.position) else null
                                    if (below || grid != null) {
                                        val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                            waitForUpOrCancellation(PointerEventPass.Initial)
                                        } ?: return@awaitEachGesture
                                        if ((up.position - down.position).getDistance() > viewConfiguration.touchSlop) return@awaitEachGesture
                                        up.consume()
                                        if (grid != null) update(value.copy(selection = TextRange(grid.end))) else update(toBody(value), action = true)
                                        focusRequester.requestFocus()
                                        keyboard?.show()
                                        return@awaitEachGesture
                                    }
                                    if (line == null) {
                                        // A quick tap on a link opens it without moving the cursor; a long
                                        // press or a drag is left to the field (select, scroll).
                                        val link = linkUnderTap(down.position, value.text, layout, layoutAttachments.mapping)
                                            ?.takeUnless { inGrid(it.start) } ?: return@awaitEachGesture
                                        val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                            waitForUpOrCancellation(PointerEventPass.Initial)
                                        } ?: return@awaitEachGesture
                                        if ((up.position - down.position).getDistance() > viewConfiguration.touchSlop) return@awaitEachGesture
                                        up.consume()
                                        openLink(link)
                                        return@awaitEachGesture
                                    }
                                    down.consume()
                                    val up = waitForUpOrCancellation(PointerEventPass.Initial) ?: return@awaitEachGesture
                                    up.consume()
                                    val toggled = toggleTask(value, line)
                                    // "Mover tarefas concluídas para o fim": only a task just checked moves.
                                    val moved = if (moveDoneTasks) toggled.copy(text = moveDoneTaskToEnd(toggled.text, line)) else toggled
                                    update(moved, action = true)
                                }
                            }
                            // Accessibility and tests read the note's real text, not the drawn one
                            // (the title's line break is drawn as a zero-width character).
                            .semantics {
                                editableText = AnnotatedString(value.text)
                                textCursor = currentCursor()
                                shownBrokenLinks = brokenLinks
                                // Each link can be opened without aiming at it (TalkBack's actions menu).
                                customActions = noteLinks(value.text).map { link ->
                                    val shownText = value.text.substring(link.shownStart, link.shownEnd)
                                    CustomAccessibilityAction(texts.get(R.string.open_link, shownText)) { openLink(link); true }
                                }
                            }
                            .testTag(EDITOR_FIELD_TAG),
                    )
                }
                val textLayout = layout
                if (textLayout != null) {
                    val (titleLine, titleMiddle) = titleBoxes(textLayout)
                    TitleIndicator(titleLine, titleMiddle, settings.titleIcon.style(), onClick = { panel = EditorPanel.BLOCKS })
                    if (shownTitleTrouble != null && layoutText == value.text) {
                        val mapping = layoutAttachments.mapping
                        val titleEnd = value.text.indexOf('\n').let { if (it < 0) value.text.length else it }
                        val lastTitleLine = textLayout.getLineForOffset(mapping.originalToTransformed(titleEnd))
                        TitleWarning(
                            message = stringResource(shownTitleTrouble.message()),
                            x = textLayout.getCursorRect(mapping.originalToTransformed(0)).left,
                            y = textLayout.getLineBaseline(lastTitleLine) + titleGapPx / 2,
                        )
                    }
                    TableOverlay(
                        layout = textLayout,
                        blocks = layoutAttachments,
                        tables = tableGeometries,
                        border = colors.syntax,
                        headerBackground = colors.syntax.copy(alpha = 0.12f),
                    )
                    AttachmentOverlay(
                        layout = textLayout,
                        blocks = layoutAttachments,
                        entries = attachmentEntries,
                        bitmap = { entry, width -> attachmentImages.bitmap(attachments.file(entry.line.path), width) },
                        onOpen = { entry ->
                            if (!fileOpener.open(attachments.file(entry.line.path))) notify(texts.get(R.string.no_app_to_open))
                        },
                        // "Remover da nota" deletes the link's line as one undo step; the file stays in anexos/.
                        onRemove = { entry -> update(removeAttachmentLine(value, entry.line), action = true) },
                    )
                }
            }
            }
        }
        }
    }
}

/**
 * Whether a finger [moved] by this much [elapsedMs] after touching down pulls the note down
 * (ROLTEC-01): true once it went down past [slop] before a long press, false once it went up,
 * sideways or past the long press (a drag that selects text), null while it has not moved enough.
 */
internal fun pullDown(moved: Offset, elapsedMs: Long, slop: Float, longPressMs: Long): Boolean? = when {
    elapsedMs >= longPressMs -> false
    moved.getDistance() <= slop -> null
    else -> moved.y > abs(moved.x)
}

private val EDITOR_VERTICAL_PADDING = 6.dp
private val CURSOR_WIDTH = 2.dp
private const val CURSOR_BLINK_MS = 500L

/** Where the editor draws its cursor, in the field (TIT-04); null when it draws none. */
val TextCursorRect = SemanticsPropertyKey<Rect?>("TextCursorRect")
private var SemanticsPropertyReceiver.textCursor by TextCursorRect

/** True when [position] is below the last line of the text in [layout]. */
private fun isBelowText(position: Offset, layout: TextLayoutResult?): Boolean =
    layout != null && position.y > layout.getLineBottom(layout.lineCount - 1)

/**
 * The cursor at the end of [value]'s text, in the body (TIT-03): a text with no line break (only
 * the title, or nothing) gets one, so the cursor goes to the first line of the body.
 */
internal fun toBody(value: TextFieldValue): TextFieldValue {
    val text = if ('\n' in value.text) value.text else value.text + "\n"
    return TextFieldValue(text, TextRange(text.length))
}

/** True when [position] is on a line of the title (the first line of the text) and a body follows it. */
private fun isOnTitle(position: Offset, text: String, layout: TextLayoutResult?): Boolean {
    val newline = text.indexOf('\n')
    if (layout == null || newline < 0) return false
    return layout.getLineForVerticalPosition(position.y) <= layout.getLineForOffset(newline)
}

/**
 * The title's line break is drawn as a zero-width character (see [TITLE_BREAK]), so a tap on the
 * title line past its text (or on an empty title) places the cursor after it, at the start of the
 * body. Right after a tap on the title, a cursor placed there goes to the end of the title instead
 * (TIT-02).
 */
internal fun placeOnTitle(old: TextFieldValue, new: TextFieldValue, tapAt: Long?): TextFieldValue {
    val recentTap = tapAt != null && SystemClock.uptimeMillis() - tapAt < TITLE_TAP_WINDOW_MS
    val newline = new.text.indexOf('\n')
    val cursorAtBody = newline >= 0 && new.text == old.text && new.selection == TextRange(newline + 1)
    return if (recentTap && cursorAtBody) new.copy(selection = TextRange(newline)) else new
}

private const val TITLE_TAP_WINDOW_MS = 1000L

/**
 * Index of the task line whose box is at [position], or null when the tap is elsewhere. [mapping]
 * goes from the offsets of [text] to the ones of [layout] (attachment blocks insert characters).
 */
private fun taskLineAt(position: Offset, text: String, layout: TextLayoutResult?, mapping: OffsetMapping, slop: Float): Int? {
    if (layout == null || text.isEmpty()) return null
    // By the visual line under the tap (not getOffsetForPosition, which can land on another line
    // next to the near zero-width hidden characters of the task markers).
    val shownStart = layout.getLineStart(layout.getLineForVerticalPosition(position.y))
    val start = lineStartOf(text, mapping.transformedToOriginal(shownStart).coerceIn(0, text.length))
    if (TASK.matchAt(text, start) == null) return null
    val box = layout.getBoundingBox(mapping.originalToTransformed(start + 2).coerceAtMost(layout.layoutInput.text.length - 1))
    val hit = position.x <= box.right + slop && position.y in box.top..box.bottom
    return if (hit) text.substring(0, start).count { it == '\n' } else null
}

internal fun ThoughtskyColors.toEditorColors() = EditorColors(
    text = text,
    secondary = secondary,
    syntax = syntax,
    accent = accent,
    tagBackground = accent.copy(alpha = if (this == NoiteColors) 0.12f else 0.08f),
    link = link,
)

/** Shown parts of the links whose target finds no note, for tests and accessibility tools. */
val BrokenLinkRanges = SemanticsPropertyKey<List<IntRange>>("BrokenLinkRanges")
private var SemanticsPropertyReceiver.shownBrokenLinks by BrokenLinkRanges

/**
 * Segments (start, end) under the characters of [range] of the note's text, one per visual line,
 * just below the baseline. [mapping] goes from the note's offsets to the ones of [layout].
 */
private fun linkUnderlines(layout: TextLayoutResult, range: IntRange, mapping: OffsetMapping): List<Pair<Offset, Offset>> {
    val shown = layout.layoutInput.text.length
    val boxes = range.map(mapping::originalToTransformed).filter { it < shown }.map { it to layout.getBoundingBox(it) }
    return boxes.groupBy { (offset, _) -> layout.getLineForOffset(offset) }.map { (line, inLine) ->
        val y = layout.getLineBaseline(line) + 2f
        Offset(inLine.minOf { it.second.left }, y) to Offset(inLine.maxOf { it.second.right }, y)
    }
}
