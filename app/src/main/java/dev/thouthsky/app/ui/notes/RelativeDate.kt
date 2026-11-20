package dev.thouthsky.app.ui.notes

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private val MONTHS = listOf("jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez")

/**
 * Modification date as shown in the list: "Agora", "5 min atrás", "3 h atrás", "Ontem",
 * "2 dias atrás" (up to a week), then "15 nov" (or "15 nov 2025" in another year).
 */
fun relativeDate(modifiedAt: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val minutes = (now - modifiedAt) / 60_000
    val day = Instant.ofEpochMilli(modifiedAt).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(day, today)
    return when {
        minutes < 1 -> "Agora"
        minutes < 60 -> "$minutes min atrás"
        days <= 0L -> "${minutes / 60} h atrás"
        days == 1L -> "Ontem"
        days < 7 -> "$days dias atrás"
        else -> day.short(withYear = day.year != today.year)
    }
}

/** Modification date for the list: ISO 8601 (`2026-11-19`, in [zone]) when [iso], else [relativeDate]. */
fun listDate(modifiedAt: Long, now: Long, zone: ZoneId = ZoneId.systemDefault(), iso: Boolean): String =
    if (iso) Instant.ofEpochMilli(modifiedAt).atZone(zone).toLocalDate().toString() else relativeDate(modifiedAt, now, zone)

private fun LocalDate.short(withYear: Boolean) =
    "$dayOfMonth ${MONTHS[monthValue - 1]}" + if (withYear) " $year" else ""
