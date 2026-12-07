package dev.thoughtsky.app.data

import java.io.File

/** Name of the notes folder in Documents. */
const val NOTES_FOLDER = "Thoughtsky"

/** Folder of the app's misspelled name, used before 2026-11-22. */
const val OLD_NOTES_FOLDER = "Thouthsky"

/** Syncthing's own entries in a synced folder; they never count as content and are kept. */
private val SYNC_ENTRIES = setOf(".stfolder", ".stversions", ".stignore")

/**
 * The notes folder inside [documents]: `Thoughtsky`. A `Thouthsky` folder of before the rename is
 * moved there when `Thoughtsky` is missing or holds nothing but Syncthing's entries (which stay,
 * so the sync keeps working). When both hold files nothing is moved or mixed: the app keeps
 * using `Thouthsky` until the other one is cleared.
 */
fun resolveNotesFolder(documents: File): File {
    val folder = File(documents, NOTES_FOLDER)
    val old = File(documents, OLD_NOTES_FOLDER)
    if (!old.isDirectory) return folder
    if (!folder.exists()) return if (old.renameTo(folder)) folder else old
    val present = folder.list() ?: return old
    if (present.any { it !in SYNC_ENTRIES }) return old
    val entries = old.listFiles() ?: return old
    if (entries.any { it.name in present }) return old
    entries.forEach { if (!it.renameTo(File(folder, it.name))) return old }
    old.delete()
    return folder
}
