package dev.thoughtsky.app.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import dev.thoughtsky.app.domain.ZIP_MIME
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Folder of the cache (declared in `res/xml/shared_files.xml`) for the files given to the share sheet. */
private const val SHARED_DIR = "compartilhar"

/** Sends a note to another app (Android share sheet) or to the clipboard. */
object NoteSharer {
    /** Opens the share sheet with [text] (the note's markdown) and [title] as the subject. */
    fun share(context: Context, title: String, text: String) {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, text)
            .putExtra(Intent.EXTRA_SUBJECT, title)
        context.startActivity(Intent.createChooser(send, null))
    }

    /**
     * Opens the share sheet with a file [name] holding [text] (ADV-01 AC 2): written to the cache folder
     * `compartilhar/` and sent as [Intent.EXTRA_STREAM] through the app's FileProvider.
     */
    fun shareFile(context: Context, name: String, mime: String, text: String) {
        val file = File(context.cacheDir, SHARED_DIR).apply { mkdirs() }.resolve(name)
        file.writeText(text)
        send(context, name, mime, file)
    }

    /** Opens the share sheet with [file] as [Intent.EXTRA_STREAM], through the app's FileProvider. */
    private fun send(context: Context, name: String, mime: String, file: File) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType(mime)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(name, uri)
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    /** Opens the share sheet with the zip [name] holding each note (file name to text) as it is (MULT-02). */
    fun shareZip(context: Context, name: String, notes: List<Pair<String, String>>) {
        val file = File(context.cacheDir, SHARED_DIR).apply { mkdirs() }.resolve(name)
        ZipOutputStream(file.outputStream(), Charsets.UTF_8).use { zip ->
            notes.forEach { (fileName, text) ->
                zip.putNextEntry(ZipEntry(fileName))
                zip.write(text.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        send(context, name, ZIP_MIME, file)
    }

    /** Puts [text] on the clipboard, described as [label]. */
    fun copy(context: Context, label: String, text: String) {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text))
    }
}
