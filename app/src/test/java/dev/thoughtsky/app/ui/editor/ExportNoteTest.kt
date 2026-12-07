package dev.thoughtsky.app.ui.editor

import dev.thoughtsky.app.data.hasNoMarks
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dev.thoughtsky.app.platform.FakeDocumentCreator
import dev.thoughtsky.app.platform.FakePdfWriter
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** EXP-01: Exportar ▸ Markdown (.md) / Texto (.txt) / PDF through the "Salvar como" (a fake one here). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h1000dp")
class ExportNoteTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val downloads by lazy { tmp.newFolder("Downloads") }
    private val creator by lazy { FakeDocumentCreator(downloads) }
    private val pdf = FakePdfWriter()
    private val noteText = "# Título\n**negrito** e _itálico_\n- [ ] pão\n- [x] leite"
    private val noteFile get() = File(app.root, "Título.md")

    private fun launch() {
        app.launch()
        app.container.documentCreator = creator
        app.container.pdfWriter = pdf
    }

    private fun openNote(fileName: String = "Título.md", text: String = noteText, title: String = "Título") {
        app.note(fileName, text, 2_000_000L)
        launch()
        rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun tap(item: String) {
        rule.onNodeWithText(item).performClick()
        rule.waitForIdle()
    }

    private fun export(format: String) {
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
        tap("Exportar")
        tap(format)
    }

    private fun menuLabels(): List<String> =
        rule.onAllNodesWithTag(EDITOR_MENU_ITEM_TAG).fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].single().text }

    private fun exported(name: String) = File(downloads, name)

    private fun assertOriginalIntact() {
        assertEquals(noteText, noteFile.readText())
        assertTrue(File(app.root, ".thoughtsky.json").hasNoMarks())
        assertEquals(setOf("Título.md", ".lixeira"), app.root.list()!!.toSet() - ".thoughtsky.json")
    }

    // EXP-01 AC 1: "Exportar" mostra "Markdown (.md)", "Texto (.txt)" e "PDF"
    @Test
    fun exportShowsTheThreeFormats() {
        openNote()
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
        tap("Exportar")
        assertEquals(listOf("‹ Voltar", "Markdown (.md)", "Texto (.txt)", "PDF"), menuLabels())
        assertEquals(emptyList<Pair<String, String>>(), creator.requests)
    }

    // EXP-01 AC 2 + AC 3 + AC 6: .md sugere "<título>.md" (text/markdown), grava o texto markdown exato e mostra "Exportado"
    @Test
    fun exportMarkdownWritesTheExactText() {
        openNote()
        export("Markdown (.md)")
        assertEquals(listOf("Título.md" to "text/markdown"), creator.requests)
        assertArrayEquals(noteText.toByteArray(Charsets.UTF_8), exported("Título.md").readBytes())
        rule.onNodeWithText("Exportado").assertIsDisplayed()
        assertOriginalIntact()
    }

    // EXP-01 AC 2 + AC 3 + AC 6: .txt sugere "<título>.txt" (text/plain) e grava o texto puro exato
    @Test
    fun exportTextWritesThePlainText() {
        openNote()
        export("Texto (.txt)")
        assertEquals(listOf("Título.txt" to "text/plain"), creator.requests)
        assertEquals("Título\nnegrito e itálico\n☐ pão\n☑ leite", exported("Título.txt").readText())
        rule.onNodeWithText("Exportado").assertIsDisplayed()
        assertOriginalIntact()
    }

    // EXP-01 AC 2 + AC 3 + AC 6: PDF sugere "<título>.pdf" (application/pdf) e grava, no arquivo escolhido, o PDF do
    // título em destaque e do corpo em texto puro (o desenho real do PdfDocument fica para o aparelho: A4PdfLayoutTest)
    @Test
    fun exportPdfWritesTitleAndPlainBody() {
        openNote()
        export("PDF")
        assertEquals(listOf("Título.pdf" to "application/pdf"), creator.requests)
        assertEquals(listOf("Título" to "negrito e itálico\n☐ pão\n☑ leite"), pdf.calls)
        assertEquals("%PDF-fake\nTítulo\n---\nnegrito e itálico\n☐ pão\n☑ leite", exported("Título.pdf").readText())
        rule.onNodeWithText("Exportado").assertIsDisplayed()
        assertOriginalIntact()
    }

    // EXP-01 AC 4: cancelar o "Salvar como" não grava nada e não mostra mensagem
    @Test
    fun cancelWritesNothingAndSaysNothing() {
        openNote()
        creator.cancel = true
        export("Texto (.txt)")
        assertEquals(listOf("Título.txt" to "text/plain"), creator.requests)
        assertEquals(emptyList<String>(), downloads.list()!!.toList())
        assertEquals(0, app.count("Exportado"))
        assertEquals(0, app.count("Não foi possível exportar."))
        assertOriginalIntact()
    }

    // EXP-01 AC 5: falha na gravação mostra "Não foi possível exportar."
    @Test
    fun writeFailureShowsCouldNotExport() {
        openNote()
        creator.failWrite = true
        export("Markdown (.md)")
        rule.onNodeWithText("Não foi possível exportar.").assertIsDisplayed()
        assertEquals(0, app.count("Exportado"))
        assertOriginalIntact()
    }

    // EXP-01 AC 5: o Android recusar o arquivo (SecurityException) também mostra a mensagem, sem fechar o app
    @Test
    fun providerRefusalShowsCouldNotExport() {
        openNote()
        creator.failOpenWith = SecurityException("no permission")
        export("Texto (.txt)")
        rule.onNodeWithText("Não foi possível exportar.").assertIsDisplayed()
        assertEquals(0, app.count("Exportado"))
        assertOriginalIntact()
    }

    // EXP-01 AC 5: sem app para "Salvar como" (ActivityNotFoundException) também mostra a mensagem
    @Test
    fun missingPickerShowsCouldNotExport() {
        openNote()
        creator.failOpenWith = android.content.ActivityNotFoundException("no document provider")
        export("PDF")
        rule.onNodeWithText("Não foi possível exportar.").assertIsDisplayed()
        assertEquals(0, app.count("Exportado"))
        assertOriginalIntact()
    }

    // EXP-01 edge case: caracteres proibidos no título viram "-" no nome sugerido (a regra do .md)
    @Test
    fun forbiddenCharactersInTitleBecomeDashes() {
        openNote("Plano- 2026-27.md", "Plano: 2026/27\nmetas", "Plano: 2026/27")
        export("PDF")
        assertEquals(listOf("Plano- 2026-27.pdf" to "application/pdf"), creator.requests)
        assertTrue(exported("Plano- 2026-27.pdf").isFile)
    }

    // Edge case: nota nova, ainda sem arquivo, é exportada com o texto atual do editor
    @Test
    fun newNoteWithoutFileExportsEditorText() {
        launch()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Rascunho\n**forte**")
        rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithText("Exportar").performClick()
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithText("Markdown (.md)").performClick()
        rule.mainClock.advanceTimeBy(100)
        assertFalse(File(app.root, "Rascunho.md").exists())
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        assertEquals(listOf("Rascunho.md" to "text/markdown"), creator.requests)
        assertEquals("Rascunho\n**forte**", exported("Rascunho.md").readText())
    }
}
