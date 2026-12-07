package dev.thoughtsky.app.ui.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.TextFieldValue
import dev.thoughtsky.app.domain.LinkSuggestions
import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.domain.linkSuggestions
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val LINK_SUGGESTIONS_TAG = "editor_link_suggestions"

/**
 * Notes to link for the open `[[` at the cursor of [value] ([linkSuggestions]); [notes] are the ones
 * outside the trash and [fileName] the open note. Null with a selection or when nothing matches (LINK-02).
 */
fun editorLinkSuggestions(value: TextFieldValue, notes: List<Note>, fileName: String?): LinkSuggestions? {
    if (!value.selection.collapsed) return null
    return linkSuggestions(value.text, value.selection.start, notes, fileName)
}

/** Row of note names shown above the editor bar while a `[[` is open; tapping one calls [onPick]. */
@Composable
fun LinkSuggestionsBar(options: List<String>, onPick: (name: String) -> Unit) =
    SuggestionChipsBar(options, LINK_SUGGESTIONS_TAG, ThoughtskyTheme.colors.link, onPick)
