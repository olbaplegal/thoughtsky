package dev.thoughtsky.app.platform

import dev.thoughtsky.app.domain.ExportFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipFile

/** MULT-03 AC 1: the zip of several notes has one file per note, in the chosen format. */
class ExportZipTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val notes = listOf("Ideia.md" to "# Ideia\n**chefe**", "Compras.md" to "Compras\n- pão")

    private fun export(format: ExportFormat): Map<String, String> {
        val dir = tmp.newFolder()
        val creator = FakeDocumentCreator(dir)
        val result = runBlocking {
            NoteExporter(creator, Dispatchers.Unconfined, FakePdfWriter()).exportZip(notes, format, "n.zip")
        }
        assertEquals(ExportResult.EXPORTED, result)
        assertEquals(listOf("n.zip" to "application/zip"), creator.requests)
        return ZipFile(File(dir, "n.zip")).use { zip ->
            zip.entries().toList().associate { it.name to zip.getInputStream(it).readBytes().toString(Charsets.UTF_8) }
        }
    }

    @Test
    fun zipHasOneFilePerNoteInTheFormat() {
        assertEquals(mapOf("Ideia.md" to "# Ideia\n**chefe**", "Compras.md" to "Compras\n- pão"), export(ExportFormat.MARKDOWN))
        assertEquals(mapOf("Ideia.txt" to "Ideia\nchefe", "Compras.txt" to "Compras\npão"), export(ExportFormat.TEXT))
        assertEquals(
            mapOf("Ideia.pdf" to "%PDF-fake\nIdeia\n---\nchefe", "Compras.pdf" to "%PDF-fake\nCompras\n---\npão"),
            export(ExportFormat.PDF),
        )
    }
}
