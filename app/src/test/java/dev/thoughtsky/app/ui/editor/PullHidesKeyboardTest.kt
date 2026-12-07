package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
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

/** ROLTEC-01: pulling the note down with the finger hides the keyboard. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PullHidesKeyboardTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val text = "Longa\n" + (1..80).joinToString("\n") { "linha $it" }

    private class FakeKeyboard : SoftwareKeyboardController {
        var hides = 0
        override fun show() {}
        override fun hide() { hides++ }
    }

    /** Opens the long note with the cursor at its end, so the screen shows the end of the note. */
    private fun openAtEnd(keyboard: FakeKeyboard) {
        app.note("Longa.md", text)
        app.launch(keyboard)
        rule.onNode(hasText("Longa") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
        field().performTextInputSelection(TextRange(text.length))
        rule.waitForIdle()
        field().assertIsFocused()
    }

    private fun field() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    // ROLTEC-01 AC 1: arrastar a nota com o dedo descendo esconde o teclado
    @Test
    fun pullingTheNoteDownHidesTheKeyboard() {
        val keyboard = FakeKeyboard()
        openAtEnd(keyboard)
        assertEquals(0, keyboard.hides)
        rule.onRoot().performTouchInput { swipeDown(startY = 120f, endY = 320f) }
        rule.waitForIdle()
        assertTrue("the keyboard is hidden", keyboard.hides > 0)
    }

    // ROLTEC-01 AC 2: arrastar com o dedo subindo não esconde o teclado
    @Test
    fun pushingTheNoteUpKeepsTheKeyboard() {
        val keyboard = FakeKeyboard()
        openAtEnd(keyboard)
        field().performTextInputSelection(TextRange(3))
        rule.waitForIdle()
        rule.onRoot().performTouchInput { swipeUp(startY = 320f, endY = 120f) }
        rule.waitForIdle()
        assertEquals(0, keyboard.hides)
    }

    // ROLTEC-01 AC 3: a tela que rola sozinha para mostrar o cursor não esconde o teclado
    @Test
    fun followingTheCursorKeepsTheKeyboard() {
        val keyboard = FakeKeyboard()
        openAtEnd(keyboard)
        field().performTextInputSelection(TextRange(3))
        rule.waitForIdle()
        field().performTextInputSelection(TextRange(text.length))
        rule.waitForIdle()
        assertEquals(0, keyboard.hides)
    }

    // ROLTEC-01 AC 4: segurar o dedo e depois arrastar para baixo (seleção) não esconde o teclado.
    // Tested on the rule: a long press in Robolectric opens a magnifier that crashes on dismiss.
    @Test
    fun aDragAfterALongPressIsNotAPull() {
        val slop = 8f
        val longPress = 400L
        assertEquals(null, pullDown(Offset(0f, 5f), 100, slop, longPress))
        assertEquals(true, pullDown(Offset(0f, 30f), 100, slop, longPress))
        assertEquals(false, pullDown(Offset(0f, -30f), 100, slop, longPress))
        assertEquals(false, pullDown(Offset(40f, 20f), 100, slop, longPress))
        assertEquals(false, pullDown(Offset(0f, 5f), 500, slop, longPress))
        assertEquals(false, pullDown(Offset(0f, 30f), 500, slop, longPress))
    }
}
