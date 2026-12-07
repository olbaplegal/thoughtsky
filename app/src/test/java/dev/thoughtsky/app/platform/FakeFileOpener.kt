package dev.thoughtsky.app.platform

import dev.thoughtsky.app.data.StoredFile

/** Test file opener: records the files opened and answers [opens]. */
class FakeFileOpener : FileOpener {
    val opened = mutableListOf<StoredFile>()

    /** What [open] returns: false means no app handles the file. */
    var opens = true

    override fun open(file: StoredFile): Boolean {
        opened += file
        return opens
    }
}
