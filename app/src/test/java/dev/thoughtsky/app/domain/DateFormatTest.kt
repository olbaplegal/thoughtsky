package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class DateFormatTest {

    private val zone = ZoneId.of("America/Sao_Paulo")

    private fun at(text: String, z: ZoneId = zone) = LocalDateTime.parse(text).atZone(z).toInstant().toEpochMilli()

    // INFO-01 AC 4: formato 19/11/2026 14:05 (dia/mês/ano hora:minuto, 24 h)
    @Test
    fun formatsDayMonthYearHourMinute() {
        assertEquals("19/11/2026 14:05", infoDate(at("2026-11-19T14:05:59"), zone))
        assertEquals("19/11/2026 23:59", infoDate(at("2026-11-19T23:59:00"), zone))
    }

    // Zeros à esquerda em dia, mês, hora e minuto
    @Test
    fun padsWithLeadingZeros() {
        assertEquals("03/02/2026 07:09", infoDate(at("2026-02-03T07:09:00"), zone))
        assertEquals("01/01/2027 00:00", infoDate(at("2027-01-01T00:00:00"), zone))
    }

    // Premissa: fuso do celular (o mesmo instante em outro fuso muda hora e dia)
    @Test
    fun usesGivenZone() {
        val millis = at("2026-11-19T01:30:00")
        assertEquals("19/11/2026 01:30", infoDate(millis, zone))
        assertEquals("18/11/2026 20:30", infoDate(millis, ZoneId.of("America/Los_Angeles")))
        assertEquals("19/11/2026 04:30", infoDate(millis, ZoneId.of("UTC")))
    }
}
