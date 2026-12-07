package dev.thoughtsky.app.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.thoughtsky.app.platform.FakeDocumentCreator
import dev.thoughtsky.app.ui.TestApp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.zip.ZipFile

/** BKP-01: "Fazer backup de todas as notas" in the drawer ⋮ menu. */
@RunWith(RobolectricTestRunner::class)
class BackupFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val downloads by lazy { tmp.newFolder("Downloads") }
    private val creator by lazy { FakeDocumentCreator(downloads) }

    /** 01:30 UTC on 2026-03-05 is still 2026-03-04 in São Paulo (UTC-3). */
    private val now = Instant.parse("2026-03-05T01:30:00Z").toEpochMilli()
    private val backupName = "Thoughtsky-backup-2026-03-04.zip"

    private val meta = """{"version":1,"pinned":["Ideia.md"],"locked":[]}"""

    private fun launch() {
        app.note("Ideia.md", "Ideia\n#casa", 1_000_000L)
        app.note("Plano.md", "# Plano\ntexto", 2_000_000L)
        app.trashedNote("Velha.md", "Velha", 500_000L)
        File(app.root, ".thoughtsky.json").writeText(meta)
        app.launch()
        app.container.documentCreator = creator
        app.container.wallClock = { now }
        app.container.zone = { ZoneId.of("America/Sao_Paulo") }
    }

    private fun backup() {
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Mais opções da gaveta").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNode(hasTestTag(DRAWER_MENU_ITEM_TAG) and hasText("Fazer backup de todas as notas")).performClick()
        rule.waitForIdle()
    }

    /** Every file of the notes folder: relative path → bytes and modification time. */
    private fun folder(): Map<String, Pair<List<Byte>, Long>> =
        app.root.walkTopDown().filter { it.isFile }
            .associate { it.relativeTo(app.root).path to (it.readBytes().toList() to it.lastModified()) }

    // BKP-01 AC 1, 2, 5: "Salvar como" com o nome do dia e application/zip; o zip tem notas, lixeira e .thoughtsky.json; "Backup concluído"
    @Test
    fun backupSavesTheZipOfTheFolderAndSaysDone() {
        launch()
        val before = folder()

        backup()

        assertEquals(listOf(backupName to "application/zip"), creator.requests)
        val entries = ZipFile(File(downloads, backupName)).use { zip ->
            zip.entries().toList().associate { it.name to zip.getInputStream(it).readBytes().decodeToString().replace(Regex(""","created":\{[^}]*\}"""), "") }
        }
        assertEquals(
            mapOf(
                "Ideia.md" to "Ideia\n#casa",
                "Plano.md" to "# Plano\ntexto",
                ".lixeira/Velha.md" to "Velha",
                ".thoughtsky.json" to meta,
            ),
            entries,
        )
        rule.onNodeWithText("Backup concluído").assertIsDisplayed()
        assertEquals(before, folder())
    }

    // BKP-01 AC 3: cancelar não grava nada nem mostra mensagem
    @Test
    fun cancellingSavesNothingAndSaysNothing() {
        launch()
        creator.cancel = true

        backup()

        assertEquals(listOf(backupName to "application/zip"), creator.requests)
        assertEquals(emptyList<String>(), downloads.list()!!.toList())
        assertEquals(0, app.count("Backup concluído"))
        assertEquals(0, app.count("Não foi possível fazer o backup."))
    }

    // BKP-01 AC 4: a gravação falha → "Não foi possível fazer o backup."
    @Test
    fun writeFailureSaysTheBackupFailed() {
        launch()
        creator.failWrite = true

        backup()

        rule.onNodeWithText("Não foi possível fazer o backup.").assertIsDisplayed()
        assertEquals(0, app.count("Backup concluído"))
    }

    // BKP-01 AC 4: o arquivo escolhido não abre (provedor recusa) → "Não foi possível fazer o backup."
    @Test
    fun refusedFileSaysTheBackupFailed() {
        launch()
        creator.failOpenWith = SecurityException("refused")

        backup()

        rule.onNodeWithText("Não foi possível fazer o backup.").assertIsDisplayed()
        assertEquals(0, app.count("Backup concluído"))
    }
}
