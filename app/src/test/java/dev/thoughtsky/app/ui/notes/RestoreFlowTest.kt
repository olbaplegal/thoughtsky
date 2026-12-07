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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** BKP-02: "Restaurar backup" in the drawer ⋮ menu. */
@RunWith(RobolectricTestRunner::class)
class RestoreFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val picker = FakeDocumentPicker()

    private val messages = listOf("Backup restaurado", "Este arquivo não é um backup do Thoughtsky.", "Não foi possível restaurar o backup.")

    private fun zip(vararg entries: Pair<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out, Charsets.UTF_8).use { zip ->
            for ((name, text) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private val backup = zip("Apagada.md" to "Apagada\nvolta", "Plano.md" to "Plano\noriginal", ".lixeira/Velha.md" to "Velha")

    private fun launch() {
        app.note("Plano.md", "Plano\nmudado", 1_000_000L)
        app.launch()
        app.container.documentPicker = picker
    }

    private fun chooseRestore() {
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Mais opções da gaveta").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNode(hasTestTag(DRAWER_MENU_ITEM_TAG) and hasText("Restaurar backup")).performClick()
        rule.waitForIdle()
    }

    private fun tap(label: String) {
        rule.onNodeWithText(label).performClick()
        rule.waitForIdle()
    }

    private fun files() = app.root.walkTopDown().filter { it.isFile && it.name != ".thoughtsky.json" }.associate { it.relativeTo(app.root).path to it.readText() }

    private fun inList(title: String) = rule.onAllNodes(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).fetchSemanticsNodes().size

    // BKP-02 AC 1, 2: o seletor pede só .zip; o diálogo pergunta com "Restaurar" e "Cancelar"
    @Test
    fun choosingAFileAsksForConfirmation() {
        launch()
        picker.document = backup

        chooseRestore()

        assertEquals(listOf("open" to listOf("application/zip", "application/x-zip-compressed", "application/octet-stream")), picker.requests)
        rule.onNodeWithText("Restaurar o backup? As notas atuais são mantidas.").assertIsDisplayed()
        rule.onNodeWithText("Restaurar").assertIsDisplayed()
        rule.onNodeWithText("Cancelar").assertIsDisplayed()
        assertEquals(mapOf("Plano.md" to "Plano\nmudado"), files())
    }

    // BKP-02 AC 3, 4 + L-019: restaurar junta sem apagar, recarrega a lista (fica nela) e mostra "Backup restaurado"
    @Test
    fun confirmingRestoresReloadsTheListAndSaysRestored() {
        launch()
        picker.document = backup
        chooseRestore()

        tap("Restaurar")

        assertEquals(
            mapOf(
                "Plano.md" to "Plano\nmudado",
                "Plano 2.md" to "Plano\noriginal",
                "Apagada.md" to "Apagada\nvolta",
                ".lixeira/Velha.md" to "Velha",
            ),
            files(),
        )
        rule.onNodeWithText("Backup restaurado").assertIsDisplayed()
        assertEquals(0, app.count("Restaurar o backup? As notas atuais são mantidas."))
        assertEquals(1, inList("Apagada"))
        assertEquals(2, inList("Plano"))
        assertTrue(picker.opened.single().closed)
    }

    // BKP-02 AC 5: arquivo que não é backup → "Este arquivo não é um backup do Thoughtsky." e nada muda
    @Test
    fun invalidFileSaysItIsNotABackup() {
        launch()
        picker.document = zip("foto.png" to "x", "nota.txt" to "texto")
        chooseRestore()

        tap("Restaurar")

        rule.onNodeWithText("Este arquivo não é um backup do Thoughtsky.").assertIsDisplayed()
        assertEquals(mapOf("Plano.md" to "Plano\nmudado"), files())
        assertEquals(0, app.count("Backup restaurado"))
    }

    // BKP-02 AC 6: a cópia falha no meio → "Não foi possível restaurar o backup." e o que existia fica
    @Test
    fun failureMidwaySaysTheRestoreFailed() {
        launch()
        File(app.root, "Plano 2.md.tmp").mkdirs() // "Plano 2.md" cannot be written
        picker.document = backup
        chooseRestore()

        tap("Restaurar")

        rule.onNodeWithText("Não foi possível restaurar o backup.").assertIsDisplayed()
        assertEquals("Plano\nmudado", File(app.root, "Plano.md").readText())
        assertEquals(0, app.count("Backup restaurado"))
    }

    // BKP-02 AC 6: o arquivo escolhido não abre → "Não foi possível restaurar o backup." sem diálogo
    @Test
    fun fileThatCannotBeOpenedSaysTheRestoreFailed() {
        launch()
        picker.failOpenWith = SecurityException("refused")

        chooseRestore()

        rule.onNodeWithText("Não foi possível restaurar o backup.").assertIsDisplayed()
        assertEquals(0, app.count("Restaurar o backup? As notas atuais são mantidas."))
        assertEquals(mapOf("Plano.md" to "Plano\nmudado"), files())
    }

    // BKP-02: cancelar no seletor não mostra diálogo nem mensagem e não muda nada
    @Test
    fun cancellingThePickerChangesNothing() {
        launch()
        picker.document = null

        chooseRestore()

        assertEquals(listOf("open" to listOf("application/zip", "application/x-zip-compressed", "application/octet-stream")), picker.requests)
        assertEquals(0, app.count("Restaurar o backup? As notas atuais são mantidas."))
        messages.forEach { assertEquals(it, 0, app.count(it)) }
        assertEquals(mapOf("Plano.md" to "Plano\nmudado"), files())
    }

    // BKP-02: cancelar no diálogo fecha o diálogo, não restaura nem mostra mensagem
    @Test
    fun cancellingTheDialogChangesNothing() {
        launch()
        picker.document = backup
        chooseRestore()

        tap("Cancelar")

        assertEquals(0, app.count("Restaurar o backup? As notas atuais são mantidas."))
        messages.forEach { assertEquals(it, 0, app.count(it)) }
        assertEquals(mapOf("Plano.md" to "Plano\nmudado"), files())
        assertEquals(0, inList("Apagada"))
        assertTrue(picker.opened.single().closed)
    }
}
