package dev.thouthsky.app.ui.notes

import android.content.ClipboardManager
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.thouthsky.app.platform.FakeDocumentCreator
import dev.thouthsky.app.platform.FakePdfWriter
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.editor.EDITOR_MENU_DIVIDER_TAG
import dev.thouthsky.app.ui.editor.EDITOR_MENU_ITEM_TAG
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/** VIS-05: the long-press menu of the list has the editor's ⋮ items, and a locked note authenticates first. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1000dp")
class LongPressMenuTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val downloads by lazy { tmp.newFolder("Downloads") }
    private val creator by lazy { FakeDocumentCreator(downloads) }
    private val pdf = FakePdfWriter()
    private val noteText = "# Título\n**negrito** e _itálico_ #casa\n- [ ] pão\n- [x] leite"
    private val metaFile get() = File(app.root, ".thouthsky.json")

    private fun launch(meta: String? = null) {
        app.note("Título.md", noteText, 2_000_000L)
        app.note("Outra.md", "Outra\nnada", 1_000_000L)
        if (meta != null) metaFile.writeText(meta)
        app.launch()
        app.container.documentCreator = creator
        app.container.pdfWriter = pdf
    }

    private fun launchLocked() = launch("""{"version":1,"pinned":[],"locked":["Título.md"]}""")

    private fun longPress(title: String = "Título") {
        rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performTouchInput { longClick() }
        rule.waitForIdle()
        // SEL-01: the long press selects the note; its actions are in the selection bar's ⋮.
        rule.onNodeWithContentDescription(MORE_OPTIONS_DESCRIPTION).performClick()
        rule.waitForIdle()
    }

    private fun tap(item: String) {
        rule.onNodeWithText(item).performClick()
        rule.waitForIdle()
    }

    private fun menuLabels(): List<String> =
        rule.onAllNodesWithTag(EDITOR_MENU_ITEM_TAG).fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].single().text }

    private fun clipboardText(): String? =
        rule.activity.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString()

    private fun startedActivity(): Intent? = shadowOf(rule.activity).nextStartedActivity

    /** The ACTION_SEND intent inside the chooser the app started. */
    private fun sharedIntent(): Intent {
        val started = startedActivity()!!
        assertEquals(Intent.ACTION_CHOOSER, started.action)
        @Suppress("DEPRECATION")
        return started.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
    }

    // VIS-05 AC 1: os 7 itens na ordem do editor, com separadores antes de "Fixar no topo" e de "Mover para lixeira"
    @Test
    fun menuHasTheSevenItemsInTheEditorOrderWithDividers() {
        launch()
        longPress()
        assertEquals(
            listOf("Compartilhar", "Copiar como", "Exportar", "Fixar no topo", "Arquivar", "Bloquear", "Mover para lixeira"),
            menuLabels(),
        )
        val items = rule.onAllNodesWithTag(EDITOR_MENU_ITEM_TAG).fetchSemanticsNodes().map { it.boundsInRoot }
        val dividers = rule.onAllNodesWithTag(EDITOR_MENU_DIVIDER_TAG).fetchSemanticsNodes().map { it.boundsInRoot }
        assertEquals(2, dividers.size)
        // Between "Exportar" (2) and "Fixar no topo" (3), and between "Bloquear" (5) and "Mover para lixeira" (6).
        assertTrue(items[2].bottom <= dividers[0].top && dividers[0].bottom <= items[3].top)
        assertTrue(items[5].bottom <= dividers[1].top && dividers[1].bottom <= items[6].top)
    }

    // VIS-05 AC 1: numa nota fixada, arquivada e bloqueada os rótulos viram Desafixar, Desarquivar e Desbloquear
    @Test
    fun pinnedArchivedLockedNoteShowsTheUndoLabels() {
        launch("""{"version":1,"pinned":["Título.md"],"locked":["Título.md"],"archived":["Título.md"]}""")
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(DRAWER_ARCHIVE_TAG).performClick()
        rule.waitForIdle()
        longPress()
        assertEquals(
            listOf("Compartilhar", "Copiar como", "Exportar", "Desafixar", "Desarquivar", "Desbloquear", "Mover para lixeira"),
            menuLabels(),
        )
    }

    // VIS-05 AC 2: Compartilhar faz o mesmo que no editor (markdown da nota, título como assunto)
    @Test
    fun shareSendsTheMarkdownWithTheTitle() {
        launch()
        longPress()
        tap("Compartilhar")
        val send = sharedIntent()
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("text/plain", send.type)
        assertEquals(noteText, send.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals("Título", send.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals(emptyList<String>(), app.authenticator.prompts)
    }

    // VIS-05 AC 2: Copiar como ▸ Markdown copia o texto exato do arquivo e mostra "Copiado"
    @Test
    fun copyMarkdownCopiesTheExactFileText() {
        launch()
        longPress()
        tap("Copiar como")
        assertEquals(listOf("‹ Voltar", "Markdown", "Texto puro"), menuLabels())
        tap("Markdown")
        assertEquals(noteText, clipboardText())
        rule.onNodeWithText("Copiado").assertIsDisplayed()
    }

    // VIS-05 AC 2: Copiar como ▸ Texto puro copia como o editor
    @Test
    fun copyPlainTextCopiesWithoutMarkdown() {
        launch()
        longPress()
        tap("Copiar como")
        tap("Texto puro")
        assertEquals("Título\nnegrito e itálico #casa\n☐ pão\n☑ leite", clipboardText())
        rule.onNodeWithText("Copiado").assertIsDisplayed()
    }

    // VIS-05 AC 2: Exportar ▸ Markdown (.md) sugere "Título.md", grava o texto exato e mostra "Exportado"
    @Test
    fun exportMarkdownWritesTheExactText() {
        launch()
        longPress()
        tap("Exportar")
        assertEquals(listOf("‹ Voltar", "Markdown (.md)", "Texto (.txt)", "PDF"), menuLabels())
        tap("Markdown (.md)")
        assertEquals(listOf("Título.md" to "text/markdown"), creator.requests)
        assertArrayEquals(noteText.toByteArray(Charsets.UTF_8), File(downloads, "Título.md").readBytes())
        rule.onNodeWithText("Exportado").assertIsDisplayed()
        assertEquals(noteText, File(app.root, "Título.md").readText())
    }

    // VIS-05 AC 2: Exportar ▸ Texto (.txt) grava o texto puro, como o editor
    @Test
    fun exportTextWritesThePlainText() {
        launch()
        longPress()
        tap("Exportar")
        tap("Texto (.txt)")
        assertEquals(listOf("Título.txt" to "text/plain"), creator.requests)
        assertEquals("Título\nnegrito e itálico #casa\n☐ pão\n☑ leite", File(downloads, "Título.txt").readText())
    }

    // VIS-05 AC 2: falha na gravação mostra a mesma mensagem do editor
    @Test
    fun exportFailureShowsTheEditorMessage() {
        launch()
        creator.failWrite = true
        longPress()
        tap("Exportar")
        tap("PDF")
        rule.onNodeWithText("Não foi possível exportar.").assertIsDisplayed()
        assertEquals(0, app.count("Exportado"))
    }

    // VIS-05 AC 3: nota bloqueada — Compartilhar pede a autenticação; cancelada, não compartilha
    @Test
    fun lockedShareCancelledSharesNothing() {
        launchLocked()
        app.authenticator.succeeds = false
        longPress()
        tap("Compartilhar")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertNull(startedActivity())
    }

    // VIS-05 AC 3: nota bloqueada — autenticada, Compartilhar envia o texto
    @Test
    fun lockedShareAuthenticatedShares() {
        launchLocked()
        longPress()
        tap("Compartilhar")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(noteText, sharedIntent().getStringExtra(Intent.EXTRA_TEXT))
    }

    // VIS-05 AC 3: nota bloqueada — Copiar como cancelado não copia nem mostra "Copiado"
    @Test
    fun lockedCopyCancelledCopiesNothing() {
        launchLocked()
        app.authenticator.succeeds = false
        longPress()
        tap("Copiar como")
        tap("Markdown")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertNull(clipboardText())
        assertEquals(0, app.count("Copiado"))
    }

    // VIS-05 AC 3: nota bloqueada — autenticada, Copiar como copia
    @Test
    fun lockedCopyAuthenticatedCopies() {
        launchLocked()
        longPress()
        tap("Copiar como")
        tap("Texto puro")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals("Título\nnegrito e itálico #casa\n☐ pão\n☑ leite", clipboardText())
        rule.onNodeWithText("Copiado").assertIsDisplayed()
    }

    // VIS-05 AC 3: sem biometria nem PIN, Copiar como de nota bloqueada avisa e não copia
    @Test
    fun lockedCopyWithoutCredentialExplainsAndCopiesNothing() {
        launchLocked()
        app.authenticator.available = false
        longPress()
        tap("Copiar como")
        tap("Markdown")
        rule.onNodeWithText(NO_CREDENTIAL_MESSAGE).assertIsDisplayed()
        assertNull(clipboardText())
    }

    // VIS-05 AC 3: nota bloqueada — Exportar cancelado não abre o "Salvar como" nem grava
    @Test
    fun lockedExportCancelledExportsNothing() {
        launchLocked()
        app.authenticator.succeeds = false
        longPress()
        tap("Exportar")
        tap("Markdown (.md)")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(emptyList<Pair<String, String>>(), creator.requests)
        assertEquals(emptyList<String>(), downloads.list()!!.toList())
        assertEquals(0, app.count("Exportado"))
    }

    // VIS-05 AC 3: nota bloqueada — autenticada, Exportar grava
    @Test
    fun lockedExportAuthenticatedExports() {
        launchLocked()
        longPress()
        tap("Exportar")
        tap("Markdown (.md)")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(listOf("Título.md" to "text/markdown"), creator.requests)
        assertEquals(noteText, File(downloads, "Título.md").readText())
        rule.onNodeWithText("Exportado").assertIsDisplayed()
    }
}
