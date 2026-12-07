package dev.thoughtsky.app.ui.notes

import dev.thoughtsky.app.appTexts
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

// NOTA-05 AC 9: data relativa da modificação, no formato de "Data relativa na lista" (spec.md, Assumptions)
@RunWith(RobolectricTestRunner::class)
class RelativeDateTest {

    private val zone = ZoneOffset.UTC
    private val now = at(2026, 11, 18, 15, 0)

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int) =
        LocalDateTime.of(y, m, d, h, min).toInstant(zone).toEpochMilli()

    private val texts = appTexts()

    private fun rel(time: Long) = relativeDate(time, now, zone, texts)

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
    fun oneMinuteLeavesNow() {
        assertEquals("Agora", rel(now - 59_000))
        assertEquals("1 min atrás", rel(now - 60_000))
    }

    @Test
    fun sixtyMinutesTurnIntoHours() {
        assertEquals("59 min atrás", rel(at(2026, 11, 18, 14, 1)))
        assertEquals("1 h atrás", rel(at(2026, 11, 18, 14, 0)))
    }

    @Test
    fun minutesWinOverThePreviousDay() {
        val justAfterMidnight = at(2026, 11, 18, 0, 10)
        assertEquals("20 min atrás", relativeDate(at(2026, 11, 17, 23, 50), justAfterMidnight, zone, texts))
    }

    @Test
    fun sevenDaysTurnIntoTheDate() {
        assertEquals("6 dias atrás", rel(at(2026, 11, 12, 9, 0)))
        assertEquals("11 nov", rel(at(2026, 11, 11, 9, 0)))
    }

    @Test
    fun anotherYearShowsTheYear() = assertEquals("15 dez 2025", rel(at(2025, 12, 15, 9, 0)))

    // GER-05 AC 7: com "Usar datas ISO 8601", a data de modificação vira AAAA-MM-DD

    @Test
    fun isoShowsTheModificationDay() =
        assertEquals("2026-11-17", listDate(at(2026, 11, 17, 23, 30), now, zone, iso = true, texts = texts))

    @Test
    fun isoIsUsedEvenForRecentChanges() =
        assertEquals("2026-11-18", listDate(now - 30_000, now, zone, iso = true, texts = texts))

    @Test
    fun isoPadsMonthAndDay() =
        assertEquals("2025-03-05", listDate(at(2025, 3, 5, 9, 0), now, zone, iso = true, texts = texts))

    // O dia é o do fuso dado: 23:30 UTC de 18/11 já é 19/11 em UTC+3
    @Test
    fun isoUsesTheGivenZone() {
        val time = at(2026, 11, 18, 23, 30)
        assertEquals("2026-11-18", listDate(time, now, zone, iso = true, texts = texts))
        assertEquals("2026-11-19", listDate(time, now, ZoneOffset.ofHours(3), iso = true, texts = texts))
    }

    // Desligado: igual à data relativa de hoje
    @Test
    fun notIsoIsTheRelativeDate() {
        for (time in listOf(now - 30_000, at(2026, 11, 18, 12, 0), at(2026, 11, 17, 23, 30), at(2025, 12, 15, 9, 0))) {
            assertEquals(relativeDate(time, now, zone, texts), listDate(time, now, zone, iso = false, texts = texts))
        }
        assertEquals("Ontem", listDate(at(2026, 11, 17, 23, 30), now, zone, iso = false, texts = texts))
    }
}
