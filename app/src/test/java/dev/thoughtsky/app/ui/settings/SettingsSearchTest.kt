package dev.thoughtsky.app.ui.settings

import dev.thoughtsky.app.domain.RelockAfter
import dev.thoughtsky.app.domain.TextFont
import dev.thoughtsky.app.domain.ThemeId
import dev.thoughtsky.app.str
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** CFG-03: what "Localizar configurações" finds, in what order, and where it says each setting is (in Portuguese). */
@RunWith(RobolectricTestRunner::class)
class SettingsSearchTest {

    private fun labels(query: String) = searchSettings(query, ::str).map { it.label.str() }

    // CFG-03 AC 2: sem acentos e sem maiúsculas
    @Test
    fun ignoresAccentsAndCase() {
        assertEquals(listOf("Ícone de título"), labels("icone"))
        assertEquals(listOf("Mostrar números das linhas"), labels("  NÚMEROS "))
    }

    // CFG-03 AC 2: primeiro o que tem a palavra no nome; depois o que a tem numa opção, no grupo ou na seção
    @Test
    fun nameFirstThenOptionGroupOrSection() {
        assertEquals(listOf("Fonte do texto"), labels("literata"))
        assertEquals(listOf("Fonte do texto", "Tamanho da fonte"), labels("fonte"))
        assertEquals(
            listOf("Importar notas", "Usar nome do arquivo como título", "Evitar etiquetas involuntárias"),
            labels("import"),
        )
        assertEquals(
            listOf("Ocultar markdown", "Autocompletar tags", "Pares automáticos", "Recolher seções", "Mover tarefas concluídas para o fim", "Mostrar números das linhas", "Criar novas notas com", "Avisar sobre título"),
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
        assertEquals("Geral › Editor", searchSettings("números", ::str).single().path(::str))
        assertEquals("Avançado", searchSettings("excluir dados", ::str).single().path(::str))
        assertEquals("Perfil", searchSettings("idioma", ::str).single().path(::str))
    }

    // Spec Assumptions: listas de opções e rótulos, na ordem
    @Test
    fun choicesHaveTheSpecLabelsInOrder() {
        assertEquals(
            listOf("Literata", "Inter", "Sans do sistema", "Serifa do sistema", "Mono do sistema"),
            TextFont.entries.map { it.label.str() },
        )
        assertEquals(listOf("Papel", "Noite", "Ardósia", "Alto contraste"), ThemeId.entries.map { it.label.str() })
        assertEquals(listOf("Imediatamente", "1 minuto", "5 minutos", "15 minutos"), RelockAfter.entries.map { it.label.str() })
    }
}
