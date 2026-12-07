package dev.thoughtsky.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.domain.NoteMeta
import dev.thoughtsky.app.domain.isVisible
import dev.thoughtsky.app.domain.Suggestions
import dev.thoughtsky.app.domain.suggestionsAt
import dev.thoughtsky.app.domain.tagPaths
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val TAG_SUGGESTIONS_TAG = "editor_tag_suggestions"

/**
 * Tags for the term at the cursor of [value] when it is `#` followed by at least one letter: the
 * existing tags (of the other [notes] that are not archived in [meta], and of the rest of this note,
 * [fileName]) that start with what was typed. Null when the term is not such a tag or no tag matches.
 */
fun editorTagSuggestions(value: TextFieldValue, notes: List<Note>, fileName: String?, meta: NoteMeta = NoteMeta()): Suggestions? {
    val text = value.text
    val cursor = value.selection.start
    if (!value.selection.collapsed) return null
    val term = suggestionsAt(text, cursor, emptyList()) ?: return null
    val typed = text.substring(term.start, cursor)
    if (typed.first() != '#' || typed.drop(1).none(Char::isLetter)) return null
    // The term being typed is not an existing tag yet.
    val rest = Note(fileName.orEmpty(), text.removeRange(term.start, term.end), 0)
    val tags = tagPaths(notes.filter { it.fileName != fileName && isVisible(it, meta) } + rest)
    return suggestionsAt(text, cursor, tags)?.takeIf { it.options.isNotEmpty() }
}

/** Row of tag suggestions shown above the editor bar; tapping one calls [onPick]. */
@Composable
fun TagSuggestionsBar(options: List<String>, onPick: (option: String) -> Unit) =
    SuggestionChipsBar(options, TAG_SUGGESTIONS_TAG, ThoughtskyTheme.colors.accent, onPick)

/** Row of chips with [options] in [color], tagged [testTag], above the editor bar; tapping one calls [onPick]. */
@Composable
internal fun SuggestionChipsBar(options: List<String>, testTag: String, color: Color, onPick: (option: String) -> Unit) {
    val colors = ThoughtskyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .height(44.dp)
            .background(colors.surface, RoundedCornerShape(22.dp))
            .border(1.dp, colors.divider, RoundedCornerShape(22.dp))
            .padding(horizontal = 6.dp)
            .horizontalScroll(rememberScrollState())
            .testTag(testTag),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            Text(
                option,
                fontSize = 14.sp,
                color = color,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button) { onPick(option) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}
