package dev.thoughtsky.app.ui.trash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

private const val WIDTH = 390f
private const val HEIGHT = 440f

private const val MOON = "M262 92a34 34 0 1 1-30-46 27 27 0 0 0 30 46z"
private val LINES = listOf(
    "M110 120l3 7 7 3-7 3-3 7-3-7-7-3 7-3z",
    "M300 210l2 5 5 2-5 2-2 5-2-5-5-2 5-2z",
    "M40 250h50a16 16 0 0 0-2-32 22 22 0 0 0-40 4 14 14 0 0 0-8 28z",
    "M250 290h70a20 20 0 0 0-3-40 28 28 0 0 0-52 6 17 17 0 0 0-15 34z",
    "M180 214l26 20-26 20-26-20z",
    "M180 214v40M154 234h52",
    "M0 400c60-40 110-40 160-14s110 22 150-6 60-20 80-8",
    "M0 440v-24c50-20 100-14 150 2s120 14 170-6 50-10 70-4v32",
)
private const val KITE_TAIL = "M180 254c-6 20 10 30 0 48s8 26 2 40"
private val STARS = listOf(
    Offset(70f, 70f) to 1.6f, Offset(140f, 40f) to 1.2f, Offset(320f, 150f) to 1.6f,
    Offset(40f, 190f) to 1.2f, Offset(190f, 120f) to 1.2f, Offset(350f, 60f) to 1.2f,
)

private fun path(d: String) = PathParser().parsePathString(d).toPath()

/** Line drawing of the empty trash: moon, stars, clouds and a kite (from the approved design). */
@Composable
fun NightSky(lineColor: Color, moonColor: Color, modifier: Modifier = Modifier) {
    val moon = remember { path(MOON) }
    val lines = remember { LINES.map(::path) }
    val tail = remember { path(KITE_TAIL) }
    Canvas(modifier.aspectRatio(WIDTH / HEIGHT)) {
        scale(size.width / WIDTH, pivot = Offset.Zero) {
            val stroke = Stroke(width = 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(moon, moonColor, style = stroke)
            lines.forEach { drawPath(it, lineColor, style = stroke) }
            drawPath(
                tail,
                lineColor,
                style = Stroke(1.4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 6f))),
            )
            STARS.forEach { (center, radius) -> drawCircle(lineColor, radius, center) }
        }
    }
}
