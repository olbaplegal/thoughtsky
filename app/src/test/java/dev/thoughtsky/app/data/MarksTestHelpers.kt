package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.NoteMeta
import java.io.File

/**
 * Text of a `.thoughtsky.json` without its `"created"` times (AD-010), which every reload records with the files'
 * real times: tests that check the pinned/locked/archived marks compare this.
 */
fun File.marksText(): String = readText().replace(Regex(""","created":\{[^}]*\}"""), "")

/** [this] without the creation times, for tests that compare only the pinned/locked/archived marks. */
fun NoteMeta.marks(): NoteMeta = copy(created = emptyMap())

/** True when this `.thoughtsky.json` is missing or holds no pinned/locked/archived mark (only creation times, if any). */
fun File.hasNoMarks(): Boolean = !exists() || decodeMeta(readText()).marks() == NoteMeta()
