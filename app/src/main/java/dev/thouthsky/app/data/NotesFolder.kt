package dev.thouthsky.app.data

import java.io.File

/** Name of the notes folder in Documents. */
const val NOTES_FOLDER = "Thoughtsky"

/** Folder of the app's misspelled name, used before 2026-11-22. */
const val OLD_NOTES_FOLDER = "Thouthsky"

/**
 * The notes folder inside [documents]: `Thoughtsky`. A `Thouthsky` folder of before the rename is
 * moved there when `Thoughtsky` is missing or empty. When both hold files nothing is moved or
 * mixed: the app keeps using `Thouthsky` until the other one is cleared.
 */
fun resolveNotesFolder(documents: File): File {
    val folder = File(documents, NOTES_FOLDER)
    val old = File(documents, OLD_NOTES_FOLDER)
    if (!old.isDirectory) return folder
    if (folder.isDirectory && folder.list()?.isEmpty() == true) folder.delete()
    if (folder.exists()) return old
    return if (old.renameTo(folder)) folder else old
}
