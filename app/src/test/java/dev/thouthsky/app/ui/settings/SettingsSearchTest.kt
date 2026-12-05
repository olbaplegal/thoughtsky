package dev.thouthsky.app.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/** CFG-03: what "Localizar configurações" finds, in what order, and where it says each setting is. */
class SettingsSearchTest {

    private fun labels(query: String) = searchSettings(query).map { it.label }

    // CFG-03 AC 2: sem acentos e sem maiúsculas
    @Test
    fun ignoresAccentsAndCase() {
        assertEquals(listOf(TITLE_ICON_LABEL), labels("icone"))
        assertEquals(listOf(LINE_NUMBERS_LABEL), labels("  NÚMEROS "))
    }

    // CFG-03 AC 2: primeiro o que tem a palavra no nome; depois o que a tem numa opção, no grupo ou na seção
    @Test
    fun nameFirstThenOptionGroupOrSection() {
        assertEquals(listOf(TEXT_FONT_LABEL), labels("literata"))
        assertEquals(listOf(TEXT_FONT_LABEL, "Tamanho da fonte"), labels("fonte"))
        assertEquals(
            listOf(IMPORT_NOTES_LABEL, IMPORT_FILE_NAME_LABEL, IMPORT_ACCIDENTAL_TAGS_LABEL),
            labels("import"),
        )
        assertEquals(
            listOf(HIDE_MARKDOWN_LABEL, AUTOCOMPLETE_TAGS_LABEL, MOVE_DONE_TASKS_LABEL, LINE_NUMBERS_LABEL),
            labels("editor"),
        )
    }

    // CFG-03 AC 3: busca vazia ou sem nada achado não traz resultado
    @Test
    fun blankOrUnknownFindsNothing() {
        assertEquals(emptyList<String>(), labels(" "))
        assertEquals(emptyList<String>(), labels("zzz"))
    }

    // CFG-03 AC 2: cada resultado diz onde a configuração está
    @Test
    fun pathIsSectionAndGroup() {
        assertEquals("Geral › Editor", searchSettings("números").single().path)
        assertEquals("Avançado", searchSettings("excluir dados").single().path)
    }
}
