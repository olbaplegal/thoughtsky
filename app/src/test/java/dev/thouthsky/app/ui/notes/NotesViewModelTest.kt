package dev.thouthsky.app.ui.notes

import dev.thouthsky.app.data.NoteFileStore
import dev.thouthsky.app.data.NoteRepository
import dev.thouthsky.app.domain.ListSelection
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

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModelTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var dispatcher: TestDispatcher
    private lateinit var root: File
    private lateinit var repository: NoteRepository

    @Before
    fun setUp() {
        dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
        root = File(tmp.root, "Thouthsky")
        val store = NoteFileStore(root).apply { ensureRoot() }
        repository = NoteRepository(store, dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun note(name: String, text: String, modified: Long) =
        File(root, name).apply { writeText(text) }.setLastModified(modified)

    private fun givenNotes() {
        note("App.md", "App\n#ideias/app", 4_000_000L)
        note("Ideia.md", "Ideia\n#Ideias", 3_000_000L)
        note("Livro.md", "Livro\n#leituras", 2_000_000L)
        note("Solta.md", "Solta\nsem tag nenhuma", 1_000_000L)
    }

    private suspend fun loadedViewModel(): NotesViewModel {
        givenNotes()
        repository.refresh()
        return NotesViewModel(repository)
    }

    private fun NotesViewModel.names() = state.value.notes.map { it.fileName }

    // NOTA-05 AC 10 + seleção inicial "Notas"
    @Test
    fun startsShowingAllNotesMostRecentFirst() = runTest {
        val vm = loadedViewModel()
        assertEquals(ListSelection.All, vm.state.value.selection)
        assertEquals("Notas", vm.state.value.title)
        assertEquals(listOf("App.md", "Ideia.md", "Livro.md", "Solta.md"), vm.names())
    }

    // TAG-03 AC 5 + TAG-01 AC 7: tag inclui subtags e ignora maiúsculas; título mostra a tag
    @Test
    fun selectingTagShowsNotesWithTagOrSubtagsAndTagNameAsTitle() = runTest {
        val vm = loadedViewModel()
        vm.select(ListSelection.Tag("ideias"))
        assertEquals(listOf("App.md", "Ideia.md"), vm.names())
        assertEquals("ideias", vm.state.value.title)

        vm.select(ListSelection.Tag("ideias/app"))
        assertEquals(listOf("App.md"), vm.names())
        assertEquals("ideias/app", vm.state.value.title)
    }

    // TAG-03 AC 6
    @Test
    fun selectingUntaggedShowsOnlyNotesWithoutTags() = runTest {
        val vm = loadedViewModel()
        vm.select(ListSelection.Untagged)
        assertEquals(listOf("Solta.md"), vm.names())
        assertEquals("Sem tag", vm.state.value.title)
    }

    // TAG-02 AC 3, 4: árvore com contagens para a gaveta
    @Test
    fun tagTreeHasNestedTagsWithCounts() = runTest {
        val vm = loadedViewModel()
        val tree = vm.state.value.tagTree
        assertEquals(listOf("ideias" to 2, "leituras" to 1), tree.map { it.name to it.count })
        assertEquals(listOf("ideias/app" to 1), tree[0].children.map { it.path to it.count })
    }

    // TAG-02 AC 8
    @Test
    fun toggleExpandedExpandsAndCollapsesTag() = runTest {
        val vm = loadedViewModel()
        assertFalse("ideias" in vm.state.value.expandedTags)
        vm.toggleExpanded("ideias")
        assertTrue("ideias" in vm.state.value.expandedTags)
        vm.toggleExpanded("ideias")
        assertFalse("ideias" in vm.state.value.expandedTags)
    }

    // LIX-01 AC 1 + LIX-02 AC 10: nota na lixeira sai da lista e das contagens
    @Test
    fun trashRemovesNoteFromListAndTagCounts() = runTest {
        val vm = loadedViewModel()
        vm.trash("Ideia.md")
        advanceUntilIdle()
        assertEquals(listOf("App.md", "Livro.md", "Solta.md"), vm.names())
        assertEquals(1, vm.state.value.tagTree.first { it.name == "ideias" }.count)
        assertEquals(listOf("Ideia.md"), vm.state.value.trash.map { it.fileName })
        assertTrue(File(root, ".lixeira/Ideia.md").exists())
    }

    // LIX-01 AC 3
    @Test
    fun undoTrashBringsNoteBackWithSameName() = runTest {
        val vm = loadedViewModel()
        vm.trash("Ideia.md")
        advanceUntilIdle()
        vm.undoTrash()
        advanceUntilIdle()
        assertTrue("Ideia.md" in vm.names())
        assertEquals("Ideia\n#Ideias", File(root, "Ideia.md").readText())
        assertEquals(emptyList<String>(), vm.state.value.trash.map { it.fileName })
    }

    // LIX-02 AC 6: restaurar devolve à pasta, com ` 2` se o nome estiver ocupado
    @Test
    fun restoreMovesNoteBackUsingFreeName() = runTest {
        val vm = loadedViewModel()
        vm.trash("Ideia.md")
        advanceUntilIdle()
        note("Ideia.md", "Ideia\noutra nota", 5_000_000L)
        vm.refresh()
        advanceUntilIdle()
        vm.restore("Ideia.md")
        advanceUntilIdle()
        assertEquals("Ideia\n#Ideias", File(root, "Ideia 2.md").readText())
        assertTrue("Ideia 2.md" in vm.names())
        assertEquals(emptyList<String>(), vm.state.value.trash.map { it.fileName })
    }

    // LIX-02 AC 7
    @Test
    fun deleteForeverRemovesTheTrashedFile() = runTest {
        val vm = loadedViewModel()
        vm.trash("Ideia.md")
        advanceUntilIdle()
        vm.deleteForever("Ideia.md")
        advanceUntilIdle()
        assertFalse(File(root, ".lixeira/Ideia.md").exists())
        assertEquals(emptyList<String>(), vm.state.value.trash.map { it.fileName })
    }

    // LIX-02 AC 8
    @Test
    fun emptyTrashDeletesTrashedNotes() = runTest {
        val vm = loadedViewModel()
        vm.trash("Ideia.md")
        advanceUntilIdle()
        vm.emptyTrash()
        advanceUntilIdle()
        assertEquals(emptyList<String>(), vm.state.value.trash.map { it.fileName })
        assertFalse(File(root, ".lixeira/Ideia.md").exists())
        assertEquals(listOf("App.md", "Livro.md", "Solta.md"), vm.names())
    }

    // NOTA-05 AC 12
    @Test
    fun refreshRereadsFolder() = runTest {
        val vm = loadedViewModel()
        note("Nova.md", "Nova\nvinda de fora", 5_000_000L)
        File(root, "Livro.md").delete()
        vm.refresh()
        advanceUntilIdle()
        assertEquals(listOf("Nova.md", "App.md", "Ideia.md", "Solta.md"), vm.names())
    }
}
