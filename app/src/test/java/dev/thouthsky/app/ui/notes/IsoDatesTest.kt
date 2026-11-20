package dev.thouthsky.app.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.search.SEARCH_FIELD_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/** GER-05: "Usar datas ISO 8601" in the list, the trash and the search results. */
@RunWith(RobolectricTestRunner::class)
class IsoDatesTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    /** Noon of 2026-11-17 on the phone's clock. */
    private val nov17 = LocalDate.of(2026, 11, 17).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val threeDaysAgo get() = System.currentTimeMillis() - 3 * 24 * 3_600_000L

    private fun launch(iso: Boolean) {
        app.launch()
        if (iso) runBlocking { app.container.settingsStore.update { it.copy(isoDates = true) } }
        rule.waitForIdle()
    }

    private fun go(route: String) {
        rule.runOnUiThread { app.navController.navigate(route) }
        rule.waitForIdle()
    }

    private fun search(text: String) {
        go(Routes.SEARCH)
        rule.onNodeWithTag(SEARCH_FIELD_TAG).performTextInput(text)
        rule.waitForIdle()
    }

    private val isoDate = Regex("""\d{4}-\d{2}-\d{2}""")

    /** Texts on screen that are a date in the AAAA-MM-DD form. */
    private fun isoDatesShown() = rule.onAllNodes(
        SemanticsMatcher("an AAAA-MM-DD date") { node ->
            SemanticsProperties.Text in node.config && node.config[SemanticsProperties.Text].any { isoDate.matches(it.text) }
        },
    ).fetchSemanticsNodes().size

    // GER-05 AC 7: ligado, a lista mostra a data de modificação como AAAA-MM-DD
    @Test
    fun listShowsIsoDateWhenOn() {
        app.note("Ideia.md", "Ideia\ntexto", nov17)
        launch(iso = true)
        rule.onNodeWithText("2026-11-17").assertIsDisplayed()
    }

    // GER-05 AC 7: ligado, a lixeira mostra AAAA-MM-DD
    @Test
    fun trashShowsIsoDateWhenOn() {
        app.trashedNote("Velha.md", "Velha\ntexto", nov17)
        launch(iso = true)
        go(Routes.TRASH)
        rule.onNodeWithText("2026-11-17").assertIsDisplayed()
    }

    // GER-05 AC 7: ligado, os resultados da busca mostram AAAA-MM-DD
    @Test
    fun searchShowsIsoDateWhenOn() {
        app.note("Ideia.md", "Ideia\ntexto", nov17)
        launch(iso = true)
        search("texto")
        rule.onNodeWithText("2026-11-17").assertIsDisplayed()
    }

    // GER-05 AC 7 (padrão desligado): a lista, a lixeira e a busca mostram a data relativa
    @Test
    fun relativeDatesWhenOff() {
        app.note("Ideia.md", "Ideia\ntexto", threeDaysAgo)
        app.trashedNote("Velha.md", "Velha\ntexto", threeDaysAgo)
        launch(iso = false)
        rule.onNodeWithText("3 dias atrás").assertIsDisplayed()
        assertEquals(0, isoDatesShown())

        go(Routes.TRASH)
        rule.onNodeWithText("3 dias atrás").assertIsDisplayed()
        assertEquals(0, isoDatesShown())

        rule.runOnUiThread { app.navController.popBackStack() }
        search("texto")
        rule.onNode(hasText("3 dias atrás")).assertIsDisplayed()
        assertEquals(0, isoDatesShown())
    }
}
