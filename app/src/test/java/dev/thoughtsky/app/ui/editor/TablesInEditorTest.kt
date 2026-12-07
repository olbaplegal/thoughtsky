package dev.thoughtsky.app.ui.editor

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration

/** TAB-02: a markdown table away from the cursor is drawn as a grid in the editor. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TablesInEditorTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private val table = "| Nome | Preço |\n|:--|--:|\n| **Café** | 12 |\n| Pão | 5 |"
    private val text = "Compras\n$table\nfim"
    private val tableStart = "Compras\n".length
    private val tableEnd = tableStart + table.length

    private fun open(source: String = text) {
        app.note("Compras.md", source)
        app.launch()
        rule.onNode(hasText("Compras") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        idle()
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        rule.waitForIdle()
    }

    private fun field() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    private fun fieldLayout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        field().fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.single()
    }

    private fun grids() = rule.onAllNodesWithTag(TABLE_BLOCK_TAG).fetchSemanticsNodes()

    private fun moveCursor(offset: Int) {
        field().performTextInputSelection(TextRange(offset))
        idle()
    }

    // TAB-02 AC 1: longe do cursor, a tabela vira uma grade com as células limpas
    @Test
    fun tableAwayFromTheCursorIsAGrid() {
        open()
        val grid = grids().single()
        assertEquals(
            listOf(listOf("Nome", "Preço"), listOf("Café", "12"), listOf("Pão", "5")),
            grid.config[TableCells],
        )
    }

    // TAB-02 AC 2: o markdown fica numa linha só (oculta) e o texto abaixo começa depois da grade
    @Test
    fun textBelowStartsAfterTheGrid() {
        open()
        val layout = fieldLayout()
        assertEquals(layout.getLineForOffset(tableStart), layout.getLineForOffset(tableEnd))
        val grid = grids().single().boundsInRoot
        val fieldTop = field().fetchSemanticsNode().boundsInRoot.top
        val below = fieldTop + layout.getLineTop(layout.getLineForOffset(text.indexOf("fim")))
        assertTrue("grid ${grid.bottom} must end above the next line $below", grid.bottom <= below + 0.5f)
        assertTrue(grid.top >= fieldTop + layout.getLineTop(layout.getLineForOffset(tableStart)) - 0.5f)
    }

    // TAB-02 AC 4 + AC 5: com o cursor na tabela, o markdown aparece; ao sair, a grade volta
    @Test
    fun cursorInTheTableShowsTheMarkdownAndLeavingBringsTheGridBack() {
        open()
        moveCursor(tableStart + 3)
        assertEquals(0, grids().size)
        val layout = fieldLayout()
        assertTrue(layout.getLineForOffset(tableEnd) > layout.getLineForOffset(tableStart))

        moveCursor(text.length)
        assertEquals(1, grids().size)
    }

    // TAB-02 AC 4: tocar na grade põe o cursor na tabela, que mostra o markdown
    @Test
    fun tappingTheGridOpensTheMarkdown() {
        open()
        rule.onNodeWithTag(TABLE_BLOCK_TAG).performTouchInput { click(center) }
        idle()
        val selection = field().fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.TextSelectionRange]
        assertTrue("cursor $selection must be in the table", selection.start in tableStart..tableEnd)
        assertEquals(0, grids().size)
    }

    // TAB-02 AC 3: uma tabela larga cabe na largura do editor
    @Test
    fun wideTableFitsTheEditor() {
        val wide = "| ${"palavra ".repeat(30)}| b |\n|---|---|\n| x | ${"outra ".repeat(30)}|"
        open("Compras\n$wide\nfim")
        val grid = grids().single().boundsInRoot
        val editor = field().fetchSemanticsNode().boundsInRoot
        assertTrue("grid ${grid.width} must fit ${editor.width}", grid.width <= editor.width + 0.5f)
    }

    // TAB-02 AC 6: o arquivo não muda
    @Test
    fun fileKeepsTheMarkdown() {
        open()
        moveCursor(tableStart + 3)
        moveCursor(text.length)
        assertEquals(text, File(tmp.root, "Thoughtsky/Compras.md").readText())
    }

    // TAB-02 AC 7: um link escondido na grade não ganha tracejado; com a tabela aberta, ganha
    @Test
    fun hiddenLinkHasNoDashes() {
        val source = "Compras\n| a |\n|---|\n| [[Nada]] |\nfim"
        open(source)
        assertTrue(field().fetchSemanticsNode().config[BrokenLinkRanges].isEmpty())
        moveCursor(source.indexOf("Nada"))
        assertEquals(1, field().fetchSemanticsNode().config[BrokenLinkRanges].size)
    }

    // TAB-01 AC 4: na primeira linha (título) não é tabela
    @Test
    fun noGridWithoutATable() {
        open("Compras\nsó texto | com barra\nfim")
        assertEquals(0, grids().size)
    }
}
