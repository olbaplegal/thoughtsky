package dev.thoughtsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

class ListContinuationTest {

    private fun value(text: String, cursor: Int = text.length) = TextFieldValue(text, TextRange(cursor))

    /** What the text field reports after Enter is pressed at [cursor] of [text]. */
    private fun enter(text: String, cursor: Int = text.length): Pair<TextFieldValue, TextFieldValue> =
        value(text, cursor) to value(text.substring(0, cursor) + "\n" + text.substring(cursor), cursor + 1)

    private fun continued(text: String, cursor: Int = text.length) = enter(text, cursor).let { (o, n) -> continueList(o, n) }

    // EDIT-03 AC 14: Enter numa linha de lista não vazia continua com "- "
    @Test
    fun bulletContinues() {
        assertEquals(value("- pão\n- "), continued("- pão"))
    }

    // EDIT-03 AC 14: Enter numa linha de tarefa não vazia continua com "- [ ] "
    @Test
    fun taskContinues() {
        assertEquals(value("- [ ] ligar\n- [ ] "), continued("- [ ] ligar"))
    }

    // EDIT-03 AC 14: depois de "- [x] " a próxima tarefa começa desmarcada
    @Test
    fun checkedTaskContinuesUnchecked() {
        assertEquals(value("- [x] feito\n- [ ] "), continued("- [x] feito"))
    }

    // EDIT-03 AC 14: lista no meio do texto, Enter no fim da linha
    @Test
    fun continuesInTheMiddleOfTheNote() {
        val text = "Compras\n- pão\nfim"
        assertEquals(value("Compras\n- pão\n- \nfim", 16), continued(text, 13))
    }

    // EDIT-03 AC 15: linha só com o marcador perde o marcador e a lista acaba
    @Test
    fun markerOnlyLineRemovesMarker() {
        assertEquals(value("- pão\n", 6), continued("- pão\n- "))
        assertEquals(value("- [ ] a\n", 8), continued("- [ ] a\n- [ ] "))
        assertEquals(value("- [x] a\n", 8), continued("- [x] a\n- [x] "))
    }

    // EDIT-03 AC 15: no meio do texto, só a linha do marcador é limpa
    @Test
    fun markerOnlyLineInTheMiddleIsCleared() {
        assertEquals(value("a\n\nb", 2), continued("a\n- \nb", 4))
    }

    // Done-when: Enter no meio de uma linha de lista não mexe
    @Test
    fun enterInTheMiddleOfAListLineIsUntouched() {
        val (old, new) = enter("- pão doce", 5)
        assertEquals(new, continueList(old, new))
    }

    // Done-when: Enter fora de lista não mexe
    @Test
    fun enterOutsideAListIsUntouched() {
        listOf("texto", "-sem espaço", "# Título", "a - b").forEach { text ->
            val (old, new) = enter(text)
            assertEquals(text, new, continueList(old, new))
        }
    }

    // Done-when: outras edições (digitar letra, colar texto com \n, apagar) não mexem
    @Test
    fun otherEditsAreUntouched() {
        val old = value("- pão")
        listOf(value("- pãoz"), value("- pão\nleite"), value("- pã")).forEach { new ->
            assertEquals(new, continueList(old, new))
        }
    }
}
