package dev.thouthsky.app.ui.editor

import dev.thouthsky.app.ui.notes.MORE_OPTIONS_DESCRIPTION
import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.thouthsky.app.platform.FakeDocumentCreator
import dev.thouthsky.app.platform.FakePdfWriter
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.notes.NOTE_LIST_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** GER-08 AC 7: "Manter etiquetas na exportação" in Exportar and Copiar como, from the editor and the long press. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1000dp")
class ExportTagsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val downloads by lazy { tmp.newFolder("Downloads") }
    private val creator by lazy { FakeDocumentCreator(downloads) }
    private val pdf = FakePdfWriter()
    private val noteText = "Ideia\n**texto** #casa\n#solo\nfim"

    /** [noteText] without its tags: "#casa" goes with the space before it, the line "#solo" goes away. */
    private val strippedMarkdown = "Ideia\n**texto**\nfim"
    private val strippedPlain = "Ideia\ntexto\nfim"

    private fun launch(keepTags: Boolean) {
        app.note("Ideia.md", noteText, 2_000_000L)
        app.launch()
        app.container.documentCreator = creator
        app.container.pdfWriter = pdf
        runBlocking { app.container.settingsStore.update { it.copy(keepTagsOnExport = keepTags) } }
        rule.waitForIdle()
    }

    private fun row() = rule.onNode(hasText("Ideia") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG)))

    /** Opens the note in the editor and its ⋮ menu. */
    private fun editorMenu() {
        row().performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
    }

    /** Opens the long-press menu of the note in the list. */
    private fun longPressMenu() {
        row().performTouchInput { longClick() }
        rule.waitForIdle()
        // SEL-01: the long press selects the note; its actions are in the selection bar's ⋮.
        rule.onNodeWithContentDescription(MORE_OPTIONS_DESCRIPTION).performClick()
        rule.waitForIdle()
    }

    private fun tap(vararg items: String) = items.forEach {
        rule.onNodeWithText(it).performClick()
        rule.waitForIdle()
    }

    private fun clipboardText(): String? =
        rule.activity.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString()

    private fun exported(name: String) = File(downloads, name).readText()

    private fun assertNoteIntact() = assertEquals(noteText, File(app.root, "Ideia.md").readText())

    // --- Editor, desligada

    @Test
    fun editorCopyMarkdownWithoutTagsWhenOff() {
        launch(keepTags = false)
        editorMenu()
        tap("Copiar como", "Markdown")
        assertEquals(strippedMarkdown, clipboardText())
        rule.onNodeWithText("Copiado").assertIsDisplayed()
        assertNoteIntact()
    }

    @Test
    fun editorCopyPlainTextWithoutTagsWhenOff() {
        launch(keepTags = false)
        editorMenu()
        tap("Copiar como", "Texto puro")
        assertEquals(strippedPlain, clipboardText())
    }

    @Test
    fun editorExportMarkdownWithoutTagsWhenOff() {
        launch(keepTags = false)
        editorMenu()
        tap("Exportar", "Markdown (.md)")
        assertEquals(listOf("Ideia.md" to "text/markdown"), creator.requests)
        assertEquals(strippedMarkdown, exported("Ideia.md"))
        assertNoteIntact()
    }

    @Test
    fun editorExportTextWithoutTagsWhenOff() {
        launch(keepTags = false)
        editorMenu()
        tap("Exportar", "Texto (.txt)")
        assertEquals(strippedPlain, exported("Ideia.txt"))
        assertNoteIntact()
    }

    @Test
    fun editorExportPdfWithoutTagsWhenOff() {
        launch(keepTags = false)
        editorMenu()
        tap("Exportar", "PDF")
        assertEquals(listOf("Ideia" to "texto\nfim"), pdf.calls)
        assertNoteIntact()
    }

    // --- Editor, ligada (padrão)

    @Test
    fun editorCopyMarkdownKeepsTagsWhenOn() {
        launch(keepTags = true)
        editorMenu()
        tap("Copiar como", "Markdown")
        assertEquals(noteText, clipboardText())
    }

    @Test
    fun editorExportTextKeepsTagsWhenOn() {
        launch(keepTags = true)
        editorMenu()
        tap("Exportar", "Texto (.txt)")
        assertEquals("Ideia\ntexto #casa\n#solo\nfim", exported("Ideia.txt"))
    }

    // --- Toque longo, desligada

    @Test
    fun longPressCopyMarkdownWithoutTagsWhenOff() {
        launch(keepTags = false)
        longPressMenu()
        tap("Copiar como", "Markdown")
        assertEquals(strippedMarkdown, clipboardText())
        rule.onNodeWithText("Copiado").assertIsDisplayed()
    }

    @Test
    fun longPressCopyPlainTextWithoutTagsWhenOff() {
        launch(keepTags = false)
        longPressMenu()
        tap("Copiar como", "Texto puro")
        assertEquals(strippedPlain, clipboardText())
    }

    @Test
    fun longPressExportMarkdownWithoutTagsWhenOff() {
        launch(keepTags = false)
        longPressMenu()
        tap("Exportar", "Markdown (.md)")
        assertEquals(strippedMarkdown, exported("Ideia.md"))
        assertNoteIntact()
    }

    @Test
    fun longPressExportTextWithoutTagsWhenOff() {
        launch(keepTags = false)
        longPressMenu()
        tap("Exportar", "Texto (.txt)")
        assertEquals(strippedPlain, exported("Ideia.txt"))
        assertNoteIntact()
    }

    @Test
    fun longPressExportPdfWithoutTagsWhenOff() {
        launch(keepTags = false)
        longPressMenu()
        tap("Exportar", "PDF")
        assertEquals(listOf("Ideia" to "texto\nfim"), pdf.calls)
    }

    // --- Toque longo, ligada (padrão)

    @Test
    fun longPressCopyMarkdownKeepsTagsWhenOn() {
        launch(keepTags = true)
        longPressMenu()
        tap("Copiar como", "Markdown")
        assertEquals(noteText, clipboardText())
    }

    @Test
    fun longPressExportTextKeepsTagsWhenOn() {
        launch(keepTags = true)
        longPressMenu()
        tap("Exportar", "Texto (.txt)")
        assertEquals("Ideia\ntexto #casa\n#solo\nfim", exported("Ideia.txt"))
    }
}
