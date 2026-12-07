package dev.thoughtsky.app.ui.search

import dev.thoughtsky.app.R
import dev.thoughtsky.app.ui.rememberTexts
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.SearchFilter
import dev.thoughtsky.app.domain.suggestionsAt
import dev.thoughtsky.app.platform.Authenticator
import dev.thoughtsky.app.platform.LockSession
import dev.thoughtsky.app.ui.openWithUnlock
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import kotlinx.coroutines.launch
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val SEARCH_FIELD_TAG = "search_field"

/**
 * Search over every note outside the trash: a rounded field (focused, keyboard open) with
 * "Cancelar" at its right, the filter chips, then the results. The text belongs to this opening of
 * the search, so leaving and coming back starts empty. While the field is focused the "# @" bar
 * with the suggestions sits above the keyboard.
 *
 * SPEC_DEVIATION: SRCH-08 AC 4 shows the bar "enquanto o teclado está aberto"; it is gated on the
 * field's focus, as the editor's bar is. Reason: the IME is not real in the Robolectric UI tests.
 */
@Composable
fun SearchScreen(
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onCancel: () -> Unit,
    onOpenNote: (fileName: String) -> Unit,
    authenticator: Authenticator,
    lockSession: LockSession,
    now: Long = System.currentTimeMillis(),
) {
    val texts = rememberTexts()
    val colors = ThoughtskyTheme.colors
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    /** A locked result opens only after biometrics/PIN; cancelling stays here. */
    fun open(fileName: String) {
        scope.openWithUnlock(
            fileName,
            state.meta.isLocked(fileName),
            authenticator,
            lockSession,
            texts,
            onNoCredential = { scope.launch { snackbarHostState.showSnackbar(texts.get(R.string.no_credential)) } },
            onOpen = onOpenNote,
        )
    }
    // Kept while a result is open in the editor; a new opening of the search starts empty.
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    var focused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    fun change(new: TextFieldValue) {
        value = new
        onQueryChange(new.text)
    }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }
    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (focused) {
                val selection = value.selection
                val suggestions = if (selection.collapsed) suggestionsAt(value.text, selection.start, state.tags) else null
                SearchToolbar(
                    suggestions,
                    onInsert = { change(insertSymbol(value, it)) },
                    onSuggestion = { option -> suggestions?.let { change(applySuggestion(value, it, option)) } },
                    modifier = Modifier.navigationBarsPadding().imePadding(),
                )
            }
        },
        topBar = {
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 20.dp, bottom = 8.dp)) {
                Row(Modifier.padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SearchField(value, ::change, focusRequester, { focused = it }, Modifier.weight(1f))
                    TextButton(onClick = onCancel) {
                        Text(texts.get(R.string.cancel), fontSize = 15.sp, color = colors.accent)
                    }
                }
                SearchFilters(state.filter, onFilterChange, Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp))
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (state.query.isBlank()) {
                CenteredMessage(texts.get(R.string.empty_search))
            } else {
                SearchResults(state.hits, state.meta::isPinned, now, onOpen = { open(it.note.fileName) })
            }
        }
    }
}

/** Rounded field with the magnifier, the "Buscar" placeholder and "Limpar" while there is text. */
@Composable
private fun SearchField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    focusRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier,
) {
    val texts = rememberTexts()
    val colors = ThoughtskyTheme.colors
    Row(
        modifier
            .height(44.dp)
            .background(colors.surface, RoundedCornerShape(22.dp))
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ThoughtskyIcons.Search, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.text.isEmpty()) Text(texts.get(R.string.search), fontSize = 15.sp, color = colors.secondary)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 15.sp, color = colors.text),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { onFocusChange(it.isFocused) }
                    .testTag(SEARCH_FIELD_TAG),
            )
        }
        if (value.text.isNotEmpty()) {
            IconButton(onClick = { onValueChange(TextFieldValue()) }, modifier = Modifier.size(40.dp)) {
                Icon(ThoughtskyIcons.Clear, contentDescription = texts.get(R.string.clear), tint = colors.secondary, modifier = Modifier.size(16.dp))
            }
        } else {
            Spacer(Modifier.width(14.dp))
        }
    }
}

@Composable
internal fun CenteredMessage(text: String) {
    val colors = ThoughtskyTheme.colors
    Box(Modifier.fillMaxSize().padding(horizontal = 32.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 15.sp, color = colors.secondary)
    }
}
