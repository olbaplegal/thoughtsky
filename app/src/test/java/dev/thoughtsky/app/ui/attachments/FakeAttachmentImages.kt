package dev.thoughtsky.app.ui.attachments

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import dev.thoughtsky.app.data.StoredFile

/**
 * Test [AttachmentImages]: a missing file is `Missing`, a non-image link is `File`, and an image link
 * has a fixed size ([sizes] by file name, else [defaultSize]). The bitmap is solid [FAKE_IMAGE_COLOR],
 * at most 64px wide, with the image's proportion (so tests can see how it is scaled or cropped).
 */
class FakeAttachmentImages(
    private val sizes: Map<String, Pair<Int, Int>> = emptyMap(),
    private val defaultSize: Pair<Int, Int> = 1000 to 500,
    /** Names of image files that cannot be decoded (they become `File`). */
    private val undecodable: Set<String> = emptySet(),
) : AttachmentImages {

    override suspend fun kind(file: StoredFile, image: Boolean): AttachmentKind = when {
        !file.exists() -> AttachmentKind.Missing
        !image || file.name in undecodable -> AttachmentKind.File
        else -> (sizes[file.name] ?: defaultSize).let { (w, h) -> AttachmentKind.Image(w, h) }
    }

    override suspend fun bitmap(file: StoredFile, targetWidthPx: Int): ImageBitmap? {
        if (!file.exists() || file.name in undecodable) return null
        val (w, h) = sizes[file.name] ?: defaultSize
        val width = maxOf(targetWidthPx, 1).coerceAtMost(64)
        val height = maxOf(width * h / w, 1)
        return ImageBitmap(width, height).also { bitmap ->
            Canvas(bitmap).drawRect(Rect(0f, 0f, width.toFloat(), height.toFloat()), Paint().apply { color = FAKE_IMAGE_COLOR })
        }
    }
}

val FAKE_IMAGE_COLOR = Color.Red
