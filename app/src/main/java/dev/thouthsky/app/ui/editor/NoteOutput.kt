package dev.thouthsky.app.ui.editor

import android.content.Context
import dev.thouthsky.app.domain.plainTextOf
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

    /** Copies [text] as [format]; the caller confirms with [COPIED_MESSAGE]. */
    fun copy(context: Context, text: String, format: CopyFormat) {
        NoteSharer.copy(context, titleOf(text), if (format == CopyFormat.MARKDOWN) text else plainTextOf(text))
    }

    /** What to say after an export: "Exportado", "Não foi possível exportar." or nothing when cancelled. */
    fun exportMessage(result: ExportResult): String? = when (result) {
        ExportResult.EXPORTED -> EXPORTED_MESSAGE
        ExportResult.FAILED -> EXPORT_FAILED_MESSAGE
        ExportResult.CANCELLED -> null
    }
}
