package dev.thouthsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.notes.NOTE_LIST_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** BAR-01 and BAR-02: the editor bar (undo, redo, #, hide keyboard, Formatação, BIU). */
@RunWith(RobolectricTestRunner::class)
class EditorToolbarTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    private val field get() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    private fun openNewNote(keyboard: SoftwareKeyboardController? = null) {
        app.launch(keyboard)
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
    }

    private fun tap(description: String) {
        rule.onNodeWithContentDescription(description).performClick()
        rule.waitForIdle()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    // BAR-02 AC 1: da esquerda para a direita: Desfazer, Refazer, #, Esconder teclado, Formatação, BIU
    @Test
    fun barShowsTheSixButtonsInOrder() {
        openNewNote()
        val lefts = listOf("Desfazer", "Refazer", "Tag", "Esconder teclado", "Formatação", "Estilos").map {
            rule.onNode(hasContentDescription(it) and hasAnyAncestor(hasTestTag(FORMAT_TOOLBAR_TAG)))
                .fetchSemanticsNode().boundsInRoot.left
        }
        assertEquals(lefts.sorted(), lefts)
        assertEquals(6, lefts.distinct().size)
    }

    // BAR-01 AC 4: sem histórico, Desfazer e Refazer ficam desabilitados
    @Test
    fun undoAndRedoAreDisabledWithoutHistory() {
        openNewNote()
        rule.onNodeWithContentDescription("Desfazer").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Refazer").assertIsNotEnabled()

        field.performTextInput("Plano")
        rule.onNodeWithContentDescription("Desfazer").assertIsEnabled()
        rule.onNodeWithContentDescription("Refazer").assertIsNotEnabled()

        tap("Desfazer")
        rule.onNodeWithContentDescription("Desfazer").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Refazer").assertIsEnabled()
    }

    // BAR-01 AC 2: Desfazer volta o texto (e o arquivo) ao estado anterior à última edição
    @Test
    fun undoRestoresThePreviousTextAndFile() {
        openNewNote()
        field.performTextInput("Plano")
        field.performTextInput(" novo")
        tap("Desfazer")

        field.assertTextEquals("Plano")
        pressBack()
        assertEquals("Plano", File(app.root, "Plano.md").readText())
    }

    // BAR-01 AC 3: Refazer reaplica a edição desfeita, no texto e no arquivo
    @Test
    fun redoReappliesTheUndoneEdit() {
        openNewNote()
        field.performTextInput("Plano")
        field.performTextInput(" novo")
        tap("Desfazer")
        tap("Refazer")

        field.assertTextEquals("Plano novo")
        rule.onNodeWithContentDescription("Refazer").assertIsNotEnabled()
        pressBack()
        assertEquals("Plano novo", File(app.root, "Plano novo.md").readText())
    }

    // BAR-02 AC 5: # insere `#` no cursor; como ação da barra, é um passo próprio do desfazer
    @Test
    fun hashInsertsHashAtTheCursorAsItsOwnStep() {
        openNewNote()
        field.performTextInput("Ideia\n")
        field.performTextInput("a")
        tap("Tag")
        field.assertTextEquals("Ideia\na#")

        tap("Desfazer")
        field.assertTextEquals("Ideia\na")
        tap("Refazer")
        pressBack()
        assertEquals("Ideia\na#", File(app.root, "Ideia.md").readText())
    }

    /** Records the keyboard requests the editor makes. */
    private class FakeKeyboard : SoftwareKeyboardController {
        var hides = 0
        override fun show() {}
        override fun hide() { hides++ }
    }

    // BAR-02 AC 6: Esconder teclado fecha o teclado
    @Test
    fun hideKeyboardClosesTheKeyboard() {
        val keyboard = FakeKeyboard()
        openNewNote(keyboard)
        tap("Esconder teclado")
        assertEquals(1, keyboard.hides)
    }

    // BAR-01 edge case: fechar e reabrir a nota começa com o histórico vazio
    @Test
    fun reopeningTheNoteStartsWithEmptyHistory() {
        openNewNote()
        field.performTextInput("Livro\nler")
        pressBack()

        rule.onNode(hasText("Livro") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
        field.performClick()
        rule.waitForIdle()

        field.assertTextEquals("Livro\nler")
        rule.onNodeWithContentDescription("Desfazer").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Refazer").assertIsNotEnabled()
        assertTrue(File(app.root, "Livro.md").exists())
    }
}
