package dev.thoughtsky.app.ui.notes

import dev.thoughtsky.app.data.FileStorage
import dev.thoughtsky.app.data.marks
import dev.thoughtsky.app.data.marksText
import dev.thoughtsky.app.R
import dev.thoughtsky.app.ui.Txt
import dev.thoughtsky.app.data.NoteFileStore
import dev.thoughtsky.app.data.NoteRepository
import dev.thoughtsky.app.domain.ListSelection
import dev.thoughtsky.app.domain.NoteMeta
import dev.thoughtsky.app.domain.NoteSort
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.domain.TagOrder
import kotlinx.coroutines.flow.MutableStateFlow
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
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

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
        assertEquals(Txt.res(R.string.list_all_notes), vm.state.value.title)
        assertEquals(listOf("App.md", "Ideia.md", "Livro.md", "Solta.md"), vm.names())
    }

    // TAG-03 AC 5 + TAG-01 AC 7: tag inclui subtags e ignora maiúsculas; título mostra a tag
    @Test
    fun selectingTagShowsNotesWithTagOrSubtagsAndTagNameAsTitle() = runTest {
        val vm = loadedViewModel()
        vm.select(ListSelection.Tag("ideias"))
        assertEquals(listOf("App.md", "Ideia.md"), vm.names())
        assertEquals(Txt.raw("ideias"), vm.state.value.title)

        vm.select(ListSelection.Tag("ideias/app"))
        assertEquals(listOf("App.md"), vm.names())
        assertEquals(Txt.raw("ideias/app"), vm.state.value.title)
    }

    // TAG-03 AC 6
    @Test
    fun selectingUntaggedShowsOnlyNotesWithoutTags() = runTest {
        val vm = loadedViewModel()
        vm.select(ListSelection.Untagged)
        assertEquals(listOf("Solta.md"), vm.names())
        assertEquals(Txt.res(R.string.list_untagged), vm.state.value.title)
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

    // Categorias e ações (editor-categorias T5)

    private val metaFile get() = File(root, ".thoughtsky.json")

    // CAT-02 / Categorias AC 3: "Tarefas" lista só notas com `- [ ] `
    @Test
    fun selectingTasksShowsOnlyNotesWithOpenTask() = runTest {
        note("Compras.md", "Compras\n- [ ] leite", 3_000_000L)
        note("Feito.md", "Feito\n- [x] pão", 2_000_000L)
        note("Texto.md", "Texto\nsem tarefa", 1_000_000L)
        note("Misto.md", "Misto\n- [x] a\n- [ ] b", 500_000L)
        repository.refresh()
        val vm = NotesViewModel(repository)
        vm.select(ListSelection.Tasks)
        assertEquals(Txt.res(R.string.list_tasks), vm.state.value.title)
        assertEquals(listOf("Compras.md", "Misto.md"), vm.names())
    }

    // CAT-02 / Categorias AC 4: "Hoje" lista só notas modificadas no dia atual (fuso do relógio)
    @Test
    fun selectingTodayShowsOnlyNotesModifiedToday() = runTest {
        val zone = ZoneId.of("America/Sao_Paulo")
        fun at(text: String) = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()
        note("Cedo.md", "Cedo", at("2026-11-19T00:00:00"))
        note("Agora.md", "Agora", at("2026-11-19T11:00:00"))
        note("Ontem.md", "Ontem", at("2026-11-18T23:59:00"))
        repository.refresh()
        val clock = Clock.fixed(Instant.ofEpochMilli(at("2026-11-19T12:00:00")), zone)
        val vm = NotesViewModel(repository, clock)
        vm.select(ListSelection.Today)
        assertEquals(Txt.res(R.string.list_today), vm.state.value.title)
        assertEquals(listOf("Agora.md", "Cedo.md"), vm.names())
    }

    // CAT-03 / Categorias AC 5: "Bloqueadas" lista só notas bloqueadas
    @Test
    fun selectingLockedShowsOnlyLockedNotes() = runTest {
        val vm = loadedViewModel()
        repository.setLocked("Livro.md", true)
        repository.setLocked("App.md", true)
        vm.select(ListSelection.Locked)
        assertEquals(Txt.res(R.string.list_locked), vm.state.value.title)
        assertEquals(listOf("App.md", "Livro.md"), vm.names())
    }

    // CAT-03 / Categorias AC 6: "Fixado" lista só notas fixadas
    @Test
    fun selectingPinnedShowsOnlyPinnedNotes() = runTest {
        val vm = loadedViewModel()
        repository.setPinned("Solta.md", true)
        repository.setPinned("Ideia.md", true)
        vm.select(ListSelection.Pinned)
        assertEquals(Txt.res(R.string.list_pinned), vm.state.value.title)
        assertEquals(listOf("Ideia.md", "Solta.md"), vm.names())
    }

    // PIN-01 / Fixar AC 3: fixadas acima das não fixadas, cada grupo por data (também numa tag)
    @Test
    fun pinnedNotesComeFirstInAnyList() = runTest {
        val vm = loadedViewModel()
        repository.setPinned("Solta.md", true)
        repository.setPinned("Livro.md", true)
        assertEquals(listOf("Livro.md", "Solta.md", "App.md", "Ideia.md"), vm.names())

        repository.setPinned("Ideia.md", true)
        vm.select(ListSelection.Tag("ideias"))
        assertEquals(listOf("Ideia.md", "App.md"), vm.names())
    }

    // PIN-01 / Fixar AC 2, 3, 4: togglePin fixa (estado + .thoughtsky.json) e desafixar volta à ordem por data
    @Test
    fun togglePinPinsAndUnpins() = runTest {
        val vm = loadedViewModel()
        vm.togglePin("Solta.md")
        advanceUntilIdle()
        assertEquals(NoteMeta(pinned = setOf("Solta.md")), vm.state.value.meta.marks())
        assertEquals("""{"version":1,"pinned":["Solta.md"],"locked":[]}""", metaFile.marksText())
        assertEquals(listOf("Solta.md", "App.md", "Ideia.md", "Livro.md"), vm.names())

        vm.togglePin("Solta.md")
        advanceUntilIdle()
        assertEquals(NoteMeta(), vm.state.value.meta.marks())
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.marksText())
        assertEquals(listOf("App.md", "Ideia.md", "Livro.md", "Solta.md"), vm.names())
    }

    // LOCK-01 / Bloquear AC 2, 7, 9: toggleLock bloqueia e desbloqueia no estado e no .thoughtsky.json, sem mudar o .md
    @Test
    fun toggleLockLocksAndUnlocks() = runTest {
        val vm = loadedViewModel()
        val md = File(root, "Livro.md")
        val before = md.readText()
        vm.toggleLock("Livro.md")
        advanceUntilIdle()
        assertEquals(NoteMeta(locked = setOf("Livro.md")), vm.state.value.meta.marks())
        assertEquals("""{"version":1,"pinned":[],"locked":["Livro.md"]}""", metaFile.marksText())
        assertEquals(before, md.readText())
        assertEquals(2_000_000L, md.lastModified())

        vm.toggleLock("Livro.md")
        advanceUntilIdle()
        assertEquals(NoteMeta(), vm.state.value.meta.marks())
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.marksText())
        assertEquals(before, md.readText())
    }

    // CAT-01 / Categorias AC 2: a seta de "Notas" recolhe e expande as subcategorias
    @Test
    fun toggleNotesExpandedCollapsesAndExpands() = runTest {
        val vm = loadedViewModel()
        assertTrue(vm.state.value.notesExpanded)
        vm.toggleNotesExpanded()
        assertFalse(vm.state.value.notesExpanded)
        vm.toggleNotesExpanded()
        assertTrue(vm.state.value.notesExpanded)
    }

    // Menu-nota ARQ-02 AC 3 (L-001): nota arquivada sai da árvore e das contagens da gaveta
    @Test
    fun tagTreeCountsLeaveOutArchivedNotes() = runTest {
        val vm = loadedViewModel()
        assertEquals(2, vm.state.value.tagTree.first { it.name == "ideias" }.count)
        assertEquals(listOf("ideias", "leituras"), vm.state.value.tagTree.map { it.name })

        repository.setArchived("App.md", true)
        repository.setArchived("Livro.md", true)
        val tree = vm.state.value.tagTree
        assertEquals(listOf("Ideias"), tree.map { it.name })
        assertEquals(1, tree.single().count)
        assertEquals(emptyList<String>(), tree.single().children.map { it.name })
    }

    // Menu-nota ARQ-02 AC 3, 5: a lista usa a regra de visibilidade; "Arquivo" tem o título "Arquivo"
    @Test
    fun archivedNotesShowOnlyUnderArchive() = runTest {
        val vm = loadedViewModel()
        repository.setArchived("Ideia.md", true)
        assertEquals(listOf("App.md", "Livro.md", "Solta.md"), vm.names())
        vm.select(ListSelection.Archived)
        assertEquals(Txt.res(R.string.list_archived), vm.state.value.title)
        assertEquals(listOf("Ideia.md"), vm.names())
    }

    // SORT-01 AC 4: a ordem escolhida vale para a lista e para a lixeira, e muda ao vivo
    @Test
    fun chosenNoteSortOrdersTheListAndTheTrash() = runTest {
        note("Casa.md", "Casa\n#x", 3_000_000L)
        note("Árvore.md", "Árvore\n#x", 1_000_000L)
        note("banana.md", "banana\n#x", 2_000_000L)
        File(root, ".lixeira/Zebra.md").apply { writeText("Zebra") }.setLastModified(9_000_000L)
        File(root, ".lixeira/Abelha.md").apply { writeText("Abelha") }.setLastModified(1_000_000L)
        repository.refresh()
        val settings = MutableStateFlow(Settings())
        val vm = NotesViewModel(repository, settings = settings)
        assertEquals(listOf("Casa.md", "banana.md", "Árvore.md"), vm.names())
        assertEquals(listOf("Zebra.md", "Abelha.md"), vm.state.value.trash.map { it.fileName })

        settings.value = Settings(noteSort = NoteSort.TITLE)
        assertEquals(listOf("Árvore.md", "banana.md", "Casa.md"), vm.names())
        assertEquals(listOf("Abelha.md", "Zebra.md"), vm.state.value.trash.map { it.fileName })
        vm.select(ListSelection.Tag("x"))
        assertEquals(listOf("Árvore.md", "banana.md", "Casa.md"), vm.names())
    }

    // VIS-06 AC 6: a gaveta segue a ordem de etiquetas escolhida
    @Test
    fun chosenTagOrderOrdersTheDrawer() = runTest {
        note("A.md", "A\n#zeta #beta", 1_000_000L)
        note("B.md", "B\n#zeta", 2_000_000L)
        note("C.md", "C\n#alfa", 3_000_000L)
        repository.refresh()
        val settings = MutableStateFlow(Settings())
        val vm = NotesViewModel(repository, settings = settings)
        assertEquals(listOf("alfa", "beta", "zeta"), vm.state.value.tagTree.map { it.name })
        settings.value = Settings(tagOrder = TagOrder.COUNT)
        assertEquals(listOf("zeta", "alfa", "beta"), vm.state.value.tagTree.map { it.name })
        settings.value = Settings(tagOrder = TagOrder.RECENT)
        assertEquals(listOf("alfa", "zeta", "beta"), vm.state.value.tagTree.map { it.name })
    }
}
