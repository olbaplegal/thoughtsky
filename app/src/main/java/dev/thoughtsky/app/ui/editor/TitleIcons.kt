package dev.thoughtsky.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.R
import dev.thoughtsky.app.domain.TitleIconChoice
import dev.thoughtsky.app.ui.Txt
import dev.thoughtsky.app.ui.theme.InterFamily
import dev.thoughtsky.app.ui.theme.LiterataFamily

/**
 * Styles of the title icon, the 8 options of the design canvas ("Ícone de título — opções").
 * [Default] is used everywhere for now; the others are kept for a future setting.
 */
enum class TitleIconStyle(val label: Txt) {
    BARS(Txt.res(R.string.title_icon_bars)),
    THIN_BARS(Txt.res(R.string.title_icon_thin_bars)),
    H1_TEXT(Txt.raw("H1")),
    H_SUB_1(Txt.raw("H₁")),
    HASH(Txt.raw("#")),
    LETTER_T(Txt.raw("T")),
    H1_CHIP(Txt.res(R.string.title_icon_h1_chip)),
    PILCROW(Txt.raw("¶"));

    companion object {
        val Default = THIN_BARS
    }
}

/** The style of a stored [TitleIconChoice] (same names). */
fun TitleIconChoice.style(): TitleIconStyle = TitleIconStyle.valueOf(name)

/** The stored choice of this style (same names). */
fun TitleIconStyle.choice(): TitleIconChoice = TitleIconChoice.valueOf(name)

/** Which [TitleIconStyle] the title icon shows (for tests and accessibility tools). */
val TitleIconStyleKey = SemanticsPropertyKey<TitleIconStyle>("TitleIconStyle")
var SemanticsPropertyReceiver.titleIconStyle by TitleIconStyleKey

/** The title icon drawn in [style], tinted [color]. */
@Composable
fun TitleIcon(style: TitleIconStyle, color: Color) {
    when (style) {
        TitleIconStyle.BARS -> Bars(color, stroke = 2.dp, width = 16.dp, digitSize = 9.sp, weight = FontWeight.SemiBold)
        TitleIconStyle.THIN_BARS -> Bars(color, stroke = 1.4.dp, width = 18.dp, digitSize = 8.sp, weight = FontWeight.Medium)
        TitleIconStyle.H1_TEXT -> Label("H1", color, 12.sp)
        TitleIconStyle.H_SUB_1 -> Row(verticalAlignment = Alignment.Bottom) {
            Label("H", color, 14.sp)
            Label("1", color, 9.sp)
        }
        TitleIconStyle.HASH -> Strokes(color, 14.dp) {
            line(5f, 1.5f, 3.8f, 12.5f); line(10.2f, 1.5f, 9f, 12.5f)
            line(1.5f, 4.8f, 12.5f, 4.8f); line(1f, 9.2f, 12f, 9.2f)
        }
        TitleIconStyle.LETTER_T -> Strokes(color, 14.dp) {
            line(2f, 3f, 2f, 2f); line(2f, 2f, 12f, 2f); line(12f, 2f, 12f, 3f)
            line(7f, 2f, 7f, 12f); line(5f, 12f, 9f, 12f)
        }
        TitleIconStyle.H1_CHIP -> Box(
            Modifier.border(1.dp, color, RoundedCornerShape(5.dp)).padding(horizontal = 4.dp, vertical = 1.dp),
        ) { Label("H1", color, 10.sp) }
        TitleIconStyle.PILCROW -> Text("¶", color = color, fontSize = 16.sp, lineHeight = 16.sp, fontFamily = LiterataFamily)
    }
}

/** A long bar on top, two short bars below and a "1" beside them (photo 9). */
@Composable
private fun Bars(color: Color, stroke: Dp, width: Dp, digitSize: TextUnit, weight: FontWeight) {
    Box(Modifier.size(width, 13.dp)) {
        Canvas(Modifier.size(width, 13.dp)) {
            val w = stroke.toPx()
            val long = size.width * 0.72f
            val short = size.width * 0.33f
            drawLine(color, Offset(w, 2.dp.toPx()), Offset(long, 2.dp.toPx()), w, StrokeCap.Round)
            drawLine(color, Offset(w, 6.5.dp.toPx()), Offset(short, 6.5.dp.toPx()), w, StrokeCap.Round)
            drawLine(color, Offset(w, 11.dp.toPx()), Offset(short, 11.dp.toPx()), w, StrokeCap.Round)
        }
        Text(
            "1",
            color = color,
            fontSize = digitSize,
            lineHeight = digitSize,
            fontWeight = weight,
            fontFamily = InterFamily,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 1.dp),
        )
    }
}

@Composable
private fun Label(text: String, color: Color, size: TextUnit) =
    Text(text, color = color, fontSize = size, lineHeight = size, fontWeight = FontWeight.SemiBold, fontFamily = InterFamily)

/** Round-capped 1.4 dp strokes drawn in a [box]-sized square whose coordinates are 0..14. */
@Composable
private fun Strokes(color: Color, box: Dp, draw: StrokeScope.() -> Unit) {
    Canvas(Modifier.size(box)) { StrokeScope(this, color, size.width / 14f).draw() }
}

private class StrokeScope(private val scope: DrawScope, private val color: Color, private val unit: Float) {
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) = scope.drawLine(
        color,
        Offset(x1 * unit, y1 * unit),
        Offset(x2 * unit, y2 * unit),
        strokeWidth = 1.4f * unit,
        cap = StrokeCap.Round,
    )
}
