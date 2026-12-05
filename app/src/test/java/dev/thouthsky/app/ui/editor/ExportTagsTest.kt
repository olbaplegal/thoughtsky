package dev.thouthsky.app.ui.editor

import dev.thouthsky.app.ui.notes.MORE_OPTIONS_DESCRIPTION
import android.content.ClipboardManager
import androidx.activity.ComponentActivity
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

/**
 * GER-08 AC 7: "Manter etiquetas na exportação" reaches Copiar como and Exportar, from the editor and
 * from the selection. One test per path: removing the tags is covered by ExportTextTest, the plain
 * text by PlainTextTest, and the setting on (the default) by the exact-text tests of ShareCopyTest
 * and SelectionMenuTest; every format exports the same stripped text (NoteOutput.exportedText).
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h1000dp")
class ExportTagsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val downloads by lazy { tmp.newFolder("Downloads") }
    private val creator by lazy { FakeDocumentCreator(downloads) }
    private val noteText = "Ideia\n**texto** #casa\n#solo\nfim"

    /** [noteText] as plain text without its tags: "#casa" goes with the space before it, the line "#solo" goes away. */
    private val strippedPlain = "Ideia\ntexto\nfim"

    private fun launch(keepTags: Boolean) {
        app.note("Ideia.md", noteText, 2_000_000L)
        app.launch()
        app.container.documentCreator = creator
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

    // --- Editor

    @Test
    fun editorCopyPlainTextWithoutTagsWhenOff() {
        launch(keepTags = false)
        editorMenu()
        tap("Copiar como", "Texto puro")
        assertEquals(strippedPlain, clipboardText())
    }

    @Test
    fun editorExportTextWithoutTagsWhenOff() {
        launch(keepTags = false)
        editorMenu()
        tap("Exportar", "Texto (.txt)")
        assertEquals(strippedPlain, exported("Ideia.txt"))
        assertNoteIntact()
    }

    // --- Seleção (toque longo)

    @Test
    fun longPressCopyPlainTextWithoutTagsWhenOff() {
        launch(keepTags = false)
        longPressMenu()
        tap("Copiar como", "Texto puro")
        assertEquals(strippedPlain, clipboardText())
    }

    @Test
    fun longPressExportTextWithoutTagsWhenOff() {
        launch(keepTags = false)
        longPressMenu()
        tap("Exportar", "Texto (.txt)")
        assertEquals(strippedPlain, exported("Ideia.txt"))
        assertNoteIntact()
    }
}
