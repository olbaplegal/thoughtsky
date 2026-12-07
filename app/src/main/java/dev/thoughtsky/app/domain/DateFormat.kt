package dev.thoughtsky.app.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Date of the note-info panel: `19/11/2026 14:05` (day/month/year, 24 h; [pattern] in English: month first) in [zone]. */
fun infoDate(millis: Long, zone: ZoneId, pattern: String = "dd/MM/yyyy HH:mm"): String =
    DateTimeFormatter.ofPattern(pattern).format(Instant.ofEpochMilli(millis).atZone(zone))
