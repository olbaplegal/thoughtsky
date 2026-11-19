package dev.thouthsky.app.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.thouthsky.app.editor.EditorColors
import dev.thouthsky.app.editor.MarkdownVisualTransformation
import dev.thouthsky.app.editor.TASK
import dev.thouthsky.app.editor.continueList
import dev.thouthsky.app.editor.cycleHeading
import dev.thouthsky.app.editor.insertBullet
import dev.thouthsky.app.editor.insertTag
import dev.thouthsky.app.editor.insertTask
import dev.thouthsky.app.editor.lineStartOf
import dev.thouthsky.app.editor.toggleBold
import dev.thouthsky.app.editor.toggleItalic
import dev.thouthsky.app.editor.toggleTask
import dev.thouthsky.app.platform.Authenticator
import dev.thouthsky.app.platform.LockSession
import dev.thouthsky.app.ui.notes.UNLOCK_PROMPT_TITLE
import kotlinx.coroutines.launch
import dev.thouthsky.app.ui.theme.LiterataFamily
import dev.thouthsky.app.ui.theme.NoiteColors
import dev.thouthsky.app.ui.theme.ThouthskyColors
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val EDITOR_FIELD_TAG = "editor_field"
const val FORMAT_TOOLBAR_TAG = "format_toolbar"
const val SAVE_FAILED_MESSAGE = "Não foi possível salvar. Tentaremos de novo."

/**
 * Note editor in Literata with quiet markdown. Saves through [viewModel] 1 s after typing
 * stops, and right away when leaving (back) or when the app goes to the background (ON_STOP).
 * The formatting bar shows while the text is focused; closing the keyboard drops the focus.
 *
 * SPEC_DEVIATION: the design gates the bar on `WindowInsets.isImeVisible`; it is gated on focus.
 * Reason: the IME is not real in the Robolectric UI tests. Dropping the focus when the keyboard
 * closes keeps EDIT-02 AC 8 ("enquanto o teclado está aberto") on a device. That bridge is
 * tested with simulated IME insets (EditorScreenTest.toolbarHidesWhenKeyboardCloses).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    focusOnOpen: Boolean,
    onBack: () -> Unit,
    lockSession: LockSession,
    authenticator: Authenticator,
    /** Whether the note of this file name is locked (in `.thouthsky.json`). */
    isLocked: (fileName: String) -> Boolean,
) {
    val colors = ThouthskyTheme.colors
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    /** True while this is a locked note that the current session has not unlocked. */
    fun needsAuthentication() = viewModel.state.value.fileName?.let { isLocked(it) && !lockSession.isUnlocked(it) } ?: false
    // A locked note opened without authentication (e.g. a direct route) is never shown.
    val refused = remember { needsAuthentication() }
    var hidden by remember { mutableStateOf(refused) }
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(viewModel.state.value.text))
    }
    var focused by remember { mutableStateOf(false) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var blocksOpen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val transformation = remember(colors) { MarkdownVisualTransformation(colors.toEditorColors()) }

    /** (i) and ⋮ are visual only in this round. */
    fun comingSoon() {
        scope.launch { snackbarHostState.showSnackbar(COMING_SOON_MESSAGE) }
    }

    fun update(new: TextFieldValue) {
        val changed = new.text != value.text
        value = new
        if (changed) viewModel.onTextChange(new.text)
    }

    /** Leaving a note locks every locked note again. */
    fun leave() {
        viewModel.saveNow()
        lockSession.lockAll()
        onBack()
    }
    BackHandler(onBack = ::leave)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.saveNow() }
    LaunchedEffect(Unit) { if (refused) leave() }
    // Back from the background (which locked everything): a locked note asks again before showing.
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (refused || !needsAuthentication()) return@LifecycleEventEffect
        hidden = true
        scope.launch {
            val name = viewModel.state.value.fileName
            if (name != null && authenticator.canAuthenticate() && authenticator.authenticate(UNLOCK_PROMPT_TITLE)) {
                lockSession.unlock(name)
                hidden = false
            } else {
                leave()
            }
        }
    }
    if (hidden) {
        Box(Modifier.fillMaxSize().background(colors.background))
        return
    }
    LaunchedEffect(state.saveFailed) {
        if (state.saveFailed) snackbarHostState.showSnackbar(SAVE_FAILED_MESSAGE)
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

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            EditorTopBar(onBack = ::leave, onInfo = ::comingSoon, onMore = ::comingSoon)
        },
        bottomBar = {
            if (focused) {
                FormatToolbar(
                    onAction = { action -> update(action(value)) },
                    modifier = Modifier.navigationBarsPadding().imePadding(),
                )
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 26.dp, top = 6.dp, bottom = 6.dp),
        ) {
            Box {
                Row(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.width(INDICATOR_GUTTER))
                    BasicTextField(
                        value = value,
                        onValueChange = { new -> update(continueList(value, new)) },
                        textStyle = TextStyle(fontFamily = LiterataFamily, fontSize = 17.sp, lineHeight = 28.sp, color = colors.text),
                        cursorBrush = SolidColor(colors.accent),
                        visualTransformation = transformation,
                        onTextLayout = { layout = it },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .onFocusChanged { focused = it.isFocused }
                            .pointerInput(Unit) {
                                val slop = 12.dp.toPx()
                                awaitEachGesture {
                                    val down = awaitFirstDown(pass = PointerEventPass.Initial)
                                    val line = taskLineAt(down.position, value.text, layout, slop) ?: return@awaitEachGesture
                                    down.consume()
                                    val up = waitForUpOrCancellation(PointerEventPass.Initial) ?: return@awaitEachGesture
                                    up.consume()
                                    update(toggleTask(value, line))
                                }
                            }
                            .testTag(EDITOR_FIELD_TAG),
                    )
                }
                val textLayout = layout
                if (focused && textLayout != null) {
                    LineIndicator(value.text, value.selection.start, textLayout, onClick = { blocksOpen = true })
                }
            }
        }
    }
}

/** Index of the task line whose box is at [position], or null when the tap is elsewhere. */
private fun taskLineAt(position: Offset, text: String, layout: TextLayoutResult?, slop: Float): Int? {
    if (layout == null || text.isEmpty()) return null
    val start = lineStartOf(text, layout.getOffsetForPosition(position))
    if (TASK.matchAt(text, start) == null) return null
    val box = layout.getBoundingBox(start + 2)
    val hit = position.x <= box.right + slop && position.y in box.top..box.bottom
    return if (hit) text.substring(0, start).count { it == '\n' } else null
}

private fun ThouthskyColors.toEditorColors() = EditorColors(
    text = text,
    secondary = secondary,
    syntax = syntax,
    accent = accent,
    tagBackground = accent.copy(alpha = if (this == NoiteColors) 0.12f else 0.08f),
)

/** Pill bar above the keyboard: Título, Negrito, Itálico, Lista, Tarefa and Tag. */
@Composable
private fun FormatToolbar(onAction: ((TextFieldValue) -> TextFieldValue) -> Unit, modifier: Modifier = Modifier) {
    val colors = ThouthskyTheme.colors
    val icon = colors.secondary
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .height(52.dp)
            .background(colors.surface, RoundedCornerShape(26.dp))
            .border(1.dp, colors.divider, RoundedCornerShape(26.dp))
            .padding(horizontal = 6.dp)
            .testTag(FORMAT_TOOLBAR_TAG),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextToolButton("Título", "H", FontWeight.Bold, FontStyle.Normal, icon) { onAction(::cycleHeading) }
        TextToolButton("Negrito", "B", FontWeight.Bold, FontStyle.Normal, icon) { onAction(::toggleBold) }
        TextToolButton("Itálico", "I", FontWeight.Normal, FontStyle.Italic, icon) { onAction(::toggleItalic) }
        IconToolButton("Lista", ThouthskyIcons.Bullets, icon) { onAction(::insertBullet) }
        IconToolButton("Tarefa", ThouthskyIcons.Task, icon) { onAction(::insertTask) }
        IconToolButton("Tag", ThouthskyIcons.Hash, colors.accent) { onAction(::insertTag) }
    }
}

@Composable
private fun IconToolButton(description: String, image: ImageVector, tint: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(image, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun TextToolButton(
    description: String,
    label: String,
    weight: FontWeight,
    style: FontStyle,
    tint: Color,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp).semantics { contentDescription = description }) {
        Text(
            label,
            color = tint,
            fontSize = 17.sp,
            fontWeight = weight,
            fontStyle = style,
            fontFamily = if (style == FontStyle.Italic) LiterataFamily else null,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}
