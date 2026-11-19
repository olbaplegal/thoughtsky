package dev.thouthsky.app.domain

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
