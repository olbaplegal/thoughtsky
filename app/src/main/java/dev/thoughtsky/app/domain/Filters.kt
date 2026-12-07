package dev.thoughtsky.app.domain

import java.time.Instant
import java.time.ZoneId

private val OPEN_TASK = Regex("""^\s*- \[ \] """, RegexOption.MULTILINE)

/** True when some line of [text] is an open task (`- [ ] `), even inside a code block. */
fun hasOpenTask(text: String): Boolean = OPEN_TASK.containsMatchIn(text)

/** True when [modifiedAt] falls on the same calendar day as [now] in [zone]. */
fun isToday(modifiedAt: Long, now: Long, zone: ZoneId): Boolean =
    Instant.ofEpochMilli(modifiedAt).atZone(zone).toLocalDate() ==
        Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

/** Pinned notes first; within each group, most recently modified first. */
fun sortForList(notes: List<Note>, meta: NoteMeta): List<Note> =
    notes.sortedWith(compareBy<Note> { !meta.isPinned(it.fileName) }.thenByDescending { it.modifiedAt })

/** False for an archived note: it shows only under "Arquivo" (never in other lists, counts or search). */
fun isVisible(note: Note, meta: NoteMeta): Boolean = !meta.isArchived(note.fileName)

/** The notes of [notes] that are not archived. */
fun visibleNotes(notes: List<Note>, meta: NoteMeta): List<Note> = notes.filter { isVisible(it, meta) }

/**
 * True when [note] is listed under [selection]: [ListSelection.Archived] holds only archived notes;
 * every other selection only visible ones. [now] and [zone] decide what "Hoje" is.
 */
fun inSelection(note: Note, selection: ListSelection, meta: NoteMeta, now: Long, zone: ZoneId): Boolean {
    if (selection == ListSelection.Archived) return meta.isArchived(note.fileName)
    // The trash lists the notes of `.lixeira/`, never the notes of the folder.
    if (selection == ListSelection.Trash) return false
    if (!isVisible(note, meta)) return false
    return when (selection) {
        ListSelection.All -> true
        ListSelection.Untagged -> note.tags.isEmpty()
        is ListSelection.Tag -> matchesTag(note, selection.path)
        ListSelection.Tasks -> hasOpenTask(note.text)
        ListSelection.Today -> isToday(note.modifiedAt, now, zone)
        ListSelection.Locked -> meta.isLocked(note.fileName)
        ListSelection.Pinned -> meta.isPinned(note.fileName)
        ListSelection.Archived, ListSelection.Trash -> true
    }
}

/** The notes listed under [selection], in the list order chosen ([sortNotes]). */
fun notesIn(
    notes: List<Note>,
    selection: ListSelection,
    meta: NoteMeta,
    now: Long,
    zone: ZoneId,
    sort: NoteSort = NoteSort.MODIFIED,
): List<Note> = sortNotes(notes.filter { inSelection(it, selection, meta, now, zone) }, meta, sort)
