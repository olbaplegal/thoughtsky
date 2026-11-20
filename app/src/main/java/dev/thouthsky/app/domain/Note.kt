package dev.thouthsky.app.domain

/**
 * A note is one `.md` file; title, tags and preview are derived from its text and never stored.
 * [createdAt] is the file's creation time, or [modifiedAt] when the storage does not report one.
 */
data class Note(
    val fileName: String,
    val text: String,
    val modifiedAt: Long,
    val createdAt: Long = modifiedAt,
) {
    val title: String by lazy { titleOf(text) }
    val tags: List<String> by lazy { tagsOf(text) }
    val preview: String by lazy { previewOf(text) }
}
