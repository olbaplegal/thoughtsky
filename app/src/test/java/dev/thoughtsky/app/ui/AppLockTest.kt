package dev.thoughtsky.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import dev.thoughtsky.app.ui.editor.EDITOR_FIELD_TAG
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import dev.thoughtsky.app.ui.settings.LOCK_APP_TAG
import dev.thoughtsky.app.ui.settings.SettingsSection
import kotlinx.coroutines.runBlocking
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

/** APP-LOCK-01 wiring: the lock screen over the app, its prompt, a locked note behind it, and the switch in Privacidade. */
@RunWith(RobolectricTestRunner::class)
class AppLockTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val secret = "Segredo\nsenha do cofre"

    @Before
    fun givenALockedNote() {
        app.note("Segredo.md", secret)
        File(app.root, ".thoughtsky.json").writeText("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""")
        app.launch()
    }

    private fun lockAppOn() {
        runBlocking { app.container.settingsStore.update { it.copy(lockApp = true) } }
        rule.waitForIdle()
    }

    private fun backgroundAndReturn() {
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        app.goToBackground()
        app.comeBack()
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    private fun lockScreenShown() = rule.onAllNodes(hasTestTag(APP_LOCK_TAG)).fetchSemanticsNodes().isNotEmpty()

    // Ao voltar com a opção ligada, a tela de bloqueio cobre o app e já pede; reconhecido, ela some
    @Test
    fun comingBackLockedAsksAndOpens() {
        lockAppOn()
        backgroundAndReturn()
        assertEquals(listOf("Desbloquear o Thoughtsky"), app.authenticator.prompts)
        assertFalse(lockScreenShown())
        assertEquals(Routes.NOTES, app.route)
    }

    // Cancelado, o app continua bloqueado (sem as notas na tela) e "Desbloquear" pede de novo
    @Test
    fun cancelKeepsItLockedAndTheButtonAsksAgain() {
        lockAppOn()
        app.authenticator.succeeds = false
        backgroundAndReturn()
        assertTrue(lockScreenShown())
        assertEquals(0, rule.onAllNodes(hasText("Segredo")).fetchSemanticsNodes().size)

        app.authenticator.succeeds = true
        rule.onNodeWithTag(APP_UNLOCK_BUTTON_TAG).performClick()
        rule.waitForIdle()
        assertEquals(2, app.authenticator.prompts.size)
        assertFalse(lockScreenShown())
    }

    // Com uma nota bloqueada aberta, só o app pede (um pedido) e, desbloqueado, a nota aparece
    @Test
    fun aLockedNoteBehindTheLockAsksOnlyOnce() {
        lockAppOn()
        app.container.lockSession.unlockApp()
        rule.onNode(hasText("Segredo") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
        assertEquals(Routes.EDITOR, app.route)
        assertEquals(0, app.authenticator.prompts.size)

        backgroundAndReturn()
        assertEquals(listOf("Desbloquear o Thoughtsky"), app.authenticator.prompts)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(secret)
    }

    private fun openPrivacy() {
        rule.runOnUiThread { app.navController.navigate(Routes.settings(SettingsSection.PRIVACY)) }
        rule.waitForIdle()
    }

    private fun switch() = rule.onNodeWithTag(LOCK_APP_TAG).performScrollTo()

    // Ligar pede a identificação antes; recusada, fica desligada; aceita, liga sem trancar o app
    @Test
    fun turningItOnAsksFirst() {
        openPrivacy()
        app.authenticator.succeeds = false
        switch().performClick()
        rule.waitForIdle()
        switch().assertIsOff()
        assertFalse(app.container.settingsStore.settings.value.lockApp)

        app.authenticator.succeeds = true
        switch().performClick()
        rule.waitUntil(5_000) { app.container.settingsStore.settings.value.lockApp }
        switch().assertIsOn()
        assertFalse(lockScreenShown())
    }

    // Sem bloqueio de tela no celular, a opção fica desligada e desativada
    @Test
    fun withoutACredentialTheSwitchIsDisabled() {
        app.authenticator.available = false
        openPrivacy()
        switch().assertIsOff().assertIsNotEnabled()
    }
}
