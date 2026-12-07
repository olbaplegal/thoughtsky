package dev.thoughtsky.app.data

import dev.thoughtsky.app.domain.NoteMeta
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
const val META_FILE_NAME = ".thoughtsky.json"

/** The marks file of the app's misspelled name, used before 2026-12-07: adopted by [MetaStore], accepted by the restore. */
const val OLD_META_FILE_NAME = ".thouthsky.json"
private const val VERSION = 1

@OptIn(ExperimentalSerializationApi::class)
@Serializable
private data class MetaFile(
    val version: Int = VERSION,
    val pinned: List<String> = emptyList(),
    val locked: List<String> = emptyList(),
    /** Left out of the file while empty, so files without archived notes keep the old format. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val archived: List<String> = emptyList(),
    /** When each note was created (epoch millis, AD-010); left out while empty, like [archived]. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val created: Map<String, Long> = emptyMap(),
)

private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

/**
 * The marks stored in the text of a `.thoughtsky.json`.
 * @throws SerializationException or [IllegalArgumentException] when [text] is not a valid marks file.
 */
fun decodeMeta(text: String): NoteMeta {
    val stored = json.decodeFromString<MetaFile>(text)
    return NoteMeta(pinned = stored.pinned.toSet(), locked = stored.locked.toSet(), archived = stored.archived.toSet(), created = stored.created)
}

/**
 * Blocking I/O for `.thoughtsky.json` in the notes folder [root] (AD-004). A `.thoughtsky.json` of before the rename
 * is renamed to it on the first read or write, unless the new one already exists (then the old one is left alone).
 */
class MetaStore(private val root: File) {

    private val file = File(root, META_FILE_NAME)

    private fun adoptOld() {
        val old = File(root, OLD_META_FILE_NAME)
        if (!file.exists() && old.isFile && !old.renameTo(file)) {
            Logger.getLogger("MetaStore").log(Level.WARNING, "Could not rename $old to $file")
        }
    }

    /** The stored marks; empty when the file is missing or invalid (never throws for those). */
    fun read(): NoteMeta {
        adoptOld()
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

    /** Writes [meta] to a `.tmp` file, then renames it over `.thoughtsky.json` (atomic replace). */
    fun write(meta: NoteMeta) {
        adoptOld()
        val text = json.encodeToString(MetaFile.serializer(), MetaFile(VERSION, meta.pinned.sorted(), meta.locked.sorted(), meta.archived.sorted(), meta.created.toSortedMap()))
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
