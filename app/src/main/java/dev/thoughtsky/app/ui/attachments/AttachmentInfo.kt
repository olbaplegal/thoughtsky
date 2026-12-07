package dev.thoughtsky.app.ui.attachments

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dev.thoughtsky.app.data.StoredFile
import java.io.IOException
import java.nio.ByteBuffer

/** What an attachment link points to. */
sealed interface AttachmentKind {
    /** An image the device decodes, with its size in pixels. */
    data class Image(val width: Int, val height: Int) : AttachmentKind

    /** A file that is drawn as a card: not an image, or an image that cannot be decoded. */
    data object File : AttachmentKind

    /** The file does not exist. */
    data object Missing : AttachmentKind
}

/** Type, size and bitmap of the attachments; the editor and the lists read them through this. */
interface AttachmentImages {
    /** Kind of [file]; [image] is whether the link says it is an image. Reads the file header only. */
    suspend fun kind(file: StoredFile, image: Boolean): AttachmentKind

    /** The image of [file] decoded to at most [targetWidthPx] wide, or null when it cannot be decoded. */
    suspend fun bitmap(file: StoredFile, targetWidthPx: Int): ImageBitmap?
}

/** [AttachmentImages] over `BitmapFactory` (size) and `ImageDecoder` (bitmap), with a cache of 1/8 of the memory. */
class BitmapAttachmentImages(
    private val io: CoroutineDispatcher = Dispatchers.IO,
    cacheBytes: Int = (Runtime.getRuntime().maxMemory() / 8).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
) : AttachmentImages {

    private val cache = object : LruCache<String, ImageBitmap>(cacheBytes) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.asAndroidBitmap().allocationByteCount
    }

    override suspend fun kind(file: StoredFile, image: Boolean): AttachmentKind = withContext(io) {
        when {
            !file.exists() -> AttachmentKind.Missing
            !image -> AttachmentKind.File
            else -> {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                try {
                    file.open()?.use { BitmapFactory.decodeStream(it, null, options) }
                } catch (e: IOException) {
                    // Unreadable: drawn as a file card.
                }
                if (options.outWidth > 0 && options.outHeight > 0) {
                    AttachmentKind.Image(options.outWidth, options.outHeight)
                } else {
                    AttachmentKind.File
                }
            }
        }
    }

    override suspend fun bitmap(file: StoredFile, targetWidthPx: Int): ImageBitmap? = withContext(io) {
        val key = "${file.path}|${file.modifiedAt()}|$targetWidthPx"
        cache.get(key) ?: try {
            val bytes = file.open()?.use { it.readBytes() } ?: return@withContext null
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
                val width = info.size.width
                if (targetWidthPx in 1 until width) {
                    decoder.setTargetSize(targetWidthPx, maxOf(1, info.size.height * targetWidthPx / width))
                }
            }.asImageBitmap().also { cache.put(key, it) }
        } catch (e: IOException) {
            null
        }
    }
}
