package dev.thouthsky.app.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import dev.thouthsky.app.domain.NoteSort
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.search.SEARCH_FIELD_TAG
import dev.thouthsky.app.ui.search.SEARCH_RESULTS_TAG
import dev.thouthsky.app.ui.trash.TRASH_LIST_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class SortMenuTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    /** Modification order (Casa, banana, Árvore) differs from the title order (Árvore, banana, Casa). */
    private fun givenNotes() {
        app.note("Casa.md", "Casa\n#fruta", 3_000_000L)
        app.note("banana.md", "banana\n#fruta", 2_000_000L)
        app.note("Árvore.md", "Árvore\n#fruta", 1_000_000L)
        app.trashedNote("Zebra.md", "Zebra", 9_000_000L)
        app.trashedNote("Abelha.md", "Abelha", 1_000_000L)
        app.launch()
    }

    private fun titles(tag: String): List<String> =
        rule.onNodeWithTag(tag).onChildren().fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].first().text }

    private fun listed() = titles(NOTE_LIST_TAG)

    private fun menuLabels() = rule.onAllNodesWithTag(DRAWER_MENU_ITEM_TAG).fetchSemanticsNodes()
        .map { it.config[SemanticsProperties.Text].single().text }

    private fun item(label: String) = rule.onNode(hasTestTag(DRAWER_MENU_ITEM_TAG) and hasText(label))

    private fun openDrawer() {
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
    }

    private fun openFromTitle() {
        rule.onNodeWithTag(TOP_TITLE_BUTTON_TAG).performClick()
        rule.waitForIdle()
    }

    private fun choose(label: String, sort: NoteSort) {
        item(label).performClick()
        rule.waitUntil(5_000) { app.container.settingsStore.settings.value.noteSort == sort }
        rule.waitForIdle()
    }

    private fun assertSortMenu(current: String) {
        rule.onNodeWithTag(SORT_MENU_TITLE_TAG).assertIsDisplayed()
        assertEquals(listOf("Data de modificação", "Data de criação", "Título (A–Z)"), menuLabels())
        listOf("Data de modificação", "Data de criação", "Título (A–Z)").forEach {
            if (it == current) item(it).assertIsSelected() else item(it).assertIsNotSelected()
        }
    }

    // SORT-01 AC 2: o título tem a seta ⌄, ao lado do texto
    @Test
    fun titleHasTheDownArrow() {
        givenNotes()
        val arrow = rule.onNodeWithTag(TOP_TITLE_ARROW_TAG, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val title = rule.onNodeWithTag(TOP_TITLE_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(arrow.left >= title.right)
    }

    // SORT-01 AC 1, 3: ⇕ "Ordenar notas" na linha "Notas" abre "Ordenar por" com a atual marcada (padrão)
    @Test
    fun drawerSortButtonOpensTheMenuWithTheDefaultChecked() {
        givenNotes()
        openDrawer()
        val sort = rule.onNodeWithContentDescription(SORT_NOTES_DESCRIPTION).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val notesRow = rule.onNodeWithTag(DRAWER_ALL_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue(sort.top >= notesRow.top && sort.bottom <= notesRow.bottom)
        rule.onNodeWithContentDescription(SORT_NOTES_DESCRIPTION).performClick()
        rule.waitForIdle()
        assertSortMenu(current = "Data de modificação")
    }

    // SORT-01 AC 2, 3: o título abre o mesmo menu
    @Test
    fun titleOpensTheSameMenu() {
        givenNotes()
        openFromTitle()
        assertSortMenu(current = "Data de modificação")
    }

    // SORT-01 AC 4, 5: "Título (A–Z)" reordena Notas, uma tag, Arquivo e Lixeira; a atual fica marcada
    @Test
    fun titleOrderReordersEveryList() {
        givenNotes()
        assertEquals(listOf("Casa", "banana", "Árvore"), listed())
        openFromTitle()
        choose("Título (A–Z)", NoteSort.TITLE)
        assertEquals(listOf("Árvore", "banana", "Casa"), listed())
        openFromTitle()
        assertSortMenu(current = "Título (A–Z)")
        item("Título (A–Z)").performClick()
        rule.waitForIdle()

        openDrawer()
        rule.onNodeWithTag(drawerTagTestTag("fruta")).performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(listOf("Árvore", "banana", "Casa"), listed())

        kotlinx.coroutines.runBlocking {
            listOf("Casa.md", "banana.md", "Árvore.md").forEach { app.container.repository.setArchived(it, true) }
        }
        openDrawer()
        rule.onNodeWithTag(DRAWER_ARCHIVE_TAG).performClick()
        rule.waitForIdle()
        assertEquals(listOf("Árvore", "banana", "Casa"), listed())

        openDrawer()
        rule.onNodeWithTag(DRAWER_TRASH_TAG).performClick()
        rule.waitForIdle()
        assertEquals(listOf("Abelha", "Zebra"), titles(TRASH_LIST_TAG))
    }

    // SORT-01 AC 4: "Data de criação" pelo ⇕ da gaveta (criação: Árvore, Casa, banana)
    @Test
    fun creationOrderFromTheDrawer() {
        val created = mapOf("Árvore.md" to 9_000L, "Casa.md" to 5_000L, "banana.md" to 1_000L)
        app.creationTimeOf = { created[it.name] }
        givenNotes()
        openDrawer()
        rule.onNodeWithContentDescription(SORT_NOTES_DESCRIPTION).performClick()
        rule.waitForIdle()
        choose("Data de criação", NoteSort.CREATED)
        assertEquals(listOf("Árvore", "Casa", "banana"), listed())
    }

    // SORT-01 AC 4 + edge case: fixada continua no topo na ordem "Título (A–Z)"
    @Test
    fun pinnedStaysOnTopInTitleOrder() {
        givenNotes()
        kotlinx.coroutines.runBlocking { app.container.repository.setPinned("Casa.md", true) }
        openFromTitle()
        choose("Título (A–Z)", NoteSort.TITLE)
        assertEquals(listOf("Casa", "Árvore", "banana"), listed())
    }

    // SORT-01 AC 7: a busca mantém a ordem própria (data de modificação)
    @Test
    fun searchKeepsItsOwnOrder() {
        givenNotes()
        openFromTitle()
        choose("Título (A–Z)", NoteSort.TITLE)
        rule.onNodeWithContentDescription(SEARCH_DESCRIPTION).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(SEARCH_FIELD_TAG).performTextInput("fruta")
        rule.waitUntil(5_000) { rule.onAllNodesWithTag(SEARCH_RESULTS_TAG).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        // Only the rows that fit above the keyboard are composed; with "Título (A–Z)" they would be Árvore, banana.
        assertEquals(listOf("Casa", "banana"), titles(SEARCH_RESULTS_TAG).take(2))
    }
}
