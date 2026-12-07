package dev.thoughtsky.app.ui.notes

import dev.thoughtsky.app.data.marksText
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.thoughtsky.app.ui.TestApp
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

/** SEL-02: "Fixar"/"Desafixar" and "Mover para lixeira" of the selection bar act on every selected note. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h1000dp")
class SelectionBarActionsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val metaFile get() = File(app.root, ".thoughtsky.json")

    private fun launch(meta: String? = null) {
        app.note("Ideia.md", "Ideia\nguardar", 4_000_000L)
        app.note("Livro.md", "Livro\nler", 3_000_000L)
        app.note("Solta.md", "Solta\nsem tag", 2_000_000L)
        app.note("Antiga.md", "Antiga\nvelha", 1_000_000L)
        if (meta != null) metaFile.writeText(meta)
        app.launch()
    }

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

    private fun tapBar(description: String) {
        rule.onNodeWithContentDescription(description).performClick()
        rule.waitForIdle()
    }

    private fun listedTitles(): List<String> =
        rule.onNodeWithTag(NOTE_LIST_TAG).onChildren().fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.Text].first().text }

    private fun assertModeLeft() {
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertDoesNotExist()
        rule.onNodeWithTag(TOP_TITLE_TAG).assertIsDisplayed()
        assertEquals(0, rule.onAllNodes(hasAnyAncestor(hasTestTag(NOTE_LIST_TAG)) and hasText("Ideia"))
            .fetchSemanticsNodes().count { it.config.getOrElse(SemanticsProperties.Selected) { false } })
    }

    // SEL-02 AC 1 + edge case misto: "Fixar" fixa todas (também a já fixada) e sai do modo
    @Test
    fun pinPinsEverySelectedNoteAndLeavesTheMode() {
        launch("""{"version":1,"pinned":["Solta.md"],"locked":[]}""")
        assertEquals(listOf("Solta", "Ideia", "Livro", "Antiga"), listedTitles())
        select("Antiga", "Livro", "Solta")
        tapBar("Fixar")
        assertEquals("""{"version":1,"pinned":["Antiga.md","Livro.md","Solta.md"],"locked":[]}""", metaFile.marksText())
        assertEquals(listOf("Livro", "Solta", "Antiga", "Ideia"), listedTitles())
        assertModeLeft()
        assertEquals("Antiga\nvelha", File(app.root, "Antiga.md").readText())
    }

    // SEL-02 AC 2: todas fixadas → "Desafixar" desafixa todas e sai do modo
    @Test
    fun unpinUnpinsEverySelectedNoteAndLeavesTheMode() {
        launch("""{"version":1,"pinned":["Antiga.md","Livro.md","Ideia.md"],"locked":[]}""")
        select("Antiga", "Livro")
        tapBar("Desafixar")
        assertEquals("""{"version":1,"pinned":["Ideia.md"],"locked":[]}""", metaFile.marksText())
        assertEquals(listOf("Ideia", "Livro", "Solta", "Antiga"), listedTitles())
        assertModeLeft()
    }

    // SEL-02 AC 3: uma nota → "Nota movida para a lixeira" com "Desfazer"
    @Test
    fun trashingOneNoteShowsTheSingularMessage() {
        launch()
        select("Livro")
        tapBar("Mover para lixeira")
        assertFalse(File(app.root, "Livro.md").exists())
        assertEquals("Livro\nler", File(app.trashDir, "Livro.md").readText())
        rule.onNodeWithText("Nota movida para a lixeira").assertIsDisplayed()
        rule.onNodeWithText("Desfazer").assertIsDisplayed()
        assertModeLeft()
    }

    // SEL-02 AC 3: várias → "N notas movidas para a lixeira" com "Desfazer"; arquivos movidos
    @Test
    fun trashingSeveralNotesShowsTheCountAndMovesEveryFile() {
        launch()
        select("Livro", "Antiga", "Ideia")
        tapBar("Mover para lixeira")
        assertEquals(listOf("Solta"), listedTitles())
        assertEquals(listOf("Antiga.md", "Ideia.md", "Livro.md"), app.trashDir.list()!!.sorted())
        assertEquals("Ideia\nguardar", File(app.trashDir, "Ideia.md").readText())
        assertEquals("Antiga\nvelha", File(app.trashDir, "Antiga.md").readText())
        rule.onNodeWithText("3 notas movidas para a lixeira").assertIsDisplayed()
        rule.onNodeWithText("Desfazer").assertIsDisplayed()
        assertEquals(0, app.count("Nota movida para a lixeira"))
        assertModeLeft()
    }

    // SEL-02 AC 4: "Desfazer" devolve todas com os mesmos nomes e marcas
    @Test
    fun undoBringsEveryNoteBack() {
        launch("""{"version":1,"pinned":["Livro.md"],"locked":[]}""")
        select("Livro", "Antiga")
        tapBar("Mover para lixeira")
        rule.onNodeWithText("2 notas movidas para a lixeira").assertIsDisplayed()
        rule.onNodeWithText("Desfazer").performClick()
        rule.waitForIdle()
        assertEquals("Livro\nler", File(app.root, "Livro.md").readText())
        assertEquals("Antiga\nvelha", File(app.root, "Antiga.md").readText())
        assertEquals(emptyList<String>(), app.trashDir.list()!!.toList())
        assertEquals("""{"version":1,"pinned":["Livro.md"],"locked":[]}""", metaFile.marksText())
        assertEquals(listOf("Livro", "Ideia", "Solta", "Antiga"), listedTitles())
        assertEquals(0, app.count("2 notas movidas para a lixeira"))
    }

    // SEL-02 AC 3: "Desfazer" fica 4 s; depois as notas continuam na lixeira
    @Test
    fun undoStaysForFourSeconds() {
        launch()
        select("Livro", "Antiga")
        rule.mainClock.autoAdvance = false
        tapBar("Mover para lixeira")
        rule.mainClock.advanceTimeBy(3_800)
        rule.onNodeWithText("Desfazer").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(1_000)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(0, app.count("2 notas movidas para a lixeira"))
        assertTrue(File(app.trashDir, "Livro.md").exists())
        assertTrue(File(app.trashDir, "Antiga.md").exists())
    }
}
