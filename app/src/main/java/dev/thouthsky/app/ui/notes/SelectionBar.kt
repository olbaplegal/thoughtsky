package dev.thouthsky.app.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

/** The count of selected notes, the title of the selection bar. */
const val SELECTION_TITLE_TAG = "selection_title"
const val EXIT_SELECTION_DESCRIPTION = "Sair da seleção"
const val PIN_DESCRIPTION = "Fixar"
const val UNPIN_DESCRIPTION = "Desafixar"
const val TRASH_DESCRIPTION = "Mover para lixeira"
const val MORE_OPTIONS_DESCRIPTION = "Mais opções"

/** Size of the count of selected notes in the selection bar. */
val SELECTION_COUNT_SIZE = 22.sp

/** Just the number of selected notes: "1", "2"... */
fun selectedCountLabel(count: Int) = count.toString()

/** A button of the selection bar: the icon alone, with no circle behind it. */
@Composable
internal fun BarIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) =
    CircleIconButton(icon, description, onClick, containerColor = Color.Transparent)

/**
 * Top bar of the selection mode (SEL-01 AC 2, SEL-05 AC 2): the arrow "Sair da seleção" on the left,
 * the count of selected notes right after it, aligned left, and the [actions] on the right, in order. No ☰ and no magnifier.
 */
@Composable
internal fun SelectionBar(count: Int, onExit: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    val colors = ThouthskyTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(ThouthskyIcons.Back, EXIT_SELECTION_DESCRIPTION, onExit)
        Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
            Text(
                selectedCountLabel(count),
                // Large, as the count of a selection in WhatsApp.
                fontSize = SELECTION_COUNT_SIZE,
                fontWeight = FontWeight.Medium,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag(SELECTION_TITLE_TAG),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/**
 * Selection bar of the note lists (SEL-01 AC 2): "Fixar" (or "Desafixar" when every selected note is pinned),
 * "Mover para lixeira" and "Mais opções", whose menu is [moreMenu].
 */
@Composable
internal fun NotesSelectionBar(
    state: NotesUiState,
    onExit: () -> Unit,
    onPin: () -> Unit,
    onTrash: () -> Unit,
    onMore: () -> Unit,
    moreMenu: @Composable () -> Unit,
) {
    SelectionBar(state.selected.size, onExit) {
        val unpin = state.allSelectedPinned
        BarIconButton(if (unpin) ThouthskyIcons.Unpin else ThouthskyIcons.Pin, if (unpin) UNPIN_DESCRIPTION else PIN_DESCRIPTION, onPin)
        BarIconButton(ThouthskyIcons.Trash, TRASH_DESCRIPTION, onTrash)
        Box {
            BarIconButton(ThouthskyIcons.More, MORE_OPTIONS_DESCRIPTION, onMore)
            moreMenu()
        }
    }
}
