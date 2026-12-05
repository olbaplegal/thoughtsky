package dev.thouthsky.app.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.theme.PapelColors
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

/** SEL-01: the long press starts the selection mode of the note lists. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h1000dp")
class SelectionModeTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val metaFile get() = File(app.root, ".thouthsky.json")

    private fun launch(meta: String? = null) {
        app.note("Ideia.md", "Ideia\nguardar #casa", 4_000_000L)
        app.note("Livro.md", "Livro\nler #casa", 3_000_000L)
        app.note("Solta.md", "Solta\nsem tag", 2_000_000L)
        app.note("Segredo.md", "Segredo\nsenha do cofre", 1_000_000L)
        if (meta != null) metaFile.writeText(meta)
        app.launch()
    }

    private fun row(title: String) = rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG)))

    private fun longPress(title: String) {
        row(title).performTouchInput { longClick() }
        rule.waitForIdle()
    }

    private fun tap(title: String) {
        row(title).performClick()
        rule.waitForIdle()
    }

    private fun tapButton(description: String) {
        rule.onNodeWithContentDescription(description).performClick()
        rule.waitForIdle()
    }

    private fun descriptions(title: String) =
        row(title).fetchSemanticsNode().config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }

    private fun isMarked(title: String) = row(title).fetchSemanticsNode().config.getOrElse(SemanticsProperties.Selected) { false }
    private fun background(title: String) = row(title).fetchSemanticsNode().config[NoteBackgroundKey]
    private fun bounds(description: String) = rule.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot

    private fun assertNotSelecting() {
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertDoesNotExist()
        rule.onNodeWithContentDescription(EXIT_SELECTION_DESCRIPTION).assertDoesNotExist()
        rule.onNodeWithTag(TOP_TITLE_TAG).assertIsDisplayed()
        rule.onNodeWithContentDescription("Abrir tags").assertIsDisplayed()
        rule.onNodeWithContentDescription(SEARCH_DESCRIPTION).assertIsDisplayed()
        rule.onNodeWithTag(NEW_NOTE_BUTTON_TAG).assertIsDisplayed()
        listOf("Ideia", "Livro", "Solta", "Segredo").forEach {
            if (rule.onAllNodes(hasText(it) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).fetchSemanticsNodes().isNotEmpty()) {
                assertFalse(isMarked(it))
                assertEquals(PapelColors.background, background(it))
            }
        }
    }

    // SEL-01 AC 1 + AC 5: o toque longo entra no modo com a nota selecionada, só com o fundo de seleção (sem ✓)
    @Test
    fun longPressStartsTheModeWithTheNoteSelected() {
        launch()
        longPress("Livro")
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("1")
        assertTrue(isMarked("Livro"))
        assertEquals(PapelColors.selected, background("Livro"))
        assertTrue(descriptions("Livro").none { it == "Selecionada" })
        assertFalse(isMarked("Ideia"))
        assertEquals(PapelColors.background, background("Ideia"))
        assertEquals(Routes.NOTES, app.route)
    }

    // SEL-01 AC 2: seta à esquerda, o número de notas selecionadas logo após ela (à esquerda), e Fixar, Mover para lixeira, Mais opções nessa ordem
    @Test
    fun barShowsArrowCountAndTheThreeButtonsInOrder() {
        launch()
        longPress("Livro")
        tap("Ideia")
        tap("Solta")
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("3")
        val exit = bounds(EXIT_SELECTION_DESCRIPTION)
        val title = rule.onNodeWithTag(SELECTION_TITLE_TAG).fetchSemanticsNode().boundsInRoot
        val pin = bounds("Fixar")
        val trash = bounds("Mover para lixeira")
        val more = bounds("Mais opções")
        assertTrue(exit.right <= title.left)
        // Aligned left, right after the arrow: not centered in the space before the buttons.
        assertTrue(title.left - exit.right <= with(rule.density) { 16.dp.toPx() })
        assertTrue(title.right <= pin.left)
        // Large, as WhatsApp's count: 22 sp.
        val style = rule.onNodeWithTag(SELECTION_TITLE_TAG).fetchSemanticsNode()
            .let { node -> mutableListOf<androidx.compose.ui.text.TextLayoutResult>().also { node.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!.invoke(it) }.single().layoutInput.style }
        assertEquals(SELECTION_COUNT_SIZE, style.fontSize)
        assertTrue(pin.right <= trash.left)
        assertTrue(trash.right <= more.left)
        rule.onNodeWithContentDescription("Desafixar").assertDoesNotExist()
    }

    // SEL-01 AC 2 + SEL-02 AC 2: com todas fixadas o botão é "Desafixar"; com uma não fixada volta a "Fixar"
    @Test
    fun pinButtonReadsUnpinWhenEverySelectedNoteIsPinned() {
        launch("""{"version":1,"pinned":["Livro.md","Solta.md"],"locked":[]}""")
        longPress("Livro")
        tap("Solta")
        rule.onNodeWithContentDescription("Desafixar").assertIsDisplayed()
        rule.onNodeWithContentDescription("Fixar").assertDoesNotExist()
        tap("Ideia")
        rule.onNodeWithContentDescription("Fixar").assertIsDisplayed()
        rule.onNodeWithContentDescription("Desafixar").assertDoesNotExist()
    }

    // SEL-01 AC 3: no modo a lupa, o ☰ e "Nova nota" somem
    @Test
    fun modeHidesSearchMenuAndNewNote() {
        launch()
        rule.onNodeWithContentDescription(SEARCH_DESCRIPTION).assertIsDisplayed()
        longPress("Livro")
        rule.onNodeWithContentDescription(SEARCH_DESCRIPTION).assertDoesNotExist()
        rule.onNodeWithContentDescription("Abrir tags").assertDoesNotExist()
        rule.onNodeWithContentDescription("Nova nota").assertDoesNotExist()
        rule.onNodeWithTag(NEW_NOTE_BUTTON_TAG).assertDoesNotExist()
        rule.onNodeWithTag(TOP_TITLE_TAG).assertDoesNotExist()
    }

    // SEL-01 AC 4: tocar alterna a seleção sem abrir a nota (nem pedir autenticação numa bloqueada)
    @Test
    fun tapTogglesWithoutOpening() {
        launch("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""")
        longPress("Livro")
        tap("Ideia")
        assertTrue(isMarked("Ideia"))
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("2")
        tap("Segredo")
        assertTrue(isMarked("Segredo"))
        assertEquals(PapelColors.selected, background("Segredo"))
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("3")
        tap("Ideia")
        assertFalse(isMarked("Ideia"))
        assertEquals(PapelColors.background, background("Ideia"))
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("2")
        assertEquals(Routes.NOTES, app.route)
        assertEquals(emptyList<String>(), app.authenticator.prompts)
        assertEquals(0, app.count("senha do cofre"))
    }

    // Premissa "Toque longo no modo": dentro do modo, segurar uma nota alterna a seleção dela (não recomeça a seleção)
    @Test
    fun longPressInsideTheModeTogglesTheNote() {
        launch()
        longPress("Livro")
        longPress("Ideia")
        assertTrue(isMarked("Livro"))
        assertTrue(isMarked("Ideia"))
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("2")
        longPress("Ideia")
        assertFalse(isMarked("Ideia"))
        assertTrue(isMarked("Livro"))
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("1")
    }

    // SEL-01 AC 6: a seta sai do modo sem nenhuma nota selecionada
    @Test
    fun arrowLeavesTheMode() {
        launch()
        longPress("Livro")
        tap("Ideia")
        tapButton(EXIT_SELECTION_DESCRIPTION)
        assertNotSelecting()
        assertEquals(Routes.NOTES, app.route)
        // Out of the mode a tap opens the note again.
        tap("Ideia")
        assertEquals(Routes.EDITOR, app.route)
    }

    // SEL-01 AC 6: o voltar do Android sai do modo (e não sai do app)
    @Test
    fun androidBackLeavesTheMode() {
        launch()
        longPress("Livro")
        tap("Ideia")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertNotSelecting()
        assertFalse(rule.activity.isFinishing)
        assertEquals(Routes.NOTES, app.route)
    }

    // SEL-01 AC 6: desmarcar a última nota sai do modo
    @Test
    fun unmarkingTheLastNoteLeavesTheMode() {
        launch()
        longPress("Livro")
        tap("Ideia")
        tap("Livro")
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertTextEquals("1")
        tap("Ideia")
        assertNotSelecting()
    }

    // SEL-01 AC 7: abrir a gaveta (pelo gesto, já que o ☰ some) sai do modo; trocar de lista não traz seleção
    @Test
    fun openingTheDrawerLeavesTheModeAndTheNewListHasNothingSelected() {
        launch()
        longPress("Livro")
        tap("Ideia")
        rule.onRoot().performTouchInput { swipeRight(startX = left + 2f, endX = right) }
        rule.waitForIdle()
        rule.onNodeWithTag(DRAWER_ALL_TAG).assertIsDisplayed()
        rule.onNodeWithTag(SELECTION_TITLE_TAG).assertDoesNotExist()
        rule.onNodeWithTag(drawerTagTestTag("casa")).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(TOP_TITLE_TAG).assertTextEquals("casa")
        assertNotSelecting()
    }
}
