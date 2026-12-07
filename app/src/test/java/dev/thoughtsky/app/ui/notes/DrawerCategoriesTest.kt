package dev.thoughtsky.app.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import dev.thoughtsky.app.ui.TestApp
import androidx.compose.ui.test.SemanticsMatcher
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** CAT-01..03: the 7 categories of the drawer over a real notes folder. */
/** A tall screen, so that the whole list and drawer fit. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h1000dp")
class DrawerCategoriesTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    @Before
    fun givenNotesOfEveryCategory() {
        app.note("Compras.md", "Compras\n- [ ] pão\n- [x] leite #casa", 5_000_000L)
        app.note("Feita.md", "Feita\n- [x] tudo #casa", 4_000_000L)
        app.note("Segredo.md", "Segredo\nnada #casa", 3_000_000L)
        app.note("Topo.md", "Topo\nfixa #casa", 2_000_000L)
        app.note("Solta.md", "Solta\nsem tag nenhuma", 1_000_000L)
        app.note("Recente.md", "Recente\nhoje #casa")
        File(app.root, ".thoughtsky.json").writeText("""{"version":1,"pinned":["Topo.md"],"locked":["Segredo.md"]}""")
        app.launch()
        openDrawer()
    }

    private fun openDrawer() {
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
    }

    private fun listedTitles(): List<String> =
        rule.onNodeWithTag(NOTE_LIST_TAG).onChildren().fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.Text].first().text }

    private fun top(tag: String) = rule.onNodeWithTag(tag).getBoundsInRoot().top

    // CAT-01 AC 1: Notas › Sem tag, Tarefas, Hoje, Bloqueadas, Fixado; depois Lixeira; depois as tags
    @Test
    fun drawerShowsCategoriesInOrderThenTrashThenTags() {
        val rows = listOf(
            DRAWER_ALL_TAG to "Notas",
            DRAWER_UNTAGGED_TAG to "Sem tag",
            DRAWER_TASKS_TAG to "Tarefas",
            DRAWER_TODAY_TAG to "Hoje",
            DRAWER_LOCKED_TAG to "Bloqueadas",
            DRAWER_PINNED_TAG to "Fixado",
            DRAWER_TRASH_TAG to "Lixeira",
            drawerTagTestTag("casa") to "casa",
        )
        rows.forEach { (tag, label) -> rule.onNodeWithTag(tag).assertIsDisplayed().assert(hasText(label)) }
        rows.zipWithNext().forEach { (a, b) ->
            assertTrue("${a.second} should be above ${b.second}", top(a.first) < top(b.first))
        }
        // as 5 subcategorias ficam recuadas dentro de "Notas"
        val notesLeft = labelLeft(DRAWER_ALL_TAG, "Notas")
        listOf(
            DRAWER_UNTAGGED_TAG to "Sem tag",
            DRAWER_TASKS_TAG to "Tarefas",
            DRAWER_TODAY_TAG to "Hoje",
            DRAWER_LOCKED_TAG to "Bloqueadas",
            DRAWER_PINNED_TAG to "Fixado",
        ).forEach { (tag, label) -> assertTrue("$label should be indented", labelLeft(tag, label) > notesLeft) }
        assertEquals(notesLeft, labelLeft(DRAWER_TRASH_TAG, "Lixeira"))
    }

    /** Left edge of the text [label] inside the drawer row tagged [rowTag]. */
    private fun labelLeft(rowTag: String, label: String) =
        rule.onNode(hasText(label) and hasAnyAncestor(hasTestTag(rowTag)), useUnmergedTree = true).getBoundsInRoot().left

    // CAT-01 AC 7: ícones da foto 5 — bandeja, quadrado, calendário, cadeado e alfinete
    @Test
    fun categoriesUseTheIconsOfPhotoFive() {
        listOf(
            DRAWER_UNTAGGED_TAG to ThoughtskyIcons.Untagged,
            DRAWER_TASKS_TAG to ThoughtskyIcons.Square,
            DRAWER_TODAY_TAG to ThoughtskyIcons.Calendar,
            DRAWER_LOCKED_TAG to ThoughtskyIcons.Lock,
            DRAWER_PINNED_TAG to ThoughtskyIcons.Pin,
        ).forEach { (tag, icon) ->
            val icons = rule.onAllNodes(SemanticsMatcher.keyIsDefined(DrawerIconKey) and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)
                .fetchSemanticsNodes().map { it.config[DrawerIconKey] }
            assertEquals(tag, listOf(icon), icons)
        }
    }

    // CAT-01 AC 2: a seta de "Notas" recolhe e expande as 5 subcategorias
    @Test
    fun notesArrowCollapsesAndExpandsTheFiveCategories() {
        val five = listOf(DRAWER_UNTAGGED_TAG, DRAWER_TASKS_TAG, DRAWER_TODAY_TAG, DRAWER_LOCKED_TAG, DRAWER_PINNED_TAG)
        rule.onNodeWithContentDescription("Recolher Notas").performClick()
        rule.waitForIdle()
        five.forEach { rule.onNodeWithTag(it).assertDoesNotExist() }
        rule.onNodeWithTag(DRAWER_ALL_TAG).assertIsDisplayed()
        rule.onNodeWithTag(DRAWER_TRASH_TAG).assertIsDisplayed()

        rule.onNodeWithContentDescription("Expandir Notas").performClick()
        rule.waitForIdle()
        five.forEach { rule.onNodeWithTag(it).assertIsDisplayed() }
    }

    private fun select(tag: String, title: String, expected: List<String>) {
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(TOP_TITLE_TAG).assertTextEquals(title)
        assertEquals(expected, listedTitles())
    }

    // CAT-02 AC 3: Tarefas lista só as notas com uma linha "- [ ] "
    @Test
    fun tasksListsOnlyNotesWithAnOpenTask() = select(DRAWER_TASKS_TAG, "Tarefas", listOf("Compras"))

    // CAT-02 AC 4: Hoje lista só as notas modificadas hoje
    @Test
    fun todayListsOnlyNotesModifiedToday() = select(DRAWER_TODAY_TAG, "Hoje", listOf("Recente"))

    // CAT-03 AC 5: Bloqueadas lista só as notas bloqueadas
    @Test
    fun lockedListsOnlyLockedNotes() = select(DRAWER_LOCKED_TAG, "Bloqueadas", listOf("Segredo"))

    // CAT-03 AC 6: Fixado lista só as notas fixadas
    @Test
    fun pinnedListsOnlyPinnedNotes() = select(DRAWER_PINNED_TAG, "Fixado", listOf("Topo"))

    // CAT-01 AC 1 (Sem tag dentro de Notas) e volta para Notas mostra todas, fixadas primeiro
    @Test
    fun untaggedThenNotesShowsEveryNote() {
        select(DRAWER_UNTAGGED_TAG, "Sem tag", listOf("Solta"))
        openDrawer()
        select(DRAWER_ALL_TAG, "Notas", listOf("Topo", "Recente", "Compras", "Feita", "Segredo", "Solta"))
    }
}
