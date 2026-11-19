package dev.thouthsky.app.domain

/** Prefix of the keys of notes in the trash: `.lixeira/<name>`. */
const val TRASH_PREFIX = ".lixeira/"

/**
 * Pinned and locked notes, by file name. Notes in the trash are keyed as `.lixeira/<name>`
 * so they never collide with a live note of the same name.
 */
data class NoteMeta(
    val pinned: Set<String> = emptySet(),
    val locked: Set<String> = emptySet(),
) {
    fun isPinned(name: String) = name in pinned

    fun isLocked(name: String) = name in locked

    fun withPinned(name: String, on: Boolean) = copy(pinned = pinned.toggled(name, on))

    fun withLocked(name: String, on: Boolean) = copy(locked = locked.toggled(name, on))

    /** Moves both marks of [from] to [to]. */
    fun renamed(from: String, to: String) =
        copy(pinned = pinned.moved(from, to), locked = locked.moved(from, to))

    /** Drops both marks of [name]. */
    fun removed(name: String) = copy(pinned = pinned - name, locked = locked - name)

    private fun Set<String>.toggled(name: String, on: Boolean) = if (on) this + name else this - name

    private fun Set<String>.moved(from: String, to: String) = if (from in this) this - from + to else this
}
