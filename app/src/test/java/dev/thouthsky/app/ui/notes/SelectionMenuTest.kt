package dev.thouthsky.app.ui.notes

import android.content.ClipboardManager
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextEquals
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
import dev.thouthsky.app.platform.clearFileProviderCache
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.editor.EDITOR_MENU_DIVIDER_TAG
import dev.thouthsky.app.ui.editor.EDITOR_MENU_ITEM_TAG
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
import java.time.LocalDate
import java.util.zip.ZipFile
import dev.thouthsky.app.domain.severalNotesText
import dev.thouthsky.app.domain.severalNotesZipName

/**
 * SEL-03: "Mais opções" of the selection mode. It replaced the long-press menu of VIS-05: Compartilhar,
 * Copiar como and Exportar work on one note as in the editor, and a locked note authenticates first (L-008).
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1000dp")
class SelectionMenuTest {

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
        app.note("Título.md", noteText, 3_000_000L)
        app.note("Outra.md", "Outra\nnada", 2_000_000L)
        app.note("Terceira.md", "Terceira\nmais", 1_000_000L)
        if (meta != null) metaFile.writeText(meta)
        app.launch()
        app.container.documentCreator = creator
        app.container.pdfWriter = pdf
    }

    private fun launchLocked() = launch("""{"version":1,"pinned":[],"locked":["Título.md"]}""")

    private fun row(title: String) = rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG)))

    /** Long-presses the first title and taps the others. */
    private fun select(vararg titles: String) {
        row(titles.first()).performTouchInput { longClick() }
        rule.waitForIdle()
        titles.drop(1).forEach {
            row(it).performClick()
            rule.waitForIdle()
        }
    }

    /** Selects [titles] (only "Título" by default) and opens "Mais opções". */
    private fun openMenu(vararg titles: String = arrayOf("Título")) {
        select(*titles)
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
    }

    private fun tap(item: String) {
        rule.onNodeWithText(item).performClick()
        rule.waitForIdle()
    }

    private fun item(label: String) = rule.onNode(hasTestTag(EDITOR_MENU_ITEM_TAG) and hasText(label))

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

    private fun selecting() = rule.onAllNodes(hasTestTag(SELECTION_TITLE_TAG)).fetchSemanticsNodes().isNotEmpty()

    private fun openArchive() {
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(DRAWER_ARCHIVE_TAG).performClick()
        rule.waitForIdle()
    }

    // SEL-03 AC 1: Arquivar, Bloquear, um separador, Compartilhar, Copiar como e Exportar
    @Test
    fun menuHasTheItemsInOrderWithTheDivider() {
        launch()
        openMenu()
        assertEquals(listOf("Arquivar", "Bloquear", "Compartilhar", "Copiar como", "Exportar"), menuLabels())
        val items = rule.onAllNodesWithTag(EDITOR_MENU_ITEM_TAG).fetchSemanticsNodes().map { it.boundsInRoot }
        val dividers = rule.onAllNodesWithTag(EDITOR_MENU_DIVIDER_TAG).fetchSemanticsNodes().map { it.boundsInRoot }
        assertEquals(1, dividers.size)
        // Between "Bloquear" (1) and "Compartilhar" (2).
        assertTrue(items[1].bottom <= dividers[0].top && dividers[0].bottom <= items[2].top)
        listOf("Arquivar", "Bloquear", "Compartilhar", "Copiar como", "Exportar").forEach { item(it).assertIsEnabled() }
        assertEquals(0, app.count("Fixar no topo"))
        assertEquals(0, app.count("Mover para lixeira"))
    }

    // SEL-03 AC 4 + AC 6: todas arquivadas e bloqueadas → "Desarquivar" e "Desbloquear"
    @Test
    fun everySelectedArchivedAndLockedShowsTheUndoLabels() {
        launch("""{"version":1,"pinned":[],"locked":["Título.md","Outra.md"],"archived":["Título.md","Outra.md"]}""")
        openArchive()
        openMenu("Título", "Outra")
        assertEquals(listOf("Desarquivar", "Desbloquear", "Compartilhar", "Copiar como", "Exportar"), menuLabels())
    }

    // Edge case + SEL-03 AC 6: com uma não bloqueada na seleção o item é "Bloquear"
    @Test
    fun mixedLockedSelectionShowsLock() {
        launch("""{"version":1,"pinned":[],"locked":["Título.md"]}""")
        openMenu("Título", "Outra")
        assertEquals(listOf("Arquivar", "Bloquear", "Compartilhar", "Copiar como", "Exportar"), menuLabels())
    }

    // MULT-01..03 (antes SEL-03 AC 2: desativadas): com 2 notas, as ações de conteúdo ficam ativas
    @Test
    fun contentActionsAreEnabledWithMoreThanOneNote() {
        launch()
        openMenu("Título", "Outra")
        listOf("Arquivar", "Bloquear", "Compartilhar", "Copiar como", "Exportar").forEach { item(it).assertIsEnabled() }
    }

    // MULT-01: Copiar como com 2 notas junta título e corpo de cada uma, na ordem da lista
    @Test
    fun copyingSeveralNotesJoinsThemInTheListOrder() {
        launch()
        openMenu("Outra", "Título")
        tap("Copiar como")
        tap("Markdown")
        assertEquals(severalNotesText(listOf(noteText, "Outra\nnada"), plain = false), clipboardText())
        rule.onNodeWithText("Copiado").assertIsDisplayed()
    }

    // MULT-02: Compartilhar com 2 notas envia um zip com o .md de cada uma
    @Test
    fun sharingSeveralNotesSendsAZip() {
        clearFileProviderCache()
        launch()
        openMenu("Título", "Outra")
        tap("Compartilhar")
        val send = sharedIntent()
        assertEquals("application/zip", send.type)
        val shared = File(File(rule.activity.cacheDir, "compartilhar"), severalNotesZipName(2, LocalDate.now()))
        val entries = ZipFile(shared).use { zip -> zip.entries().toList().associate { it.name to zip.getInputStream(it).readBytes().toString(Charsets.UTF_8) } }
        assertEquals(mapOf("Título.md" to noteText, "Outra.md" to "Outra\nnada"), entries)
    }

    // MULT-03 AC 1: Exportar ▸ formato com 2 notas pede onde salvar um zip (o conteúdo: ExportZipTest)
    @Test
    fun exportingSeveralNotesSavesAZip() {
        launch()
        openMenu("Título", "Outra")
        tap("Exportar")
        tap("Texto (.txt)")
        assertEquals(listOf(severalNotesZipName(2, LocalDate.now()) to "application/zip"), creator.requests)
        assertEquals(listOf("Título.txt", "Outra.txt"), ZipFile(File(downloads, creator.requests.single().first)).use { zip -> zip.entries().toList().map { it.name } })
        rule.onNodeWithText("Exportado").assertIsDisplayed()
    }

    // MULT-04: com uma nota bloqueada entre as marcadas, pede a autenticação uma vez; cancelada, nada acontece
    @Test
    fun severalNotesWithALockedOneAuthenticateOnce() {
        launchLocked()
        app.authenticator.succeeds = false
        openMenu("Título", "Outra")
        tap("Copiar como")
        tap("Markdown")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertNull(clipboardText())
    }

    // SEL-03 AC 3: uma nota → "Nota arquivada" com "Desfazer"; sai do modo; o .md não muda
    @Test
    fun archivingOneNoteShowsTheSingularMessage() {
        launch()
        openMenu("Outra")
        tap("Arquivar")
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":["Outra.md"]}""", metaFile.readText())
        rule.onNodeWithText("Nota arquivada").assertIsDisplayed()
        rule.onNodeWithText("Desfazer").assertIsDisplayed()
        assertFalse(selecting())
        assertEquals(0, rule.onAllNodes(hasText("Outra") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).fetchSemanticsNodes().size)
        assertEquals("Outra\nnada", File(app.root, "Outra.md").readText())
    }

    // SEL-03 AC 3: várias → "N notas arquivadas"; "Desfazer" desarquiva todas
    @Test
    fun archivingSeveralNotesShowsTheCountAndUndoUnarchivesThemAll() {
        launch()
        openMenu("Título", "Outra", "Terceira")
        tap("Arquivar")
        assertEquals(
            """{"version":1,"pinned":[],"locked":[],"archived":["Outra.md","Terceira.md","Título.md"]}""",
            metaFile.readText(),
        )
        rule.onNodeWithText("3 notas arquivadas").assertIsDisplayed()
        assertFalse(selecting())
        tap("Desfazer")
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.readText())
        listOf("Título", "Outra", "Terceira").forEach { row(it).assertIsDisplayed() }
        assertEquals(0, app.count("3 notas arquivadas"))
    }

    // SEL-03 AC 3: "Desfazer" do arquivamento fica 4 s; depois as notas continuam arquivadas
    @Test
    fun archiveUndoStaysForFourSeconds() {
        launch()
        openMenu("Título", "Outra")
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Arquivar").performClick()
        rule.mainClock.advanceTimeBy(3_800)
        rule.onNodeWithText("2 notas arquivadas").assertIsDisplayed()
        rule.onNodeWithText("Desfazer").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(1_000)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(0, app.count("2 notas arquivadas"))
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":["Outra.md","Título.md"]}""", metaFile.readText())
    }

    // SEL-03 AC 4: em "Arquivo", "Desarquivar" desarquiva todas e sai do modo
    @Test
    fun unarchiveUnarchivesEverySelectedNote() {
        launch("""{"version":1,"pinned":[],"locked":[],"archived":["Título.md","Outra.md","Terceira.md"]}""")
        openArchive()
        openMenu("Título", "Outra")
        tap("Desarquivar")
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":["Terceira.md"]}""", metaFile.readText())
        assertFalse(selecting())
        rule.onNodeWithTag(TOP_TITLE_TAG).assertTextEquals("Arquivo")
        assertEquals(0, rule.onAllNodes(hasText("Outra") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).fetchSemanticsNodes().size)
        row("Terceira").assertIsDisplayed()
    }

    // SEL-03 AC 5 + edge case misto: "Bloquear" bloqueia as que faltam, sem pedir autenticação, e sai do modo
    @Test
    fun lockLocksEverySelectedNoteWithoutAuthentication() {
        launch("""{"version":1,"pinned":[],"locked":["Outra.md"]}""")
        openMenu("Título", "Outra", "Terceira")
        tap("Bloquear")
        assertEquals("""{"version":1,"pinned":[],"locked":["Outra.md","Terceira.md","Título.md"]}""", metaFile.readText())
        assertEquals(emptyList<String>(), app.authenticator.prompts)
        assertFalse(selecting())
        assertEquals(3, app.count(LOCKED_PREVIEW))
        assertEquals(noteText, File(app.root, "Título.md").readText())
    }

    // SEL-03 AC 5: sem bloqueio de tela, mostra a mensagem e não bloqueia nenhuma
    @Test
    fun lockWithoutCredentialLocksNone() {
        launch()
        app.authenticator.available = false
        openMenu("Título", "Outra")
        tap("Bloquear")
        rule.onNodeWithText("Configure um bloqueio de tela no Android para bloquear notas.").assertIsDisplayed()
        assertFalse(metaFile.exists())
        assertEquals(0, app.count(LOCKED_PREVIEW))
    }

    // SEL-03 AC 6: "Desbloquear" pede a autenticação uma vez e desbloqueia todas
    @Test
    fun unlockAuthenticatesOnceAndUnlocksAll() {
        launch("""{"version":1,"pinned":[],"locked":["Título.md","Outra.md","Terceira.md"]}""")
        openMenu("Título", "Outra")
        tap("Desbloquear")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals("""{"version":1,"pinned":[],"locked":["Terceira.md"]}""", metaFile.readText())
        assertFalse(selecting())
        assertEquals(1, app.count(LOCKED_PREVIEW))
    }

    // SEL-03 AC 6: cancelar a autenticação não muda nada (nem a seleção)
    @Test
    fun cancelledUnlockChangesNothing() {
        val meta = """{"version":1,"pinned":[],"locked":["Título.md","Outra.md"]}"""
        launch(meta)
        app.authenticator.succeeds = false
        openMenu("Título", "Outra")
        tap("Desbloquear")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(meta, metaFile.readText())
        assertEquals(2, app.count(LOCKED_PREVIEW))
        assertEquals(0, rule.onAllNodes(hasText("negrito", substring = true)).fetchSemanticsNodes().size)
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("2")
    }

    // SEL-03 AC 7 (antes VIS-05 AC 2): Compartilhar faz o mesmo que no editor (markdown da nota, título como assunto)
    @Test
    fun shareSendsTheMarkdownWithTheTitle() {
        launch()
        openMenu()
        tap("Compartilhar")
        val send = sharedIntent()
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("text/plain", send.type)
        assertEquals(noteText, send.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals("Título", send.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals(emptyList<String>(), app.authenticator.prompts)
    }

    // SEL-03 AC 7 (antes VIS-05 AC 2): Copiar como ▸ Markdown copia o texto exato do arquivo e mostra "Copiado"
    @Test
    fun copyMarkdownCopiesTheExactFileText() {
        launch()
        openMenu()
        tap("Copiar como")
        assertEquals(listOf("‹ Voltar", "Markdown", "Texto puro"), menuLabels())
        tap("Markdown")
        assertEquals(noteText, clipboardText())
        rule.onNodeWithText("Copiado").assertIsDisplayed()
    }

    // SEL-03 AC 7 (antes VIS-05 AC 2): Copiar como ▸ Texto puro copia como o editor
    @Test
    fun copyPlainTextCopiesWithoutMarkdown() {
        launch()
        openMenu()
        tap("Copiar como")
        tap("Texto puro")
        assertEquals("Título\nnegrito e itálico #casa\n☐ pão\n☑ leite", clipboardText())
        rule.onNodeWithText("Copiado").assertIsDisplayed()
    }

    // SEL-03 AC 7 (antes VIS-05 AC 2): Exportar ▸ Markdown (.md) sugere "Título.md", grava o texto exato e mostra "Exportado"
    @Test
    fun exportMarkdownWritesTheExactText() {
        launch()
        openMenu()
        tap("Exportar")
        assertEquals(listOf("‹ Voltar", "Markdown (.md)", "Texto (.txt)", "PDF"), menuLabels())
        tap("Markdown (.md)")
        assertEquals(listOf("Título.md" to "text/markdown"), creator.requests)
        assertArrayEquals(noteText.toByteArray(Charsets.UTF_8), File(downloads, "Título.md").readBytes())
        rule.onNodeWithText("Exportado").assertIsDisplayed()
        assertEquals(noteText, File(app.root, "Título.md").readText())
    }

    // SEL-03 AC 7 (antes VIS-05 AC 2): Exportar ▸ Texto (.txt) grava o texto puro, como o editor
    @Test
    fun exportTextWritesThePlainText() {
        launch()
        openMenu()
        tap("Exportar")
        tap("Texto (.txt)")
        assertEquals(listOf("Título.txt" to "text/plain"), creator.requests)
        assertEquals("Título\nnegrito e itálico #casa\n☐ pão\n☑ leite", File(downloads, "Título.txt").readText())
    }

    // SEL-03 AC 7 (antes VIS-05 AC 2): falha na gravação mostra a mesma mensagem do editor
    @Test
    fun exportFailureShowsTheEditorMessage() {
        launch()
        creator.failWrite = true
        openMenu()
        tap("Exportar")
        tap("PDF")
        rule.onNodeWithText("Não foi possível exportar.").assertIsDisplayed()
        assertEquals(0, app.count("Exportado"))
    }

    // SEL-03 AC 7 + L-008 (antes VIS-05 AC 3): nota bloqueada — Compartilhar pede a autenticação; cancelada, não compartilha
    @Test
    fun lockedShareCancelledSharesNothing() {
        launchLocked()
        app.authenticator.succeeds = false
        openMenu()
        tap("Compartilhar")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertNull(startedActivity())
    }

    // SEL-03 AC 7 + L-008 (antes VIS-05 AC 3): nota bloqueada — autenticada, Compartilhar envia o texto
    @Test
    fun lockedShareAuthenticatedShares() {
        launchLocked()
        openMenu()
        tap("Compartilhar")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(noteText, sharedIntent().getStringExtra(Intent.EXTRA_TEXT))
    }

    // SEL-03 AC 7 + L-008 (antes VIS-05 AC 3): nota bloqueada — Copiar como cancelado não copia nem mostra "Copiado"
    @Test
    fun lockedCopyCancelledCopiesNothing() {
        launchLocked()
        app.authenticator.succeeds = false
        openMenu()
        tap("Copiar como")
        tap("Markdown")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertNull(clipboardText())
        assertEquals(0, app.count("Copiado"))
    }

    // SEL-03 AC 7 + L-008 (antes VIS-05 AC 3): nota bloqueada — autenticada, Copiar como copia
    @Test
    fun lockedCopyAuthenticatedCopies() {
        launchLocked()
        openMenu()
        tap("Copiar como")
        tap("Texto puro")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals("Título\nnegrito e itálico #casa\n☐ pão\n☑ leite", clipboardText())
        rule.onNodeWithText("Copiado").assertIsDisplayed()
    }

    // SEL-03 AC 7 + L-008 (antes VIS-05 AC 3): sem biometria nem PIN, Copiar como de nota bloqueada avisa e não copia
    @Test
    fun lockedCopyWithoutCredentialExplainsAndCopiesNothing() {
        launchLocked()
        app.authenticator.available = false
        openMenu()
        tap("Copiar como")
        tap("Markdown")
        rule.onNodeWithText(NO_CREDENTIAL_MESSAGE).assertIsDisplayed()
        assertNull(clipboardText())
    }

    // SEL-03 AC 7 + L-008 (antes VIS-05 AC 3): nota bloqueada — Exportar cancelado não abre o "Salvar como" nem grava
    @Test
    fun lockedExportCancelledExportsNothing() {
        launchLocked()
        app.authenticator.succeeds = false
        openMenu()
        tap("Exportar")
        tap("Markdown (.md)")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(emptyList<Pair<String, String>>(), creator.requests)
        assertEquals(emptyList<String>(), downloads.list()!!.toList())
        assertEquals(0, app.count("Exportado"))
    }

    // SEL-03 AC 7 + L-008 (antes VIS-05 AC 3): nota bloqueada — autenticada, Exportar grava
    @Test
    fun lockedExportAuthenticatedExports() {
        launchLocked()
        openMenu()
        tap("Exportar")
        tap("Markdown (.md)")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals(listOf("Título.md" to "text/markdown"), creator.requests)
        assertEquals(noteText, File(downloads, "Título.md").readText())
        rule.onNodeWithText("Exportado").assertIsDisplayed()
    }
}
