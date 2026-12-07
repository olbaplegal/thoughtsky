package dev.thoughtsky.app.data

import java.io.File

/**
 * The note opened last in the editor (INI-01), kept in [file] on the device (outside the notes
 * folder, not a setting: "Compartilhar dados do aplicativo" does not include it).
 */
class LastNoteStore(private val file: File) {
    /** The file name of the last note opened, or null when none was ever opened. */
    fun read(): String? = try {
        file.takeIf { it.isFile }?.readText()?.takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }

    fun write(fileName: String) {
        if (read() == fileName) return
        try {
            file.writeText(fileName)
        } catch (_: Exception) {
            // Not worth bothering the user: the app then opens on the list.
        }
    }
}
