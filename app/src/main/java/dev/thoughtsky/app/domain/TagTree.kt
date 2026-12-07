package dev.thoughtsky.app.domain

data class TagNode(
    val name: String,
    val path: String,
    val count: Int,
    val children: List<TagNode>,
)

sealed interface ListSelection {
    data object All : ListSelection
    data object Untagged : ListSelection
    /** Notes with at least one open task (`- [ ] `). */
    data object Tasks : ListSelection
    /** Notes modified today. */
    data object Today : ListSelection
    data object Locked : ListSelection
    data object Pinned : ListSelection
    data class Tag(val path: String) : ListSelection
    /** Archived notes only (they show nowhere else). */
    data object Archived : ListSelection
    /** The notes in the trash (`.lixeira/`), listed like a category (VIS-04). */
    data object Trash : ListSelection
}

private class MutableTagNode(val name: String, val path: String) {
    val noteIndexes = mutableSetOf<Int>()
    val children = linkedMapOf<String, MutableTagNode>()

    fun toTagNode(): TagNode = TagNode(name, path, noteIndexes.size, sorted(children.values))
}

private fun sorted(nodes: Collection<MutableTagNode>): List<TagNode> =
    nodes.sortedBy { it.name.lowercase() }.map { it.toTagNode() }

/**
 * Tag tree for the drawer. Each node counts the notes that have its tag or any subtag.
 * Tags differing only in case are merged; the first spelling seen is shown.
 */
/** Every tag path of [notes], parents before their subtags (e.g. `casa`, `casa/compras`). */
fun tagPaths(notes: List<Note>): List<String> = paths(buildTagTree(notes))

private fun paths(nodes: List<TagNode>): List<String> = nodes.flatMap { listOf(it.path) + paths(it.children) }

fun buildTagTree(notes: List<Note>): List<TagNode> {
    val roots = linkedMapOf<String, MutableTagNode>()
    notes.forEachIndexed { index, note ->
        for (tag in note.tags) {
            var level = roots
            var path = ""
            for (segment in tag.split('/')) {
                val node = level.getOrPut(segment.lowercase()) {
                    MutableTagNode(segment, if (path.isEmpty()) segment else "$path/$segment")
                }
                node.noteIndexes += index
                path = node.path
                level = node.children
            }
        }
    }
    return sorted(roots.values)
}

/** True when [note] has the tag [path] or a subtag of it (ignoring case). */
fun matchesTag(note: Note, path: String): Boolean {
    val wanted = path.lowercase()
    return note.tags.any {
        val tag = it.lowercase()
        tag == wanted || tag.startsWith("$wanted/")
    }
}
