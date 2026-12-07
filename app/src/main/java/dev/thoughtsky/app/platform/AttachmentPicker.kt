package dev.thoughtsky.app.platform

import android.content.ActivityNotFoundException
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import kotlinx.coroutines.CompletableDeferred
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID

/** Where an attachment comes from. */
enum class AttachmentSource { IMAGE, CAMERA, FILE }

/** What the person did in the gallery, the document picker or the camera. */
sealed interface PickResult {
    /** Closed without choosing anything (or no photo taken). */
    data object Cancelled : PickResult

    /** No app on the device handles [AttachmentSource]. */
    data object NoApp : PickResult

    /**
     * A chosen file. [displayName] is null for the camera (the editor names the photo). [open] reads its
     * bytes (throws [IOException] when it cannot); call [cleanup] when done, successful or not.
     */
    data class Picked(val displayName: String?, val open: () -> InputStream, val cleanup: () -> Unit = {}) : PickResult
}

/** Gallery, document picker and camera. */
interface AttachmentPicker {
    suspend fun pick(source: AttachmentSource): PickResult
}

/** Used until an activity provides a real [AttachmentPicker]: behaves as cancelled. */
object NoAttachmentPicker : AttachmentPicker {
    override suspend fun pick(source: AttachmentSource): PickResult = PickResult.Cancelled
}

/**
 * [AttachmentPicker] backed by the photo picker, [ActivityResultContracts.OpenDocument] and the camera app
 * ([ActivityResultContracts.TakePicture], which needs no camera permission). Build it in the activity's
 * `onCreate`, before it starts. A result that arrives after the activity was recreated is ignored.
 */
class ActivityAttachmentPicker(private val activity: ComponentActivity) : AttachmentPicker {
    private var pendingUri: CompletableDeferred<Uri?>? = null
    private var pendingPhoto: CompletableDeferred<Boolean>? = null

    private val image = activity.registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        pendingUri?.complete(uri)
        pendingUri = null
    }
    private val document = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pendingUri?.complete(uri)
        pendingUri = null
    }
    private val camera = activity.registerForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        pendingPhoto?.complete(taken)
        pendingPhoto = null
    }

    override suspend fun pick(source: AttachmentSource): PickResult = try {
        when (source) {
            AttachmentSource.IMAGE -> pickUri { image.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            AttachmentSource.FILE -> pickUri { document.launch(arrayOf("*/*")) }
            AttachmentSource.CAMERA -> takePhoto()
        }
    } catch (e: ActivityNotFoundException) {
        pendingUri = null
        pendingPhoto = null
        PickResult.NoApp
    }

    private suspend fun pickUri(launch: () -> Unit): PickResult {
        val result = CompletableDeferred<Uri?>().also { pendingUri = it }
        launch()
        val uri = result.await() ?: return PickResult.Cancelled
        return PickResult.Picked(displayName(uri), { open(uri) })
    }

    private suspend fun takePhoto(): PickResult {
        val dir = File(activity.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(activity, activity.packageName + ".files", file)
        val result = CompletableDeferred<Boolean>().also { pendingPhoto = it }
        try {
            camera.launch(uri)
        } catch (e: ActivityNotFoundException) {
            file.delete()
            throw e
        }
        if (!result.await() || !file.isFile) {
            file.delete()
            return PickResult.Cancelled
        }
        return PickResult.Picked(null, { file.inputStream() }, { file.delete() })
    }

    private fun open(uri: Uri): InputStream = try {
        activity.contentResolver.openInputStream(uri) ?: throw IOException("Could not open $uri")
    } catch (e: SecurityException) {
        throw IOException(e)
    }

    /** The name the provider shows for [uri] ([OpenableColumns.DISPLAY_NAME]), or its last path segment. */
    private fun displayName(uri: Uri): String? {
        val name = try {
            activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (e: SecurityException) {
            null
        }
        return name ?: uri.lastPathSegment
    }
}
