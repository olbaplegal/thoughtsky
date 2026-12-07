package dev.thoughtsky.app.ui.search

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.theme.PapelColors
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** SRCH-02 / SRCH-03 / SRCH-04: resultados, contagem, destaque e abrir. */
@RunWith(RobolectricTestRunner::class)
class SearchResultsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val fill = PapelColors.accent.copy(alpha = HIGHLIGHT_ALPHA)

    private fun givenNotes() {
        app.note("Reunião de sexta.md", "Reunião de sexta\nlevar o plano", 4_000_000L)
        app.note("Plugins.md", "Plugins\nusar o **obsidian** e o OBSIDIAN", 3_000_000L)
        app.note("Obsidian.md", "Obsidian\nanotações soltas", 2_000_000L)
        app.launch()
        rule.onNodeWithContentDescription("Buscar").performClick()
        rule.waitForIdle()
    }

    private fun type(text: String) {
        rule.onNodeWithTag(SEARCH_FIELD_TAG).performTextInput(text)
        rule.waitForIdle()
    }

    /** The Text node showing exactly [text] inside the results. */
    private fun shown(text: String): SemanticsNodeInteraction =
        rule.onNode(hasText(text) and hasAnyAncestor(hasTestTag(SEARCH_RESULTS_TAG)), useUnmergedTree = true)

    private fun annotated(text: String): AnnotatedString =
        shown(text).fetchSemanticsNode().config[SemanticsProperties.Text].single()

    private fun highlights(text: String): List<Pair<IntRange, SpanStyle>> =
        annotated(text).spanStyles.map { (it.start until it.end) to it.item }

    private fun titlesInOrder(): List<String> =
        rule.onNodeWithTag(SEARCH_RESULTS_TAG).onChildren().fetchSemanticsNodes().map {
            it.config[SemanticsProperties.Text].first().text
        }

    // SRCH-02 AC 1 + 2 + 4: acha sem acento e mostra "1 nota"
    @Test
    fun accentInsensitiveSearchShowsSingularCount() {
        givenNotes()
        type("reuniao")
        rule.onNodeWithText("1 nota").assertIsDisplayed()
        assertEquals(listOf("Reunião de sexta"), titlesInOrder())

        type(" SEXTA")
        rule.onNodeWithText("1 nota").assertIsDisplayed()
    }

    // SRCH-02 AC 3 + 4: "N notas", fixadas primeiro e depois a mais recente
    @Test
    fun pluralCountAndListOrder() {
        File(tmp.root, "Thoughtsky").mkdirs()
        File(tmp.root, "Thoughtsky/.thoughtsky.json").writeText("""{"version":1,"pinned":["Obsidian.md"],"locked":[]}""")
        givenNotes()
        type("obsidian")
        rule.onNodeWithText("2 notas").assertIsDisplayed()
        assertEquals(listOf("Obsidian", "Plugins"), titlesInOrder())
    }

    // SRCH-03 AC 5 + 7: trecho sem markdown com cada ocorrência destacada no fundo da cor de destaque
    @Test
    fun snippetHighlightsEveryOccurrence() {
        givenNotes()
        type("obsidian")
        val snippet = "usar o obsidian e o OBSIDIAN"
        assertEquals(snippet, annotated(snippet).text)
        assertEquals(listOf(7..14 to SpanStyle(background = fill), 20..27 to SpanStyle(background = fill)), highlights(snippet))
        // Título da outra nota também destacado; o título "Plugins" não contém a palavra
        assertEquals(listOf(0..7 to SpanStyle(background = fill)), highlights("Obsidian"))
        assertEquals(emptyList<Pair<IntRange, SpanStyle>>(), highlights("Plugins"))
    }

    // SRCH-03 AC 6 + 7: só no título → destaque no título e prévia normal sem destaque
    @Test
    fun titleOnlyHitShowsPreviewWithoutHighlight() {
        givenNotes()
        type("reuniao")
        assertEquals(listOf(0..6 to SpanStyle(background = fill)), highlights("Reunião de sexta"))
        assertEquals(emptyList<Pair<IntRange, SpanStyle>>(), highlights("levar o plano"))
    }

    // SRCH-04 AC 10: nada casa → "Nenhuma nota encontrada" e nenhum resultado
    @Test
    fun noMatchShowsMessage() {
        givenNotes()
        type("zebra")
        rule.onNodeWithText("Nenhuma nota encontrada").assertIsDisplayed()
        rule.onNodeWithTag(SEARCH_RESULTS_TAG).assertDoesNotExist()
        assertEquals(0, app.count("1 nota"))
    }

    // SRCH-04 AC 8: tocar num resultado abre essa nota no editor
    @Test
    fun tappingResultOpensThatNote() {
        givenNotes()
        type("obsidian")
        rule.onNode(hasText("Plugins") and hasAnyAncestor(hasTestTag(SEARCH_RESULTS_TAG))).performClick()
        rule.waitForIdle()
        assertEquals(Routes.EDITOR, app.route)
        assertEquals("Plugins.md", app.argument("file"))
    }

    // Edge case: voltar do editor para a busca mantém o texto e os resultados
    @Test
    fun backFromEditorKeepsTheSearch() {
        givenNotes()
        type("obsidian")
        rule.onNode(hasText("Plugins") and hasAnyAncestor(hasTestTag(SEARCH_RESULTS_TAG))).performClick()
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertEquals(Routes.SEARCH, app.route)
        rule.onNodeWithTag(SEARCH_FIELD_TAG).assertTextEquals("obsidian")
        assertEquals(listOf("Plugins", "Obsidian"), titlesInOrder())
    }

    // SRCH-02 AC 11: nota da lixeira com a palavra não aparece
    @Test
    fun trashedNoteIsNotAResult() {
        app.trashedNote("Obsidian antigo.md", "Obsidian antigo\nobsidian na lixeira", 5_000_000L)
        givenNotes()
        type("obsidian")
        rule.onNodeWithText("2 notas").assertIsDisplayed()
        assertEquals(listOf("Plugins", "Obsidian"), titlesInOrder())
        assertEquals(0, app.count("Obsidian antigo"))

        rule.onNodeWithContentDescription("Limpar").performClick()
        type("lixeira")
        rule.onNodeWithText("Nenhuma nota encontrada").assertIsDisplayed()
    }
}
