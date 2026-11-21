package dev.thouthsky.app.ui.notes

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.editor.EDITOR_FIELD_TAG
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** LOCK-01 / LOCK-02: long-press menu and locked notes in the list (with a fake biometric prompt). */
@RunWith(RobolectricTestRunner::class)
class LockFromListTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val metaFile get() = File(app.root, ".thouthsky.json")
    private val secretFile get() = File(app.root, "Segredo.md")
    private val secretBytes = "Segredo\nsenha do cofre\nnão contar".toByteArray()

    private fun givenNotes(meta: String? = null) {
        app.note("Ideia.md", "Ideia\nguardar", 2_000_000L)
        secretFile.writeBytes(secretBytes)
        secretFile.setLastModified(1_000_000L)
        if (meta != null) metaFile.writeText(meta)
        app.launch()
    }

    private fun givenLockedSecret() = givenNotes("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""")

    private fun row(title: String) = rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG)))

    private fun longPress(title: String) {
        row(title).performTouchInput { longClick() }
        rule.waitForIdle()
        // SEL-01: the long press selects the note; its actions are in the selection bar's ⋮.
        rule.onNodeWithContentDescription(MORE_OPTIONS_DESCRIPTION).performClick()
        rule.waitForIdle()
    }

    private fun choose(item: String) {
        rule.onNodeWithText(item).performClick()
        rule.waitForIdle()
    }

    private fun rowTexts(title: String) =
        row(title).fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }

    /** Nodes showing the secret text (its preview in the list, or the editor). */
    private fun previewsShown() =
        rule.onAllNodes(hasText("senha do cofre", substring = true)).fetchSemanticsNodes().size

    private fun rowDescriptions(title: String) =
        row(title).fetchSemanticsNode().config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }

    // LOCK-01 AC 1 (VIS-05 AC 1: "Fixar" passou a "Fixar no topo"): o toque longo abre o menu com Fixar no topo, Bloquear e Mover para lixeira
    @Test
    fun longPressShowsMenuWithThreeActions() {
        givenNotes()
        longPress("Ideia")
        rule.onNodeWithText("Fixar no topo").assertIsDisplayed()
        rule.onNodeWithText("Bloquear").assertIsDisplayed()
        rule.onNodeWithText("Mover para lixeira").assertIsDisplayed()
        assertEquals(0, app.count("Desafixar"))
        assertEquals(0, app.count("Desbloquear"))
    }

    // LOCK-01 AC 1: numa nota fixada e bloqueada os rótulos viram Desafixar e Desbloquear
    @Test
    fun longPressOnPinnedLockedNoteShowsUnpinAndUnlock() {
        givenNotes("""{"version":1,"pinned":["Segredo.md"],"locked":["Segredo.md"]}""")
        longPress("Segredo")
        rule.onNodeWithText("Desafixar").assertIsDisplayed()
        rule.onNodeWithText("Desbloquear").assertIsDisplayed()
        rule.onNodeWithText("Mover para lixeira").assertIsDisplayed()
        assertEquals(0, app.count("Fixar no topo"))
        assertEquals(0, app.count("Bloquear"))
    }

    // LOCK-01 AC 2 + AC 9 + LOCK-02 AC 3: Bloquear grava no .thouthsky.json, mostra cadeado e
    // "Nota bloqueada" sem a prévia, e não mexe no .md
    @Test
    fun lockWritesMetaShowsLockedRowAndKeepsMarkdown() {
        givenNotes()
        assertEquals(1, previewsShown())
        longPress("Segredo")
        choose("Bloquear")

        assertEquals("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""", metaFile.readText())
        assertEquals("Segredo", rowTexts("Segredo")[0])
        assertEquals(LOCKED_PREVIEW, rowTexts("Segredo")[1])
        assertEquals(0, previewsShown())
        assertEquals(listOf(LOCKED_DESCRIPTION), rowDescriptions("Segredo"))
        assertEquals(emptyList<String>(), rowDescriptions("Ideia"))
        assertArrayEquals(secretBytes, secretFile.readBytes())
        assertEquals(emptyList<String>(), app.authenticator.prompts)
    }

    // LOCK-02 AC 8: sem biometria nem PIN, Bloquear avisa e não bloqueia
    @Test
    fun lockWithoutCredentialShowsMessageAndDoesNotLock() {
        givenNotes()
        app.authenticator.available = false
        longPress("Segredo")
        choose("Bloquear")

        rule.onNodeWithText("Configure um bloqueio de tela no Android para bloquear notas.").assertIsDisplayed()
        assertFalse(metaFile.exists())
        assertEquals(0, app.count(LOCKED_PREVIEW))
    }

    // LOCK-02 AC 4: tocar numa nota bloqueada pede a autenticação; com sucesso abre e mostra o texto
    @Test
    fun openingLockedNoteAuthenticatesThenShowsText() {
        givenLockedSecret()
        row("Segredo").performClick()
        rule.waitForIdle()

        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(Routes.EDITOR, app.route)
        assertEquals("Segredo.md", app.argument("file"))
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(String(secretBytes))
    }

    // LOCK-02 AC 5: autenticação cancelada ou com falha fica na lista sem mostrar o texto
    @Test
    fun cancelledAuthenticationStaysInListWithoutText() {
        givenLockedSecret()
        app.authenticator.succeeds = false
        row("Segredo").performClick()
        rule.waitForIdle()

        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(Routes.NOTES, app.route)
        assertEquals(0, previewsShown())
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertDoesNotExist()
    }

    // LOCK-02 AC 7 + LOCK-01 AC 9: Desbloquear exige a autenticação; falhando, continua bloqueada
    @Test
    fun unlockFailsWithoutAuthentication() {
        givenLockedSecret()
        app.authenticator.succeeds = false
        longPress("Segredo")
        choose("Desbloquear")

        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""", metaFile.readText())
        assertEquals(LOCKED_PREVIEW, rowTexts("Segredo")[1])
    }

    // LOCK-02 AC 7 + LOCK-01 AC 9: autenticado, Desbloquear tira o bloqueio do .thouthsky.json sem mexer no .md
    @Test
    fun unlockWithAuthenticationRemovesLock() {
        givenLockedSecret()
        longPress("Segredo")
        choose("Desbloquear")

        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.readText())
        assertEquals(1, previewsShown())
        assertEquals(0, app.count(LOCKED_PREVIEW))
        assertEquals(emptyList<String>(), rowDescriptions("Segredo"))
        assertArrayEquals(secretBytes, secretFile.readBytes())
    }

    // LOCK-01 AC 1: as ações do menu funcionam (Fixar grava; Mover para lixeira move o arquivo)
    @Test
    fun menuPinAndTrashActionsWork() {
        givenNotes()
        longPress("Segredo")
        choose("Fixar no topo")
        assertEquals("""{"version":1,"pinned":["Segredo.md"],"locked":[]}""", metaFile.readText())

        longPress("Ideia")
        choose("Mover para lixeira")
        assertFalse(File(app.root, "Ideia.md").exists())
        assertEquals("Ideia\nguardar", File(app.trashDir, "Ideia.md").readText())
        rule.onNodeWithText("Nota movida para a lixeira").assertIsDisplayed()
    }

    // Design (Error Handling): falha ao gravar o bloqueio → mensagem de "não foi possível salvar"
    @Test
    fun lockWriteFailureShowsSaveFailedMessage() {
        givenNotes()
        app.root.setWritable(false)
        try {
            longPress("Segredo")
            choose("Bloquear")
            rule.onNodeWithText("Não foi possível salvar. Tentaremos de novo.").assertIsDisplayed()
            assertFalse(metaFile.exists())
            assertEquals(0, app.count(LOCKED_PREVIEW))
        } finally {
            app.root.setWritable(true)
        }
    }
}
