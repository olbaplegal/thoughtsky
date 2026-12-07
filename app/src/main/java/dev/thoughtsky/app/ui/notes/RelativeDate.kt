package dev.thoughtsky.app.ui.notes

import dev.thoughtsky.app.R
import dev.thoughtsky.app.platform.Texts
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Modification date as shown in the list, in [texts]' language: "Agora", "5 min atrás", "3 h atrás",
 * "Ontem", "2 dias atrás" (up to a week), then "15 nov" (or "15 nov 2025" in another year).
 */
fun relativeDate(modifiedAt: Long, now: Long, zone: ZoneId = ZoneId.systemDefault(), texts: Texts): String {
    val minutes = (now - modifiedAt) / 60_000
    val day = Instant.ofEpochMilli(modifiedAt).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(day, today)
    return when {
        minutes < 1 -> texts.get(R.string.date_now)
        minutes < 60 -> texts.get(R.string.date_minutes_ago, minutes.toInt())
        days <= 0L -> texts.get(R.string.date_hours_ago, (minutes / 60).toInt())
        days == 1L -> texts.get(R.string.date_yesterday)
        days < 7 -> texts.get(R.string.date_days_ago, days.toInt())
        else -> day.short(withYear = day.year != today.year, texts)
    }
}

/** Modification date for the list: ISO 8601 (`2026-11-19`, in [zone]) when [iso], else [relativeDate]. */
fun listDate(modifiedAt: Long, now: Long, zone: ZoneId = ZoneId.systemDefault(), iso: Boolean, texts: Texts): String =
    if (iso) Instant.ofEpochMilli(modifiedAt).atZone(zone).toLocalDate().toString() else relativeDate(modifiedAt, now, zone, texts)

private fun LocalDate.short(withYear: Boolean, texts: Texts): String {
    val month = texts.get(R.string.months_short).split(' ')[monthValue - 1]
    return if (withYear) texts.get(R.string.date_short_year, dayOfMonth, month, year) else texts.get(R.string.date_short, dayOfMonth, month)
}
