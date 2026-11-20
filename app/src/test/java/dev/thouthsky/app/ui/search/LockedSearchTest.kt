package dev.thouthsky.app.ui.search

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.editor.EDITOR_FIELD_TAG
import dev.thouthsky.app.ui.notes.LOCKED_DESCRIPTION
import dev.thouthsky.app.ui.notes.LOCKED_PREVIEW
import dev.thouthsky.app.ui.notes.UNLOCK_PROMPT_TITLE
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** SRCH-05: a busca nunca procura nem mostra o texto de uma nota bloqueada (L-008, L-011). */
@RunWith(RobolectricTestRunner::class)
class LockedSearchTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val secret = "Senhas\nsegredo do cofre\n- [ ] trocar senha"

    private fun givenLockedNote() {
        app.note("Senhas.md", secret, 2_000_000L)
        app.note("Ideia.md", "Ideia\nnada de segredo aqui não", 1_000_000L)
        File(app.root, ".thouthsky.json").writeText("""{"version":1,"pinned":[],"locked":["Senhas.md"]}""")
        app.launch()
        rule.onNodeWithContentDescription("Buscar").performClick()
        rule.waitForIdle()
    }

    private fun type(text: String) {
        rule.onNodeWithTag(SEARCH_FIELD_TAG).performTextInput(text)
        rule.waitForIdle()
    }

    /** Nodes showing any of the locked note's text (the field itself holds what was typed). */
    private fun secretShown() = listOf("cofre", "trocar senha").sumOf {
        rule.onAllNodes(hasText(it, substring = true) and !hasTestTag(SEARCH_FIELD_TAG)).fetchSemanticsNodes().size
    }

    private fun lockedRow() = rule.onNode(hasText("Senhas") and hasAnyAncestor(hasTestTag(SEARCH_RESULTS_TAG)))

    private fun rowTexts() = lockedRow().fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

    private fun rowDescriptions() =
        lockedRow().fetchSemanticsNode().config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }

    // SRCH-05 AC 1: uma palavra só do texto da nota bloqueada não acha nada
    @Test
    fun bodyWordOfLockedNoteFindsNothing() {
        givenLockedNote()
        type("cofre")
        rule.onNodeWithText("Nenhuma nota encontrada").assertIsDisplayed()
        assertEquals(0, secretShown())
    }

    // SRCH-05 AC 1: palavra presente nas duas → só a não bloqueada casa pelo corpo
    @Test
    fun sharedBodyWordFindsOnlyTheUnlockedNote() {
        givenLockedNote()
        type("segredo")
        rule.onNodeWithText("1 nota").assertIsDisplayed()
        lockedRow().assertDoesNotExist()
    }

    // SRCH-05 AC 2: pelo título aparece com cadeado e "Nota bloqueada", sem trecho
    @Test
    fun titleMatchShowsLockAndPlaceholder() {
        givenLockedNote()
        type("senhas")
        rule.onNodeWithText("1 nota").assertIsDisplayed()
        assertEquals(listOf("Senhas", LOCKED_PREVIEW), rowTexts().take(2))
        assertEquals(listOf(LOCKED_DESCRIPTION), rowDescriptions())
        assertEquals(0, secretShown())
    }

    // SRCH-07 AC 2 + decisão: @bloqueadas e @tarefas listam a bloqueada como na gaveta, sem o texto
    @Test
    fun shortcutsListLockedNoteWithoutText() {
        givenLockedNote()
        type("@bloqueadas")
        assertEquals(listOf("Senhas", LOCKED_PREVIEW), rowTexts().take(2))
        rule.onNodeWithContentDescription("Limpar").performClick()
        type("@tarefas")
        assertEquals(listOf("Senhas", LOCKED_PREVIEW), rowTexts().take(2))
        assertEquals(0, secretShown())
    }

    // SRCH-05 AC 3: tocar pede a autenticação; com sucesso abre a nota no editor
    @Test
    fun tappingAuthenticatesThenOpens() {
        givenLockedNote()
        type("senhas")
        lockedRow().performClick()
        rule.waitForIdle()

        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(Routes.EDITOR, app.route)
        assertEquals("Senhas.md", app.argument("file"))
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(secret)
    }

    // SRCH-05 AC 3: cancelar a autenticação fica na busca, sem texto
    @Test
    fun cancelledAuthenticationStaysOnSearch() {
        givenLockedNote()
        app.authenticator.succeeds = false
        type("senhas")
        lockedRow().performClick()
        rule.waitForIdle()

        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(Routes.SEARCH, app.route)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertDoesNotExist()
        assertEquals(0, secretShown())
        assertEquals(LOCKED_PREVIEW, rowTexts()[1])
    }

    // Design (Error Handling): sem credencial, a mesma mensagem da lista e nada abre
    @Test
    fun noCredentialShowsMessageAndStays() {
        givenLockedNote()
        app.authenticator.available = false
        type("senhas")
        lockedRow().performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Configure um bloqueio de tela no Android para bloquear notas.").assertIsDisplayed()
        assertEquals(emptyList<String>(), app.authenticator.prompts)
        assertEquals(Routes.SEARCH, app.route)
        assertEquals(0, secretShown())
    }

    // SRCH-05 + L-008: voltar do editor bloqueia de novo; o resultado volta a esconder o texto
    @Test
    fun backFromEditorHidesTextAgain() {
        givenLockedNote()
        type("senhas")
        lockedRow().performClick()
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()

        assertEquals(Routes.SEARCH, app.route)
        assertEquals(LOCKED_PREVIEW, rowTexts()[1])
        assertEquals(0, secretShown())
        assertEquals(false, app.container.lockSession.isUnlocked("Senhas.md"))
    }
}
