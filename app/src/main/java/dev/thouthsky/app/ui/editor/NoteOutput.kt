package dev.thouthsky.app.ui.editor

import android.content.Context
import dev.thouthsky.app.domain.plainTextOf
import dev.thouthsky.app.domain.stripTags
import dev.thouthsky.app.domain.titleOf
import dev.thouthsky.app.platform.ExportResult
import dev.thouthsky.app.platform.NoteSharer

/**
 * Compartilhar, Copiar como and the message of Exportar, shared by the editor's ⋮ and the list's
 * long press (VIS-05 AC 2: the same texts, names and messages).
 */
internal object NoteOutput {
    /** Opens the share sheet with the note's markdown and its title as the subject. */
    fun share(context: Context, text: String) = NoteSharer.share(context, titleOf(text), text)

    /**
     * The text that Exportar and Copiar como work on (GER-08 AC 7): the note's text, or without its
     * `#tags` when "Manter etiquetas na exportação" ([keepTags]) is off.
     */
    fun exportedText(text: String, keepTags: Boolean): String = if (keepTags) text else stripTags(text)

    /** Copies [text] as [format] (without tags unless [keepTags]); the caller confirms with [COPIED_MESSAGE]. */
    fun copy(context: Context, text: String, format: CopyFormat, keepTags: Boolean) {
        val copied = exportedText(text, keepTags)
        NoteSharer.copy(context, titleOf(copied), if (format == CopyFormat.MARKDOWN) copied else plainTextOf(copied))
    }

    /** What to say after an export: "Exportado", "Não foi possível exportar." or nothing when cancelled. */
    fun exportMessage(result: ExportResult): String? = when (result) {
        ExportResult.EXPORTED -> EXPORTED_MESSAGE
        ExportResult.FAILED -> EXPORT_FAILED_MESSAGE
        ExportResult.CANCELLED -> null
    }
}
