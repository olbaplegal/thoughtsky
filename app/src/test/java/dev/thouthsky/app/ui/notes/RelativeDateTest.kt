package dev.thouthsky.app.ui.notes

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

// NOTA-05 AC 9: data relativa da modificação (formato não definido no spec: spec-precision gap)
class RelativeDateTest {

    private val zone = ZoneOffset.UTC
    private val now = at(2026, 11, 18, 15, 0)

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int) =
        LocalDateTime.of(y, m, d, h, min).toInstant(zone).toEpochMilli()

    private fun rel(time: Long) = relativeDate(time, now, zone)

    @Test
    fun underAMinuteIsNow() = assertEquals("Agora", rel(now - 30_000))

    @Test
    fun underAnHourInMinutes() = assertEquals("5 min atrás", rel(at(2026, 11, 18, 14, 55)))

    @Test
    fun sameDayInHours() = assertEquals("3 h atrás", rel(at(2026, 11, 18, 12, 0)))

    @Test
    fun previousDayIsYesterday() = assertEquals("Ontem", rel(at(2026, 11, 17, 23, 30)))

    @Test
    fun underAWeekInDays() = assertEquals("2 dias atrás", rel(at(2026, 11, 16, 9, 0)))

    @Test
    fun olderShowsDayAndMonth() = assertEquals("9 nov", rel(at(2026, 11, 9, 9, 0)))

    @Test
    fun anotherYearShowsTheYear() = assertEquals("15 dez 2025", rel(at(2025, 12, 15, 9, 0)))
}
