package dev.thoughtsky.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Line icons of the approved design (24×24 SVG paths). Tint them with `Icon(tint = …)`. */
object ThoughtskyIcons {
    val Cloud = lineIcon(1.8f, "M7 18h10a4 4 0 0 0 .6-7.95A6 6 0 0 0 6.2 9.1 4.5 4.5 0 0 0 7 18z")
    val Pen = lineIcon(2f, "M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z")
    val Hash = lineIcon(1.9f, "M6 19l3-14M15 19l3-14M4 9h16M3 15h16")
    val Menu = lineIcon(1.8f, "M4 7h16M4 12h16M4 17h10")
    val Notes = lineIcon(1.7f, "M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z", "M14 3v5h5M9 13h6M9 17h4")
    val Untagged = lineIcon(1.7f, "M4 13l3-8h10l3 8v5a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z", "M4 13h5l1 2h4l1-2h5")
    /** Archive box (drawer "Arquivo", "Arquivar"): a lid over a box with a handle. */
    val Archive = lineIcon(1.7f, "M4 4h16a1 1 0 0 1 1 1v2a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1z", "M5 8v10a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8", "M10 12h4")
    val Share = lineIcon(1.8f, "M12 3v12", "M8 7l4-4 4 4", "M5 12v6a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-6")
    val Copy = lineIcon(1.7f, "M9 9h10a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H9a1 1 0 0 1-1-1V10a1 1 0 0 1 1-1z", "M5 15H4a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h10a1 1 0 0 1 1 1v1")
    val Export = lineIcon(1.7f, "M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z", "M14 3v5h5", "M12 11v6M9.5 14.5L12 17l2.5-2.5")
    val Trash = lineIcon(1.8f, "M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3")
    val ChevronDown = lineIcon(2f, "M6 9l6 6 6-6")
    val ChevronRight = lineIcon(2f, "M9 6l6 6-6 6")
    val ChevronUpDown = lineIcon(2f, "M8 9.5l4-4 4 4M8 14.5l4 4 4-4")
    val Back = lineIcon(2f, "M15 6l-6 6 6 6")
    val Bullets = lineIcon(1.8f, "M9 6h11M9 12h11M9 18h11", circle(4.5f, 6f, 0.6f), circle(4.5f, 12f, 0.6f), circle(4.5f, 18f, 0.6f))
    val Square = lineIcon(1.7f, "M7 4h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z")
    val Calendar = lineIcon(1.7f, "M6 5h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z", "M4 10h16M8 3v4M16 3v4M7.5 14h2v2h-2z")
    val Lock = lineIcon(1.7f, "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z", "M8 11V7.5a4 4 0 0 1 8 0V11")
    val Unlock = lineIcon(1.7f, "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z", "M8 11V7.5a4 4 0 0 1 7.7-1.5")
    val Pin = lineIcon(1.7f, "M14.5 3.5l6 6M16 5l-4.5 4.5-4-.5L5 11.5l7.5 7.5 2.5-2.5-.5-4L19 8M8.75 15.25L4 20")
    val Unpin = lineIcon(1.7f, "M14.5 3.5l6 6M16 5l-4.5 4.5-4-.5L5 11.5l7.5 7.5 2.5-2.5-.5-4L19 8M8.75 15.25L4 20M3 3l18 18")
    val Task = lineIcon(1.8f, "M7 4h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z", "M8.5 12l2.5 2.5 4.5-5")
    val Person = lineIcon(1.7f, circle(12f, 8f, 4f), "M4.5 20.5a7.5 7.5 0 0 1 15 0")
    val Info = lineIcon(1.7f, circle(12f, 12f, 9f), "M12 11v6", circle(12f, 7.6f, 0.4f))
    val Undo = lineIcon(1.8f, "M9 14L4 9l5-5", "M4 9h10.5a5.5 5.5 0 0 1 0 11H11")
    val Redo = lineIcon(1.8f, "M15 14l5-5-5-5", "M20 9H9.5a5.5 5.5 0 0 0 0 11H13")
    val Paperclip = lineIcon(1.8f, "M21 11.5l-8.6 8.6a5.5 5.5 0 0 1-7.8-7.8l9-9a3.7 3.7 0 0 1 5.2 5.2l-9 9a1.8 1.8 0 0 1-2.6-2.6l8.4-8.4")
    val Image = lineIcon(1.7f, "M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M4 16l4.5-4.5 4 4 2.5-2.5L20 18", circle(15.5f, 8.5f, 1.2f))
    val Camera = lineIcon(1.7f, "M4 8a2 2 0 0 1 2-2h2l1.5-2h5L16 6h2a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z", circle(12f, 12.5f, 3.5f))
    val Document = lineIcon(1.7f, "M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z", "M14 3v5h5M9 12h6M9 16h4")
    val Search = lineIcon(1.9f, circle(11f, 11f, 6.5f), "M20 20l-4.4-4.4")
    val Clear = lineIcon(2f, "M7 7l10 10M17 7L7 17")
    val Sliders = lineIcon(
        1.8f,
        "M4 7h9M17 7h3M4 12h3M11 12h9M4 17h10M18 17h2",
        circle(15f, 7f, 2f), circle(9f, 12f, 2f), circle(16f, 17f, 2f),
    )
    val Type = lineIcon(1.8f, "M5 7V5h14v2M12 5v14M9 19h6")
    val Palette = lineIcon(1.7f, circle(12f, 12f, 8.5f), "M12 3.5v17", "M12 7.5a4.5 4.5 0 0 1 0 9")
    val Check = lineIcon(2f, "M5 12.5l4.5 4.5L19 7.5")
    val Minus = lineIcon(2f, "M6 12h12")
    val Plus = lineIcon(2f, "M12 6v12M6 12h12")
    val Backup = lineIcon(1.7f, "M4 14v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-4", "M4 14h4l1 2h6l1-2h4", "M12 3v9", "M8.5 6.5L12 3l3.5 3.5")
    val Restore = lineIcon(1.7f, "M4 14v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-4", "M4 14h4l1 2h6l1-2h4", "M12 3v9", "M8.5 8.5L12 12l3.5-3.5")
    val Import = lineIcon(1.7f, "M8 7H7a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-1", "M12 3v10", "M8.5 9.5L12 13l3.5-3.5")
    val SortArrows = lineIcon(1.8f, "M8 20V4M4.5 7.5L8 4l3.5 3.5", "M16 4v16M12.5 16.5L16 20l3.5-3.5")
    val UpDown = lineIcon(1.9f, "M8 9l4-4 4 4", "M8 15l4 4 4-4")
    val ExpandAll = lineIcon(1.8f, "M9 6h11M12 12h8M12 18h8", circle(4.5f, 6f, 0.6f), circle(7.5f, 12f, 0.6f), circle(7.5f, 18f, 0.6f))
    val CollapseAll = lineIcon(1.8f, "M9 6h11M9 12h11M9 18h11", circle(4.5f, 6f, 0.6f), circle(4.5f, 12f, 0.6f), circle(4.5f, 18f, 0.6f))
    val More = lineIcon(2.2f, circle(12f, 5.5f, 0.6f), circle(12f, 12f, 0.6f), circle(12f, 18.5f, 0.6f))
}

/** Builds a stroked icon from SVG path data on a 24×24 viewport. */
internal fun lineIcon(strokeWidth: Float, vararg paths: String): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply {
            paths.forEach {
                addPath(
                    pathData = addPathNodes(it),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = strokeWidth,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }
        .build()

/** SVG path data of a circle, for icons drawn with [lineIcon]. */
internal fun circle(cx: Float, cy: Float, r: Float) =
    "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"
