package dev.thoughtsky.app.ui.editor

import dev.thoughtsky.app.R
import dev.thoughtsky.app.platform.Texts
import android.content.Context
import dev.thoughtsky.app.domain.plainTextOf
import dev.thoughtsky.app.domain.stripTags
import dev.thoughtsky.app.domain.titleOf
import dev.thoughtsky.app.platform.ExportResult
import dev.thoughtsky.app.platform.NoteSharer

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

    /** Copies [text] as [format] (without tags unless [keepTags]); the caller confirms with "Copiado". */
    fun copy(context: Context, text: String, format: CopyFormat, keepTags: Boolean) {
        val copied = exportedText(text, keepTags)
        NoteSharer.copy(context, titleOf(copied), if (format == CopyFormat.MARKDOWN) copied else plainTextOf(copied))
    }

    /** What to say after an export: "Exportado", "Não foi possível exportar." or nothing when cancelled. */
    fun exportMessage(result: ExportResult, texts: Texts): String? = when (result) {
        ExportResult.EXPORTED -> texts.get(R.string.exported)
        ExportResult.FAILED -> texts.get(R.string.export_failed)
        ExportResult.CANCELLED -> null
    }
}
