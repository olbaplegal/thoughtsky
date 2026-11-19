package dev.thouthsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import dev.thouthsky.app.ui.TestApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** EDTOP-01: the editor top (back, (i) ⋮) and the "≡N" indicator on the cursor's line. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditorTopBarTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    private fun openNewNote() {
        app.launch()
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
    }

    private fun fieldLayout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.single()
    }

    private fun moveCursor(offset: Int) {
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInputSelection(TextRange(offset))
        rule.waitForIdle()
    }

    /** Asserts the indicator reads [expected] and sits at the top of the visual line of [offset]. */
    private fun assertIndicator(expected: String, offset: Int) {
        val indicator = rule.onNodeWithTag(LINE_INDICATOR_TAG)
        indicator.assertIsDisplayed().assertTextEquals(expected)
        val layout = fieldLayout()
        val fieldTop = rule.onNodeWithTag(EDITOR_FIELD_TAG).fetchSemanticsNode().boundsInRoot.top
        val lineTop = layout.getLineTop(layout.getLineForOffset(offset))
        assertEquals(fieldTop + lineTop, indicator.fetchSemanticsNode().boundsInRoot.top, 1f)
    }

    // EDTOP-01 AC 1: voltar à esquerda e a pílula (i) ⋮ à direita
    @Test
    fun topShowsBackOnTheLeftAndInfoAndMoreOnTheRight() {
        openNewNote()
        val back = rule.onNodeWithContentDescription("Voltar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val info = rule.onNodeWithContentDescription("Informações").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val more = rule.onNodeWithContentDescription("Mais opções").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(back.right < info.left)
        assertTrue(info.right <= more.left)
    }

    // EDTOP-01 AC 2: tocar em (i) mostra "Em breve"
    @Test
    fun infoShowsComingSoon() {
        openNewNote()
        rule.onNodeWithContentDescription("Informações").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Em breve").assertIsDisplayed()
    }

    // EDTOP-01 AC 2: tocar em ⋮ mostra "Em breve"
    @Test
    fun moreShowsComingSoon() {
        openNewNote()
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Em breve").assertIsDisplayed()
    }

    // EDTOP-01 AC 3 + AC 4: o indicador acompanha o tipo e a posição da linha do cursor
    @Test
    fun indicatorFollowsTheCursorLine() {
        openNewNote()
        val text = "# Um\n## Dois\n### Três\nparágrafo"
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput(text)

        moveCursor(text.indexOf("Um"))
        assertIndicator("≡1", text.indexOf("Um"))
        moveCursor(text.indexOf("Dois"))
        assertIndicator("≡2", text.indexOf("Dois"))
        moveCursor(text.indexOf("Três"))
        assertIndicator("≡3", text.indexOf("Três"))
        moveCursor(text.indexOf("parágrafo") + 3)
        assertIndicator("≡", text.indexOf("parágrafo") + 3)
    }

    // EDTOP-01 AC 4: numa linha que quebra, o indicador fica na linha visual do cursor
    @Test
    fun indicatorFollowsTheVisualLineOfAWrappedLine() {
        openNewNote()
        val text = "Nota\n" + "palavra ".repeat(12).trim()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput(text)
        moveCursor(text.length)

        val layout = fieldLayout()
        val cursorLine = layout.getLineForOffset(text.length)
        assertTrue("the last line must wrap", cursorLine > layout.getLineForOffset(text.indexOf("palavra")))
        assertIndicator("≡", text.length)
    }
}
