package dev.thoughtsky.app.domain

/**
 * [notes] in list order for [sort], pinned notes always first (SORT-01). [keyPrefix] goes before the
 * file name when looking up the pin (`.lixeira/` for the trash).
 * - MODIFIED: most recently modified first;
 * - CREATED: most recently created first, ties by the most recent modification;
 * - TITLE: A–Z ignoring case and accents ([fold]), ties by the most recent modification.
 */
fun sortNotes(notes: List<Note>, meta: NoteMeta, sort: NoteSort, keyPrefix: String = ""): List<Note> {
    val pinnedFirst = compareBy<Note> { !meta.isPinned(keyPrefix + it.fileName) }
    val order = when (sort) {
        NoteSort.MODIFIED -> pinnedFirst.thenByDescending { it.modifiedAt }
        NoteSort.CREATED -> pinnedFirst.thenByDescending<Note> { it.createdAt }.thenByDescending { it.modifiedAt }
        NoteSort.TITLE -> pinnedFirst.thenBy<Note> { fold(it.title) }.thenByDescending { it.modifiedAt }
    }
    return notes.sortedWith(order)
}

/**
 * [nodes] and the subtags of every level ordered by [order] (VIS-06 AC 6):
 * - TITLE: A–Z ignoring case and accents;
 * - COUNT: most notes first, ties by title;
 * - RECENT: the tag whose most recently modified note (among [notes], with the tag or a subtag)
 *   was modified last comes first, ties by title.
 */
fun orderTags(nodes: List<TagNode>, order: TagOrder, notes: List<Note>): List<TagNode> {
    val byTitle = compareBy<TagNode> { fold(it.name) }
    val comparator = when (order) {
        TagOrder.TITLE -> byTitle
        TagOrder.COUNT -> compareByDescending<TagNode> { it.count }.then(byTitle)
        TagOrder.RECENT -> {
            val lastUse = { node: TagNode -> notes.filter { matchesTag(it, node.path) }.maxOfOrNull { it.modifiedAt } ?: Long.MIN_VALUE }
            compareByDescending(lastUse).then(byTitle)
        }
    }
    return nodes.sortedWith(comparator).map { it.copy(children = orderTags(it.children, order, notes)) }
}
