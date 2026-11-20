package dev.thouthsky.app.data

import dev.thouthsky.app.domain.NoteMeta
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.util.logging.Level
import java.util.logging.Logger

/** Name of the marks file in the notes folder (AD-004). */
const val META_FILE_NAME = ".thouthsky.json"
private const val VERSION = 1

@OptIn(ExperimentalSerializationApi::class)
@Serializable
private data class MetaFile(
    val version: Int = VERSION,
    val pinned: List<String> = emptyList(),
    val locked: List<String> = emptyList(),
    /** Left out of the file while empty, so files without archived notes keep the old format. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val archived: List<String> = emptyList(),
)

private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

/**
 * The marks stored in the text of a `.thouthsky.json`.
 * @throws SerializationException or [IllegalArgumentException] when [text] is not a valid marks file.
 */
fun decodeMeta(text: String): NoteMeta {
    val stored = json.decodeFromString<MetaFile>(text)
    return NoteMeta(pinned = stored.pinned.toSet(), locked = stored.locked.toSet(), archived = stored.archived.toSet())
}

/** Blocking I/O for `.thouthsky.json` in the notes folder [root] (AD-004). */
class MetaStore(private val root: File) {

    private val file = File(root, META_FILE_NAME)

    /** The stored marks; empty when the file is missing or invalid (never throws for those). */
    fun read(): NoteMeta {
        if (!file.isFile) return NoteMeta()
        return try {
            decodeMeta(String(file.readBytes(), Charsets.UTF_8))
        } catch (e: SerializationException) {
            invalid(e)
        } catch (e: IllegalArgumentException) {
            invalid(e)
        } catch (e: IOException) {
            invalid(e)
        }
    }

    /** Writes [meta] to a `.tmp` file, then renames it over `.thouthsky.json` (atomic replace). */
    fun write(meta: NoteMeta) {
        val text = json.encodeToString(MetaFile.serializer(), MetaFile(VERSION, meta.pinned.sorted(), meta.locked.sorted(), meta.archived.sorted()))
        val tmp = File(root, "$META_FILE_NAME.tmp")
        try {
            tmp.writeBytes(text.toByteArray(Charsets.UTF_8))
            if (!tmp.renameTo(file)) throw IOException("Could not move $tmp to $file")
        } finally {
            tmp.delete()
        }
    }

    private fun invalid(e: Exception): NoteMeta {
        Logger.getLogger("MetaStore").log(Level.WARNING, "Ignoring invalid $file", e)
        return NoteMeta()
    }
}
