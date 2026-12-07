package dev.thoughtsky.app.data

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * The folded headings of each note (DOBRA-01 AC 3), by file name, kept in [file] on the device
 * (outside the notes folder: the `.md` never changes).
 */
class FoldStore(private val file: File) {
    private val serializer = MapSerializer(String.serializer(), ListSerializer(String.serializer()))
    private var cache: Map<String, List<String>>? = null

    private fun all(): Map<String, List<String>> = cache ?: try {
        if (file.isFile) Json.decodeFromString(serializer, file.readText()) else emptyMap()
    } catch (_: Exception) {
        emptyMap()
    }.also { cache = it }

    /** The heading lines folded in [fileName]. */
    fun read(fileName: String): Set<String> = all()[fileName].orEmpty().toSet()

    /** Keeps [folded] as the folded heading lines of [fileName] (none: forgets the note). */
    fun write(fileName: String, folded: Set<String>) {
        val current = all()
        if (current[fileName].orEmpty().toSet() == folded) return
        val updated = if (folded.isEmpty()) current - fileName else current + (fileName to folded.sorted())
        cache = updated
        try {
            file.writeText(Json.encodeToString(serializer, updated))
        } catch (_: Exception) {
            // Only a convenience: the note then opens unfolded.
        }
    }
}
