package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FoldTest {

    // SRCH-02 / Buscar AC 2: sem diferenciar maiúsculas nem acentos
    @Test
    fun removesAccentsAndCase() {
        assertEquals("reuniao", fold("Reunião"))
        assertEquals("reuniao", fold("REUNIÃO"))
        assertEquals("cao", fold("ÇÃO"))
        assertEquals("aeiou aeiou", fold("áéíóú ÀÊÏÕÜ"))
    }

    @Test
    fun keepsTextWithoutAccents() {
        assertEquals("plugins (obsidian) 42 *.", fold("plugins (obsidian) 42 *."))
    }

    // Design: o tamanho nunca muda, para os índices servirem no texto original
    @Test
    fun keepsLengthForLigaturesAndEmoji() {
        assertEquals("straße", fold("STRAßE"))
        assertEquals("ﬁm", fold("ﬁm"))
        assertEquals("ok 😀 é".length, fold("ok 😀 é").length)
        assertEquals("ok 😀 e", fold("ok 😀 é"))
        val mixed = "İstanbul ǅ Ñandú ﬁ ß 👍🏽"
        assertEquals(mixed.length, fold(mixed).length)
    }
}
