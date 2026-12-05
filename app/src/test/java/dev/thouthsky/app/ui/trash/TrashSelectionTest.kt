package dev.thouthsky.app.ui.trash

import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.notes.EXIT_SELECTION_DESCRIPTION
import dev.thouthsky.app.ui.notes.LOCKED_PREVIEW
import dev.thouthsky.app.ui.notes.NoteBackgroundKey
import dev.thouthsky.app.ui.notes.SEARCH_DESCRIPTION
import dev.thouthsky.app.ui.notes.SELECTION_TITLE_TAG
import dev.thouthsky.app.ui.notes.TOP_TITLE_BUTTON_TAG
import dev.thouthsky.app.ui.theme.PapelColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** SEL-05 (and SEL-01 AC 8): the selection mode of "Lixeira", with "Restaurar" and "Apagar para sempre". */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h1000dp")
class TrashSelectionTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val metaFile get() = File(app.root, ".thouthsky.json")
    private val secret = "Segredo\nsenha do cofre"

    /** Velha, Antiga and the locked Segredo (pinned too) in the trash; a live "Velha.md" takes that name. */
    private fun launch() {
        app.note("Velha.md", "Velha\nnova de novo", 9_000_000L)
        app.trashedNote("Velha.md", "Velha\njogada fora", 3_000_000L)
        app.trashedNote("Antiga.md", "Antiga\nmais ainda", 2_000_000L)
        app.trashedNote("Segredo.md", secret, 1_000_000L)
        metaFile.writeText("""{"version":1,"pinned":[".lixeira/Segredo.md"],"locked":[".lixeira/Segredo.md"]}""")
        app.launch()
        app.openTrash()
    }

    private fun row(title: String) = rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(TRASH_LIST_TAG)))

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

    private fun isMarked(title: String) = row(title).fetchSemanticsNode().config.getOrElse(SemanticsProperties.Selected) { false }

    private fun trashed() = app.trashDir.list()!!.sorted()
    private fun listedTitles() = rule.onNodeWithTag(TRASH_LIST_TAG).onChildren().fetchSemanticsNodes()
        .map { it.config[SemanticsProperties.Text].first().text }

    private fun secretShown() = rule.onAllNodes(hasText("senha do cofre", substring = true)).fetchSemanticsNodes().size

    private fun clipboardText(): String? =
        rule.activity.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString()

    private fun selecting() = rule.onAllNodes(hasTestTag(SELECTION_TITLE_TAG)).fetchSemanticsNodes().isNotEmpty()

    // SEL-05 AC 1 + SEL-01 AC 8: o toque longo numa nota da Lixeira entra no modo com ela selecionada
    @Test
    fun longPressStartsTheTrashModeWithTheNoteSelected() {
        launch()
        select("Antiga")
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("1")
        assertTrue(isMarked("Antiga"))
        assertEquals(PapelColors.selected, row("Antiga").fetchSemanticsNode().config[NoteBackgroundKey])
        assertFalse(isMarked("Velha"))
        app.assertOnTrashListRoute()
    }

    // SEL-05 AC 2: seta à esquerda, o número de notas selecionadas logo após ela, e Restaurar e Apagar para sempre nessa ordem; sem ⋮, lupa ou ☰
    @Test
    fun barShowsArrowCountRestoreAndDeleteOnly() {
        launch()
        select("Antiga", "Velha")
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("2")
        fun bounds(description: String) = rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot
        val exit = bounds(EXIT_SELECTION_DESCRIPTION)
        val title = rule.onNodeWithTag(SELECTION_TITLE_TAG).fetchSemanticsNode().boundsInRoot
        val restore = bounds("Restaurar")
        val delete = bounds("Apagar para sempre")
        assertTrue(exit.right <= title.left)
        // Aligned left, right after the arrow.
        assertTrue(title.left - exit.right <= with(rule.density) { 16.dp.toPx() })
        assertTrue(title.right <= restore.left)
        assertTrue(restore.right <= delete.left)
        rule.onNodeWithContentDescription("Mais opções").assertDoesNotExist()
        rule.onNodeWithContentDescription(SEARCH_DESCRIPTION).assertDoesNotExist()
        rule.onNodeWithContentDescription("Abrir tags").assertDoesNotExist()
        rule.onNodeWithContentDescription("Fixar").assertDoesNotExist()
        rule.onNodeWithContentDescription("Mover para lixeira").assertDoesNotExist()
    }

    // SEL-05 AC 3: tocar alterna sem abrir (nem pedir autenticação na bloqueada); o menu do título fica indisponível
    @Test
    fun tapTogglesWithoutOpeningAndTheTitleMenuIsUnavailable() {
        launch()
        select("Antiga")
        row("Segredo").performClick()
        rule.waitForIdle()
        assertTrue(isMarked("Segredo"))
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("2")
        row("Antiga").performClick()
        rule.waitForIdle()
        assertFalse(isMarked("Antiga"))
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("1")
        app.assertOnTrashListRoute()
        assertEquals(emptyList<String>(), app.authenticator.prompts)
        assertEquals(0, secretShown())
        rule.onNodeWithTag(TOP_TITLE_BUTTON_TAG).assertDoesNotExist()
        assertEquals(0, app.count(EMPTY_TRASH_LABEL))
    }

    // SEL-01 AC 6 na Lixeira: o voltar do Android e a seta saem do modo, que volta ao título da Lixeira
    @Test
    fun backAndArrowLeaveTheTrashMode() {
        launch()
        select("Antiga", "Velha")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertFalse(selecting())
        app.assertOnTrashList()
        assertFalse(isMarked("Antiga"))
        select("Antiga")
        tapBar(EXIT_SELECTION_DESCRIPTION)
        assertFalse(selecting())
        app.assertOnTrashList()
    }

    // SEL-05 AC 4: restaurar várias usa ` 2` no nome ocupado, mantém as marcas, sai do modo e mostra "N notas restauradas"
    @Test
    fun restoreRestoresEverySelectedNote() {
        launch()
        select("Velha", "Segredo")
        tapBar("Restaurar")
        assertEquals("Velha\njogada fora", File(app.root, "Velha 2.md").readText())
        assertEquals("Velha\nnova de novo", File(app.root, "Velha.md").readText())
        assertEquals(secret, File(app.root, "Segredo.md").readText())
        assertEquals(listOf("Antiga.md"), trashed())
        assertEquals("""{"version":1,"pinned":["Segredo.md"],"locked":["Segredo.md"]}""", metaFile.readText())
        rule.onNodeWithText("2 notas restauradas").assertIsDisplayed()
        assertFalse(selecting())
        app.assertOnTrashList()
        assertEquals(listOf("Antiga"), listedTitles())
        // SEL-05 AC 7: no text of the locked note, no authentication.
        assertEquals(emptyList<String>(), app.authenticator.prompts)
        assertEquals(0, secretShown())
        assertNull(clipboardText())
    }

    // SEL-05 AC 4: uma nota → "Nota restaurada"
    @Test
    fun restoringOneNoteShowsTheSingularMessage() {
        launch()
        select("Antiga")
        tapBar("Restaurar")
        assertEquals("Antiga\nmais ainda", File(app.root, "Antiga.md").readText())
        rule.onNodeWithText("Nota restaurada").assertIsDisplayed()
        assertFalse(selecting())
    }

    // SEL-05 AC 5: "Apagar 1 nota para sempre?" com "Apagar" e "Cancelar"
    @Test
    fun deletingOneNoteAsksWithTheSingularQuestion() {
        launch()
        select("Antiga")
        tapBar("Apagar para sempre")
        rule.onNode(isDialog()).assertIsDisplayed()
        rule.onNodeWithText("Apagar 1 nota para sempre?").assertIsDisplayed()
        rule.onNodeWithText("Apagar").assertIsDisplayed()
        rule.onNodeWithText("Cancelar").assertIsDisplayed()
    }

    // SEL-05 AC 5 + AC 6: "Apagar N notas para sempre?"; confirmar exclui os arquivos e os registros e sai do modo
    @Test
    fun confirmingDeletesTheSelectedFilesAndRecords() {
        launch()
        select("Segredo", "Antiga")
        tapBar("Apagar para sempre")
        rule.onNodeWithText("Apagar 2 notas para sempre?").assertIsDisplayed()
        rule.onNodeWithText("Apagar").performClick()
        rule.waitForIdle()
        assertEquals(listOf("Velha.md"), trashed())
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.readText())
        assertEquals("Velha\nnova de novo", File(app.root, "Velha.md").readText())
        assertFalse(selecting())
        assertEquals(listOf("Velha"), listedTitles())
        // SEL-05 AC 7.
        assertEquals(emptyList<String>(), app.authenticator.prompts)
        assertEquals(0, secretShown())
        assertNull(clipboardText())
    }

    // SEL-05 AC 6: cancelar não muda nada e o modo continua
    @Test
    fun cancellingKeepsEverythingAndTheMode() {
        launch()
        select("Segredo", "Antiga")
        tapBar("Apagar para sempre")
        rule.onNodeWithText("Cancelar").performClick()
        rule.waitForIdle()
        rule.onNode(isDialog()).assertDoesNotExist()
        assertEquals(listOf("Antiga.md", "Segredo.md", "Velha.md"), trashed())
        assertEquals("""{"version":1,"pinned":[".lixeira/Segredo.md"],"locked":[".lixeira/Segredo.md"]}""", metaFile.readText())
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("2")
        assertTrue(isMarked("Segredo"))
        assertTrue(isMarked("Antiga"))
        assertEquals(1, app.count(LOCKED_PREVIEW))
    }

    private fun TestApp.assertOnTrashListRoute() = assertEquals(Routes.NOTES, route)
}
