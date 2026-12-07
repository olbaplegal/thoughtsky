package dev.thoughtsky.app.ui.search

import dev.thoughtsky.app.data.FileStorage
import dev.thoughtsky.app.data.NoteFileStore
import dev.thoughtsky.app.data.NoteRepository
import dev.thoughtsky.app.domain.SearchFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val zone = ZoneId.of("America/Sao_Paulo")
    private val now = Instant.parse("2026-11-19T15:00:00Z")
    private val clock = Clock.fixed(now, zone)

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

    private fun viewModel() = SearchViewModel(repository, clock, dispatcher)

    private fun SearchViewModel.titles() = state.value.hits.map { it.note.title }

    private fun givenNotes() {
        note("Reunião de sexta.md", "Reunião de sexta\nlevar o plano #trabalho", 4_000_000L)
        note("Plugins.md", "Plugins\n- [ ] testar obsidian #ideias/app", 3_000_000L)
        note("Obsidian.md", "Obsidian\nanotações soltas #ideias", 2_000_000L)
    }

    // SRCH-02 AC 1 + 2: digitar atualiza os resultados, sem diferenciar acentos nem maiúsculas
    @Test
    fun typingUpdatesHits() = runTest(dispatcher) {
        givenNotes()
        repository.refresh()
        val vm = viewModel()
        assertEquals(emptyList<String>(), vm.titles())

        vm.setQuery("reuniao")
        assertEquals("reuniao", vm.state.value.query)
        assertEquals(listOf("Reunião de sexta"), vm.titles())

        vm.setQuery("REUNIÃO")
        assertEquals(listOf("Reunião de sexta"), vm.titles())

        vm.setQuery("obsidian")
        assertEquals(listOf("Plugins", "Obsidian"), vm.titles())
    }

    // SRCH-04 AC 9: vazio ou só espaços → nenhum resultado
    @Test
    fun blankQueryHasNoHits() = runTest(dispatcher) {
        givenNotes()
        repository.refresh()
        val vm = viewModel()
        vm.setQuery("obsidian")
        vm.setQuery("   ")
        assertEquals(emptyList<String>(), vm.titles())
    }

    // SRCH-06 AC 2-4: trocar o filtro refaz a busca
    @Test
    fun changingFilterRecomputes() = runTest(dispatcher) {
        givenNotes()
        repository.refresh()
        val vm = viewModel()
        vm.setQuery("obsidian")
        assertEquals(SearchFilter.ALL, vm.state.value.filter)
        assertEquals(listOf("Plugins", "Obsidian"), vm.titles())

        vm.setFilter(SearchFilter.TITLES)
        assertEquals(SearchFilter.TITLES, vm.state.value.filter)
        assertEquals(listOf("Obsidian"), vm.titles())

        vm.setFilter(SearchFilter.TASKS)
        assertEquals(listOf("Plugins"), vm.titles())

        vm.setFilter(SearchFilter.ALL)
        assertEquals(listOf("Plugins", "Obsidian"), vm.titles())
    }

    // Edge case: nota editada com a busca aberta → resultados refletem
    @Test
    fun editedNoteIsReflected() = runTest(dispatcher) {
        givenNotes()
        repository.refresh()
        val vm = viewModel()
        vm.setQuery("cafe")
        assertEquals(emptyList<String>(), vm.titles())

        repository.save("Obsidian.md", "Obsidian\ncomprar café")
        assertEquals(listOf("Obsidian"), vm.titles())
        assertEquals("comprar café", vm.state.value.hits.single().snippet)
    }

    // Edge case + SRCH-02 AC 3: fixar com a busca aberta muda a ordem (fixadas primeiro)
    @Test
    fun pinnedNoteMovesFirst() = runTest(dispatcher) {
        givenNotes()
        repository.refresh()
        val vm = viewModel()
        vm.setQuery("obsidian")
        assertEquals(listOf("Plugins", "Obsidian"), vm.titles())

        repository.setPinned("Obsidian.md", true)
        assertEquals(listOf("Obsidian", "Plugins"), vm.titles())
    }

    // Edge case + SRCH-05 AC 1: bloquear com a busca aberta → a nota deixa de casar pelo corpo
    @Test
    fun lockedNoteStopsMatchingByBody() = runTest(dispatcher) {
        givenNotes()
        repository.refresh()
        val vm = viewModel()
        vm.setQuery("testar")
        assertEquals(listOf("Plugins"), vm.titles())

        repository.setLocked("Plugins.md", true)
        assertEquals(emptyList<String>(), vm.titles())

        vm.setQuery("plugins")
        val hit = vm.state.value.hits.single()
        assertEquals(true, hit.locked)
        assertEquals("", hit.snippet)
    }

    // Edge case + SRCH-02 AC 11: enviar à lixeira com a busca aberta → some dos resultados
    @Test
    fun trashedNoteDisappears() = runTest(dispatcher) {
        givenNotes()
        repository.refresh()
        val vm = viewModel()
        vm.setQuery("obsidian")
        repository.trash("Obsidian.md")
        assertEquals(listOf("Plugins"), vm.titles())
    }

    // SRCH-02 AC 11: uma nota que já está na lixeira e contém a palavra nunca aparece
    @Test
    fun noteInTrashIsNeverAHit() = runTest(dispatcher) {
        givenNotes()
        File(root, ".lixeira").mkdirs()
        File(root, ".lixeira/Obsidian velho.md").writeText("Obsidian velho\nobsidian na lixeira")
        repository.refresh()
        val vm = viewModel()
        vm.setQuery("obsidian")
        assertEquals(listOf("Plugins", "Obsidian"), vm.titles())
        vm.setQuery("lixeira")
        assertEquals(emptyList<String>(), vm.titles())
    }

    // SRCH-08: as tags existentes (com subtags) ficam disponíveis para as sugestões
    @Test
    fun exposesTagPathsForSuggestions() = runTest(dispatcher) {
        givenNotes()
        repository.refresh()
        val vm = viewModel()
        assertEquals(listOf("ideias", "ideias/app", "trabalho"), vm.state.value.tags)
    }

    // SRCH-07 AC 2: @hoje usa o relógio injetado
    @Test
    fun todayShortcutUsesInjectedClock() = runTest(dispatcher) {
        givenNotes()
        note("Hoje.md", "Hoje\nalgo", now.toEpochMilli())
        repository.refresh()
        val vm = viewModel()
        vm.setQuery("@hoje")
        assertEquals(listOf("Hoje"), vm.titles())
    }

    // Edge case (nota > 1 MB): o cálculo roda no dispatcher injetado, fora da thread principal
    @Test
    fun hitsAreComputedOnInjectedDispatcher() = runTest(dispatcher) {
        givenNotes()
        repository.refresh()
        val compute = StandardTestDispatcher(dispatcher.scheduler)
        val vm = SearchViewModel(repository, clock, compute)
        compute.scheduler.runCurrent()
        vm.setQuery("obsidian")
        assertEquals(emptyList<String>(), vm.titles())
        compute.scheduler.runCurrent()
        assertEquals(listOf("Plugins", "Obsidian"), vm.titles())
    }

    // Menu-nota ARQ-02 AC 3 (L-001): tags que só existem em notas arquivadas não são sugeridas
    @Test
    fun suggestionTagsLeaveOutArchivedNotes() = runTest(dispatcher) {
        givenNotes()
        note("Velha.md", "Velha\n#antigo #trabalho", 1_000_000L)
        repository.refresh()
        val vm = viewModel()
        assertEquals(listOf("antigo", "ideias", "ideias/app", "trabalho"), vm.state.value.tags)
        repository.setArchived("Velha.md", true)
        assertEquals(listOf("ideias", "ideias/app", "trabalho"), vm.state.value.tags)
    }
}
