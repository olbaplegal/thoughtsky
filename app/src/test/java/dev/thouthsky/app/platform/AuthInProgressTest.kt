package dev.thouthsky.app.platform

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.editor.EDITOR_FIELD_TAG
import dev.thouthsky.app.ui.notes.NOTE_LIST_TAG
import dev.thouthsky.app.ui.notes.UNLOCK_PROMPT_TITLE
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Edge case: while the biometric/PIN prompt is open, going to the background does not lock notes again. */
@RunWith(RobolectricTestRunner::class)
class AuthInProgressTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val secret = "Segredo\nsenha do cofre"

    /** Starts a prompt through the app's authenticator; it stays open until [FakeAuthenticator.finish]. */
    @OptIn(DelicateCoroutinesApi::class, ExperimentalCoroutinesApi::class)
    private fun startPrompt() = GlobalScope.async(Dispatchers.Unconfined, CoroutineStart.UNDISPATCHED) {
        app.container.authenticator.authenticate(UNLOCK_PROMPT_TITLE)
    }

    // A tela do PIN leva o app para segundo plano: isso não rebloqueia durante a autenticação
    @Test
    fun backgroundDuringAuthenticationDoesNotLock() {
        app.launch()
        app.authenticator.hold = true
        app.container.lockSession.unlock("Diário.md")

        val prompt = startPrompt()
        app.goToBackground()
        app.comeBack()
        assertTrue(app.container.lockSession.isUnlocked("Diário.md"))
        app.authenticator.finish(true)
        assertTrue(prompt.isCompleted)
        assertTrue(app.container.lockSession.isUnlocked("Diário.md"))

        // depois da autenticação, ir para segundo plano bloqueia normalmente
        app.goToBackground()
        assertFalse(app.container.lockSession.isUnlocked("Diário.md"))
    }

    // Se a autenticação que estava em andamento falha, o bloqueio adiado vale
    @Test
    fun backgroundDuringFailedAuthenticationLocksAfterwards() {
        app.launch()
        app.authenticator.hold = true
        app.container.lockSession.unlock("Diário.md")

        startPrompt()
        app.goToBackground()
        app.comeBack()
        app.authenticator.finish(false)
        assertFalse(app.container.lockSession.isUnlocked("Diário.md"))
    }

    // No editor: voltar do segundo plano pede de novo; a tela do PIN (atividade e app param e voltam)
    // não abre um segundo pedido nem rebloqueia, e a nota segue aberta depois do PIN
    @Test
    fun pinScreenDuringReauthenticationInEditorDoesNotAskTwice() {
        app.note("Segredo.md", secret)
        File(app.root, ".thouthsky.json").writeText("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""")
        app.launch()
        rule.onNode(hasText("Segredo") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(secret)

        // o app vai para segundo plano e volta: pede de novo, e a pessoa escolhe o PIN
        app.authenticator.hold = true
        leaveAndReturn()
        assertEquals(listOf(UNLOCK_PROMPT_TITLE, UNLOCK_PROMPT_TITLE), app.authenticator.prompts)

        // a tela do PIN cobre o app inteiro enquanto o pedido está aberto
        leaveAndReturn()
        app.authenticator.finish(true)
        rule.waitForIdle()

        assertEquals(listOf(UNLOCK_PROMPT_TITLE, UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(Routes.EDITOR, app.route)
        assertTrue(app.container.lockSession.isUnlocked("Segredo.md"))
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(secret)
    }

    private fun leaveAndReturn() {
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        app.goToBackground()
        app.comeBack()
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }
}
