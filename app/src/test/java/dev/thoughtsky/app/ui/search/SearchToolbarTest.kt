package dev.thoughtsky.app.ui.search

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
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
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import dev.thoughtsky.app.ui.TestApp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** SRCH-07 / SRCH-08: barra "# @" acima do teclado e as sugestões. */
@RunWith(RobolectricTestRunner::class)
class SearchToolbarTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val field get() = rule.onNodeWithTag(SEARCH_FIELD_TAG)

    private fun open() {
        app.note("App.md", "App\nplano #ideias/app", 4_000_000L)
        app.note("Ideia.md", "Ideia\nsolta #Ideias", 3_000_000L)
        app.note("Livro.md", "Livro\nler #leituras", 2_000_000L)
        app.note("Contato.md", "Contato\nescrever para @outro", 1_000_000L)
        File(app.root, ".thoughtsky.json").writeText("""{"version":1,"pinned":["Livro.md"],"locked":[]}""")
        app.launch()
        rule.onNodeWithContentDescription("Buscar").performClick()
        rule.waitForIdle()
    }

    private fun type(text: String) {
        field.performTextInput(text)
        rule.waitForIdle()
    }

    private fun tapToolbar(tag: String) {
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
    }

    private fun suggestions(): List<String> =
        rule.onNodeWithTag(SUGGESTIONS_TAG).onChildren().fetchSemanticsNodes().map {
            it.config[SemanticsProperties.Text].single().text
        }

    private fun tapSuggestion(option: String) {
        rule.onNode(hasText(option) and hasAnyAncestor(hasTestTag(SUGGESTIONS_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun titles(): List<String> =
        rule.onNodeWithTag(SEARCH_RESULTS_TAG).onChildren().fetchSemanticsNodes().map {
            it.config[SemanticsProperties.Text].first().text
        }

    // SRCH-08 AC 4: com o campo ativo, a barra mostra "#" e "@"
    @Test
    fun barShowsHashAndAt() {
        open()
        rule.onNodeWithTag(SEARCH_TOOLBAR_TAG).assertIsDisplayed()
        rule.onNode(hasText("#") and hasAnyAncestor(hasTestTag(SEARCH_TOOLBAR_TAG))).assertIsDisplayed()
        rule.onNode(hasText("@") and hasAnyAncestor(hasTestTag(SEARCH_TOOLBAR_TAG))).assertIsDisplayed()
        val bar = rule.onNodeWithTag(SEARCH_TOOLBAR_TAG).fetchSemanticsNode().boundsInRoot
        val chips = rule.onNodeWithText("Tudo").fetchSemanticsNode().boundsInRoot
        assertEquals(true, bar.top > chips.bottom)
    }

    // SRCH-08 AC 4: os botões inserem o símbolo no cursor
    @Test
    fun buttonsInsertSymbolAtCursor() {
        open()
        tapToolbar(INSERT_HASH_TAG)
        field.assertTextEquals("#")

        type("ab ")
        tapToolbar(INSERT_AT_TAG)
        field.assertTextEquals("#ab @")

        field.performTextInputSelection(TextRange(1))
        tapToolbar(INSERT_AT_TAG)
        field.assertTextEquals("#@ab @")
    }

    // (a grafia mostrada é a primeira vista, como na gaveta)
    // SRCH-08 AC 5 + SRCH-07 AC 1: "#id" sugere as tags com o prefixo; tocar completa com espaço e filtra
    @Test
    fun hashSuggestsTagsAndCompletes() {
        open()
        type("#id")
        assertEquals(listOf("#ideias", "#ideias/app"), suggestions())

        tapSuggestion("#ideias")
        field.assertTextEquals("#ideias ")
        rule.onNodeWithText("2 notas").assertIsDisplayed()
        assertEquals(listOf("App", "Ideia"), titles())

        type("plano")
        field.assertTextEquals("#ideias plano")
        assertEquals(listOf("App"), titles())
    }

    // SRCH-08 AC 6 + SRCH-07 AC 2: "@fix" sugere "@fixadas"; tocar completa e filtra as fixadas
    @Test
    fun atSuggestsShortcutAndFilters() {
        open()
        type("@fix")
        assertEquals(listOf("@fixadas"), suggestions())
        tapSuggestion("@fixadas")
        field.assertTextEquals("@fixadas ")
        rule.onNodeWithText("1 nota").assertIsDisplayed()
        assertEquals(listOf("Livro"), titles())
    }

    // SRCH-08 AC 6: "@" sozinho sugere as 4 opções na ordem
    @Test
    fun loneAtSuggestsAllFour() {
        open()
        tapToolbar(INSERT_AT_TAG)
        assertEquals(listOf("@hoje", "@tarefas", "@fixadas", "@bloqueadas"), suggestions())
    }

    // SRCH-08 AC 5/6: cursor fora de um termo # ou @ → sem sugestões
    @Test
    fun noSuggestionsOutsideShortcutTerm() {
        open()
        type("#id plano")
        rule.onNodeWithTag(SUGGESTIONS_TAG).assertDoesNotExist()
        field.performTextInputSelection(TextRange(2))
        rule.waitForIdle()
        assertEquals(listOf("#ideias", "#ideias/app"), suggestions())
    }

    // Edge case: #tag inexistente → "Nenhuma nota encontrada"
    @Test
    fun unknownTagFindsNothing() {
        open()
        type("#inexistente ")
        rule.onNodeWithText("Nenhuma nota encontrada").assertIsDisplayed()
    }

    // SRCH-07 AC 3: "@outro" é texto comum
    @Test
    fun unknownAtTermIsText() {
        open()
        type("@outro")
        rule.onNodeWithTag(SUGGESTIONS_TAG).assertDoesNotExist()
        assertEquals(listOf("Contato"), titles())
    }
}
