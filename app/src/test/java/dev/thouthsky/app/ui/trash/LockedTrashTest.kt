package dev.thouthsky.app.ui.trash

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.notes.DRAWER_ALL_TAG
import dev.thouthsky.app.ui.notes.LOCKED_DESCRIPTION
import dev.thouthsky.app.ui.notes.LOCKED_PREVIEW
import dev.thouthsky.app.ui.notes.NOTE_LIST_TAG
import dev.thouthsky.app.ui.notes.NO_CREDENTIAL_MESSAGE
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

/** Edge case (LOCK-02 AC 3–6 in the trash): a locked note in the trash stays protected. */
@RunWith(RobolectricTestRunner::class)
class LockedTrashTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val secret = "Segredo\nsenha do cofre"
    private val trashKey = ".lixeira/Segredo.md"
    private val metaFile get() = File(app.root, ".thouthsky.json")

    @Before
    fun givenLockedNoteInTrash() {
        app.note("Ideia.md", "Ideia\nguardar")
        app.trashedNote("Segredo.md", secret)
        metaFile.writeText("""{"version":1,"pinned":[],"locked":["$trashKey"]}""")
        app.launch()
    }

    private fun openTrash() = app.openTrash()

    private fun tapSecret() {
        rule.onNode(hasText("Segredo") and hasAnyAncestor(hasTestTag(TRASH_LIST_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun secretShown() = rule.onAllNodes(hasText("senha do cofre", substring = true)).fetchSemanticsNodes().size

    private fun inTrashList(matcher: androidx.compose.ui.test.SemanticsMatcher) =
        rule.onAllNodes(matcher and hasAnyAncestor(hasTestTag(TRASH_LIST_TAG))).fetchSemanticsNodes().size

    // A lista da lixeira mostra o cadeado e "Nota bloqueada" no lugar da prévia
    @Test
    fun trashRowShowsLockAndLockedPreviewInsteadOfText() {
        openTrash()
        assertEquals(1, inTrashList(hasContentDescription(LOCKED_DESCRIPTION)))
        assertEquals(1, inTrashList(hasText(LOCKED_PREVIEW)))
        assertEquals(0, secretShown())
    }

    // Abrir pede a mesma autenticação; se der certo, mostra o texto
    @Test
    fun openingAsksForAuthenticationAndSuccessShowsText() {
        openTrash()
        tapSecret()
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(Routes.TRASH_NOTE, app.route)
        rule.onNodeWithTag(TRASH_NOTE_TEXT_TAG).assertTextEquals(secret)
    }

    // Cancelar fica na Lixeira sem mostrar o texto
    @Test
    fun cancelledAuthenticationStaysOnTrashWithoutText() {
        app.authenticator.succeeds = false
        openTrash()
        tapSecret()
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        app.assertOnTrashList()
        assertEquals(0, secretShown())
        rule.onNodeWithTag(TRASH_NOTE_TEXT_TAG).assertDoesNotExist()
    }

    // Sem credencial no celular: explica e não abre
    @Test
    fun withoutCredentialShowsMessageAndDoesNotOpen() {
        app.authenticator.available = false
        openTrash()
        tapSecret()
        rule.onNodeWithText(NO_CREDENTIAL_MESSAGE).assertExists()
        app.assertOnTrashList()
        assertEquals(0, secretShown())
    }

    // A rota direta sem sessão desbloqueada nunca mostra o texto
    @Test
    fun directRouteWithoutSessionNeverShowsText() {
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { app.navController.navigate(Routes.trashNote("Segredo.md")) }
        repeat(20) {
            rule.mainClock.advanceTimeByFrame()
            assertEquals(0, secretShown())
            rule.onNodeWithTag(TRASH_NOTE_TEXT_TAG).assertDoesNotExist()
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(Routes.NOTES, app.route)
        assertEquals(0, secretShown())
        assertEquals(emptyList<String>(), app.authenticator.prompts)
    }

    // Sair da nota bloqueia de novo: reabrir pede a autenticação outra vez
    @Test
    fun leavingLocksAgain() {
        openTrash()
        tapSecret()
        assertTrue(app.container.lockSession.isUnlocked(trashKey))
        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.waitForIdle()
        app.assertOnTrashList()
        assertFalse(app.container.lockSession.isUnlocked(trashKey))

        app.authenticator.succeeds = false
        tapSecret()
        assertEquals(listOf(UNLOCK_PROMPT_TITLE, UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(0, secretShown())
    }

    // O app vai para segundo plano com a nota aberta: ao voltar pede de novo; cancelar sai sem texto
    @Test
    fun backgroundWithNoteOpenAsksAgainAndCancelLeaves() {
        openTrash()
        tapSecret()
        app.authenticator.succeeds = false
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        app.goToBackground()
        app.comeBack()
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()

        assertEquals(listOf(UNLOCK_PROMPT_TITLE, UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        app.assertOnTrashList()
        assertEquals(0, secretShown())
    }

    // Voltar do segundo plano pede de novo; a tela do PIN (atividade e app param e voltam)
    // não abre um segundo pedido nem rebloqueia, e a nota da lixeira segue aberta depois do PIN
    @Test
    fun pinScreenDuringReauthenticationDoesNotAskTwice() {
        openTrash()
        tapSecret()
        rule.onNodeWithTag(TRASH_NOTE_TEXT_TAG).assertTextEquals(secret)

        // o app vai para segundo plano e volta: pede de novo, e a pessoa escolhe o PIN
        app.authenticator.hold = true
        leaveAndReturn()
        assertEquals(listOf(UNLOCK_PROMPT_TITLE, UNLOCK_PROMPT_TITLE), app.authenticator.prompts)

        // a tela do PIN cobre o app inteiro enquanto o pedido está aberto
        leaveAndReturn()
        app.authenticator.finish(true)
        rule.waitForIdle()

        assertEquals(listOf(UNLOCK_PROMPT_TITLE, UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(Routes.TRASH_NOTE, app.route)
        assertTrue(app.container.lockSession.isUnlocked(trashKey))
        rule.onNodeWithTag(TRASH_NOTE_TEXT_TAG).assertTextEquals(secret)
    }

    private fun leaveAndReturn() {
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        app.goToBackground()
        app.comeBack()
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    // Restaurar uma nota bloqueada da lixeira a mantém bloqueada
    @Test
    fun restoreKeepsNoteLocked() {
        openTrash()
        tapSecret()
        rule.onNodeWithText("Restaurar").performClick()
        rule.waitForIdle()

        assertEquals(Routes.NOTES, app.route)
        assertEquals(secret, File(app.root, "Segredo.md").readText())
        assertTrue(app.container.repository.meta.value.isLocked("Segredo.md"))
        assertTrue(metaFile.readText().contains("\"Segredo.md\""))
        assertFalse(app.container.lockSession.isUnlocked("Segredo.md"))
        // The list stays on "Lixeira" (VIS-04); the restored note shows, locked, under "Notas".
        app.assertOnTrashList()
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(DRAWER_ALL_TAG).performClick()
        rule.waitForIdle()
        assertEquals(1, rule.onAllNodes(hasText(LOCKED_PREVIEW) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).fetchSemanticsNodes().size)
        assertEquals(0, secretShown())
    }

    // Apagar para sempre uma nota bloqueada da lixeira continua funcionando
    @Test
    fun deleteForeverRemovesFileAndRecord() {
        openTrash()
        tapSecret()
        rule.onNodeWithText("Apagar para sempre").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Apagar").performClick()
        rule.waitForIdle()

        assertFalse(File(app.trashDir, "Segredo.md").exists())
        assertFalse(app.container.repository.meta.value.isLocked(trashKey))
        assertFalse(metaFile.readText().contains("Segredo"))
        app.assertOnTrashList()
    }
}
