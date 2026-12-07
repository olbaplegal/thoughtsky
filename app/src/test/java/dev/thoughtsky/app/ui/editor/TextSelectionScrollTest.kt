package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInputSelection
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
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** SELTXT-01: selecting text (dragging its handles) does not scroll the note away from the finger. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TextSelectionScrollTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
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

    // SELTXT-01 AC 1: com um trecho selecionado, mudar a seleção não rola o texto
    @Test
    fun changingARangeSelectionDoesNotScroll() {
        open()
        select(TextRange(3))
        val top = fieldTop()
        select(TextRange(3, text.indexOf("linha 70")))
        assertEquals(top, fieldTop(), 0.5f)
        select(TextRange(text.indexOf("linha 5"), text.indexOf("linha 75")))
        assertEquals(top, fieldTop(), 0.5f)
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
}
