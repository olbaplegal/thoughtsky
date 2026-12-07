package dev.thoughtsky.app.ui.editor

import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.unit.dp
import dev.thoughtsky.app.ui.notes.CircleIconButton
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val LINE_INDICATOR_TAG = "line_indicator"

/** Width of the gutter left of the text, where the title icon sits. */
val INDICATOR_GUTTER = 34.dp

/** Editor top: the round back button on the left and the (i) ⋮ pill on the right; [moreMenu] is anchored to ⋮. */
@Composable
fun EditorTopBar(onBack: () -> Unit, onInfo: () -> Unit, onMore: () -> Unit, moreMenu: @Composable () -> Unit = {}) {
    val colors = ThoughtskyTheme.colors
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(ThoughtskyIcons.Back, stringResource(R.string.back), onBack)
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
            PillHalf(ThoughtskyIcons.Info, stringResource(R.string.info), onInfo)
            Box {
                PillHalf(ThoughtskyIcons.More, stringResource(R.string.more_options), onMore)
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
        Icon(icon, contentDescription = null, tint = ThoughtskyTheme.colors.text, modifier = Modifier.size(20.dp))
    }
}

/**
 * Title icon, fixed left of the note's first line (the title). Its tap area is the line's text part,
 * [line] (px, in the field: the line without the gap down to the body); the icon's middle is at
 * [middle] (px, in the field), the middle of the title's lowercase letters (TIT-01 AC 4). Drawn in
 * [style] (default: Barras finas). Tapping it calls [onClick] (opens the blocks panel).
 */
@Composable
fun TitleIndicator(
    line: Rect,
    middle: Float,
    style: TitleIconStyle = TitleIconStyle.Default,
    onClick: () -> Unit,
) {
    val colors = ThoughtskyTheme.colors
    val density = LocalDensity.current
    val titleDescription = stringResource(R.string.title)
    Box(
        Modifier
            .offset(y = with(density) { line.top.toDp() })
            .width(INDICATOR_GUTTER)
            .height(with(density) { line.height.toDp() })
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = titleDescription
                titleIconStyle = style
            }
            .testTag(LINE_INDICATOR_TAG),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.offset(y = with(density) { (middle - line.center.y).toDp() } - TITLE_ICON_LIFT).testTag(TITLE_ICON_TAG)) {
            TitleIcon(style, colors.secondary)
        }
    }
}

/** How much higher than the middle of the lowercase letters the icon is drawn (asked for on the phone, 2026-12-05). */
private val TITLE_ICON_LIFT = 1.dp

/** The drawing of the title icon, inside [LINE_INDICATOR_TAG] (its tap area). */
const val TITLE_ICON_TAG = "title_icon"
