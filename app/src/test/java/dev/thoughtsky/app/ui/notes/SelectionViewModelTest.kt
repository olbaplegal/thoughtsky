package dev.thoughtsky.app.ui.notes

import dev.thoughtsky.app.data.FileStorage
import dev.thoughtsky.app.data.marksText
import dev.thoughtsky.app.data.NoteFileStore
import dev.thoughtsky.app.data.NoteRepository
import dev.thoughtsky.app.domain.ListSelection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** SEL-01, SEL-02, SEL-03, SEL-05: the selection mode and the actions on every marked note. */
@OptIn(ExperimentalCoroutinesApi::class)
class SelectionViewModelTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var dispatcher: TestDispatcher
    private lateinit var root: File
    private lateinit var repository: NoteRepository
    private val metaFile get() = File(root, ".thoughtsky.json")
    private val trashDir get() = File(root, ".lixeira")

    @Before
    fun setUp() {
        dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
        root = File(tmp.root, "Thoughtsky")
        val store = NoteFileStore(FileStorage(root)).apply { ensureRoot() }
        repository = NoteRepository(store, dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun note(name: String, text: String, modified: Long) =
        File(root, name).apply { writeText(text) }.setLastModified(modified)

    private suspend fun viewModel(meta: String? = null): NotesViewModel {
        note("App.md", "App\n#ideias/app", 4_000_000L)
        note("Ideia.md", "Ideia\n#Ideias", 3_000_000L)
        note("Livro.md", "Livro\n#leituras", 2_000_000L)
        note("Solta.md", "Solta\nsem tag nenhuma", 1_000_000L)
        if (meta != null) metaFile.writeText(meta)
        repository.refresh()
        return NotesViewModel(repository)
    }

    private fun NotesViewModel.selected() = state.value.selected.toList()
    private fun NotesViewModel.names() = state.value.notes.map { it.fileName }

    // SEL-01 AC 1: o toque longo entra no modo com a nota selecionada
    @Test
    fun startSelectionMarksTheNote() = runTest {
        val vm = viewModel()
        assertFalse(vm.state.value.selecting)
        vm.startSelection("Ideia.md")
        assertTrue(vm.state.value.selecting)
        assertEquals(listOf("Ideia.md"), vm.selected())
    }

    // SEL-01 AC 4 + AC 6: tocar alterna; desmarcar a última sai do modo
    @Test
    fun toggleMarksAndUnmarksAndTheLastOneEndsTheMode() = runTest {
        val vm = viewModel()
        vm.startSelection("Ideia.md")
        vm.toggleSelected("Livro.md")
        vm.toggleSelected("Solta.md")
        assertEquals(listOf("Ideia.md", "Livro.md", "Solta.md"), vm.selected())
        vm.toggleSelected("Livro.md")
        assertEquals(listOf("Ideia.md", "Solta.md"), vm.selected())
        vm.toggleSelected("Ideia.md")
        vm.toggleSelected("Solta.md")
        assertEquals(emptyList<String>(), vm.selected())
        assertFalse(vm.state.value.selecting)
    }

    // SEL-01 AC 6: sair da seleção desmarca tudo; entrar de novo começa só com a nova nota
    @Test
    fun clearSelectionLeavesNothingMarked() = runTest {
        val vm = viewModel()
        vm.startSelection("Ideia.md")
        vm.toggleSelected("Livro.md")
        vm.clearSelection()
        assertFalse(vm.state.value.selecting)
        assertEquals(emptyList<String>(), vm.selected())
        vm.startSelection("App.md")
        assertEquals(listOf("App.md"), vm.selected())
    }

    // SEL-01 AC 7: trocar de lista sai do modo
    @Test
    fun changingTheListEndsTheMode() = runTest {
        val vm = viewModel()
        vm.startSelection("Ideia.md")
        vm.select(ListSelection.Tag("ideias"))
        assertFalse(vm.state.value.selecting)
        // The note is in the new list too: it stays unmarked.
        assertTrue("Ideia.md" in vm.names())
        assertEquals(emptyList<String>(), vm.selected())
    }

    // Edge case: a nota que some da lista sai da seleção; se não sobrar nenhuma, o modo acaba
    @Test
    fun noteThatLeavesTheListLeavesTheSelection() = runTest {
        val vm = viewModel()
        vm.startSelection("Ideia.md")
        vm.toggleSelected("Livro.md")
        File(root, "Livro.md").delete()
        vm.refresh()
        advanceUntilIdle()
        assertEquals(listOf("Ideia.md"), vm.selected())

        // Back under the same name (e.g. Syncthing): it does not come back marked.
        note("Livro.md", "Livro\nde volta", 2_000_000L)
        vm.refresh()
        advanceUntilIdle()
        assertTrue("Livro.md" in vm.names())
        assertEquals(listOf("Ideia.md"), vm.selected())

        File(root, "Ideia.md").delete()
        vm.refresh()
        advanceUntilIdle()
        assertFalse(vm.state.value.selecting)
    }

    // SEL-02 AC 1 + edge case misto: "Fixar" com fixadas e não fixadas fixa todas e sai do modo
    @Test
    fun pinWithMixedSelectionPinsAll() = runTest {
        val vm = viewModel("""{"version":1,"pinned":["Livro.md"],"locked":[]}""")
        vm.startSelection("Livro.md")
        vm.toggleSelected("Solta.md")
        assertFalse(vm.state.value.allSelectedPinned)
        vm.pinSelected()
        advanceUntilIdle()
        assertEquals(setOf("Livro.md", "Solta.md"), vm.state.value.meta.pinned)
        assertEquals("""{"version":1,"pinned":["Livro.md","Solta.md"],"locked":[]}""", metaFile.marksText())
        assertFalse(vm.state.value.selecting)
    }

    // SEL-02 AC 2: todas fixadas → "Desafixar" desafixa todas e sai do modo
    @Test
    fun unpinWhenAllArePinned() = runTest {
        val vm = viewModel("""{"version":1,"pinned":["Livro.md","Solta.md","App.md"],"locked":[]}""")
        vm.startSelection("Livro.md")
        vm.toggleSelected("Solta.md")
        assertTrue(vm.state.value.allSelectedPinned)
        vm.pinSelected()
        advanceUntilIdle()
        assertEquals(setOf("App.md"), vm.state.value.meta.pinned)
        assertEquals("""{"version":1,"pinned":["App.md"],"locked":[]}""", metaFile.marksText())
        assertFalse(vm.state.value.selecting)
    }

    // SEL-02 AC 3: lixeira manda todas e sai do modo
    @Test
    fun trashSelectedMovesEveryMarkedNote() = runTest {
        val vm = viewModel()
        vm.startSelection("Ideia.md")
        vm.toggleSelected("Livro.md")
        vm.trashSelected()
        advanceUntilIdle()
        assertEquals(listOf("App.md", "Solta.md"), vm.names())
        assertFalse(File(root, "Ideia.md").exists())
        assertFalse(File(root, "Livro.md").exists())
        assertEquals("Ideia\n#Ideias", File(trashDir, "Ideia.md").readText())
        assertEquals("Livro\n#leituras", File(trashDir, "Livro.md").readText())
        assertFalse(vm.state.value.selecting)
    }

    // SEL-02 AC 4: desfazer devolve todas com o mesmo nome e as marcas
    @Test
    fun undoTrashBringsEveryNoteBack() = runTest {
        val vm = viewModel("""{"version":1,"pinned":["Livro.md"],"locked":["Ideia.md"]}""")
        vm.startSelection("Ideia.md")
        vm.toggleSelected("Livro.md")
        vm.trashSelected()
        advanceUntilIdle()
        vm.undoTrash()
        advanceUntilIdle()
        assertEquals("Ideia\n#Ideias", File(root, "Ideia.md").readText())
        assertEquals("Livro\n#leituras", File(root, "Livro.md").readText())
        assertEquals(emptyList<String>(), trashDir.list()!!.toList())
        assertEquals(listOf("Livro.md", "App.md", "Ideia.md", "Solta.md"), vm.names())
        assertEquals("""{"version":1,"pinned":["Livro.md"],"locked":["Ideia.md"]}""", metaFile.marksText())
    }

    // SEL-03 AC 3: arquivar todas, sair do modo; desfazer desarquiva todas
    @Test
    fun archiveSelectedAndUndo() = runTest {
        val vm = viewModel()
        vm.startSelection("Ideia.md")
        vm.toggleSelected("Livro.md")
        vm.toggleSelected("Solta.md")
        assertFalse(vm.state.value.allSelectedArchived)
        vm.archiveSelected()
        advanceUntilIdle()
        assertFalse(vm.state.value.selecting)
        assertEquals(listOf("App.md"), vm.names())
        assertEquals(
            """{"version":1,"pinned":[],"locked":[],"archived":["Ideia.md","Livro.md","Solta.md"]}""",
            metaFile.marksText(),
        )
        vm.undoArchive()
        advanceUntilIdle()
        assertEquals(listOf("App.md", "Ideia.md", "Livro.md", "Solta.md"), vm.names())
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.marksText())
    }

    // SEL-03 AC 4: todas arquivadas → "Desarquivar" desarquiva todas
    @Test
    fun unarchiveWhenAllAreArchived() = runTest {
        val vm = viewModel("""{"version":1,"pinned":[],"locked":[],"archived":["Ideia.md","Livro.md","App.md"]}""")
        vm.select(ListSelection.Archived)
        vm.startSelection("Ideia.md")
        vm.toggleSelected("Livro.md")
        assertTrue(vm.state.value.allSelectedArchived)
        vm.archiveSelected()
        advanceUntilIdle()
        assertFalse(vm.state.value.selecting)
        assertEquals(listOf("App.md"), vm.names())
        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":["App.md"]}""", metaFile.marksText())
    }

    // SEL-03 AC 5 + edge case misto: "Bloquear" bloqueia as que faltam e sai do modo
    @Test
    fun lockWithMixedSelectionLocksTheMissingOnes() = runTest {
        val vm = viewModel("""{"version":1,"pinned":[],"locked":["Livro.md"]}""")
        vm.startSelection("Livro.md")
        vm.toggleSelected("Solta.md")
        vm.toggleSelected("Ideia.md")
        assertFalse(vm.state.value.allSelectedLocked)
        vm.lockSelected()
        advanceUntilIdle()
        assertFalse(vm.state.value.selecting)
        assertEquals(setOf("Livro.md", "Solta.md", "Ideia.md"), vm.state.value.meta.locked)
        assertEquals("""{"version":1,"pinned":[],"locked":["Ideia.md","Livro.md","Solta.md"]}""", metaFile.marksText())
    }

    // SEL-03 AC 6: todas bloqueadas → "Desbloquear" desbloqueia todas
    @Test
    fun unlockWhenAllAreLocked() = runTest {
        val vm = viewModel("""{"version":1,"pinned":[],"locked":["Livro.md","Solta.md","App.md"]}""")
        vm.startSelection("Livro.md")
        vm.toggleSelected("Solta.md")
        assertTrue(vm.state.value.allSelectedLocked)
        vm.unlockSelected()
        advanceUntilIdle()
        assertFalse(vm.state.value.selecting)
        assertEquals(setOf("App.md"), vm.state.value.meta.locked)
        assertEquals("""{"version":1,"pinned":[],"locked":["App.md"]}""", metaFile.marksText())
    }

    /** Ideia and Livro in the trash, Ideia pinned and locked there; a new "Ideia.md" takes the name. */
    private suspend fun trashViewModel(): NotesViewModel {
        val vm = viewModel("""{"version":1,"pinned":["Ideia.md"],"locked":["Ideia.md"]}""")
        vm.trash("Ideia.md")
        vm.trash("Livro.md")
        note("Ideia.md", "Ideia\noutra", 5_000_000L)
        vm.refresh()
        vm.select(ListSelection.Trash)
        return vm
    }

    // SEL-05 AC 1 + AC 4: na Lixeira, restaurar todas usa ` 2` se o nome estiver ocupado e mantém as marcas
    @Test
    fun restoreSelectedRestoresEveryNoteWithFreeNamesAndMarks() = runTest {
        val vm = trashViewModel()
        advanceUntilIdle()
        assertEquals(setOf("Ideia.md", "Livro.md"), vm.names().toSet())
        vm.startSelection("Ideia.md")
        vm.toggleSelected("Livro.md")
        assertEquals(listOf("Ideia.md", "Livro.md"), vm.selected())
        vm.restoreSelected()
        advanceUntilIdle()
        assertFalse(vm.state.value.selecting)
        assertEquals(emptyList<String>(), vm.names())
        assertEquals("Ideia\n#Ideias", File(root, "Ideia 2.md").readText())
        assertEquals("Ideia\noutra", File(root, "Ideia.md").readText())
        assertEquals("Livro\n#leituras", File(root, "Livro.md").readText())
        assertEquals(emptyList<String>(), trashDir.list()!!.toList())
        assertEquals("""{"version":1,"pinned":["Ideia 2.md"],"locked":["Ideia 2.md"]}""", metaFile.marksText())
    }

    // SEL-05 AC 6: apagar para sempre remove os arquivos e os registros; as outras ficam
    @Test
    fun deleteSelectedForeverRemovesFilesAndRecords() = runTest {
        val vm = trashViewModel()
        vm.trash("Solta.md")
        advanceUntilIdle()
        vm.startSelection("Ideia.md")
        vm.toggleSelected("Livro.md")
        vm.deleteSelectedForever()
        advanceUntilIdle()
        assertFalse(vm.state.value.selecting)
        assertEquals(listOf("Solta.md"), vm.names())
        assertEquals(listOf("Solta.md"), trashDir.list()!!.toList())
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.marksText())
        assertEquals("Ideia\noutra", File(root, "Ideia.md").readText())
    }
}
