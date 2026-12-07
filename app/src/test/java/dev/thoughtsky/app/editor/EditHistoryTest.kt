package dev.thoughtsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditHistoryTest {

    private fun value(text: String, start: Int = text.length, end: Int = start) = TextFieldValue(text, TextRange(start, end))

    /** Simulates the editor: applies [change], records it and returns the new value. */
    private fun EditHistory.edit(old: TextFieldValue, new: TextFieldValue, action: Boolean = false): TextFieldValue {
        record(old, new, action)
        return new
    }

    /** Types [chars] one by one at the cursor. */
    private fun EditHistory.type(start: TextFieldValue, chars: String): TextFieldValue =
        chars.fold(start) { v, c ->
            val at = v.selection.min
            edit(v, value(v.text.substring(0, at) + c + v.text.substring(at), at + 1))
        }

    /** Undoes all steps, returning every value seen (including the start). */
    private fun EditHistory.undoAll(start: TextFieldValue): List<String> {
        val seen = mutableListOf(start.text)
        var v = start
        while (true) v = undo(v)?.also { seen += it.text } ?: return seen
    }

    // Edge case: nota reaberta começa com o histórico vazio
    @Test
    fun newHistoryIsEmpty() {
        val h = EditHistory()
        assertFalse(h.canUndo)
        assertFalse(h.canRedo)
        assertNull(h.undo(value("x")))
        assertNull(h.redo(value("x")))
    }

    // Barra AC 2: desfazer volta o texto (e o cursor) ao estado anterior à última edição
    @Test
    fun undoRestoresPreviousState() {
        val h = EditHistory()
        val before = value("abc", 1, 3)
        val after = h.edit(before, value("a", 1), action = false)
        assertTrue(h.canUndo)
        assertEquals(before, h.undo(after))
        assertFalse(h.canUndo)
        assertTrue(h.canRedo)
    }

    // Barra AC 3: refazer reaplica a última edição desfeita
    @Test
    fun redoReappliesUndoneEdit() {
        val h = EditHistory()
        val start = value("")
        val typed = h.type(start, "oi")
        val undone = h.undo(typed)!!
        assertEquals(start, undone)
        assertEquals(typed, h.redo(undone))
        assertFalse(h.canRedo)
        assertTrue(h.canUndo)
        assertEquals(start, h.undo(typed))
    }

    // Design: nova edição depois de desfazer limpa o refazer
    @Test
    fun newEditAfterUndoClearsRedo() {
        val h = EditHistory()
        val typed = h.type(value(""), "um")
        val undone = h.undo(typed)!!
        assertTrue(h.canRedo)
        h.type(undone, "x")
        assertFalse(h.canRedo)
        assertNull(h.redo(value("x")))
    }

    // Design (agrupamento): letras seguidas são um passo; espaço começa um passo novo
    @Test
    fun typingIsGroupedByWord() {
        val h = EditHistory()
        val typed = h.type(value(""), "ola mundo bom")
        assertEquals(listOf("ola mundo bom", "ola mundo", "ola", ""), h.undoAll(typed))
    }

    // Design (agrupamento): quebra de linha começa um passo novo
    @Test
    fun lineBreakStartsNewStep() {
        val h = EditHistory()
        val typed = h.type(value(""), "ab\ncd")
        assertEquals(listOf("ab\ncd", "ab", ""), h.undoAll(typed))
    }

    // Design (agrupamento): apagar começa um passo novo (e cada apagamento é um passo)
    @Test
    fun deletionStartsNewStep() {
        val h = EditHistory()
        var v = h.type(value(""), "abc")
        v = h.edit(v, value("ab"))
        v = h.edit(v, value("a"))
        v = h.type(v, "xy")
        assertEquals(listOf("axy", "a", "ab", "abc", ""), h.undoAll(v))
    }

    // Design (agrupamento): colar começa um passo novo, e o que se digita depois também
    @Test
    fun pasteStartsNewStep() {
        val h = EditHistory()
        var v = h.type(value(""), "ab")
        v = h.edit(v, value("abCOLA"))
        v = h.type(v, "cd")
        assertEquals(listOf("abCOLAcd", "abCOLA", "ab", ""), h.undoAll(v))
    }

    // Design (agrupamento): ação da barra começa um passo novo, mesmo inserindo um só caractere
    @Test
    fun toolbarActionStartsNewStep() {
        val h = EditHistory()
        var v = h.type(value(""), "ab")
        v = h.edit(v, insertTag(v), action = true)
        v = h.type(v, "cd")
        assertEquals(listOf("ab#cd", "ab#", "ab", ""), h.undoAll(v))
    }

    // Design (agrupamento): digitar em outro lugar depois de mover o cursor começa um passo novo
    @Test
    fun typingElsewhereStartsNewStep() {
        val h = EditHistory()
        var v = h.type(value(""), "abc")
        v = h.edit(v, value("abc", 0))
        v = h.type(v, "x")
        assertEquals(listOf("xabc", "abc", ""), h.undoAll(v))
    }

    // Design: mover só o cursor não é um passo
    @Test
    fun cursorMoveIsNotAStep() {
        val h = EditHistory()
        h.record(value("abc", 3), value("abc", 1))
        assertFalse(h.canUndo)
    }

    // Edge case: passando de 100 passos, o mais antigo é descartado
    @Test
    fun moreThanLimitDropsOldestStep() {
        val h = EditHistory()
        var v = value("")
        repeat(101) { i -> v = h.edit(v, value("${v.text}$i "), action = true) }
        var undos = 0
        while (true) v = h.undo(v)?.also { undos++ } ?: break
        assertEquals(100, undos)
        assertEquals("0 ", v.text)
    }
}
