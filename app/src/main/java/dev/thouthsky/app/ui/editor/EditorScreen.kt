package dev.thouthsky.app.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.thouthsky.app.ui.notes.CircleIconButton
import dev.thouthsky.app.ui.theme.LiterataFamily
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val EDITOR_FIELD_TAG = "editor_field"
const val SAVE_FAILED_MESSAGE = "Não foi possível salvar. Tentaremos de novo."

/**
 * Note editor in Literata. Saves through [viewModel] 1 s after typing stops, and right away
 * when leaving (back) or when the app goes to the background (ON_STOP).
 */
@Composable
fun EditorScreen(viewModel: EditorViewModel, focusOnOpen: Boolean, onBack: () -> Unit) {
    val colors = ThouthskyTheme.colors
    val state by viewModel.state.collectAsStateWithLifecycle()
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(viewModel.state.value.text))
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    fun leave() {
        viewModel.saveNow()
        onBack()
    }
    BackHandler(onBack = ::leave)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.saveNow() }
    LaunchedEffect(state.saveFailed) {
        if (state.saveFailed) snackbarHostState.showSnackbar(SAVE_FAILED_MESSAGE)
    }
    LaunchedEffect(Unit) {
        if (focusOnOpen) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)) {
                CircleIconButton(ThouthskyIcons.Back, "Voltar", ::leave)
            }
        },
    ) { padding ->
        BasicTextField(
            value = value,
            onValueChange = { new ->
                val changed = new.text != value.text
                value = new
                if (changed) viewModel.onTextChange(new.text)
            },
            textStyle = TextStyle(fontFamily = LiterataFamily, fontSize = 17.sp, lineHeight = 28.sp, color = colors.text),
            cursorBrush = SolidColor(colors.accent),
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 26.dp, vertical = 6.dp)
                .focusRequester(focusRequester)
                .testTag(EDITOR_FIELD_TAG),
        )
    }
}
