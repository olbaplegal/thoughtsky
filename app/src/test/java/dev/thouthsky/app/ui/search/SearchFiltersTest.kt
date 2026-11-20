package dev.thouthsky.app.ui.search

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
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
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.notes.LOCKED_PREVIEW
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** SRCH-06: chips "Tudo", "Só títulos" e "Tarefas". */
@RunWith(RobolectricTestRunner::class)
class SearchFiltersTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val chips = listOf("Tudo", "Só títulos", "Tarefas")

    private fun open(meta: String? = null) {
        app.note("Plugins.md", "Plugins\n- [ ] testar obsidian", 4_000_000L)
        app.note("Obsidian.md", "Obsidian\nanotações e obsidian", 3_000_000L)
        app.note("Feito.md", "Feito\n- [x] obsidian instalado", 2_000_000L)
        if (meta != null) File(app.root, ".thouthsky.json").writeText(meta)
        app.launch()
        rule.onNodeWithContentDescription("Buscar").performClick()
        rule.waitForIdle()
    }

    private fun type(text: String) {
        rule.onNodeWithTag(SEARCH_FIELD_TAG).performTextInput(text)
        rule.waitForIdle()
    }

    private fun tap(chip: String) {
        rule.onNodeWithText(chip).performClick()
        rule.waitForIdle()
    }

    private fun assertOnlySelected(chip: String) {
        chips.forEach { if (it == chip) rule.onNodeWithText(it).assertIsSelected() else rule.onNodeWithText(it).assertIsNotSelected() }
    }

    private fun titles(): List<String> =
        rule.onNodeWithTag(SEARCH_RESULTS_TAG).onChildren().fetchSemanticsNodes().map {
            it.config[SemanticsProperties.Text].first().text
        }

    // SRCH-06 AC 1: os três chips abaixo do campo, "Tudo" ativo ao abrir
    @Test
    fun allIsSelectedOnOpen() {
        open()
        chips.forEach { rule.onNodeWithText(it).assertIsDisplayed() }
        assertOnlySelected("Tudo")
        val field = rule.onNodeWithTag(SEARCH_FIELD_TAG).fetchSemanticsNode().boundsInRoot
        chips.forEach { assertEquals(true, rule.onNodeWithText(it).fetchSemanticsNode().boundsInRoot.top >= field.bottom) }
    }

    // SRCH-06 AC 2: tocar ativa um e desativa os outros
    @Test
    fun tappingSelectsOnlyThatChip() {
        open()
        tap("Só títulos")
        assertOnlySelected("Só títulos")
        tap("Tarefas")
        assertOnlySelected("Tarefas")
        tap("Tudo")
        assertOnlySelected("Tudo")
    }

    // SRCH-06 AC 2 + 3: "Só títulos" refaz a busca casando só no título, com a prévia normal
    @Test
    fun titlesOnlyMatchesTitles() {
        open()
        type("obsidian")
        rule.onNodeWithText("3 notas").assertIsDisplayed()
        tap("Só títulos")
        assertEquals(listOf("Obsidian"), titles())
        rule.onNodeWithText("1 nota").assertIsDisplayed()
        val preview = rule.onNode(hasText("anotações e obsidian") and hasAnyAncestor(hasTestTag(SEARCH_RESULTS_TAG)), useUnmergedTree = true)
            .fetchSemanticsNode().config[SemanticsProperties.Text].single()
        assertEquals(emptyList<Any>(), preview.spanStyles)
        tap("Tudo")
        rule.onNodeWithText("3 notas").assertIsDisplayed()
        assertEquals(listOf("Plugins", "Obsidian"), titles().take(2))
    }

    // SRCH-06 AC 4: "Tarefas" lista só notas com tarefa aberta (- [ ])
    @Test
    fun tasksOnlyListsOpenTasks() {
        open()
        type("obsidian")
        tap("Tarefas")
        assertEquals(listOf("Plugins"), titles())
        rule.onNodeWithText("1 nota").assertIsDisplayed()
    }

    // SRCH-05 + L-008: com "Só títulos" a bloqueada continua sem texto
    @Test
    fun lockedNoteStaysHiddenUnderTitlesFilter() {
        open("""{"version":1,"pinned":[],"locked":["Obsidian.md"]}""")
        type("obsidian")
        tap("Só títulos")
        val row = rule.onNode(hasText("Obsidian") and hasAnyAncestor(hasTestTag(SEARCH_RESULTS_TAG)))
        assertEquals(listOf("Obsidian", LOCKED_PREVIEW), row.fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }.take(2))
        assertEquals(0, rule.onAllNodes(hasText("anotações", substring = true)).fetchSemanticsNodes().size)
    }
}
