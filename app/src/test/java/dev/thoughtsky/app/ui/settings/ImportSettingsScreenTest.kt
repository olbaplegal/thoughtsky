package dev.thoughtsky.app.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.platform.FakeDocumentPicker
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** ADV-01 AC 1 (the list of sections) and IMP-01 AC 3, 4, 6, 7 (Configurações › Importação). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h1000dp")
class ImportSettingsScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val picker = FakeDocumentPicker()
    private val stored get() = app.container.settingsStore.settings.value

    @Before
    fun launch() {
        app.note("Antiga.md", "Antiga")
        app.launch()
        app.container.documentPicker = picker
    }

    private fun openSettings() {
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Configurações").performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun openImport() {
        openSettings()
        rule.onNodeWithTag(settingsItemTag(SettingsSection.IMPORT)).performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun title() = rule.onNodeWithTag(SETTINGS_TITLE_TAG)

    private fun notes() = app.root.listFiles()!!.filter { it.isFile && it.name.endsWith(".md") }.associate { it.name to it.readText() }

    // ADV-01 AC 1 + PERF-01 AC 1: Perfil; depois Geral, Tipografia, Temas, Privacidade, Importação e Avançado, nesta ordem
    @Test
    fun settingsListsTheSectionsInOrder() {
        openSettings()
        val titles = listOf("Perfil", "Geral", "Tipografia", "Temas", "Privacidade", "Importação", "Avançado")
        val tops = titles.map { rule.onNodeWithText(it).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top }
        assertEquals(tops.sorted(), tops)
        assertEquals(7, tops.distinct().size)
        val rows = rule.onAllNodes(SemanticsMatcher("settings row") { it.config.getOrElseNullable(SemanticsProperties.TestTag) { null }?.startsWith("settings:item:") == true })
        assertEquals(7, rows.fetchSemanticsNodes().size)
    }

    // ADV-01 AC 1: Importação e Avançado abrem a subtela com o título; Voltar volta à lista
    @Test
    fun importAndAdvancedOpenTheirScreens() {
        openSettings()
        for (name in listOf("Importação", "Avançado")) {
            rule.onNodeWithText(name).performClick()
            rule.waitForIdle()
            title().assertTextEquals(name)
            rule.onNodeWithContentDescription("Voltar").performClick()
            rule.waitForIdle()
            assertEquals(Routes.SETTINGS, app.route)
        }
    }

    // IMP-01 AC 7: as duas chaves desligadas por padrão e o atalho "Importar notas"
    @Test
    fun importScreenHasTheTwoSwitchesOffAndTheShortcut() {
        openImport()
        rule.onNodeWithText("Usar nome do arquivo como título").assertIsOff()
        rule.onNodeWithText("Evitar etiquetas involuntárias").assertIsOff()
        rule.onNodeWithText("Importar notas").assertIsDisplayed()
        assertEquals(Settings(), stored)
    }

    // IMP-01 AC 7: ligar cada chave grava no store e a tela mostra ligada ao voltar
    @Test
    fun switchesAreSaved() {
        openImport()
        rule.onNodeWithText("Usar nome do arquivo como título").performClick()
        rule.waitUntil(5_000) { stored.importUseFileName }
        rule.onNodeWithText("Evitar etiquetas involuntárias").performClick()
        rule.waitUntil(5_000) { stored.importAvoidAccidentalTags }
        assertEquals(Settings(importUseFileName = true, importAvoidAccidentalTags = true), stored)

        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(settingsItemTag(SettingsSection.IMPORT)).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Usar nome do arquivo como título").assertIsOn()
        rule.onNodeWithText("Evitar etiquetas involuntárias").assertIsOn()
    }

    // IMP-01 AC 1, 3, 4, 6: "Importar notas" da tela usa as opções, mostra "N notas importadas" e a lista tem as notas novas
    @Test
    fun importFromTheScreenAppliesTheOptionsAndTheListShowsTheNotes() {
        openImport()
        rule.onNodeWithText("Usar nome do arquivo como título").performClick()
        rule.onNodeWithText("Evitar etiquetas involuntárias").performClick()
        rule.waitUntil(5_000) { stored.importUseFileName && stored.importAvoidAccidentalTags }
        picker.documents = listOf("ideias.txt" to "pão #compras".toByteArray(), "plano.md" to "# plano\ntexto".toByteArray())

        rule.onNodeWithText("Importar notas").performClick()
        rule.waitForIdle()

        assertEquals(listOf("openMany" to listOf("text/markdown", "text/plain", "text/*", "application/octet-stream")), picker.requests)
        assertEquals(
            mapOf("Antiga.md" to "Antiga", "ideias.md" to "# ideias\npão \\#compras", "plano.md" to "# plano\ntexto"),
            notes(),
        )
        rule.onNodeWithText("2 notas importadas").assertIsDisplayed()
        title().assertTextEquals("Importação")

        rule.onNodeWithContentDescription("Fechar").performClick()
        rule.waitForIdle()
        for (title in listOf("ideias", "plano")) {
            assertEquals(title, 1, rule.onAllNodes(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).fetchSemanticsNodes().size)
        }
    }
}
