package dev.thoughtsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

/** PAR-01: "Pares automáticos". `|` marks the cursor; `<` and `>` the selection. */
class AutoPairTest {

    private fun value(marked: String): TextFieldValue {
        val start = marked.indexOf('<')
        if (start >= 0) {
            val end = marked.indexOf('>') - 1
            return TextFieldValue(marked.replace("<", "").replace(">", ""), TextRange(start, end))
        }
        val at = marked.indexOf('|')
        return TextFieldValue(marked.replace("|", ""), TextRange(at))
    }

    private fun show(v: TextFieldValue): String =
        if (v.selection.collapsed) v.text.substring(0, v.selection.min) + "|" + v.text.substring(v.selection.min)
        else v.text.substring(0, v.selection.min) + "<" + v.text.substring(v.selection.min, v.selection.max) + ">" + v.text.substring(v.selection.max)

    /** Types [c] over [before] (replacing the selection, as the keyboard does), then applies [autoPair]. */
    private fun type(before: String, c: Char): String {
        val old = value(before)
        val sel = old.selection
        val new = TextFieldValue(old.text.replaceRange(sel.min, sel.max, c.toString()), TextRange(sel.min + 1))
        return show(autoPair(old, new))
    }

    private fun backspace(before: String): String {
        val old = value(before)
        val at = old.selection.min
        return show(autoPair(old, TextFieldValue(old.text.removeRange(at - 1, at), TextRange(at - 1))))
    }

    // AC 1: cada abertura ganha o fechamento, com o cursor no meio
    @Test
    fun eachOpeningGetsItsClosing() {
        assertEquals("(|)", type("|", '('))
        assertEquals("ver [|] hoje", type("ver | hoje", '['))
        assertEquals("{|}", type("|", '{'))
        assertEquals("diz \"|\"", type("diz |", '"'))
        assertEquals("`|`", type("|", '`'))
        assertEquals("[[|]]", type("[|]", '['))
        assertEquals("a\n(|)\nb", type("a\n|\nb", '('))
    }

    // AC 2: antes de uma letra, não fecha; aspas e crase depois de letra, número ou da mesma não fecham
    @Test
    fun doesNotCloseWhereItWouldGetInTheWay() {
        assertEquals("(|palavra", type("|palavra", '('))
        assertEquals("palavra\"|", type("palavra|", '"'))
        assertEquals("d2`|", type("d2|", '`'))
        assertEquals("```|", type("``|", '`'))
    }

    // AC 3: o fechamento digitado logo antes do mesmo só passa por cima
    @Test
    fun typedClosingMovesOverTheSameOne() {
        assertEquals("(a)|", type("(a|)", ')'))
        assertEquals("[[x]|]", type("[[x|]]", ']'))
        assertEquals("\"oi\"|", type("\"oi|\"", '"'))
        assertEquals("a)|", type("a|", ')'))
    }

    // AC 4: com seleção, envolve o trecho e mantém a seleção nele
    @Test
    fun openingOverASelectionWrapsIt() {
        assertEquals("ver (<isto>) já", type("ver <isto> já", '('))
        assertEquals("\"<oi>\"", type("<oi>", '"'))
        assertEquals("x|", type("<oi>", 'x'))
    }

    // AC 5: apagar entre um par vazio apaga os dois; fora disso, apaga só um
    @Test
    fun backspaceInAnEmptyPairDeletesBoth() {
        assertEquals("a|b", backspace("a(|)b"))
        assertEquals("|", backspace("\"|\""))
        assertEquals("(|a)", backspace("(x|a)"))
        assertEquals("|]", backspace("(|]"))
    }

    // Outras edições (colar, apagar um trecho, Enter) passam sem mudança
    @Test
    fun otherEditsAreUnchanged() {
        val old = value("a|")
        val pasted = TextFieldValue("a(b", TextRange(3))
        assertEquals(pasted, autoPair(old, pasted))
    }
}
