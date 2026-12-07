package dev.thoughtsky.app.ui.editor

import dev.thoughtsky.app.str
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** BAR-01 and ANX-07: the editor bar (undo, redo, Anexar, Formatação, BIU). */
@RunWith(RobolectricTestRunner::class)
class EditorToolbarTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private val field get() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    private fun openNewNote() {
        app.launch()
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

    // ANX-07 AC 1, 2: da esquerda para a direita: Desfazer, Refazer, Anexar, Formatação, Estilos; sem Tag nem Esconder teclado
    @Test
    fun barShowsTheFiveButtonsInOrder() {
        openNewNote()
        assertEquals(listOf("Desfazer", "Refazer", "Anexar", "Formatação", "Estilos"), TOOLBAR_BUTTONS.map { str(it) })
        val lefts = TOOLBAR_BUTTONS.map {
            rule.onNode(hasContentDescription(str(it)) and hasAnyAncestor(hasTestTag(FORMAT_TOOLBAR_TAG)))
                .fetchSemanticsNode().boundsInRoot.left
        }
        assertEquals(lefts.sorted(), lefts)
        assertEquals(5, lefts.distinct().size)
        // Anexar fica no grupo da direita, junto de Formatação e Estilos (o espaço vazio fica entre Refazer e Anexar).
        val bar = rule.onNodeWithTag(FORMAT_TOOLBAR_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue(lefts[2] > bar.center.x)
        assertTrue(lefts[1] < bar.center.x)
        rule.onAllNodesWithContentDescription("Tag").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Esconder teclado").assertCountEquals(0)
    }

    // ANX-07 AC 4 / spec: Anexar abre o cartão; tocar de novo fecha
    @Test
    fun attachButtonTogglesItsCard() {
        openNewNote()
        rule.onAllNodesWithTag(ATTACH_PANEL_TAG).assertCountEquals(0)
        tap("Anexar")
        rule.onAllNodesWithTag(ATTACH_PANEL_TAG).assertCountEquals(1)
        tap("Anexar")
        rule.onAllNodesWithTag(ATTACH_PANEL_TAG).assertCountEquals(0)
    }

    // ANX-07 AC 4: com o cartão de anexar aberto, Formatação ou Estilos o troca pelo painel tocado
    @Test
    fun formattingAndStylesReplaceTheAttachCard() {
        openNewNote()
        tap("Anexar")
        tap("Formatação")
        rule.onAllNodesWithTag(ATTACH_PANEL_TAG).assertCountEquals(0)
        rule.onAllNodesWithTag(BLOCK_PANEL_TAG).assertCountEquals(1)
        tap("Anexar")
        tap("Estilos")
        rule.onAllNodesWithTag(ATTACH_PANEL_TAG).assertCountEquals(0)
        rule.onAllNodesWithTag(STYLE_PANEL_TAG).assertCountEquals(1)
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
