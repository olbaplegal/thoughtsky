package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PlainTextTest {

    // SHARE-01 AC 4 (teste independente): `# Título` e `**negrito**` saem sem símbolos
    @Test
    fun titleAndBoldWithoutMarkers() {
        assertEquals("Título\nTexto em negrito", plainTextOf("# Título\nTexto em **negrito**"))
    }

    // SHARE-01 AC 4: tarefas como "☐ " / "☑ "
    @Test
    fun tasksBecomeBoxes() {
        assertEquals(
            "Compras\n☐ leite\n☑ pão\n☑ ovos",
            plainTextOf("Compras\n- [ ] leite\n- [x] pão\n- [X] ovos"),
        )
    }

    // SHARE-01 AC 4: os outros símbolos markdown do editor somem
    @Test
    fun otherMarkersAreRemoved() {
        val text = "## Plano\n" +
            "## Seção\n" +
            "- item\n" +
            "> citação\n" +
            "_itálico_ ~~riscado~~ ==realce== <u>sublinhado</u> `código`\n" +
            "veja [o site](https://exemplo.com)\n" +
            "---\n" +
            "```\n" +
            "val x = 1\n" +
            "```"
        assertEquals(
            "Plano\nSeção\nitem\ncitação\nitálico riscado realce sublinhado código\nveja o site\nval x = 1",
            plainTextOf(text),
        )
    }

    // Premissa "Texto puro": título e corpo; linhas vazias entre parágrafos e recuo ficam
    @Test
    fun keepsParagraphBreaksAndIndentation() {
        assertEquals(
            "Título\n\nprimeiro\n\nsegundo\n  ☐ dentro",
            plainTextOf("\n\n# Título\n\nprimeiro\n\nsegundo\n  - [ ] dentro\n\n\n"),
        )
    }

    // Tags e números de lista são conteúdo, não símbolos
    @Test
    fun tagsAndNumbersStay() {
        assertEquals("Reunião\nlevar a pauta #trabalho\n1. primeiro", plainTextOf("# Reunião\nlevar a pauta #trabalho\n1. primeiro"))
    }

    @Test
    fun emptyNoteIsEmpty() {
        assertEquals("", plainTextOf(""))
        assertEquals("", plainTextOf("  \n\n"))
        assertEquals("Só o título", plainTextOf("# Só o título\n"))
    }
}
