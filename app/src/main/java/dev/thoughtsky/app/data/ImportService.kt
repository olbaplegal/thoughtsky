package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.baseFileName
import dev.thoughtsky.app.domain.tagRanges
import dev.thoughtsky.app.domain.titleOf
import dev.thoughtsky.app.domain.uniqueFileName
import java.io.IOException
import java.io.InputStream

/** The two switches of Configurações › Importação (IMP-01 AC 3 and AC 4). */
data class ImportOptions(val useFileName: Boolean = false, val avoidAccidentalTags: Boolean = false)

/** How many files became notes and how many were skipped because they could not be read or written. */
data class ImportResult(val ok: Int, val failed: Int)

private val IMPORTED_EXTENSIONS = listOf(".md", ".txt")

/**
 * The note text for the file [fileName] with [text]: with [ImportOptions.avoidAccidentalTags] every `#`
 * that would form a tag becomes `\#`; with [ImportOptions.useFileName] the first line becomes
 * `# <name without extension>` unless it already is.
 */
fun importedText(fileName: String, text: String, options: ImportOptions): String {
    var result = text
    if (options.avoidAccidentalTags) {
        val escaped = StringBuilder(result)
        tagRanges(result).asReversed().forEach { escaped.insert(it.first, '\\') }
        result = escaped.toString()
    }
    if (options.useFileName) {
        val title = "# " + nameWithoutExtension(fileName)
        if (result.lineSequence().first().trimEnd() != title) {
            result = if (result.isEmpty()) title else "$title\n$result"
        }
    }
    return result
}

private fun nameWithoutExtension(fileName: String): String {
    val ext = IMPORTED_EXTENSIONS.firstOrNull { fileName.endsWith(it, ignoreCase = true) } ?: return fileName
    return fileName.dropLast(ext.length)
}

/**
 * Imports `.md` and `.txt` files as notes (IMP-01): one note per file, named by the title rule
 * (` 2`, ` 3`… on collision). Runs under the [repository] lock, which re-reads the lists afterwards.
 */
class ImportService(
    private val repository: NoteRepository,
    private val store: NoteFileStore,
) {

    /**
     * Imports [files] (display name → content, each stream is closed here) with [options]; a file whose name
     * does not end in `.md` or `.txt` (any case) is not imported and counts as failed.
     */
    suspend fun import(files: List<Pair<String, InputStream>>, options: ImportOptions): ImportResult =
        repository.exclusive {
            var ok = 0
            var failed = 0
            for ((name, input) in files) {
                if (IMPORTED_EXTENSIONS.none { name.endsWith(it, ignoreCase = true) }) {
                    input.close()
                    failed++
                    continue
                }
                try {
                    // Invalid UTF-8 bytes become `�`, as when reading a note.
                    val text = importedText(name, String(input.use { it.readBytes() }, Charsets.UTF_8), options)
                    val target = uniqueFileName(baseFileName(titleOf(text)), store.noteNames(), null)
                    store.write(target, text)
                    ok++
                } catch (e: IOException) {
                    failed++
                }
            }
            ImportResult(ok, failed)
        }
}
