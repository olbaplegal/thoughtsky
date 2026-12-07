package dev.thoughtsky.app.platform

import java.io.File

/** Test file opener: records the files opened and answers [opens]. */
class FakeFileOpener : FileOpener {
    val opened = mutableListOf<File>()

    /** What [open] returns: false means no app handles the file. */
    var opens = true

    override fun open(file: File): Boolean {
        opened += file
        return opens
    }
}
