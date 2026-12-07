package dev.thoughtsky.app.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.thoughtsky.app.platform.FakeDocumentPicker
import dev.thoughtsky.app.ui.TestApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** IMP-01: "Importar notas" in the drawer ⋮ menu. */
@RunWith(RobolectricTestRunner::class)
class ImportFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val picker = FakeDocumentPicker()

    private fun launch() {
        app.note("Plano.md", "Plano\nantigo", 1_000_000L)
        app.launch()
        app.container.documentPicker = picker
    }

    private fun chooseImport() {
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Mais opções da gaveta").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNode(hasTestTag(DRAWER_MENU_ITEM_TAG) and hasText("Importar notas")).performClick()
        rule.waitForIdle()
    }

    private fun notes() = app.root.listFiles()!!.filter { it.isFile && it.name.endsWith(".md") }.associate { it.name to it.readText() }

    private fun inList(title: String) = rule.onAllNodes(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).fetchSemanticsNodes().size

    // IMP-01 AC 1, 2, 6: vários .md/.txt; uma nota por arquivo (" 2" na colisão); "N notas importadas"; a lista mostra as novas
    @Test
    fun importCreatesOneNotePerFileAndTheListShowsThem() {
        launch()
        picker.documents = listOf(
            "ideias.txt" to "Ideias soltas\n#casa".toByteArray(),
            "plano.md" to "Plano\nnovo".toByteArray(),
        )

        chooseImport()

        assertEquals(listOf("openMany" to listOf("text/markdown", "text/plain", "text/*", "application/octet-stream")), picker.requests)
        assertEquals(
            mapOf("Plano.md" to "Plano\nantigo", "Ideias soltas.md" to "Ideias soltas\n#casa", "Plano 2.md" to "Plano\nnovo"),
            notes(),
        )
        rule.onNodeWithText("2 notas importadas").assertIsDisplayed()
        assertEquals(1, inList("Ideias soltas"))
        assertEquals(2, inList("Plano"))
    }

    // IMP-01 AC 6: arquivos que falham são pulados → "N notas importadas, M com erro"
    @Test
    fun failedFilesAreCountedInTheMessage() {
        launch()
        picker.documents = listOf("bom.md" to "Bom".toByteArray(), "ruim.md" to null, "pior.txt" to null)

        chooseImport()

        assertEquals(mapOf("Plano.md" to "Plano\nantigo", "Bom.md" to "Bom"), notes())
        rule.onNodeWithText("1 nota importada, 2 com erro").assertIsDisplayed()
    }

    // IMP-01 AC 3, 4: as opções de Importação valem para o ⋮ da gaveta também
    @Test
    fun theImportOptionsApply() {
        launch()
        runBlocking { app.container.settingsStore.update { it.copy(importUseFileName = true, importAvoidAccidentalTags = true) } }
        picker.documents = listOf("ideias.txt" to "pão #compras".toByteArray(), "lista.md" to "# lista\n#feira".toByteArray())

        chooseImport()

        assertEquals(
            mapOf("Plano.md" to "Plano\nantigo", "ideias.md" to "# ideias\npão \\#compras", "lista.md" to "# lista\n\\#feira"),
            notes(),
        )
        rule.onNodeWithText("2 notas importadas").assertIsDisplayed()
    }

    // IMP-01 AC 1: cancelar o seletor não cria nada nem mostra mensagem
    @Test
    fun cancellingCreatesNothing() {
        launch()
        picker.documents = emptyList()

        chooseImport()

        assertEquals(listOf("openMany" to listOf("text/markdown", "text/plain", "text/*", "application/octet-stream")), picker.requests)
        assertEquals(mapOf("Plano.md" to "Plano\nantigo"), notes())
        assertEquals(0, app.count("0 notas importadas"))
    }

    // IMP-01 AC 1 (sem seletor no aparelho): é como cancelar, sem mensagem e sem fechar o app
    @Test
    fun noPickerCreatesNothing() {
        launch()
        picker.failOpenWith = android.content.ActivityNotFoundException("no picker")

        chooseImport()

        assertEquals(mapOf("Plano.md" to "Plano\nantigo"), notes())
        assertEquals(0, app.count("0 notas importadas"))
    }
}
