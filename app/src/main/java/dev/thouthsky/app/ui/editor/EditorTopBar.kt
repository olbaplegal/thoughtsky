package dev.thouthsky.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.ui.notes.CircleIconButton
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val LINE_INDICATOR_TAG = "line_indicator"

/** Width of the gutter left of the text, where the title icon sits. */
val INDICATOR_GUTTER = 34.dp

/** Editor top: the round back button on the left and the (i) ⋮ pill on the right; [moreMenu] is anchored to ⋮. */
@Composable
fun EditorTopBar(onBack: () -> Unit, onInfo: () -> Unit, onMore: () -> Unit, moreMenu: @Composable () -> Unit = {}) {
    val colors = ThouthskyTheme.colors
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(ThouthskyIcons.Back, "Voltar", onBack)
        Spacer(Modifier.weight(1f))
        val pill = RoundedCornerShape(PILL_RADIUS)
        Row(
            Modifier
                .height(PILL_HEIGHT)
                .clip(pill)
                .background(colors.surface, pill)
                .border(1.dp, colors.divider, pill)
                .testTag(EDITOR_PILL_TAG),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillHalf(ThouthskyIcons.Info, "Informações", onInfo)
            Box {
                PillHalf(ThouthskyIcons.More, "Mais opções", onMore)
                moreMenu()
            }
        }
    }
}

const val EDITOR_PILL_TAG = "editor_pill"
private val PILL_HEIGHT = 44.dp
private val PILL_RADIUS = 22.dp

/** Radius of the circular touch effect of (i) and ⋮: the largest circle that fits the 44 dp pill height, so it stays round. */
private val PILL_RIPPLE_RADIUS = 22.dp

/**
 * One half of the (i) ⋮ pill: the whole half is the touch target. The touch effect is a circle of
 * fixed radius ([PILL_RIPPLE_RADIUS]) centered on the icon, the same on every device; it fits the
 * pill's height and the pill itself is clipped, so it never leaks out.
 */
@Composable
private fun PillHalf(icon: ImageVector, description: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(width = 48.dp, height = PILL_HEIGHT)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = false, radius = PILL_RIPPLE_RADIUS),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = ThouthskyTheme.colors.text, modifier = Modifier.size(20.dp))
    }
}

/**
 * Title icon, fixed left of the note's first line (the title), at the top of that line in
 * [layout], drawn in [style] (default: Barras finas). Tapping it calls [onClick] (opens the
 * blocks panel).
 */
@Composable
fun TitleIndicator(
    layout: TextLayoutResult,
    style: TitleIconStyle = TitleIconStyle.Default,
    gap: TextUnit = 0.sp,
    onClick: () -> Unit,
) {
    val colors = ThouthskyTheme.colors
    val density = LocalDensity.current
    val top = with(density) { layout.getLineTop(0).toDp() }
    // Centered on the title's text: the [gap] at the bottom of its line is the space down to the body.
    // An empty note has the title's line height too, so the icon stays put on the first letter.
    val height = with(density) { (layout.getLineBottom(0) - layout.getLineTop(0) - gap.toPx()).coerceAtLeast(0f).toDp() }
    Box(
        Modifier
            .offset(y = top)
            .width(INDICATOR_GUTTER)
            .height(height)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = "Título"
                titleIconStyle = style
            }
            .testTag(LINE_INDICATOR_TAG),
        contentAlignment = Alignment.CenterStart,
    ) {
        TitleIcon(style, colors.secondary)
    }
}
