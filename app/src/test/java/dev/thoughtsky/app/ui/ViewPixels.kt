package dev.thoughtsky.app.ui

import android.graphics.Bitmap
import android.view.View
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color

/**
 * Pixels of [bounds] (in window px) as drawn by [root] (the window's decor view) in software.
 * `captureToImage` waits for a frame that never comes under Robolectric, so tests draw the view themselves.
 */
class ViewPixels(root: View, bounds: Rect) {
    private val bitmap: Bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        .also { root.draw(android.graphics.Canvas(it)) }
    private val left = bounds.left.toInt()
    private val top = bounds.top.toInt()
    val width = bounds.width.toInt()
    val height = bounds.height.toInt()

    /** The color at ([x], [y]) inside the bounds. */
    operator fun get(x: Int, y: Int): Color = Color(bitmap.getPixel(left + x, top + y))
}
