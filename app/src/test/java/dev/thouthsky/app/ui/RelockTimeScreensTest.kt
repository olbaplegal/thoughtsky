package dev.thouthsky.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import dev.thouthsky.app.domain.RelockAfter
import dev.thouthsky.app.ui.editor.EDITOR_FIELD_TAG
import dev.thouthsky.app.ui.notes.NOTE_LIST_TAG
import dev.thouthsky.app.ui.notes.UNLOCK_PROMPT_TITLE
import dev.thouthsky.app.ui.search.SEARCH_FIELD_TAG
import dev.thouthsky.app.ui.search.SEARCH_RESULTS_TAG
import dev.thouthsky.app.ui.trash.TRASH_LIST_TAG
import dev.thouthsky.app.ui.trash.TRASH_NOTE_TEXT_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * PRIV-01 AC 2–4 on every screen that opens a locked note (L-008, L-011): the editor (from the
 * list), the trashed note and the search results, with the lock session's clock driven by the test.
 */
@RunWith(RobolectricTestRunner::class)
class RelockTimeScreensTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val secret = "Segredo\nsenha do cofre"
    private val oldSecret = "Antigo\nsenha velha"

    @Before
    fun givenLockedNotes() {
        app.note("Ideia.md", "Ideia\nguardar", 2_000_000L)
        app.note("Segredo.md", secret, 1_000_000L)
        app.trashedNote("Antigo.md", oldSecret)
        File(app.root, ".thouthsky.json")
            .writeText("""{"version":1,"pinned":[],"locked":["Segredo.md",".lixeira/Antigo.md"]}""")
        app.launch()
    }

    private fun relockAfter(choice: RelockAfter) {
        runBlocking { app.container.settingsStore.update { it.copy(relockAfter = choice) } }
        rule.waitForIdle()
    }

    private fun prompts() = app.authenticator.prompts.size

    private fun back() {
        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.waitForIdle()
    }

    private fun backgroundAndReturn() {
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        app.goToBackground()
        app.comeBack()
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    private fun shown(text: String) = rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().size

    // ---- editor, opened from the list ----

    private fun openSecretFromList() {
        rule.onNode(hasText("Segredo") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
    }

    // PRIV-01 AC 3: com 1 minuto, sair da nota e reabrir antes de 60 s não pede; depois de 60 s pede
    @Test
    fun editorOneMinuteReopenBeforeAndAfterTheTime() {
        relockAfter(RelockAfter.ONE_MINUTE)
        openSecretFromList()
        assertEquals(1, prompts())
        back()

        app.clock += 59_999
        openSecretFromList()
        assertEquals(1, prompts())
        assertEquals(Routes.EDITOR, app.route)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(secret)
        back()

        app.clock += 60_000
        app.authenticator.succeeds = false
        openSecretFromList()
        assertEquals(listOf(UNLOCK_PROMPT_TITLE, UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(Routes.NOTES, app.route)
        assertEquals(0, shown("senha do cofre"))
    }

    // PRIV-01 AC 3: o app ir para segundo plano também conta: volta antes do prazo sem pedir, depois pede
    @Test
    fun editorOneMinuteBackgroundCountsToo() {
        relockAfter(RelockAfter.ONE_MINUTE)
        openSecretFromList()
        app.clock += 1_000
        backgroundAndReturn() // left at clock, back at once
        assertEquals(1, prompts())
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(secret)

        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        app.goToBackground()
        app.clock += 60_000
        app.comeBack()
        app.authenticator.succeeds = false
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        assertEquals(2, prompts())
        assertEquals(Routes.NOTES, app.route)
        assertEquals(0, shown("senha do cofre"))
    }

    // PRIV-01 AC 3: segundo plano a partir da lista (depois de sair da nota) também conta
    @Test
    fun editorOneMinuteBackgroundFromTheListThenReopenAfterTheTimeAsks() {
        relockAfter(RelockAfter.ONE_MINUTE)
        openSecretFromList()
        back()
        app.clock += 30_000
        backgroundAndReturn()
        app.clock += 30_000 // 60 s since leaving the note
        openSecretFromList()
        assertEquals(2, prompts())
    }

    // PRIV-01 AC 4: o tempo passar com a nota aberta não a fecha nem pede de novo
    @Test
    fun editorOneMinuteTimePassingWithTheNoteOpenKeepsIt() {
        relockAfter(RelockAfter.ONE_MINUTE)
        openSecretFromList()
        app.clock += 10 * 60_000
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        assertEquals(1, prompts())
        assertEquals(Routes.EDITOR, app.route)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(secret)
    }

    // PRIV-01 AC 2: "Imediatamente" (padrão) pede de novo ao reabrir, sem o relógio andar
    @Test
    fun editorImmediatelyAsksAgainOnReopening() {
        openSecretFromList()
        back()
        openSecretFromList()
        assertEquals(2, prompts())
    }

    // PRIV-01 AC 2: "Imediatamente" pede de novo depois do segundo plano, sem o relógio andar
    @Test
    fun editorImmediatelyAsksAgainAfterTheBackground() {
        openSecretFromList()
        backgroundAndReturn()
        assertEquals(2, prompts())
    }

    // ---- trashed note ----

    private fun openTrash() {
        rule.runOnUiThread { app.navController.navigate(Routes.TRASH) }
        rule.waitForIdle()
    }

    private fun tapOldSecret() {
        rule.onNode(hasText("Antigo") and hasAnyAncestor(hasTestTag(TRASH_LIST_TAG))).performClick()
        rule.waitForIdle()
    }

    // PRIV-01 AC 3 na lixeira: antes do prazo não pede; depois pede
    @Test
    fun trashOneMinuteReopenBeforeAndAfterTheTime() {
        relockAfter(RelockAfter.ONE_MINUTE)
        openTrash()
        tapOldSecret()
        assertEquals(1, prompts())
        back()
        assertEquals(Routes.TRASH, app.route)

        app.clock += 59_999
        tapOldSecret()
        assertEquals(1, prompts())
        assertEquals(Routes.TRASH_NOTE, app.route)
        rule.onNodeWithTag(TRASH_NOTE_TEXT_TAG).assertTextEquals(oldSecret)
        back()

        app.clock += 60_000
        app.authenticator.succeeds = false
        tapOldSecret()
        assertEquals(2, prompts())
        assertEquals(Routes.TRASH, app.route)
        assertEquals(0, shown("senha velha"))
    }

    // PRIV-01 AC 3 na lixeira: o segundo plano com a nota aberta conta; depois do prazo pede ao voltar
    @Test
    fun trashOneMinuteBackgroundCountsToo() {
        relockAfter(RelockAfter.ONE_MINUTE)
        openTrash()
        tapOldSecret()
        backgroundAndReturn()
        assertEquals(1, prompts())
        rule.onNodeWithTag(TRASH_NOTE_TEXT_TAG).assertTextEquals(oldSecret)

        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        app.goToBackground()
        app.clock += 60_000
        app.comeBack()
        app.authenticator.succeeds = false
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        assertEquals(2, prompts())
        assertEquals(0, shown("senha velha"))
    }

    // PRIV-01 AC 2 na lixeira: "Imediatamente" pede de novo ao reabrir
    @Test
    fun trashImmediatelyAsksAgainOnReopening() {
        openTrash()
        tapOldSecret()
        back()
        tapOldSecret()
        assertEquals(2, prompts())
    }

    // ---- search results ----

    private fun searchAndOpenSecret() {
        rule.onNode(hasText("Segredo") and hasAnyAncestor(hasTestTag(SEARCH_RESULTS_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun openSearch() {
        rule.onNodeWithContentDescription("Buscar").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(SEARCH_FIELD_TAG).performTextInput("Segredo")
        rule.waitForIdle()
    }

    // PRIV-01 AC 3 pela busca: antes do prazo não pede; depois pede
    @Test
    fun searchOneMinuteReopenBeforeAndAfterTheTime() {
        relockAfter(RelockAfter.ONE_MINUTE)
        openSearch()
        searchAndOpenSecret()
        assertEquals(1, prompts())
        back()
        assertEquals(Routes.SEARCH, app.route)

        app.clock += 59_999
        searchAndOpenSecret()
        assertEquals(1, prompts())
        assertEquals(Routes.EDITOR, app.route)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(secret)
        back()

        app.clock += 60_000
        app.authenticator.succeeds = false
        searchAndOpenSecret()
        assertEquals(2, prompts())
        assertEquals(Routes.SEARCH, app.route)
        assertEquals(0, shown("senha do cofre"))
    }

    // PRIV-01 AC 2 pela busca: "Imediatamente" pede de novo ao reabrir
    @Test
    fun searchImmediatelyAsksAgainOnReopening() {
        openSearch()
        searchAndOpenSecret()
        back()
        searchAndOpenSecret()
        assertEquals(2, prompts())
    }
}
