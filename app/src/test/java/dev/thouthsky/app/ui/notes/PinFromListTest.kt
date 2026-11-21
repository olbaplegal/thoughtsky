package dev.thouthsky.app.ui.notes

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import dev.thouthsky.app.ui.TestApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** PIN-01: pinning and unpinning from the list (SEL-04: no more swiping; the long press reaches "Fixar"). */
@RunWith(RobolectricTestRunner::class)
class PinFromListTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val metaFile get() = File(app.root, ".thouthsky.json")

    private fun givenNotes(pinned: String? = null) {
        app.note("Ideia.md", "Ideia\nguardar", 3_000_000L)
        app.note("Livro.md", "Livro\nler", 2_000_000L)
        app.note("Antiga.md", "Antiga\nvelha", 1_000_000L)
        if (pinned != null) metaFile.writeText("""{"version":1,"pinned":["$pinned"],"locked":[]}""")
        app.launch()
    }

    private fun listedTitles(): List<String> =
        rule.onNodeWithTag(NOTE_LIST_TAG).onChildren().fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.Text].first().text }

    private fun longPress(title: String) {
        rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performTouchInput { longClick() }
        rule.waitForIdle()
        // SEL-01: the long press selects the note; its actions are in the selection bar's ⋮.
        rule.onNodeWithContentDescription(MORE_OPTIONS_DESCRIPTION).performClick()
        rule.waitForIdle()
    }

    private val pinLabel = "Fixar no topo"

    /** Number of pins shown in the row of [title]. */
    private fun pinsIn(title: String) =
        rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).fetchSemanticsNode()
            .config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
            .count { it == PINNED_DESCRIPTION }

    // PIN-01 AC 1 + AC 3 + Fixar AC 2: Fixar grava no .thouthsky.json e leva a nota ao topo com o alfinete
    @Test
    fun pinMovesNoteToTopWithPinAndWritesMetaFile() {
        givenNotes()
        assertEquals(listOf("Ideia", "Livro", "Antiga"), listedTitles())
        longPress("Antiga")
        rule.onNodeWithText(pinLabel).performClick()
        rule.waitForIdle()

        assertEquals("""{"version":1,"pinned":["Antiga.md"],"locked":[]}""", metaFile.readText())
        assertEquals(listOf("Antiga", "Ideia", "Livro"), listedTitles())
        assertEquals(1, pinsIn("Antiga"))
        assertEquals(0, pinsIn("Ideia"))
        assertEquals("Antiga\nvelha", File(app.root, "Antiga.md").readText())
    }

    // PIN-01 AC 4: "Desafixar" numa fixada remove do .thouthsky.json e devolve à ordem por data
    @Test
    fun unpinReturnsNoteToDateOrderAndRemovesItFromMetaFile() {
        givenNotes(pinned = "Antiga.md")
        assertEquals(listOf("Antiga", "Ideia", "Livro"), listedTitles())
        assertEquals(1, pinsIn("Antiga"))
        longPress("Antiga")
        assertEquals(0, app.count(pinLabel))
        rule.onNodeWithText("Desafixar").performClick()
        rule.waitForIdle()

        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.readText())
        assertEquals(listOf("Ideia", "Livro", "Antiga"), listedTitles())
        assertEquals(0, pinsIn("Antiga"))
    }

    // Design (Error Handling): falha ao gravar o .thouthsky.json → mensagem de "não foi possível salvar"
    @Test
    fun pinWriteFailureShowsSaveFailedMessage() {
        givenNotes()
        app.root.setWritable(false)
        try {
            longPress("Antiga")
            rule.onNodeWithText(pinLabel).performClick()
            rule.waitForIdle()

            rule.onNodeWithText("Não foi possível salvar. Tentaremos de novo.").assertIsDisplayed()
            assertFalse(metaFile.exists())
            assertEquals(listOf("Ideia", "Livro", "Antiga"), listedTitles())
        } finally {
            app.root.setWritable(true)
        }
    }
}
