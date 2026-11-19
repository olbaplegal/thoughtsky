package dev.thouthsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.notes.NOTE_LIST_TAG
import dev.thouthsky.app.ui.notes.UNLOCK_PROMPT_TITLE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** LOCK-02 AC 4–6: a locked note locks again when leaving it or when the app goes to the background. */
@RunWith(RobolectricTestRunner::class)
class RelockEditorTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val secret = "Segredo\nsenha do cofre"

    @Before
    fun givenLockedNote() {
        app.note("Ideia.md", "Ideia\nguardar", 2_000_000L)
        app.note("Segredo.md", secret, 1_000_000L)
        File(app.root, ".thouthsky.json").writeText("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""")
        app.launch()
    }

    private fun openSecretFromList() {
        rule.onNode(hasText("Segredo") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun secretShown() = rule.onAllNodes(hasText("senha do cofre", substring = true)).fetchSemanticsNodes().size

    private fun backgroundAndReturn() {
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        app.goToBackground()
        app.comeBack()
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    // LOCK-02 AC 6: abrir, voltar e reabrir pede a autenticação de novo
    @Test
    fun reopeningAfterLeavingAsksAgain() {
        openSecretFromList()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(secret)
        assertTrue(app.container.lockSession.isUnlocked("Segredo.md"))
        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.waitForIdle()
        assertEquals(Routes.NOTES, app.route)
        assertFalse(app.container.lockSession.isUnlocked("Segredo.md"))

        app.authenticator.succeeds = false
        openSecretFromList()
        assertEquals(listOf(UNLOCK_PROMPT_TITLE, UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(Routes.NOTES, app.route)
        assertEquals(0, secretShown())

        app.authenticator.succeeds = true
        openSecretFromList()
        assertEquals(3, app.authenticator.prompts.size)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(secret)
    }

    // LOCK-02 AC 6 + AC 5: o app vai para segundo plano com a nota aberta → ao voltar pede de novo;
    // cancelar volta para a lista sem mostrar o texto
    @Test
    fun backgroundWithNoteOpenAsksAgainAndCancelGoesBackToList() {
        openSecretFromList()
        app.authenticator.succeeds = false
        backgroundAndReturn()

        assertEquals(listOf(UNLOCK_PROMPT_TITLE, UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(Routes.NOTES, app.route)
        assertEquals(0, secretShown())
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertDoesNotExist()
        assertEquals(secret, File(app.root, "Segredo.md").readText())
    }

    // LOCK-02 AC 6 + AC 4: ao voltar do segundo plano, autenticar de novo mantém a nota aberta
    @Test
    fun backgroundWithNoteOpenAsksAgainAndSuccessKeepsNote() {
        openSecretFromList()
        backgroundAndReturn()

        assertEquals(listOf(UNLOCK_PROMPT_TITLE, UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(Routes.EDITOR, app.route)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(secret)
    }

    // LOCK-02 AC 6: sem ir para segundo plano (só a tela parar e voltar), não pede de novo
    @Test
    fun activityStopWithoutBackgroundDoesNotAskAgain() {
        openSecretFromList()
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()

        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(secret)
    }

    // Edge case: renomear a nota aberta (o arquivo muda de nome) e a tela parar e voltar não pede de novo
    @Test
    fun renamingOpenNoteKeepsItUnlockedUnderNewName() {
        openSecretFromList()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextReplacement("Cofre\nsenha do cofre")
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()

        assertTrue(File(app.root, "Cofre.md").exists())
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertTrue(app.container.lockSession.isUnlocked("Cofre.md"))
        assertEquals(Routes.EDITOR, app.route)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Cofre\nsenha do cofre")

        // sair da nota bloqueia o novo nome também
        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.waitForIdle()
        assertFalse(app.container.lockSession.isUnlocked("Cofre.md"))
    }

    // LOCK-02 AC 4 (defesa no editor): a rota direta para uma nota bloqueada, sem sessão, não mostra o texto
    @Test
    fun directRouteToLockedNoteNeverShowsText() {
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { app.navController.navigate(Routes.editor("Segredo.md")) }
        // frame by frame through the transition: the text is never on screen
        repeat(20) {
            rule.mainClock.advanceTimeByFrame()
            assertEquals(0, secretShown())
            rule.onNodeWithTag(EDITOR_FIELD_TAG).assertDoesNotExist()
        }

        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(Routes.NOTES, app.route)
        assertEquals(0, secretShown())
        assertEquals(emptyList<String>(), app.authenticator.prompts)
        assertEquals(secret, File(app.root, "Segredo.md").readText())
    }

    // LOCK-02: uma nota que não está bloqueada abre direto pela rota, sem pedir nada
    @Test
    fun directRouteToUnlockedNoteOpensNormally() {
        rule.runOnUiThread { app.navController.navigate(Routes.editor("Ideia.md")) }
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Ideia\nguardar")
        assertEquals(emptyList<String>(), app.authenticator.prompts)
    }
}
