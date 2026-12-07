package dev.thoughtsky.app.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class NoteFileStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var root: File
    private lateinit var trash: File
    private lateinit var store: NoteFileStore

    @Before
    fun setUp() {
        root = File(tmp.root, "Documents/Thoughtsky")
        trash = File(root, ".lixeira")
        store = NoteFileStore(FileStorage(root))
    }

    private fun namesIn(dir: File) = dir.listFiles()!!.map { it.name }.sorted()

    // PASTA-01 AC 3
    @Test
    fun ensureRootCreatesFolderAndTrash() {
        assertFalse(root.exists())
        store.ensureRoot()
        assertTrue(root.isDirectory)
        assertTrue(trash.isDirectory)
    }

    // PASTA-02 AC 5
    @Test
    fun listsOnlyMdFiles() {
        store.ensureRoot()
        File(root, "Nota.md").writeText("Nota")
        File(root, "foto.jpg").writeText("x")
        File(root, "leia.txt").writeText("x")
        File(root, "pasta.md").mkdir()
        File(trash, "Velha.md").writeText("Velha")

        assertEquals(listOf("Nota.md"), store.listNotes().map { it.fileName })
        assertEquals(setOf("Nota.md"), store.noteNames())
    }

    // Edge case: arquivo .md vazio → "Sem título"
    @Test
    fun emptyMdFileIsListedAsUntitled() {
        store.ensureRoot()
        File(root, "vazio.md").writeText("")
        val note = store.listNotes().single()
        assertEquals("", note.text)
        assertEquals("Sem título", note.title)
    }

    @Test
    fun listedNoteCarriesTextAndModificationDate() {
        store.ensureRoot()
        val file = File(root, "Nota.md").apply { writeText("# Nota\ncorpo") }
        file.setLastModified(1_700_000_000_000L)
        val note = store.listNotes().single()
        assertEquals("# Nota\ncorpo", note.text)
        assertEquals(file.lastModified(), note.modifiedAt)
    }

    // Edge case: UTF-8 inválido lido com �
    @Test
    fun invalidUtf8IsReadWithReplacementCharacter() {
        store.ensureRoot()
        File(root, "Ruim.md").writeBytes(byteArrayOf('a'.code.toByte(), 0xFF.toByte(), 'b'.code.toByte()))
        assertEquals("a�b", store.listNotes().single().text)
        assertEquals("a�b", store.read("Ruim.md"))
    }

    @Test
    fun readMissingFileReturnsNull() {
        store.ensureRoot()
        assertNull(store.read("Nada.md"))
    }

    // NOTA-02 AC 8: exatamente o texto, UTF-8, sem metadados; gravação atômica sem .tmp
    @Test
    fun writeStoresExactUtf8TextWithoutLeftoverTmp() {
        store.ensureRoot()
        val text = "# Reunião de sexta\nAção: café ☕ #ideias\n"
        store.write("Reunião de sexta.md", text)

        assertArrayEquals(text.toByteArray(Charsets.UTF_8), File(root, "Reunião de sexta.md").readBytes())
        assertEquals(listOf(".lixeira", "Reunião de sexta.md"), namesIn(root))
    }

    @Test
    fun writeReplacesExistingContent() {
        store.ensureRoot()
        store.write("Nota.md", "primeira versão longa")
        store.write("Nota.md", "curta")
        assertEquals("curta", File(root, "Nota.md").readText())
        assertEquals(listOf(".lixeira", "Nota.md"), namesIn(root))
    }

    // Edge case: arquivo some da pasta enquanto aberto → recriado na próxima gravação
    @Test
    fun writeRecreatesFileDeletedOutside() {
        store.ensureRoot()
        store.write("Nota.md", "v1")
        File(root, "Nota.md").delete()
        store.write("Nota.md", "v2")
        assertEquals("v2", File(root, "Nota.md").readText())
    }

    @Test
    fun renameMovesFileToNewName() {
        store.ensureRoot()
        store.write("Velho.md", "texto")
        store.rename("Velho.md", "Novo.md")
        assertEquals(listOf(".lixeira", "Novo.md"), namesIn(root))
        assertEquals("texto", File(root, "Novo.md").readText())
    }

    @Test
    fun deleteRemovesFile() {
        store.ensureRoot()
        store.write("Nota.md", "x")
        store.delete("Nota.md")
        assertFalse(File(root, "Nota.md").exists())
    }

    // LIX-01 AC 1
    @Test
    fun moveToTrashMovesFileIntoLixeira() {
        store.ensureRoot()
        store.write("Nota.md", "texto")
        assertEquals("Nota.md", store.moveToTrash("Nota.md"))
        assertFalse(File(root, "Nota.md").exists())
        assertEquals("texto", File(trash, "Nota.md").readText())
        assertEquals(listOf("Nota.md"), store.listTrash().map { it.fileName })
        assertEquals(emptyList<String>(), store.listNotes().map { it.fileName })
    }

    @Test
    fun moveToTrashResolvesCollisionInTrash() {
        store.ensureRoot()
        File(trash, "Nota.md").writeText("antiga")
        store.write("Nota.md", "nova")
        assertEquals("Nota 2.md", store.moveToTrash("Nota.md"))
        assertEquals("nova", File(trash, "Nota 2.md").readText())
        assertEquals("antiga", File(trash, "Nota.md").readText())
    }

    // LIX-01 AC 3: desfazer devolve com o mesmo nome
    @Test
    fun restoreAsOriginalNameReturnsFileWithSameName() {
        store.ensureRoot()
        File(trash, "Nota 2.md").writeText("texto")
        assertEquals("Nota.md", store.restore("Nota 2.md", asName = "Nota.md"))
        assertEquals("texto", File(root, "Nota.md").readText())
        assertFalse(File(trash, "Nota 2.md").exists())
    }

    // LIX-02 AC 6
    @Test
    fun restoreUsesNextFreeNumberWhenNameIsTaken() {
        store.ensureRoot()
        store.write("Nota.md", "outra")
        File(trash, "Nota.md").writeText("restaurada")
        assertEquals("Nota 2.md", store.restore("Nota.md"))
        assertEquals("restaurada", File(root, "Nota 2.md").readText())
        assertEquals("outra", File(root, "Nota.md").readText())
        assertEquals(emptyList<String>(), namesIn(trash))
    }

    // LIX-02 AC 7
    @Test
    fun deleteFromTrashRemovesTheFile() {
        store.ensureRoot()
        File(trash, "Nota.md").writeText("x")
        File(trash, "Outra.md").writeText("y")
        store.deleteFromTrash("Nota.md")
        assertEquals(listOf("Outra.md"), namesIn(trash))
    }

    // LIX-02 AC 8: esvaziar exclui só os .md
    @Test
    fun emptyTrashDeletesOnlyMdFiles() {
        store.ensureRoot()
        File(trash, "A.md").writeText("a")
        File(trash, "B.md").writeText("b")
        File(trash, "foto.jpg").writeText("x")
        store.emptyTrash()
        assertEquals(listOf("foto.jpg"), namesIn(trash))
    }

    // Menu-nota INFO-01: "Criada em" usa a data de criação do arquivo
    @Test
    fun createdAtUsesCreationTime() {
        val withCreation = NoteFileStore(FileStorage(root) { 1_700_000_000_000L })
        withCreation.ensureRoot()
        File(root, "Nota.md").apply { writeText("Nota") }.setLastModified(1_800_000_000_000L)
        assertEquals(1_700_000_000_000L, withCreation.createdAt("Nota.md"))
    }

    // Premissa "Datas no painel": sem data de criação, cai para a de modificação
    @Test
    fun createdAtFallsBackToModificationTime() {
        val withoutCreation = NoteFileStore(FileStorage(root) { null })
        withoutCreation.ensureRoot()
        File(root, "Nota.md").apply { writeText("Nota") }.setLastModified(1_800_000_000_000L)
        assertEquals(1_800_000_000_000L, withoutCreation.createdAt("Nota.md"))
    }

    // Arquivo inexistente → null (nota nova ainda sem arquivo)
    @Test
    fun createdAtOfMissingFileIsNull() {
        store.ensureRoot()
        assertNull(store.createdAt("Nada.md"))
        assertNull(NoteFileStore(FileStorage(root) { 1L }).createdAt("Nada.md"))
    }

    // O leitor real devolve a criação informada pelo sistema de arquivos (ou null), nunca 0
    @Test
    fun realCreationTimeReaderReadsFileAttributes() {
        store.ensureRoot()
        val file = File(root, "Nota.md").apply { writeText("Nota") }
        val created = java.nio.file.Files.readAttributes(file.toPath(), java.nio.file.attribute.BasicFileAttributes::class.java)
            .creationTime().toMillis()
        assertEquals(created.takeIf { it > 0 }, fileCreationTime(file))
        assertEquals(created.takeIf { it > 0 } ?: file.lastModified(), store.createdAt("Nota.md"))
        assertNull(fileCreationTime(File(root, "Nada.md")))
    }

    // SORT-01 "Data de criação": a lista lê a criação do arquivo, ou a modificação sem ela
    @Test
    fun listedNotesCarryCreationTimeWithFallback() {
        val created = mapOf("Com.md" to 1_700_000_000_000L)
        val withSome = NoteFileStore(FileStorage(root) { created[it.name] })
        withSome.ensureRoot()
        File(root, "Com.md").apply { writeText("Com") }.setLastModified(1_800_000_000_000L)
        File(root, "Sem.md").apply { writeText("Sem") }.setLastModified(1_900_000_000_000L)
        File(root, ".lixeira/Lixo.md").apply { writeText("Lixo") }.setLastModified(1_600_000_000_000L)
        val notes = withSome.listNotes().associateBy { it.fileName }
        assertEquals(1_700_000_000_000L, notes.getValue("Com.md").createdAt)
        assertEquals(1_800_000_000_000L, notes.getValue("Com.md").modifiedAt)
        assertEquals(1_900_000_000_000L, notes.getValue("Sem.md").createdAt)
        assertEquals(1_600_000_000_000L, withSome.listTrash().single().createdAt)
    }

    // LINK-03 AC 6: reescrever um link não muda a data de modificação
    @Test
    fun writeKeepingTimePreservesTheGivenModificationTime() {
        store.ensureRoot()
        val time = 1_700_000_000_000L
        File(root, "x.md").writeText("velho")
        store.writeKeepingTime("x.md", "[[Novo]] ação", time)

        assertEquals("[[Novo]] ação", store.read("x.md"))
        assertEquals(time, File(root, "x.md").lastModified())
        assertEquals(listOf(".lixeira", "x.md"), namesIn(root))
    }

    @Test
    fun writeKeepingTimeWorksInTheTrash() {
        store.ensureRoot()
        val time = 1_600_000_000_000L
        File(trash, "x.md").writeText("velho")
        store.writeKeepingTime(".lixeira/x.md", "novo", time)

        assertEquals("novo", File(trash, "x.md").readText())
        assertEquals(time, File(trash, "x.md").lastModified())
        assertEquals(time, store.listTrash().single().modifiedAt)
        assertEquals(listOf("x.md"), namesIn(trash))
    }

    @Test
    fun writeKeepingTimeFailureThrows() {
        store.ensureRoot()
        File(root, "x.md").writeText("velho")
        // A folder in the way of the temporary file makes the write fail.
        File(root, "x.md.tmp/bloqueio").mkdirs()

        assertThrows(IOException::class.java) { store.writeKeepingTime("x.md", "novo", 1_000L) }
        assertEquals("velho", store.read("x.md"))
    }
}
