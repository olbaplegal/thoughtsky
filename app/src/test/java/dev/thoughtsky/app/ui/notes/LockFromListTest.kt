package dev.thoughtsky.app.ui.notes

import dev.thoughtsky.app.data.hasNoMarks
import dev.thoughtsky.app.data.marksText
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
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.editor.EDITOR_FIELD_TAG
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** LOCK-01 / LOCK-02: the selection mode's lock actions and locked notes in the list (with a fake biometric prompt). */
@RunWith(RobolectricTestRunner::class)
class LockFromListTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val metaFile get() = File(app.root, ".thoughtsky.json")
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
        rule.onNodeWithContentDescription("Mais opções").performClick()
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

    // LOCK-01 AC 1 (SEL-03 AC 1: "Bloquear" está no ⋮ do modo de seleção, ao lado de "Arquivar")
    @Test
    fun selectionMenuShowsLock() {
        givenNotes()
        longPress("Ideia")
        rule.onNodeWithText("Bloquear").assertIsDisplayed()
        rule.onNodeWithText("Arquivar").assertIsDisplayed()
        assertEquals(0, app.count("Desbloquear"))
    }

    // LOCK-01 AC 1 (SEL-03 AC 6): numa nota bloqueada o item vira "Desbloquear"
    @Test
    fun selectionMenuOnLockedNoteShowsUnlock() {
        givenNotes("""{"version":1,"pinned":["Segredo.md"],"locked":["Segredo.md"]}""")
        longPress("Segredo")
        rule.onNodeWithText("Desbloquear").assertIsDisplayed()
        assertEquals(0, app.count("Bloquear"))
    }

    // LOCK-01 AC 2 + AC 9 + LOCK-02 AC 3: Bloquear grava no .thoughtsky.json, mostra cadeado e
    // "Nota bloqueada" sem a prévia, e não mexe no .md
    @Test
    fun lockWritesMetaShowsLockedRowAndKeepsMarkdown() {
        givenNotes()
        assertEquals(1, previewsShown())
        longPress("Segredo")
        choose("Bloquear")

        assertEquals("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""", metaFile.marksText())
        assertEquals("Segredo", rowTexts("Segredo")[0])
        assertEquals("Nota bloqueada", rowTexts("Segredo")[1])
        assertEquals(0, previewsShown())
        assertEquals(listOf("Bloqueada"), rowDescriptions("Segredo"))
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
        assertTrue(metaFile.hasNoMarks())
        assertEquals(0, app.count("Nota bloqueada"))
    }

    // LOCK-02 AC 4: tocar numa nota bloqueada pede a autenticação; com sucesso abre e mostra o texto
    @Test
    fun openingLockedNoteAuthenticatesThenShowsText() {
        givenLockedSecret()
        row("Segredo").performClick()
        rule.waitForIdle()

        assertEquals(listOf("Desbloquear nota"), app.authenticator.prompts)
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

        assertEquals(listOf("Desbloquear nota"), app.authenticator.prompts)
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

        assertEquals(listOf("Desbloquear nota"), app.authenticator.prompts)
        assertEquals("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""", metaFile.marksText())
        assertEquals("Nota bloqueada", rowTexts("Segredo")[1])
    }

    // LOCK-02 AC 7 + LOCK-01 AC 9: autenticado, Desbloquear tira o bloqueio do .thoughtsky.json sem mexer no .md
    @Test
    fun unlockWithAuthenticationRemovesLock() {
        givenLockedSecret()
        longPress("Segredo")
        choose("Desbloquear")

        assertEquals(listOf("Desbloquear nota"), app.authenticator.prompts)
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.marksText())
        assertEquals(1, previewsShown())
        assertEquals(0, app.count("Nota bloqueada"))
        assertEquals(emptyList<String>(), rowDescriptions("Segredo"))
        assertArrayEquals(secretBytes, secretFile.readBytes())
    }

    // LOCK-01 AC 1 (SEL-02): Fixar e Mover para lixeira, agora na barra de seleção, funcionam
    @Test
    fun selectionBarPinAndTrashActionsWork() {
        givenNotes()
        row("Segredo").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Fixar").performClick()
        rule.waitForIdle()
        assertEquals("""{"version":1,"pinned":["Segredo.md"],"locked":[]}""", metaFile.marksText())

        row("Ideia").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Mover para lixeira").performClick()
        rule.waitForIdle()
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
            assertTrue(metaFile.hasNoMarks())
            assertEquals(0, app.count("Nota bloqueada"))
        } finally {
            app.root.setWritable(true)
        }
    }
}
