package dev.thoughtsky.app.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Folder of the attachments, inside the notes folder (AD-007). */
const val ATTACHMENTS_DIR = "anexos"

private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "gif", "webp", "bmp", "heic", "heif")

/** A line that is only a link: `![](path)` (image) or `[text](path)` (file). */
private val LINK_LINE = Regex("""^(!?)\[[^\]]*]\(([^)\s]+)\)$""")
private val ANY_LINK = Regex("""(!?)\[[^\]]*]\(([^)\s]+)\)""")
private val PERCENT = Regex("""(?:%[0-9A-Fa-f]{2})+""")
private val URL_SCHEME = Regex("""^[A-Za-z][A-Za-z0-9+.-]*:""")
private val CAMERA_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss")

/** A line of a note holding only a link to a file. [path] is decoded and relative to the notes folder. */
data class AttachmentLine(val start: Int, val end: Int, val path: String, val image: Boolean)

/** True when [name] ends in an image extension (png, jpg, jpeg, gif, webp, bmp, heic, heif), any case. */
fun isImageName(name: String): Boolean {
    val dot = name.lastIndexOf('.')
    return dot >= 0 && name.substring(dot + 1).lowercase() in IMAGE_EXTENSIONS
}

/** `![](anexos/a%20b.jpg)` for an image, `[a b.pdf](anexos/a%20b.pdf)` for any other file. */
fun attachmentMarkdown(name: String): String {
    val encoded = name.replace("%", "%25").replace(" ", "%20").replace("(", "%28").replace(")", "%29")
    val link = "$ATTACHMENTS_DIR/$encoded"
    return if (isImageName(name)) "![]($link)" else "[$name]($link)"
}

private fun decodePath(path: String): String = PERCENT.replace(path) { match ->
    val hex = match.value
    val bytes = ByteArray(hex.length / 3) { hex.substring(it * 3 + 1, it * 3 + 3).toInt(16).toByte() }
    String(bytes, Charsets.UTF_8)
}

/** A relative path: not `scheme:` (http, https…), not absolute. */
private fun isRelative(path: String) = !URL_SCHEME.containsMatchIn(path) && !path.startsWith("/")

/** The lines (but the title, the first non-blank one) that are only a link to a relative path. */
fun attachmentLines(text: String): List<AttachmentLine> {
    val result = mutableListOf<AttachmentLine>()
    var start = 0
    var seenTitle = false
    for (line in text.split('\n')) {
        val end = start + line.length
        if (line.isNotBlank()) {
            if (!seenTitle) {
                seenTitle = true
            } else {
                val match = LINK_LINE.matchEntire(line)
                if (match != null && isRelative(match.groupValues[2])) {
                    result += AttachmentLine(start, end, decodePath(match.groupValues[2]), match.groupValues[1] == "!")
                }
            }
        }
        start = end + 1
    }
    return result
}

/** Names in [ATTACHMENTS_DIR] cited by any link of [text], in a line of their own or not. */
fun referencedAttachments(text: String): Set<String> =
    ANY_LINK.findAll(text).mapNotNull { match ->
        val path = match.groupValues[2].takeIf(::isRelative)?.let(::decodePath) ?: return@mapNotNull null
        path.removePrefix("$ATTACHMENTS_DIR/").takeIf { it != path && it.isNotEmpty() && '/' !in it }
    }.toSet()

/** The decoded path of the first image link of [text], or null. */
fun firstImagePath(text: String): String? =
    ANY_LINK.findAll(text).firstOrNull { it.groupValues[1] == "!" && isRelative(it.groupValues[2]) }
        ?.let { decodePath(it.groupValues[2]) }

/** [name], or `name 2.ext`, `name 3.ext`… when it is in [taken]; case is ignored. */
fun uniqueAttachmentName(name: String, taken: Set<String>): String {
    val occupied = taken.map { it.lowercase() }.toSet()
    val dot = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
    val base = name.substring(0, dot)
    val extension = name.substring(dot)
    var candidate = name
    var n = 2
    while (candidate.lowercase() in occupied) {
        candidate = "$base $n$extension"
        n++
    }
    return candidate
}

/** `Foto 2026-11-23 14-05-33.jpg` for the moment [now] (epoch millis) in [zone]. */
fun cameraPhotoName(now: Long, zone: ZoneId): String =
    "Foto ${CAMERA_FORMAT.format(Instant.ofEpochMilli(now).atZone(zone))}.jpg"
