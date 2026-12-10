package dev.thoughtsky.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.R
import dev.thoughtsky.app.domain.TitleProblem
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import kotlin.math.roundToInt

/** The warning box under the title (TITULO-01, TITULO-02). */
const val TITLE_WARNING_TAG = "editor:title_warning"

/** The message of [problem], in the app's language. */
fun TitleProblem.message(): Int = when (this) {
    TitleProblem.MISSING -> R.string.title_missing
    TitleProblem.FORBIDDEN_CHARS -> R.string.title_forbidden_chars
    TitleProblem.DOT -> R.string.title_dot
    TitleProblem.TOO_LONG -> R.string.title_too_long
    TitleProblem.DUPLICATE -> R.string.title_duplicate
}

/**
 * A red box with [message] and a tip pointing up at the title, its left edge [x] px and its top
 * [y] px into the parent. It only shows: it takes no touch, so the title under it can still be edited.
 */
@Composable
fun TitleWarning(message: String, x: Float, y: Float) {
    val background = ThoughtskyTheme.colors.danger
    val content = if (background.luminance() > 0.4f) Color(0xFF1C1D21) else Color.White
    val start = with(LocalDensity.current) { x.toDp() }
    Column(
        Modifier
            .offset { IntOffset(0, y.roundToInt()) }
            .padding(start = start, end = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(TITLE_WARNING_TAG),
    ) {
        Canvas(Modifier.padding(start = 16.dp).size(width = 14.dp, height = 7.dp)) {
            val tip = Path().apply {
                moveTo(0f, size.height)
                lineTo(size.width / 2, 0f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(tip, background)
        }
        Text(
            message,
            color = content,
            fontSize = 14.sp,
            modifier = Modifier
                .background(background, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}
