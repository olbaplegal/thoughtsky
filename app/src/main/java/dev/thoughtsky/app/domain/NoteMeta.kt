package dev.thoughtsky.app.domain

/** Prefix of the keys of notes in the trash: `.lixeira/<name>`. */
const val TRASH_PREFIX = ".lixeira/"

/**
 * Pinned, locked and archived notes, by file name. Notes in the trash are keyed as `.lixeira/<name>`
 * so they never collide with a live note of the same name.
 */
data class NoteMeta(
    val pinned: Set<String> = emptySet(),
    val locked: Set<String> = emptySet(),
    val archived: Set<String> = emptySet(),
) {
    fun isPinned(name: String) = name in pinned

    fun isLocked(name: String) = name in locked

    fun isArchived(name: String) = name in archived

    fun withPinned(name: String, on: Boolean) = copy(pinned = pinned.toggled(name, on))

    fun withLocked(name: String, on: Boolean) = copy(locked = locked.toggled(name, on))

    fun withArchived(name: String, on: Boolean) = copy(archived = archived.toggled(name, on))

    /** Moves every mark of [from] to [to]. */
    fun renamed(from: String, to: String) =
        copy(pinned = pinned.moved(from, to), locked = locked.moved(from, to), archived = archived.moved(from, to))

    /** Drops every mark of [name]. */
    fun removed(name: String) = copy(pinned = pinned - name, locked = locked - name, archived = archived - name)

    /** Keeps only the marks whose name satisfies [keep]. */
    fun filterNames(keep: (String) -> Boolean) =
        NoteMeta(pinned.filter(keep).toSet(), locked.filter(keep).toSet(), archived.filter(keep).toSet())

    private fun Set<String>.toggled(name: String, on: Boolean) = if (on) this + name else this - name

    private fun Set<String>.moved(from: String, to: String) = if (from in this) this - from + to else this
}
