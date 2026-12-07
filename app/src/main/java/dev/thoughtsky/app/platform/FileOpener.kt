package dev.thoughtsky.app.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File

/** Opens an attachment in the app the system picks for its type. */
interface FileOpener {
    /** Opens [file]; false when no app handles its type. */
    fun open(file: File): Boolean
}

/** Used until an activity provides a real [FileOpener]: nothing opens. */
object NoFileOpener : FileOpener {
    override fun open(file: File): Boolean = false
}

/** [FileOpener] with `ACTION_VIEW` over the app's FileProvider and the MIME type of the extension. */
class ActivityFileOpener(private val context: Context) : FileOpener {
    override fun open(file: File): Boolean {
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"
        val uri = try {
            FileProvider.getUriForFile(context, context.packageName + ".files", file)
        } catch (e: IllegalArgumentException) {
            return false
        }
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
