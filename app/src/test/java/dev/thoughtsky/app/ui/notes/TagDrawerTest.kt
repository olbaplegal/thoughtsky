package dev.thoughtsky.app.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.thoughtsky.app.ui.TestApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class TagDrawerTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    @Before
    fun givenNotesAndOpenDrawer() {
        app.note("App.md", "App\n#ideias/app", 4_000_000L)
        app.note("Ideia.md", "Ideia\n#Ideias", 3_000_000L)
        app.note("Livro.md", "Livro\n#leituras", 2_000_000L)
        app.note("Solta.md", "Solta\nsem tag nenhuma", 1_000_000L)
        app.trashedNote("Velha.md", "Velha\n#leituras")
        app.launch()
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
    }

    private fun tagRow(path: String) = rule.onNodeWithTag(drawerTagTestTag(path))

    private fun listedTitles(): List<String> =
        rule.onNodeWithTag(NOTE_LIST_TAG).onChildren().fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.Text].first().text }

    // TAG-02 AC 4 + LIX-02 AC 10: itens, contagens (sem as notas da lixeira) e ordem alfabética
    @Test
    fun drawerShowsFixedItemsAndTagsWithCountsInAlphabeticalOrder() {
        rule.onNodeWithTag(DRAWER_ALL_TAG).assertIsDisplayed().assert(hasText("Notas"))
        rule.onNodeWithTag(DRAWER_UNTAGGED_TAG).assertIsDisplayed().assert(hasText("Sem tag"))
        rule.onNodeWithTag(DRAWER_TRASH_TAG).assertIsDisplayed().assert(hasText("Lixeira"))
        tagRow("ideias").performScrollTo().assertIsDisplayed().assert(hasText("ideias")).assert(hasText("2"))
        tagRow("leituras").performScrollTo().assertIsDisplayed().assert(hasText("leituras")).assert(hasText("1"))
        assertTrue(tagRow("ideias").getBoundsInRoot().top < tagRow("leituras").getBoundsInRoot().top)
    }

    // TAG-03 AC 5: tocar na tag filtra (com subtags) e mostra o nome no topo
    @Test
    fun tappingTagFiltersListAndShowsTagAsTitle() {
        tagRow("ideias").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(TOP_TITLE_TAG).assertTextEquals("ideias")
        assertEquals(listOf("App", "Ideia"), listedTitles())
    }

    // TAG-02 AC 3 + AC 8: a seta expande e recolhe as subtags
    @Test
    fun arrowExpandsAndCollapsesSubtags() {
        assertEquals(0, app.count("app"))
        rule.onNodeWithContentDescription("Expandir ideias").performScrollTo().performClick()
        rule.waitForIdle()
        tagRow("ideias/app").performScrollTo().assertIsDisplayed().assert(hasText("app")).assert(hasText("1"))
        // subnível: o nome da subtag fica recuado em relação ao da tag pai
        assertTrue(
            rule.onNodeWithText("app", useUnmergedTree = true).getBoundsInRoot().left >
                rule.onNodeWithText("ideias", useUnmergedTree = true).getBoundsInRoot().left,
        )

        rule.onNodeWithContentDescription("Recolher ideias").performClick()
        rule.waitForIdle()
        tagRow("ideias/app").assertDoesNotExist()
    }

    // TAG-03 AC 6
    @Test
    fun untaggedShowsOnlyNotesWithoutTags() {
        rule.onNodeWithTag(DRAWER_UNTAGGED_TAG).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(TOP_TITLE_TAG).assertTextEquals("Sem tag")
        assertEquals(listOf("Solta"), listedTitles())
    }
}
