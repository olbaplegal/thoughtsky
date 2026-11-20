package dev.thouthsky.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.ui.notes.CircleIconButton
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val LINE_INDICATOR_TAG = "line_indicator"
const val COMING_SOON_MESSAGE = "Em breve"

/** Width of the gutter left of the text, where the title icon sits. */
val INDICATOR_GUTTER = 34.dp

/** Editor top: the round back button on the left and the (i) ⋮ pill on the right. */
@Composable
fun EditorTopBar(onBack: () -> Unit, onInfo: () -> Unit, onMore: () -> Unit) {
    val colors = ThouthskyTheme.colors
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(ThouthskyIcons.Back, "Voltar", onBack)
        Spacer(Modifier.weight(1f))
        Row(
            Modifier
                .height(44.dp)
                .background(colors.surface, RoundedCornerShape(22.dp))
                .border(1.dp, colors.divider, RoundedCornerShape(22.dp))
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onInfo, modifier = Modifier.size(44.dp)) {
                Icon(ThouthskyIcons.Info, contentDescription = "Informações", tint = colors.text, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onMore, modifier = Modifier.size(44.dp)) {
                Icon(ThouthskyIcons.More, contentDescription = "Mais opções", tint = colors.text, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/**
 * Title icon of photo 9, fixed left of the note's first line (the title), at the top of that line
 * in [layout]: a long bar on top, two short bars below and a "1" beside them. Tapping it calls
 * [onClick] (opens the blocks panel).
 */
@Composable
fun TitleIndicator(layout: TextLayoutResult, onClick: () -> Unit) {
    val colors = ThouthskyTheme.colors
    val density = LocalDensity.current
    val top = with(density) { layout.getLineTop(0).toDp() }
    val height = with(density) { (layout.getLineBottom(0) - layout.getLineTop(0)).toDp() }
    val bar = Modifier.height(2.dp).background(colors.secondary, RoundedCornerShape(1.dp))
    Box(
        Modifier
            .offset(y = top)
            .width(INDICATOR_GUTTER)
            .height(height)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "Título" }
            .testTag(LINE_INDICATOR_TAG),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(bar.width(13.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(bar.width(6.dp))
                    Box(bar.width(6.dp))
                }
                Text("1", color = colors.secondary, fontSize = 9.sp, lineHeight = 9.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
