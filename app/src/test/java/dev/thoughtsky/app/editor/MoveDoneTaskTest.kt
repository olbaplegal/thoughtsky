package dev.thoughtsky.app.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class MoveDoneTaskTest {

    // GER-06 AC 8: a 1ª de 3 tarefas, marcada, vai para o fim do bloco
    @Test
    fun firstOfThreeGoesToTheEndOfTheBlock() {
        val text = "- [x] pão\n- [ ] leite\n- [ ] café"
        assertEquals("- [ ] leite\n- [ ] café\n- [x] pão", moveDoneTaskToEnd(text, 0))
    }

    @Test
    fun middleTaskGoesToTheEndOfTheBlock() {
        val text = "- [ ] pão\n- [x] leite\n- [ ] café"
        assertEquals("- [ ] pão\n- [ ] café\n- [x] leite", moveDoneTaskToEnd(text, 1))
    }

    // Edge case: a tarefa marcada que já é a última do bloco não move nada
    @Test
    fun lastTaskOfTheBlockStays() {
        val text = "- [ ] pão\n- [ ] leite\n- [x] café\nfim"
        assertEquals(text, moveDoneTaskToEnd(text, 2))
    }

    // GER-06 AC 8: "bloco contínuo" — uma linha comum separa blocos, que não se misturam
    @Test
    fun blocksSeparatedByAPlainLineDoNotMix() {
        val text = "- [x] pão\n- [ ] leite\nCasa\n- [ ] varrer\n- [ ] lavar"
        assertEquals("- [ ] leite\n- [x] pão\nCasa\n- [ ] varrer\n- [ ] lavar", moveDoneTaskToEnd(text, 0))
    }

    @Test
    fun anEmptyLineAlsoEndsTheBlock() {
        val text = "- [x] pão\n- [ ] leite\n\n- [ ] varrer"
        assertEquals("- [ ] leite\n- [x] pão\n\n- [ ] varrer", moveDoneTaskToEnd(text, 0))
    }

    // GER-06 AC 8: linhas [x] que já estavam no bloco fazem parte dele (a marcada vai depois delas)
    @Test
    fun doneTasksCountAsPartOfTheBlock() {
        val text = "- [x] pão\n- [ ] leite\n- [x] café"
        assertEquals("- [ ] leite\n- [x] café\n- [x] pão", moveDoneTaskToEnd(text, 0))
    }

    // GER-06 AC 8: o texto fora do bloco fica intacto (antes e depois)
    @Test
    fun textOutsideTheBlockIsUntouched() {
        val text = "# Compras\nlista:\n- [x] pão\n- [ ] leite\n- [ ] café\n\nobs: **hoje**"
        assertEquals(
            "# Compras\nlista:\n- [ ] leite\n- [ ] café\n- [x] pão\n\nobs: **hoje**",
            moveDoneTaskToEnd(text, 2),
        )
    }

    // GER-06 AC 9: uma tarefa desmarcada não move
    @Test
    fun undoneTaskDoesNotMove() {
        val text = "- [ ] pão\n- [ ] leite"
        assertEquals(text, moveDoneTaskToEnd(text, 0))
    }

    @Test
    fun plainLineOrMissingLineIsUnchanged() {
        val text = "Casa\n- [ ] varrer"
        assertEquals(text, moveDoneTaskToEnd(text, 0))
        assertEquals(text, moveDoneTaskToEnd(text, 5))
        assertEquals(text, moveDoneTaskToEnd(text, -1))
    }
}
