package dev.thouthsky.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class NoteRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var root: File
    private lateinit var store: NoteFileStore

    @Before
    fun setUp() {
        root = File(tmp.root, "Thouthsky")
        store = NoteFileStore(root)
        store.ensureRoot()
    }

    private fun mdNames() = root.listFiles()!!.filter { it.isFile }.map { it.name }.sorted()

    private fun fileText(name: String) = File(root, name).readText()

    // NOTA-02 AC 2: grava em <título>.md
    @Test
    fun newNoteCreatesFileNamedAfterTitle() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val name = repo.save(null, "# Reunião de sexta\nPauta")
        assertEquals("Reunião de sexta.md", name)
        assertEquals(listOf("Reunião de sexta.md"), mdNames())
        assertEquals("# Reunião de sexta\nPauta", fileText("Reunião de sexta.md"))
        assertEquals(listOf("Reunião de sexta.md"), repo.notes.value.map { it.fileName })
    }

    // NOTA-03 AC 4: mudar a primeira linha renomeia na próxima gravação
    @Test
    fun changingTitleRenamesFile() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val first = repo.save(null, "Rascunho\ntexto")
        val second = repo.save(first, "Plano final\ntexto")
        assertEquals("Plano final.md", second)
        assertEquals(listOf("Plano final.md"), mdNames())
        assertEquals("Plano final\ntexto", fileText("Plano final.md"))
    }

    // NOTA-03 AC 5: colisão vira " 2"
    @Test
    fun collisionWithAnotherNoteAddsNumber() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "Nota\nprimeira")
        val name = repo.save(null, "Nota\nsegunda")
        assertEquals("Nota 2.md", name)
        assertEquals("Nota\nprimeira", fileText("Nota.md"))
        assertEquals("Nota\nsegunda", fileText("Nota 2.md"))
    }

    // NOTA-03 AC 6
    @Test
    fun forbiddenCharactersInTitleBecomeDashes() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        assertEquals("a-b-c.md", repo.save(null, "a/b:c\ntexto"))
        assertEquals(listOf("a-b-c.md"), mdNames())
    }

    // Spec-precision gap decided by the orchestrator: title of only dots → "Sem título"
    @Test
    fun titleOfOnlyDotsSavesAsUntitled() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        assertEquals("Sem título.md", repo.save(null, "...\ntexto"))
        assertEquals(listOf("Sem título.md"), mdNames())
    }

    // NOTA-04 AC 7: texto em branco apaga o arquivo atual e retorna null
    @Test
    fun blankTextDeletesCurrentFileAndReturnsNull() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val name = repo.save(null, "Nota\ntexto")
        assertNull(repo.save(name, "  \n "))
        assertEquals(emptyList<String>(), mdNames())
        assertEquals(emptyList<String>(), repo.notes.value.map { it.fileName })
    }

    @Test
    fun blankNewNoteLeavesNoFile() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        assertNull(repo.save(null, ""))
        assertEquals(emptyList<String>(), mdNames())
    }

    // Edge case: várias gravações seguidas → um único arquivo com o conteúdo final
    @Test
    fun concurrentSavesLeaveOneFinalFile() = runBlocking {
        val repo = NoteRepository(store, Dispatchers.IO)
        val name = repo.save(null, "Nota\nv0")
        val contents = (1..20).map { "Nota\nv$it" }
        contents.map { async(Dispatchers.Default) { repo.save(name, it) } }.awaitAll()
            .forEach { assertEquals("Nota.md", it) }
        assertEquals(listOf("Nota.md"), mdNames())
        assertTrue(fileText("Nota.md") in contents)
    }

    // Idempotência: gravação idêntica não reescreve
    @Test
    fun identicalSaveDoesNotTouchFile() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val name = repo.save(null, "Nota\ntexto")!!
        val file = File(root, name)
        file.setLastModified(1_600_000_000_000L)
        val before = file.lastModified()
        assertEquals(name, repo.save(name, "Nota\ntexto"))
        assertEquals(before, file.lastModified())
    }

    // NOTA-05 AC 10: ordenada por data de modificação, mais recente primeiro
    @Test
    fun notesAreSortedByModificationDateDescending() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        File(root, "Antiga.md").apply { writeText("Antiga") }.setLastModified(1_000_000_000_000L)
        File(root, "Nova.md").apply { writeText("Nova") }.setLastModified(1_700_000_000_000L)
        File(root, "Meio.md").apply { writeText("Meio") }.setLastModified(1_500_000_000_000L)
        repo.refresh()
        assertEquals(listOf("Nova.md", "Meio.md", "Antiga.md"), repo.notes.value.map { it.fileName })
    }

    // NOTA-05 AC 12 / PASTA-02 AC 5: refresh relê a pasta (só .md, lixeira à parte)
    @Test
    fun refreshRereadsFolder() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.refresh()
        assertEquals(emptyList<String>(), repo.notes.value.map { it.fileName })
        File(root, "Externa.md").writeText("Vinda do Syncthing")
        File(root, "foto.jpg").writeText("x")
        File(root, ".lixeira/Velha.md").writeText("Velha")
        repo.refresh()
        assertEquals(listOf("Externa.md"), repo.notes.value.map { it.fileName })
        assertEquals("Vinda do Syncthing", repo.notes.value.single().text)
        assertEquals(listOf("Velha.md"), repo.trash.value.map { it.fileName })
    }

    // Edge case: arquivo some enquanto aberto → recriado na próxima gravação
    @Test
    fun saveRecreatesFileDeletedOutside() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val name = repo.save(null, "Nota\nv1")!!
        File(root, name).delete()
        assertEquals("Nota.md", repo.save(name, "Nota\nv2"))
        assertEquals("Nota\nv2", fileText("Nota.md"))
    }

    // PASTA-02 AC 4 (camada de dados): a falha de gravação chega como IOException
    @Test
    fun writeFailurePropagatesIOException() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        root.setWritable(false)
        try {
            repo.save(null, "Nota\ntexto")
            fail("expected IOException")
        } catch (expected: IOException) {
            // ok
        } finally {
            root.setWritable(true)
        }
        assertEquals(emptyList<String>(), mdNames())
    }

    // Lixeira (T9)

    private val trashDir get() = File(root, ".lixeira")

    private fun trashNames() = trashDir.listFiles()!!.map { it.name }.sorted()

    // LIX-01 AC 1 + LIX-02 AC 10: vai para .lixeira e sai de notes
    @Test
    fun trashMovesNoteOutOfNotesIntoTrash() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val name = repo.save(null, "Nota\n#ideias")!!
        repo.save(null, "Outra\ntexto")
        assertEquals("Nota.md", repo.trash(name))
        assertEquals(listOf("Outra.md"), mdNames())
        assertEquals(listOf("Nota.md"), trashNames())
        assertEquals(listOf("Outra.md"), repo.notes.value.map { it.fileName })
        assertEquals(listOf("Nota.md"), repo.trash.value.map { it.fileName })
    }

    // LIX-01 AC 3: desfazer devolve com o mesmo nome
    @Test
    fun undoTrashReturnsNoteWithSameName() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        File(trashDir, "Nota.md").writeText("antiga na lixeira")
        val name = repo.save(null, "Nota\ntexto")!!
        val trashed = repo.trash(name)
        assertEquals("Nota 2.md", trashed)
        assertEquals("Nota.md", repo.undoTrash(trashed, name))
        assertEquals("Nota\ntexto", fileText("Nota.md"))
        assertEquals(listOf("Nota.md"), trashNames())
        assertEquals(listOf("Nota.md"), repo.notes.value.map { it.fileName })
        assertEquals(listOf("Nota.md"), repo.trash.value.map { it.fileName })
    }

    // LIX-02 AC 6
    @Test
    fun restoreMovesNoteBackToFolder() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        File(trashDir, "Velha.md").writeText("Velha\ntexto")
        repo.refresh()
        assertEquals("Velha.md", repo.restore("Velha.md"))
        assertEquals("Velha\ntexto", fileText("Velha.md"))
        assertEquals(listOf("Velha.md"), repo.notes.value.map { it.fileName })
        assertEquals(emptyList<String>(), repo.trash.value)
    }

    @Test
    fun restoreUsesNextFreeNumberWhenNameIsTaken() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "Nota\natual")
        File(trashDir, "Nota.md").writeText("Nota\nrestaurada")
        assertEquals("Nota 2.md", repo.restore("Nota.md"))
        assertEquals("Nota\natual", fileText("Nota.md"))
        assertEquals("Nota\nrestaurada", fileText("Nota 2.md"))
        assertEquals(setOf("Nota.md", "Nota 2.md"), repo.notes.value.map { it.fileName }.toSet())
    }

    // LIX-02 AC 7
    @Test
    fun deleteForeverRemovesFileFromTrash() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        File(trashDir, "A.md").writeText("A")
        File(trashDir, "B.md").writeText("B")
        repo.refresh()
        repo.deleteForever("A.md")
        assertEquals(listOf("B.md"), trashNames())
        assertEquals(listOf("B.md"), repo.trash.value.map { it.fileName })
    }

    // LIX-02 AC 8
    @Test
    fun emptyTrashDeletesAllMdFilesInTrash() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        File(trashDir, "A.md").writeText("A")
        File(trashDir, "B.md").writeText("B")
        File(trashDir, "foto.jpg").writeText("x")
        repo.refresh()
        repo.emptyTrash()
        assertEquals(listOf("foto.jpg"), trashNames())
        assertEquals(emptyList<String>(), repo.trash.value)
    }
}
