package dev.thoughtsky.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.Suggestions
import dev.thoughtsky.app.domain.complete
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val SEARCH_TOOLBAR_TAG = "search_toolbar"
const val INSERT_HASH_TAG = "insert_hash"
const val INSERT_AT_TAG = "insert_at"
const val SUGGESTIONS_TAG = "search_suggestions"

/** [value] with [symbol] typed over the selection, the cursor right after it. */
fun insertSymbol(value: TextFieldValue, symbol: String): TextFieldValue {
    val start = value.selection.min
    val text = value.text.replaceRange(start, value.selection.max, symbol)
    return TextFieldValue(text, TextRange(start + symbol.length))
}

/** [value] with the term of [suggestions] replaced by [option] and a space, the cursor after it. */
fun applySuggestion(value: TextFieldValue, suggestions: Suggestions, option: String): TextFieldValue {
    val edit = suggestions.complete(value.text, option)
    return TextFieldValue(edit.text, TextRange(edit.cursor))
}

/**
 * Bar above the keyboard: "#" and "@" insert the symbol at the cursor; while the cursor is in a
 * `#`/`@` term the [suggestions] follow them, and tapping one completes the term.
 */
@Composable
internal fun SearchToolbar(
    suggestions: Suggestions?,
    onInsert: (symbol: String) -> Unit,
    onSuggestion: (option: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ThoughtskyTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .height(48.dp)
            .background(colors.surface, RoundedCornerShape(24.dp))
            .border(1.dp, colors.divider, RoundedCornerShape(24.dp))
            .padding(horizontal = 6.dp)
            .testTag(SEARCH_TOOLBAR_TAG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SymbolButton("#", INSERT_HASH_TAG) { onInsert("#") }
        SymbolButton("@", INSERT_AT_TAG) { onInsert("@") }
        val options = suggestions?.options.orEmpty()
        if (options.isNotEmpty()) {
            VerticalDivider(Modifier.height(24.dp).padding(horizontal = 4.dp), color = colors.divider)
            Row(
                Modifier.weight(1f).horizontalScroll(rememberScrollState()).testTag(SUGGESTIONS_TAG),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                options.forEach { option ->
                    Text(
                        option,
                        fontSize = 14.sp,
                        color = colors.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button) { onSuggestion(option) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SymbolButton(symbol: String, tag: String, onClick: () -> Unit) {
    val colors = ThoughtskyTheme.colors
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
    }
}
