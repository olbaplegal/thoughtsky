package dev.thouthsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.notes.NOTE_LIST_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** SELTXT-01: dragging a selection handle scrolls with the handle, never with the other end. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TextSelectionScrollTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val text = "Longa\n" + (1..80).joinToString("\n") { "linha $it" }

    private fun open() {
        app.note("Longa.md", text)
        app.launch()
        rule.onNode(hasText("Longa") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun field() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    /** Unclipped: the top of the whole field, above the screen once it scrolls. */
    private fun fieldTop() = field().fetchSemanticsNode().positionInRoot.y

    private fun select(range: TextRange) {
        field().performTextInputSelection(range)
        rule.waitForIdle()
    }

    private fun at(line: Int) = text.indexOf("linha $line\n")

    private fun fieldLayout(): androidx.compose.ui.text.TextLayoutResult {
        val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        field().fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.single()
    }

    /** Whether the line at [offset] is on the screen (between the top of the root and its bottom). */
    private fun onScreen(offset: Int): Boolean {
        val layout = fieldLayout()
        val line = layout.getLineForOffset(offset)
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val top = fieldTop() + layout.getLineTop(line)
        return top >= root.top && fieldTop() + layout.getLineBottom(line) <= root.bottom
    }

    // SELTXT-01 AC 1: arrastando dentro da tela, nada rola
    @Test
    fun draggingWithinTheScreenDoesNotScroll() {
        open()
        select(TextRange(3))
        val top = fieldTop()
        select(TextRange(3, at(4)))
        select(TextRange(3, at(6)))
        assertEquals(top, fieldTop(), 0.5f)
    }

    // SELTXT-01 AC 1: arrastar a alça de baixo para fora da tela rola junto, para baixo
    @Test
    fun draggingTheEndPastTheScreenFollowsIt() {
        open()
        select(TextRange(3))
        select(TextRange(3, at(70)))
        assertTrue("the dragged end is shown", onScreen(at(70)))
    }

    // SELTXT-01 AC 1: arrastar a alça de cima para cima segue ela, não o fim da seleção
    @Test
    fun draggingTheStartUpFollowsTheStartNotTheEnd() {
        open()
        select(TextRange(3))
        select(TextRange(at(3), at(70)))
        assertTrue(onScreen(at(70)))
        select(TextRange(at(2), at(70)))
        assertTrue("the dragged start is shown", onScreen(at(2)))
    }

    @Test
    fun draggedEndIsTheOneThatMoved() {
        assertEquals(5, draggedEnd(TextRange(9, 20), TextRange(5, 20)))
        assertEquals(30, draggedEnd(TextRange(9, 20), TextRange(9, 30)))
        assertEquals(30, draggedEnd(TextRange(3), TextRange(9, 30)))
    }

    // SELTXT-01 AC 2: o cursor sozinho continua puxando a tela (digitar no fim da nota)
    @Test
    fun aCollapsedCursorStillScrollsIntoView() {
        open()
        select(TextRange(3))
        val top = fieldTop()
        select(TextRange(text.length))
        assertTrue("the text scrolls up to show the cursor: $top -> ${fieldTop()}", fieldTop() < top - 100f)
    }

    @Test
    fun scrollToShowMovesJustEnough() {
        // Screen shows 100..600 of the content, 10 px of margin.
        assertEquals(0f, scrollToShow(200f, 230f, 100f, 500f, 10f), 0.01f)
        assertEquals(40f, scrollToShow(600f, 630f, 100f, 500f, 10f), 0.01f)
        assertEquals(-30f, scrollToShow(80f, 110f, 100f, 500f, 10f), 0.01f)
    }
}
