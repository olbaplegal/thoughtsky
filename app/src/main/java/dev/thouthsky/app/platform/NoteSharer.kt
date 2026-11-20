package dev.thouthsky.app.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent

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

    /** Puts [text] on the clipboard, described as [label]. */
    fun copy(context: Context, label: String, text: String) {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text))
    }
}
