package dev.thoughtsky.app.platform

import android.content.ActivityNotFoundException
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import dev.thoughtsky.app.domain.ExportFormat
import dev.thoughtsky.app.domain.ZIP_MIME
import dev.thoughtsky.app.domain.zipEntryName
import dev.thoughtsky.app.domain.exportFileName
import dev.thoughtsky.app.domain.paginate
import dev.thoughtsky.app.domain.plainTextOf
import dev.thoughtsky.app.domain.titleOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.FilterOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Android's "Salvar como": asks where to create a file. */
interface DocumentCreator {
    /** Stream of the new file the person chose, or null when they cancelled. */
    suspend fun create(suggestedName: String, mime: String): OutputStream?
}

/** Used until an activity provides a real [DocumentCreator]: behaves as cancelled. */
object NoDocumentCreator : DocumentCreator {
    override suspend fun create(suggestedName: String, mime: String): OutputStream? = null
}

/**
 * [DocumentCreator] backed by [ActivityResultContracts.CreateDocument] (one launcher per export mime and the backup's).
 * Build it in the activity's `onCreate`, before it starts. A result that arrives after the
 * activity was recreated has no one waiting for it and is ignored.
 */
class ActivityDocumentCreator(private val activity: ComponentActivity) : DocumentCreator {
    private var pending: CompletableDeferred<Uri?>? = null
    private val launchers = (ExportFormat.entries.map { it.mime } + BACKUP_MIME).associateWith { mime ->
        activity.registerForActivityResult(ActivityResultContracts.CreateDocument(mime)) { uri ->
            pending?.complete(uri)
            pending = null
        }
    }

    override suspend fun create(suggestedName: String, mime: String): OutputStream? {
        val launcher = launchers.getValue(mime)
        val result = CompletableDeferred<Uri?>().also { pending = it }
        launcher.launch(suggestedName)
        val uri = result.await() ?: return null
        return activity.contentResolver.openOutputStream(uri) ?: throw IOException("Could not open $uri")
    }
}

enum class ExportResult { EXPORTED, CANCELLED, FAILED }

/**
 * Exports a note as `.md` (its text), `.txt` ([plainTextOf]) or PDF ([pdfWriter]), or several notes
 * as a zip of those files (MULT-03); the notes themselves are never touched.
 */
class NoteExporter(
    private val creator: DocumentCreator,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val pdfWriter: PdfWriter = A4PdfWriter,
) {
    suspend fun export(text: String, format: ExportFormat): ExportResult =
        save(exportFileName(titleOf(text), format), format.mime) { out -> write(text, format, out) }

    /** Saves [notes] (file name to text, in order) as the zip [name], one file per note in [format]. */
    suspend fun exportZip(notes: List<Pair<String, String>>, format: ExportFormat, name: String): ExportResult =
        save(name, ZIP_MIME) { out ->
            val zip = ZipOutputStream(out, Charsets.UTF_8)
            notes.forEach { (fileName, text) ->
                zip.putNextEntry(ZipEntry(zipEntryName(fileName, format)))
                write(text, format, NotClosing(zip))
                zip.closeEntry()
            }
            zip.finish()
        }

    /** Writes [text] as [format] to [stream]. */
    private fun write(text: String, format: ExportFormat, stream: OutputStream) {
        when (format) {
            ExportFormat.MARKDOWN -> stream.write(text.toByteArray(Charsets.UTF_8))
            ExportFormat.TEXT -> stream.write(plainTextOf(text).toByteArray(Charsets.UTF_8))
            ExportFormat.PDF -> {
                val plain = plainTextOf(text)
                pdfWriter.write(plain.substringBefore('\n'), plain.substringAfter('\n', ""), stream)
            }
        }
    }

    /** Asks where to save [name] ([mime]) and writes it with [content]; cancelling or failing writes nothing more. */
    private suspend fun save(name: String, mime: String, content: (OutputStream) -> Unit): ExportResult {
        val out = try {
            creator.create(name, mime) ?: return ExportResult.CANCELLED
        } catch (e: IOException) {
            return ExportResult.FAILED
        } catch (e: SecurityException) {
            return ExportResult.FAILED // the provider refused the chosen file
        } catch (e: ActivityNotFoundException) {
            return ExportResult.FAILED // no app to "Salvar como"
        }
        return try {
            withContext(ioDispatcher) { out.use(content) }
            ExportResult.EXPORTED
        } catch (e: IOException) {
            ExportResult.FAILED
        } catch (e: SecurityException) {
            ExportResult.FAILED
        }
    }
}

/** [out] that a writer may close without closing [out] (an entry of a zip). */
private class NotClosing(out: OutputStream) : FilterOutputStream(out) {
    override fun write(b: ByteArray, off: Int, len: Int) = out.write(b, off, len)
    override fun close() = flush()
}

/** Draws the PDF of an export. */
interface PdfWriter {
    /** Writes a PDF of [title] and [body] (plain text) to [out]. */
    fun write(title: String, body: String, out: OutputStream)
}

/** Lines of an A4 export: the wrapped title (first page only) and the wrapped body lines of each page. */
data class PdfLayout(val titleLines: List<String>, val pages: List<List<String>>)

/** A4 PDF: the title in bold 18 pt, then the body in 12 pt, wrapped to the page and continued on new pages. */
object A4PdfWriter : PdfWriter {
    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842
    const val MARGIN = 56
    private const val TITLE_SIZE = 18f
    private const val BODY_SIZE = 12f
    private const val TITLE_GAP = 12f

    private val titlePaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
        textSize = TITLE_SIZE
        typeface = Typeface.DEFAULT_BOLD
    }
    private val bodyPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { textSize = BODY_SIZE }

    /** Wraps [title] and [body] to the page width (measured by Android) and splits the body into pages. */
    fun layout(title: String, body: String): PdfLayout {
        val width = PAGE_WIDTH - 2 * MARGIN
        val titleLines = wrap(title, titlePaint, width)
        val titleHeight = titleLines.size * titlePaint.fontSpacing + TITLE_GAP
        return PdfLayout(titleLines, pdfPages(wrap(body, bodyPaint, width), bodyPaint.fontSpacing, titleHeight))
    }

    override fun write(title: String, body: String, out: OutputStream) {
        val (titleLines, pages) = layout(title, body)
        val document = PdfDocument()
        try {
            pages.forEachIndexed { index, lines ->
                val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create())
                var top = MARGIN.toFloat()
                if (index == 0) {
                    titleLines.forEach { line ->
                        page.canvas.drawText(line, MARGIN.toFloat(), top - titlePaint.ascent(), titlePaint)
                        top += titlePaint.fontSpacing
                    }
                    top += TITLE_GAP
                }
                lines.forEach { line ->
                    page.canvas.drawText(line, MARGIN.toFloat(), top - bodyPaint.ascent(), bodyPaint)
                    top += bodyPaint.fontSpacing
                }
                document.finishPage(page)
            }
            document.writeTo(out)
        } finally {
            document.close()
        }
    }

    /** [text] split into the lines it takes at [width] points in [paint] (its own line breaks kept). */
    private fun wrap(text: String, paint: TextPaint, width: Int): List<String> {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width).build()
        return (0 until layout.lineCount).map { text.substring(layout.getLineStart(it), layout.getLineEnd(it)).trimEnd('\n') }
    }
}

/**
 * Body lines per A4 page, each [lineHeight] high: the first page loses [titleHeight] to the title.
 * Every line is kept, in order.
 */
internal fun pdfPages(lines: List<String>, lineHeight: Float, titleHeight: Float): List<List<String>> {
    val usable = A4PdfWriter.PAGE_HEIGHT - 2f * A4PdfWriter.MARGIN
    val perPage = (usable / lineHeight).toInt().coerceAtLeast(1)
    val onFirst = ((usable - titleHeight) / lineHeight).toInt().coerceIn(0, lines.size)
    val rest = lines.drop(onFirst)
    return listOf(lines.take(onFirst)) + if (rest.isEmpty()) emptyList() else paginate(rest, perPage)
}
