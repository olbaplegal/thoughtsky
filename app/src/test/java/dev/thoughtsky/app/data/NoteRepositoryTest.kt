package dev.thoughtsky.app.data

import dev.thoughtsky.app.data.marks
import dev.thoughtsky.app.data.marksText
import dev.thoughtsky.app.domain.NoteMeta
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
        root = File(tmp.root, "Thoughtsky")
        store = NoteFileStore(FileStorage(root))
        store.ensureRoot()
    }

    private fun mdNames() = root.listFiles()!!.filter { it.isFile && it.name.endsWith(".md") }.map { it.name }.sorted()

    private fun fileText(name: String) = File(root, name).readText()

    // Abertura: a tela de abertura espera a primeira leitura da pasta
    @Test
    fun loadedTurnsTrueAfterFirstRead() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        assertEquals(false, repo.loaded.value)
        repo.refresh()
        assertTrue(repo.loaded.value)
    }

    // AD-010: a primeira leitura guarda a data de criação que o armazenamento informa (ou a de modificação)
    @Test
    fun firstReadRecordsCreationTimes() = runTest {
        File(root, "A.md").apply { writeText("A") }.setLastModified(2_000_000L)
        File(root, "B.md").apply { writeText("B") }.setLastModified(3_000_000L)
        val repo = NoteRepository(NoteFileStore(FileStorage(root) { if (it.name == "A.md") 1_000_000L else null }), StandardTestDispatcher(testScheduler))
        repo.refresh()
        assertEquals(mapOf("A.md" to 1_000_000L, "B.md" to 3_000_000L), MetaStore(FileStorage(root)).read().created)
        assertEquals(mapOf("A.md" to 1_000_000L, "B.md" to 3_000_000L), repo.notes.value.associate { it.fileName to it.createdAt })
    }

    // AD-010: a data guardada vale mais que a do arquivo e segue a nota renomeada
    @Test
    fun storedCreationTimeWinsAndFollowsRename() = runTest {
        File(root, "Velho.md").writeText("Velho")
        MetaStore(FileStorage(root)).write(NoteMeta(created = mapOf("Velho.md" to 42L)))
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.refresh()
        assertEquals(42L, repo.createdAt("Velho.md"))

        val renamed = repo.save("Velho.md", "Novo\ntexto")
        assertEquals("Novo.md", renamed)
        assertEquals(42L, repo.notes.value.single().createdAt)
        assertEquals(mapOf("Novo.md" to 42L), MetaStore(FileStorage(root)).read().created)
    }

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

    // Metadados (editor-categorias T3)

    private val metaFile get() = File(root, ".thoughtsky.json")

    private fun metaJson() = metaFile.marksText()

    // Fixar AC 2 + META-01: fixar grava em .thoughtsky.json e aparece em meta
    @Test
    fun setPinnedWritesMetaFile() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "Nota\ntexto")
        repo.setPinned("Nota.md", true)
        assertEquals("""{"version":1,"pinned":["Nota.md"],"locked":[]}""", metaJson())
        assertEquals(NoteMeta(pinned = setOf("Nota.md")), repo.meta.value.marks())
    }

    // Fixar AC 4: desafixar remove de .thoughtsky.json
    @Test
    fun unpinRemovesFromMetaFile() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "Nota\ntexto")
        repo.setPinned("Nota.md", true)
        repo.setPinned("Nota.md", false)
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaJson())
        assertEquals(NoteMeta(), repo.meta.value.marks())
    }

    // Bloquear AC 2, 7, 9: bloquear e desbloquear gravam no JSON e não mudam o .md
    @Test
    fun setLockedWritesMetaFileAndLeavesMdUntouched() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "Segredo\ntexto")
        val md = File(root, "Segredo.md")
        md.setLastModified(1_000_000L)
        val bytesBefore = md.readBytes()

        repo.setLocked("Segredo.md", true)
        assertEquals("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""", metaJson())
        assertEquals(NoteMeta(locked = setOf("Segredo.md")), repo.meta.value.marks())
        assertTrue(bytesBefore.contentEquals(md.readBytes()))
        assertEquals(1_000_000L, md.lastModified())

        repo.setLocked("Segredo.md", false)
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaJson())
        assertTrue(bytesBefore.contentEquals(md.readBytes()))
        assertEquals(1_000_000L, md.lastModified())
    }

    // Fixar AC 5: renomear pelo título mantém fixada (e bloqueada) sob o novo nome
    @Test
    fun renamingByTitleKeepsMarksUnderNewName() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val first = repo.save(null, "Rascunho\ntexto")!!
        repo.setPinned(first, true)
        repo.setLocked(first, true)
        assertEquals("Plano.md", repo.save(first, "Plano\ntexto"))
        assertEquals("""{"version":1,"pinned":["Plano.md"],"locked":["Plano.md"]}""", metaJson())
        assertEquals(NoteMeta(pinned = setOf("Plano.md"), locked = setOf("Plano.md")), repo.meta.value.marks())
    }

    // Edge case: fixada vai para a lixeira e é restaurada → continua fixada (com colisão " 2")
    @Test
    fun trashAndRestoreWithCollisionKeepsPinned() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "Nota\nfixada")
        repo.setPinned("Nota.md", true)

        assertEquals("Nota.md", repo.trash("Nota.md"))
        assertEquals("""{"version":1,"pinned":[".lixeira/Nota.md"],"locked":[]}""", metaJson())
        assertEquals(NoteMeta(pinned = setOf(".lixeira/Nota.md")), repo.meta.value.marks())

        repo.save(null, "Nota\noutra")
        assertEquals("Nota 2.md", repo.restore("Nota.md"))
        assertEquals("""{"version":1,"pinned":["Nota 2.md"],"locked":[]}""", metaJson())
        assertEquals(NoteMeta(pinned = setOf("Nota 2.md")), repo.meta.value.marks())
        assertEquals("Nota\nfixada", fileText("Nota 2.md"))
    }

    // Edge case lixeira: na lixeira com colisão (" 2") e desfazer volta ao nome original, ainda fixada
    @Test
    fun trashWithCollisionAndUndoKeepsPinned() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        File(trashDir, "Nota.md").writeText("antiga na lixeira")
        repo.save(null, "Nota\ntexto")
        repo.setPinned("Nota.md", true)

        val trashed = repo.trash("Nota.md")
        assertEquals("Nota 2.md", trashed)
        assertEquals("""{"version":1,"pinned":[".lixeira/Nota 2.md"],"locked":[]}""", metaJson())

        assertEquals("Nota.md", repo.undoTrash(trashed, "Nota.md"))
        assertEquals("""{"version":1,"pinned":["Nota.md"],"locked":[]}""", metaJson())
        assertEquals(NoteMeta(pinned = setOf("Nota.md")), repo.meta.value.marks())
    }

    // Edge case: apagar para sempre remove o registro
    @Test
    fun deleteForeverRemovesMetaRecord() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "A\ntexto")
        repo.save(null, "B\ntexto")
        repo.setPinned("A.md", true)
        repo.setLocked("A.md", true)
        repo.setPinned("B.md", true)
        repo.trash("A.md")
        repo.deleteForever("A.md")
        assertEquals("""{"version":1,"pinned":["B.md"],"locked":[]}""", metaJson())
        assertEquals(NoteMeta(pinned = setOf("B.md")), repo.meta.value.marks())
    }

    // Edge case: nota apagada por ficar sem texto ao sair do editor → registro sai do .thoughtsky.json
    @Test
    fun blankSaveRemovesMetaRecord() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "A\ntexto")
        repo.save(null, "B\ntexto")
        repo.setPinned("A.md", true)
        repo.setLocked("A.md", true)
        repo.setPinned("B.md", true)

        assertNull(repo.save("A.md", "  \n"))
        assertEquals("""{"version":1,"pinned":["B.md"],"locked":[]}""", metaJson())
        assertEquals(NoteMeta(pinned = setOf("B.md")), repo.meta.value.marks())

        // a later note with the same name starts neither pinned nor locked
        assertEquals("A.md", repo.save(null, "A\nnova"))
        assertEquals("""{"version":1,"pinned":["B.md"],"locked":[]}""", metaJson())
        assertEquals(NoteMeta(pinned = setOf("B.md")), repo.meta.value.marks())
    }

    // Edge case: esvaziar a lixeira remove os registros das notas da lixeira
    @Test
    fun emptyTrashRemovesTrashMetaRecords() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "A\ntexto")
        repo.save(null, "B\ntexto")
        repo.save(null, "Viva\ntexto")
        repo.setPinned("A.md", true)
        repo.setLocked("B.md", true)
        repo.setPinned("Viva.md", true)
        repo.trash("A.md")
        repo.trash("B.md")
        repo.emptyTrash()
        assertEquals("""{"version":1,"pinned":["Viva.md"],"locked":[]}""", metaJson())
        assertEquals(NoteMeta(pinned = setOf("Viva.md")), repo.meta.value.marks())
    }

    // Edge case: registro de nota que não existe é ignorado (mas mantido no arquivo, conforme o design)
    @Test
    fun recordOfMissingNoteIsIgnoredButKeptInFile() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        File(root, "Real.md").writeText("Real")
        metaFile.writeText("""{"version":1,"pinned":["Fantasma.md","Real.md"],"locked":[".lixeira/Sumiu.md"]}""")
        repo.refresh()
        assertEquals(NoteMeta(pinned = setOf("Real.md")), repo.meta.value.marks())

        repo.setLocked("Real.md", true)
        assertEquals(
            """{"version":1,"pinned":["Fantasma.md","Real.md"],"locked":[".lixeira/Sumiu.md","Real.md"]}""",
            metaJson(),
        )
        assertEquals(NoteMeta(pinned = setOf("Real.md"), locked = setOf("Real.md")), repo.meta.value.marks())
    }

    // Fixar AC 6 + assumption: JSON inválido → nada fixado, sem erro; reescrito na próxima mudança
    @Test
    fun invalidMetaFileMeansNothingPinnedAndIsRewrittenOnNextChange() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        File(root, "Nota.md").writeText("Nota")
        metaFile.writeText("{quebrado")
        repo.refresh()
        assertEquals(NoteMeta(), repo.meta.value.marks())
        assertEquals(listOf("Nota.md"), repo.notes.value.map { it.fileName })

        repo.setPinned("Nota.md", true)
        assertEquals("""{"version":1,"pinned":["Nota.md"],"locked":[]}""", metaJson())
    }

    // Design: refresh relê o meta (mudança vinda de fora, ex.: Syncthing)
    @Test
    fun refreshRereadsMetaFile() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        File(root, "Nota.md").writeText("Nota")
        repo.refresh()
        assertEquals(NoteMeta(), repo.meta.value.marks())
        metaFile.writeText("""{"version":1,"pinned":["Nota.md"],"locked":["Nota.md"]}""")
        repo.refresh()
        assertEquals(NoteMeta(pinned = setOf("Nota.md"), locked = setOf("Nota.md")), repo.meta.value.marks())
    }

    // Design (Error Handling): falha ao gravar o .thoughtsky.json propaga IOException
    @Test
    fun metaWriteFailurePropagatesIOException() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "Nota\ntexto")
        root.setWritable(false)
        try {
            repo.setPinned("Nota.md", true)
            fail("expected IOException")
        } catch (expected: IOException) {
            // ok
        } finally {
            root.setWritable(true)
        }
        assertTrue(metaFile.hasNoMarks())
        assertEquals(NoteMeta(), repo.meta.value.marks())
    }

    // GER-02 AC 5: sair de uma nota nova que só tem "# " não deixa arquivo
    @Test
    fun newNoteWithOnlyTheTitleMarkerLeavesNoFile() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        assertNull(repo.save(null, "# "))
        assertNull(repo.save(null, "  #  "))
        assertEquals(emptyList<String>(), mdNames())
    }

    // GER-02 AC 5: apagar o texto até sobrar "# " apaga o arquivo da nota
    @Test
    fun noteEditedDownToTheTitleMarkerIsDeleted() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val name = repo.save(null, "# Ideia")
        assertNull(repo.save(name, "#"))
        assertEquals(emptyList<String>(), mdNames())
        assertEquals(emptyList<String>(), repo.notes.value.map { it.fileName })
    }

    // "# a" e "#tag" são conteúdo: ficam gravados
    @Test
    fun titleWithTextOrATagIsKept() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        assertEquals("a.md", repo.save(null, "# a"))
        assertEquals("tag.md", repo.save(null, "#tag"))
        assertEquals(listOf("a.md", "tag.md"), mdNames())
        assertEquals("#tag", fileText("tag.md"))
    }

    // Menu-nota (T1): marca de arquivada

    // ARQ-01 AC 1, 6, 7: arquivar grava "archived", desarquivar remove; o .md não muda
    @Test
    fun setArchivedWritesMetaFileAndLeavesMdUntouched() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "Velha\ntexto")
        val md = File(root, "Velha.md")
        md.setLastModified(1_000_000L)
        val bytesBefore = md.readBytes()

        repo.setArchived("Velha.md", true)
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":["Velha.md"]}""", metaJson())
        assertEquals(NoteMeta(archived = setOf("Velha.md")), repo.meta.value.marks())
        assertTrue(bytesBefore.contentEquals(md.readBytes()))
        assertEquals(1_000_000L, md.lastModified())

        repo.setArchived("Velha.md", false)
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaJson())
        assertEquals(NoteMeta(), repo.meta.value.marks())
        assertTrue(bytesBefore.contentEquals(md.readBytes()))
        assertEquals(1_000_000L, md.lastModified())
    }

    // ARQ-01 AC 8: renomear pelo título mantém arquivada sob o novo nome
    @Test
    fun renamingByTitleKeepsArchivedUnderNewName() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        val first = repo.save(null, "Rascunho\ntexto")!!
        repo.setArchived(first, true)
        assertEquals("Plano.md", repo.save(first, "Plano\ntexto"))
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":["Plano.md"]}""", metaJson())
        assertEquals(NoteMeta(archived = setOf("Plano.md")), repo.meta.value.marks())
    }

    // ARQ-01 AC 8: lixeira e restaurar (com colisão " 2") levam a marca de arquivada
    @Test
    fun trashAndRestoreWithCollisionKeepsArchived() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "Nota\narquivada")
        repo.setArchived("Nota.md", true)

        assertEquals("Nota.md", repo.trash("Nota.md"))
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":[".lixeira/Nota.md"]}""", metaJson())
        assertEquals(NoteMeta(archived = setOf(".lixeira/Nota.md")), repo.meta.value.marks())

        repo.save(null, "Nota\noutra")
        assertEquals("Nota 2.md", repo.restore("Nota.md"))
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":["Nota 2.md"]}""", metaJson())
        assertEquals(NoteMeta(archived = setOf("Nota 2.md")), repo.meta.value.marks())
    }

    // ARQ-01 AC 8: desfazer a lixeira (com colisão na lixeira) volta arquivada ao nome original
    @Test
    fun trashWithCollisionAndUndoKeepsArchived() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        File(trashDir, "Nota.md").writeText("antiga na lixeira")
        repo.save(null, "Nota\ntexto")
        repo.setArchived("Nota.md", true)

        val trashed = repo.trash("Nota.md")
        assertEquals("Nota 2.md", trashed)
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":[".lixeira/Nota 2.md"]}""", metaJson())

        assertEquals("Nota.md", repo.undoTrash(trashed, "Nota.md"))
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":["Nota.md"]}""", metaJson())
        assertEquals(NoteMeta(archived = setOf("Nota.md")), repo.meta.value.marks())
    }

    // ARQ-01 AC 8: apagar para sempre e esvaziar a lixeira removem a marca de arquivada
    @Test
    fun deleteForeverAndEmptyTrashRemoveArchived() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "A\ntexto")
        repo.save(null, "B\ntexto")
        repo.save(null, "Viva\ntexto")
        repo.setArchived("A.md", true)
        repo.setArchived("B.md", true)
        repo.setArchived("Viva.md", true)

        repo.trash("A.md")
        repo.deleteForever("A.md")
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":["B.md","Viva.md"]}""", metaJson())

        repo.trash("B.md")
        repo.emptyTrash()
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":["Viva.md"]}""", metaJson())
        assertEquals(NoteMeta(archived = setOf("Viva.md")), repo.meta.value.marks())
    }

    // ARQ-01 AC 8: nota arquivada apagada por ficar sem texto perde o registro
    @Test
    fun blankSaveRemovesArchivedRecord() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        repo.save(null, "A\ntexto")
        repo.setArchived("A.md", true)
        assertNull(repo.save("A.md", "  \n"))
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaJson())
        assertEquals(NoteMeta(), repo.meta.value.marks())
    }

    // AD-004: registro de arquivada de nota que não existe fica fora de meta
    @Test
    fun archivedRecordOfMissingNoteIsIgnored() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        File(root, "Real.md").writeText("Real")
        metaFile.writeText("""{"version":1,"pinned":[],"locked":[],"archived":["Fantasma.md","Real.md"]}""")
        repo.refresh()
        assertEquals(NoteMeta(archived = setOf("Real.md")), repo.meta.value.marks())
    }

    // ANX-06: anexos órfãos
    private fun attachment(name: String) = File(root, "anexos").apply { mkdirs() }.resolve(name).apply { writeText("x") }

    private fun attachmentNames() = File(root, "anexos").listFiles()!!.map { it.name }.sorted()

    private fun repo(scope: kotlinx.coroutines.test.TestScope) = NoteRepository(store, StandardTestDispatcher(scope.testScheduler))

    @Test
    fun trashingAndRestoringKeepAttachments() = runTest {
        val repo = repo(this)
        attachment("a.jpg")
        val name = repo.save(null, "N\n![](anexos/a.jpg)")!!
        val trashed = repo.trash(name)
        assertEquals(listOf("a.jpg"), attachmentNames())
        repo.restore(trashed)
        assertEquals(listOf("a.jpg"), attachmentNames())
    }

    @Test
    fun deleteForeverRemovesAttachmentOnlyThatNoteCited() = runTest {
        val repo = repo(this)
        attachment("a.jpg")
        File(trashDir, "A.md").apply { parentFile.mkdirs() }.writeText("A\n![](anexos/a.jpg)")
        repo.refresh()
        repo.deleteForever("A.md")
        assertEquals(emptyList<String>(), attachmentNames())
    }

    @Test
    fun deleteForeverKeepsAttachmentCitedByAFolderNote() = runTest {
        val repo = repo(this)
        attachment("a.jpg")
        File(root, "Viva.md").writeText("Viva\n[a.jpg](anexos/a.jpg)")
        File(trashDir, "A.md").apply { parentFile.mkdirs() }.writeText("A\n![](anexos/a.jpg)")
        repo.refresh()
        repo.deleteForever("A.md")
        assertEquals(listOf("a.jpg"), attachmentNames())
    }

    @Test
    fun deleteForeverKeepsAttachmentCitedByAnotherTrashedNote() = runTest {
        val repo = repo(this)
        attachment("a.jpg")
        File(trashDir, "A.md").apply { parentFile.mkdirs() }.writeText("A\n![](anexos/a.jpg)")
        File(trashDir, "B.md").writeText("B\n![](anexos/a.jpg)")
        repo.refresh()
        repo.deleteForever("A.md")
        assertEquals(listOf("a.jpg"), attachmentNames())
        repo.deleteForever("B.md")
        assertEquals(emptyList<String>(), attachmentNames())
    }

    @Test
    fun emptyTrashRemovesOrphansOfBothNotesAndKeepsTheCitedOnes() = runTest {
        val repo = repo(this)
        attachment("a.jpg")
        attachment("b.pdf")
        attachment("c.png")
        File(root, "Viva.md").writeText("Viva\n![](anexos/c.png)")
        File(trashDir, "A.md").apply { parentFile.mkdirs() }.writeText("A\n![](anexos/a.jpg)\n![](anexos/c.png)")
        File(trashDir, "B.md").writeText("B\n[b.pdf](anexos/b.pdf)")
        repo.refresh()
        repo.emptyTrash()
        assertEquals(listOf("c.png"), attachmentNames())
    }

    @Test
    fun neverCitedAttachmentIsNotDeleted() = runTest {
        val repo = repo(this)
        attachment("solta.jpg")
        attachment("a.jpg")
        File(trashDir, "A.md").apply { parentFile.mkdirs() }.writeText("A\n![](anexos/a.jpg)")
        repo.refresh()
        repo.deleteForever("A.md")
        assertEquals(listOf("solta.jpg"), attachmentNames())
        File(trashDir, "B.md").writeText("B")
        repo.refresh()
        repo.emptyTrash()
        assertEquals(listOf("solta.jpg"), attachmentNames())
    }

    // LINK-03: renomear uma nota atualiza os links das outras

    private fun put(path: String, text: String, time: Long): File =
        File(root, path).apply { writeText(text); setLastModified(time) }

    private fun timeOf(path: String) = File(root, path).lastModified()

    @Test
    fun renameRetargetsLinksAndKeepsTheirPlaceInTheList() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("A.md", "A\nVeja [[B]] e [[B|o bê]]", 1_000_000L)
        put("B.md", "B\ncorpo", 2_000_000L)
        put("Z.md", "Z\nnada", 3_000_000L)
        repo.refresh()

        assertEquals("C.md", repo.save("B.md", "C\ncorpo"))

        assertEquals("A\nVeja [[C]] e [[C|o bê]]", fileText("A.md"))
        assertEquals(1_000_000L, timeOf("A.md"))
        assertEquals("A\nVeja [[C]] e [[C|o bê]]", repo.notes.value.single { it.fileName == "A.md" }.text)
        assertEquals(listOf("C.md", "Z.md", "A.md"), repo.notes.value.map { it.fileName })
    }

    @Test
    fun renameRetargetsLockedArchivedAndTrashedNotes() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("B.md", "B", 5_000_000L)
        put("Trancada.md", "Trancada\n[[B]]", 1_000_000L)
        put("Arquivada.md", "Arquivada\n[[B]]", 2_000_000L)
        put(".lixeira/Apagada.md", "Apagada\n[[b|x]]", 3_000_000L)
        repo.refresh()
        repo.setLocked("Trancada.md", true)
        repo.setArchived("Arquivada.md", true)

        repo.save("B.md", "Novo")

        assertEquals("Trancada\n[[Novo]]", fileText("Trancada.md"))
        assertEquals("Arquivada\n[[Novo]]", fileText("Arquivada.md"))
        assertEquals("Apagada\n[[Novo|x]]", fileText(".lixeira/Apagada.md"))
        assertEquals(1_000_000L, timeOf("Trancada.md"))
        assertEquals(2_000_000L, timeOf("Arquivada.md"))
        assertEquals(3_000_000L, timeOf(".lixeira/Apagada.md"))
        assertEquals("Apagada\n[[Novo|x]]", repo.trash.value.single().text)
        assertTrue(repo.meta.value.isLocked("Trancada.md"))
    }

    @Test
    fun renameWithoutLinksWritesNoOtherNote() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("A.md", "A\n[[Outro]] e [[B 2]]", 1_000_000L)
        put(".lixeira/L.md", "L\nsem links", 2_000_000L)
        put("B.md", "B", 3_000_000L)
        repo.refresh()

        repo.save("B.md", "C")

        assertEquals("A\n[[Outro]] e [[B 2]]", fileText("A.md"))
        assertEquals(1_000_000L, timeOf("A.md"))
        assertEquals("L\nsem links", fileText(".lixeira/L.md"))
        assertEquals(2_000_000L, timeOf(".lixeira/L.md"))
    }

    @Test
    fun failingToRewriteOneNoteDoesNotStopTheOthers() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("A.md", "A\n[[B]]", 1_000_000L)
        put("D.md", "D\n[[B]]", 2_000_000L)
        put("B.md", "B", 3_000_000L)
        // A folder in the way of A's temporary file makes A's write fail.
        File(root, "A.md.tmp/bloqueio").mkdirs()
        repo.refresh()

        assertEquals("C.md", repo.save("B.md", "C"))

        assertEquals("C", fileText("C.md"))
        assertTrue("B.md" !in mdNames())
        assertEquals("A\n[[B]]", fileText("A.md"))
        assertEquals("D\n[[C]]", fileText("D.md"))
    }

    @Test
    fun repeatSuffixNameDoesNotTouchLinksToTheOtherNote() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("Plano.md", "Plano", 1_000_000L)
        put("X.md", "X\n[[Plano]] e [[B]]", 2_000_000L)
        put("B.md", "B", 3_000_000L)
        repo.refresh()

        assertEquals("Plano 2.md", repo.save("B.md", "Plano"))

        assertEquals("X\n[[Plano]] e [[Plano 2]]", fileText("X.md"))
    }

    @Test
    fun savingWithoutRenameRewritesNoOne() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("A.md", "A\n[[B]]", 1_000_000L)
        put("B.md", "B\nvelho", 2_000_000L)
        repo.refresh()

        assertEquals("B.md", repo.save("B.md", "B\nnovo"))

        assertEquals("A\n[[B]]", fileText("A.md"))
        assertEquals(1_000_000L, timeOf("A.md"))
    }

    // LINK-03 AC 4: a nota renomeada que cita a si mesma
    @Test
    fun renameRetargetsTheNotesOwnLinks() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("B.md", "B\nveja [[B]]", 1_000_000L)
        repo.refresh()

        assertEquals("C.md", repo.save("B.md", "C\nveja [[B]] e [[B|eu]]"))

        assertEquals("C\nveja [[C]] e [[C|eu]]", fileText("C.md"))
        assertEquals("C\nveja [[C]] e [[C|eu]]", repo.notes.value.single().text)
    }

    @Test
    fun renameWithoutSelfLinkWritesTheTextAsItIs() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("B.md", "B", 1_000_000L)
        repo.refresh()

        repo.save("B.md", "C\n[[Outro]] e [[B 2]]")

        assertEquals("C\n[[Outro]] e [[B 2]]", fileText("C.md"))
    }

    @Test
    fun newNoteRewritesNothing() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("A.md", "A\n[[Rascunho]]", 1_000_000L)
        repo.refresh()

        assertEquals("Rascunho.md", repo.save(null, "Rascunho\n[[Rascunho]] [[A]]"))

        assertEquals("Rascunho\n[[Rascunho]] [[A]]", fileText("Rascunho.md"))
        assertEquals("A\n[[Rascunho]]", fileText("A.md"))
        assertEquals(1_000_000L, timeOf("A.md"))
    }

    @Test
    fun nameWithBracketsLeavesTheLinksAlone() = runTest {
        val repo = NoteRepository(store, StandardTestDispatcher(testScheduler))
        put("A.md", "A\n[[B]]", 1_000_000L)
        put("B.md", "B\n[[B]]", 2_000_000L)
        repo.refresh()

        assertEquals("C [[x]].md", repo.save("B.md", "C [[x]]\n[[B]]"))

        assertEquals("A\n[[B]]", fileText("A.md"))
        assertEquals("C [[x]]\n[[B]]", fileText("C [[x]].md"))
    }
}
