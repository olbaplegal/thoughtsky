package dev.thoughtsky.app.domain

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
    private val previewText: PreviewText by lazy { previewParts(text) }
    val preview: String get() = previewText.text
    /** Positions in [preview] of the links' shown text, painted in the link color (LINK-05). */
    val previewLinks: List<IntRange> get() = previewText.links
}
