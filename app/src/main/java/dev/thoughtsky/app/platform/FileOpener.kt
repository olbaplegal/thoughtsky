package dev.thoughtsky.app.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import dev.thoughtsky.app.data.StoredFile

/** Opens an attachment in the app the system picks for its type. */
interface FileOpener {
    /** Opens [file]; false when no app handles its type. */
    fun open(file: StoredFile): Boolean
}

/** Used until an activity provides a real [FileOpener]: nothing opens. */
object NoFileOpener : FileOpener {
    override fun open(file: StoredFile): Boolean = false
}

/**
 * [FileOpener] with `ACTION_VIEW` and the MIME type of the extension, over the address of the picked folder (AD-011)
 * or, for a plain file, the app's FileProvider; the viewer gets a read grant.
 */
class ActivityFileOpener(private val context: Context) : FileOpener {
    override fun open(file: StoredFile): Boolean {
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"
        val uri = file.contentUri()?.let(Uri::parse) ?: file.localFile()?.let {
            try {
                FileProvider.getUriForFile(context, context.packageName + ".files", it)
            } catch (e: IllegalArgumentException) {
                null
            }
        } ?: return false
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}
