package dev.thouthsky.app.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val INFO_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

/** Date of the note-info panel: `19/11/2026 14:05` (day/month/year, 24 h) in [zone]. */
fun infoDate(millis: Long, zone: ZoneId): String = INFO_DATE.format(Instant.ofEpochMilli(millis).atZone(zone))
