package dev.thoughtsky.app.ui.editor

import dev.thoughtsky.app.data.marksText
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.DRAWER_ARCHIVE_TAG
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** ARQ-01 AC 1, 2, 6: Arquivar/Desarquivar from the editor's ⋮ menu, with "Desfazer" on the list. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h1000dp")
class ArchiveFromEditorTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val metaFile get() = File(app.root, ".thoughtsky.json")

    private fun givenNotes(meta: String? = null) {
        app.note("Ideia.md", "Ideia\nguardar", 3_000_000L)
        app.note("Livro.md", "Livro\nler", 2_000_000L)
        if (meta != null) metaFile.writeText(meta)
        app.launch()
    }

    private fun open(title: String) {
        rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
        assertEquals(Routes.EDITOR, app.route)
    }

    private fun choose(item: String) {
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
        rule.onNodeWithText(item).performClick()
        rule.waitForIdle()
    }

    private fun listedTitles(): List<String> =
        rule.onNodeWithTag(NOTE_LIST_TAG).onChildren().fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].first().text }

    private fun menuLabels(): List<String> =
        rule.onAllNodesWithTag(EDITOR_MENU_ITEM_TAG).fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].single().text }

    // ARQ-01 AC 1 + AC 2: arquivar salva o texto (com o novo nome do título), grava a marca, volta à lista sem a nota
    // e mostra "Nota arquivada" com "Desfazer"; "Desfazer" desarquiva
    @Test
    fun archiveSavesGoesBackToListAndUndoUnarchives() {
        givenNotes()
        open("Ideia")
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInputSelection(TextRange("Ideia".length))
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput(" nova")
        choose("Arquivar")

        assertEquals(Routes.NOTES, app.route)
        assertEquals("Ideia nova\nguardar", File(app.root, "Ideia nova.md").readText())
        assertFalse(File(app.root, "Ideia.md").exists())
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":["Ideia nova.md"]}""", metaFile.marksText())
        assertEquals(listOf("Livro"), listedTitles())
        rule.onNodeWithText("Nota arquivada").assertIsDisplayed()

        rule.onNodeWithText("Desfazer").performClick()
        rule.waitForIdle()
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.marksText())
        assertEquals(listOf("Ideia nova", "Livro"), listedTitles())
        assertEquals("Ideia nova\nguardar", File(app.root, "Ideia nova.md").readText())
    }

    // ARQ-01 AC 2: "Desfazer" fica 4 s; depois some e a nota continua arquivada
    @Test
    fun undoStaysForFourSeconds() {
        givenNotes()
        open("Ideia")
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Arquivar").performClick()
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText("Nota arquivada").assertIsDisplayed()
        rule.onNodeWithText("Desfazer").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(2_800)
        rule.onNodeWithText("Desfazer").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(1_000)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(0, app.count("Desfazer"))
        assertEquals(0, app.count("Nota arquivada"))
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":["Ideia.md"]}""", metaFile.marksText())
        assertEquals(listOf("Livro"), listedTitles())
    }

    // ARQ-01 AC 6: uma nota arquivada abre no editor com "Desarquivar"; desarquivar remove a marca e o editor continua
    @Test
    fun archivedNoteShowsUnarchiveAndUnarchiving() {
        givenNotes("""{"version":1,"pinned":[],"locked":[],"archived":["Ideia.md"]}""")
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(DRAWER_ARCHIVE_TAG).performClick()
        rule.waitForIdle()
        open("Ideia")
        choose("Desarquivar")

        assertEquals(Routes.EDITOR, app.route)
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.marksText())
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
        assertEquals("Arquivar", menuLabels()[5])
        assertEquals(0, app.count("Nota arquivada"))
    }
}
