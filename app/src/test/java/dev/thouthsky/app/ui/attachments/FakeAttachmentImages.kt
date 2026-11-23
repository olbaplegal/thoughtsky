package dev.thouthsky.app.ui.attachments

import androidx.compose.ui.graphics.ImageBitmap
import java.io.File

/**
 * Test [AttachmentImages]: a missing file is `Missing`, a non-image link is `File`, and an image link
 * has a fixed size ([sizes] by file name, else [defaultSize]). The bitmap is a solid color.
 */
class FakeAttachmentImages(
    private val sizes: Map<String, Pair<Int, Int>> = emptyMap(),
    private val defaultSize: Pair<Int, Int> = 1000 to 500,
    /** Names of image files that cannot be decoded (they become `File`). */
    private val undecodable: Set<String> = emptySet(),
) : AttachmentImages {

    override suspend fun kind(file: File, image: Boolean): AttachmentKind = when {
        !file.isFile -> AttachmentKind.Missing
        !image || file.name in undecodable -> AttachmentKind.File
        else -> (sizes[file.name] ?: defaultSize).let { (w, h) -> AttachmentKind.Image(w, h) }
    }

    override suspend fun bitmap(file: File, targetWidthPx: Int): ImageBitmap? {
        if (!file.isFile || file.name in undecodable) return null
        return ImageBitmap(maxOf(targetWidthPx, 1).coerceAtMost(64), 32)
    }
}
