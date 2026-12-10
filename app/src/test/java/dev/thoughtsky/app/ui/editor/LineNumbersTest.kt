package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** LIN-01: "Mostrar números das linhas" draws a number left of each line of the note. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LineNumbersTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private fun settings(change: (Settings) -> Settings) {
        runBlocking { app.container.settingsStore.update(change) }
        rule.waitForIdle()
    }

    private fun open(text: String, numbers: Boolean = true) {
        app.note("Nota.md", text)
        app.launch()
        if (numbers) settings { it.copy(lineNumbers = true) }
        rule.onNode(hasText("Nota") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun field() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    private fun fieldLayout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        field().fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.single()
    }

    private fun baselines() = rule.onNodeWithTag(LINE_NUMBERS_TAG).fetchSemanticsNode().config[LineNumberBaselines]

    @Test
    fun lineStartsSplitAtEachLineBreak() {
        assertEquals(listOf(0), lineStarts(""))
        assertEquals(listOf(0, 4, 5, 8), lineStarts("abc\n\nde\n"))
    }

    // LIN-01 AC 2: desligada (padrão), não há coluna de números
    @Test
    fun offByDefaultShowsNoNumbers() {
        open("Nota\num\ndois", numbers = false)
        assertEquals(0, rule.onAllNodesWithTag(LINE_NUMBERS_TAG).fetchSemanticsNodes().size)
    }

    // LIN-01 AC 3 + AC 4: um número por linha do corpo (inclusive vazias), na linha de base dela; o título não conta
    @Test
    fun oneNumberPerBodyLineOnItsBaseline() {
        val text = "Nota\num\n\ntres"
        open(text)
        val layout = fieldLayout()
        val expected = lineStarts(text).drop(1).map { layout.getLineBaseline(layout.getLineForOffset(it)) }
        assertEquals(3, baselines().size)
        assertEquals(layout.getLineBaseline(layout.getLineForOffset(text.indexOf("um"))), baselines().first(), 0.5f)
        baselines().zip(expected).forEach { (actual, wanted) -> assertEquals(wanted, actual, 0.5f) }
    }

    // LIN-01 AC 4: uma linha longa que quebra em várias ganha um número só, e a seguinte continua a contagem
    @Test
    fun wrappedLineGetsOneNumber() {
        val long = "palavra ".repeat(40).trim()
        val text = "Nota\n$long\nfim"
        open(text)
        val layout = fieldLayout()
        assertTrue("the line must wrap", layout.getLineForOffset(text.indexOf("fim")) > layout.getLineForOffset(text.indexOf(long)) + 1)
        assertEquals(2, baselines().size)
        assertEquals(layout.getLineBaseline(layout.getLineForOffset(text.indexOf("fim"))), baselines()[1], 0.5f)
    }

    // LIN-01 AC 5: os números acompanham a edição
    @Test
    fun numbersFollowTheText() {
        open("Nota\num")
        field().performTextInputSelection(TextRange("Nota\num".length))
        field().performTextInput("\ndois\ntres")
        rule.waitForIdle()
        assertEquals(3, baselines().size)
    }

    // LIN-01 AC 6: como no Obsidian, uma tabela desenhada como grade tem um número só, o da primeira linha, na altura
    // do cabeçalho; as outras linhas dela ficam sem número e a contagem continua depois da tabela
    @Test
    fun tableGetsOnlyTheNumberOfItsFirstLine() {
        val text = "Nota\nantes\n| a | b |\n| --- | --- |\n| 1 | 2 |\n| 3 | 4 |\ndepois"
        open(text)
        assertEquals(1, rule.onAllNodesWithTag(TABLE_BLOCK_TAG).fetchSemanticsNodes().size)
        val layout = fieldLayout()
        val numbers = baselines()
        assertEquals("antes, a tabela, depois", 3, numbers.size)
        val tableTop = layout.getLineTop(layout.getLineForOffset(text.indexOf("| a")))
        val tableBottom = layout.getLineBottom(layout.getLineForOffset(text.indexOf("| a")))
        assertTrue("$numbers: the table's number is in its first row", numbers[1] > tableTop && numbers[1] < (tableTop + tableBottom) / 2)
        assertEquals(layout.getLineBaseline(layout.getLineForOffset(text.indexOf("depois"))), numbers[2], 0.5f)
    }

    // LIN-01 AC 4: só o título, nenhum número
    @Test
    fun titleAloneHasNoNumber() {
        open("Nota")
        assertEquals(0, baselines().size)
    }

    // LIN-01 AC 3: a coluna fica à esquerda do texto, sem cobri-lo
    @Test
    fun columnIsLeftOfTheText() {
        open("Nota\num")
        val column = rule.onNodeWithTag(LINE_NUMBERS_TAG).fetchSemanticsNode().boundsInRoot
        val text = field().fetchSemanticsNode().boundsInRoot
        assertTrue(column.right <= text.left + 0.5f)
        assertTrue(column.width > 0f)
    }
}
