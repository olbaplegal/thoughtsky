package dev.thoughtsky.app.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.zip.ZipInputStream

class BackupServiceTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var root: File
    private lateinit var trash: File

    @Before
    fun setUp() {
        root = File(tmp.root, "Thoughtsky")
        trash = File(root, ".lixeira")
        trash.mkdirs()
    }

    private fun put(path: String, bytes: ByteArray) = File(root, path).also { it.parentFile!!.mkdirs(); it.writeBytes(bytes) }

    private fun put(path: String, text: String) = put(path, text.toByteArray(Charsets.UTF_8))

    private fun backup(): Map<String, ByteArray> {
        val out = ByteArrayOutputStream()
        BackupService(FileStorage(root)).writeBackup(out)
        return unzip(out.toByteArray())
    }

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> {
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries[entry.name] = zip.readBytes()
            }
        }
        return entries
    }

    /** Every file under [root]: relative path → bytes and modification time. */
    private fun snapshot(): Map<String, Pair<List<Byte>, Long>> =
        root.walkTopDown().filter { it.isFile }
            .associate { it.relativeTo(root).path to (it.readBytes().toList() to it.lastModified()) }

    // BKP-01 AC 2: todos os .md da pasta, os da .lixeira/ e o .thoughtsky.json, nos mesmos caminhos e com os mesmos bytes
    @Test
    fun zipHasNotesTrashAndMetaWithExactBytes() {
        val invalidUtf8 = byteArrayOf(0x41, 0xC3.toByte(), 0x28, 0x0A)
        put("Reunião.md", "# Reunião\nPauta #trabalho")
        put("Bytes.md", invalidUtf8)
        put(".lixeira/Velha.md", "Velha\ntexto")
        put(".thoughtsky.json", """{"version":1,"pinned":["Reunião.md"],"locked":[]}""")
        // Spec Assumptions (formato): só as notas, a lixeira e o .thoughtsky.json entram
        put("foto.png", byteArrayOf(1, 2, 3))
        put("Reunião.md.tmp", "meio gravado")
        put("sub/Outra.md", "fora da pasta de notas")
        put(".lixeira/anexo.txt", "não é nota")

        val entries = backup()

        assertEquals(
            listOf(".lixeira/Velha.md", ".thoughtsky.json", "Bytes.md", "Reunião.md"),
            entries.keys.sorted(),
        )
        assertArrayEquals("# Reunião\nPauta #trabalho".toByteArray(Charsets.UTF_8), entries["Reunião.md"])
        assertArrayEquals(invalidUtf8, entries["Bytes.md"])
        assertArrayEquals("Velha\ntexto".toByteArray(Charsets.UTF_8), entries[".lixeira/Velha.md"])
        assertArrayEquals(
            """{"version":1,"pinned":["Reunião.md"],"locked":[]}""".toByteArray(Charsets.UTF_8),
            entries[".thoughtsky.json"],
        )
    }

    // BKP-01 edge case: lixeira vazia → só as notas e o .thoughtsky.json (nenhuma entrada .lixeira/)
    @Test
    fun emptyTrashHasNoTrashEntries() {
        put("A.md", "A")
        put(".thoughtsky.json", "{}")

        val entries = backup()

        assertEquals(listOf(".thoughtsky.json", "A.md"), entries.keys.sorted())
        assertFalse(entries.keys.any { it.startsWith(".lixeira") })
    }

    // BKP-01 AC 2: o .thoughtsky.json entra "se existir"
    @Test
    fun noMetaFileMeansNoMetaEntry() {
        put("A.md", "A")
        put(".lixeira/B.md", "B")

        assertEquals(listOf(".lixeira/B.md", "A.md"), backup().keys.sorted())
    }

    // BKP-01 AC 5: o backup não altera nenhum arquivo da pasta (bytes e data de modificação)
    @Test
    fun folderIsUntouched() {
        put("A.md", "A\n#x").setLastModified(1_000_000L)
        put(".lixeira/B.md", "B").setLastModified(2_000_000L)
        put(".thoughtsky.json", "{}").setLastModified(3_000_000L)
        put("foto.png", byteArrayOf(9)).setLastModified(4_000_000L)
        val before = snapshot()

        backup()

        assertEquals(before, snapshot())
    }

    // BKP-01 AC 4: a falha de gravação chega a quem chamou (para mostrar "Não foi possível fazer o backup.")
    @Test
    fun writeFailurePropagatesIOException() {
        put("A.md", "A")
        val broken = object : OutputStream() {
            override fun write(b: Int) = throw IOException("disco cheio")
        }

        assertThrows(IOException::class.java) { BackupService(FileStorage(root)).writeBackup(broken) }
    }

    // ANX-06: anexos no backup
    @Test
    fun zipHasEveryAttachmentByteForByte() {
        val photo = byteArrayOf(0, 1, 2, -1, -2, 127)
        put("A.md", "A")
        put("anexos/foto.jpg", photo)
        put("anexos/meu contrato.pdf", "pdf")
        val entries = backup()
        assertEquals(listOf("A.md", "anexos/foto.jpg", "anexos/meu contrato.pdf"), entries.keys.sorted())
        assertArrayEquals(photo, entries["anexos/foto.jpg"])
    }

    // MOD-04: os modelos de Modelos/ entram no backup (só os .md)
    @Test
    fun zipHasTheTemplates() {
        put("A.md", "A")
        put("Modelos/Reunião.md", "Reunião\n## Pauta")
        put("Modelos/nota.txt", "x")
        val entries = backup()
        assertEquals(listOf("A.md", "Modelos/Reunião.md"), entries.keys.sorted())
        assertEquals("Reunião\n## Pauta", String(entries.getValue("Modelos/Reunião.md"), Charsets.UTF_8))
    }
}
