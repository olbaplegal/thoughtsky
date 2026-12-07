package dev.thoughtsky.app.ui.editor

import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.editor.Block
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val BLOCK_PANEL_TAG = "block_panel"

/** Items of the blocks panel, in order, with their names. */
val BLOCK_ITEMS = listOf(
    Block.H1 to R.string.block_h1,
    Block.H2 to R.string.block_h2,
    Block.H3 to R.string.block_h3,
    Block.BULLET to R.string.block_bullet,
    Block.NUMBERED to R.string.block_numbered,
    Block.TASK to R.string.block_task,
    Block.QUOTE to R.string.block_quote,
    Block.CODE to R.string.block_code,
    Block.DIVIDER to R.string.block_divider,
    Block.LINK to R.string.block_link,
)

/** Grid of the 10 blocks (icon and name), shown above the bar while the keyboard stays open. */
@Composable
fun BlockPanel(onChoose: (Block) -> Unit) {
    PanelCard(Modifier.testTag(BLOCK_PANEL_TAG)) {
        BLOCK_ITEMS.chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (block, name) ->
                    PanelItem(stringResource(name), Modifier.weight(1f), onClick = { onChoose(block) }) { BlockGlyph(block) }
                }
            }
        }
    }
}

@Composable
private fun BlockGlyph(block: Block) {
    val tint = ThoughtskyTheme.colors.text
    when (block) {
        Block.BULLET -> Icon(ThoughtskyIcons.Bullets, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Block.TASK -> Icon(ThoughtskyIcons.Task, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        else -> {
            val glyph = when (block) {
                Block.H1 -> "H1"
                Block.H2 -> "H2"
                Block.H3 -> "H3"
                Block.NUMBERED -> "1."
                Block.QUOTE -> "❝"
                Block.CODE -> "</>"
                Block.DIVIDER -> "—"
                else -> "[ ]( )"
            }
            PanelGlyph(AnnotatedString(glyph))
        }
    }
}

/** Rounded card holding a panel, matching the bar's pill. */
@Composable
internal fun PanelCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = ThoughtskyTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .background(colors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, colors.divider, RoundedCornerShape(20.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) { content() }
}

/** A panel button: its glyph over its [name]. The name is the button's accessible label. */
@Composable
internal fun PanelItem(name: String, modifier: Modifier = Modifier, onClick: () -> Unit, glyph: @Composable () -> Unit) {
    val colors = ThoughtskyTheme.colors
    Column(
        modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(26.dp).clearAndSetSemantics { }, contentAlignment = Alignment.Center) { glyph() }
        Text(
            name,
            color = colors.secondary,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun PanelGlyph(glyph: AnnotatedString) {
    Text(glyph, color = ThoughtskyTheme.colors.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
}
