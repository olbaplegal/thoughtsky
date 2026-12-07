package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

/** MOD-02: as variáveis do modelo. */
class TemplatesTest {

    private val zone = ZoneOffset.UTC
    private val now = LocalDateTime.of(2026, 12, 5, 9, 7).toInstant(zone).toEpochMilli()
    private val template = NoteTemplate("Reunião", "Reunião {{date}}\nÀs {{ time }} — {{Title}} {{outra}}")

    @Test
    fun variablesBecomeTheDateTheTimeAndTheName() =
        assertEquals("Reunião 05/12/2026\nÀs 09:07 — Reunião {{outra}}", fillTemplate(template, now, zone, iso = false))

    // "Usar datas ISO 8601" vale também para {{date}}
    @Test
    fun isoDates() = assertEquals("Reunião 2026-12-05", fillTemplate(template, now, zone, iso = true).lines().first())
}
