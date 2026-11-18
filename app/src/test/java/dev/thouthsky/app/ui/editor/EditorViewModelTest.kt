package dev.thouthsky.app.ui.editor

import dev.thouthsky.app.data.NoteFileStore
import dev.thouthsky.app.data.NoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var dispatcher: TestDispatcher
    private lateinit var root: File
    private lateinit var repository: NoteRepository

    @Before
    fun setUp() {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        root = File(tmp.root, "Thouthsky")
        repository = NoteRepository(NoteFileStore(root).apply { ensureRoot() }, dispatcher)
    }

    @After
    fun tearDown() {
        root.setWritable(true)
        Dispatchers.resetMain()
    }

    private fun mdNames() = root.listFiles()!!.filter { it.isFile }.map { it.name }.sorted()

    /** Moves virtual time forward by [millis] and runs what became due. */
    private fun TestScope.wait(millis: Long) {
        advanceTimeBy(millis)
        runCurrent()
    }

    // NOTA-02 AC 2: nada é gravado antes de 1 s parado
    @Test
    fun nothingIsSavedBeforeOneSecond() = runTest {
        val vm = EditorViewModel(repository, fileName = null)
        vm.onTextChange("Ideia\ntexto")
        wait(999)
        assertEquals(emptyList<String>(), mdNames())
        assertNull(vm.state.value.fileName)
    }

    // NOTA-02 AC 2: grava <título>.md após 1 s parado
    @Test
    fun savesOneSecondAfterTypingStops() = runTest {
        val vm = EditorViewModel(repository, fileName = null)
        vm.onTextChange("Ideia\ntexto")
        wait(1_000)
        assertEquals(listOf("Ideia.md"), mdNames())
        assertEquals("Ideia\ntexto", File(root, "Ideia.md").readText())
        assertEquals("Ideia.md", vm.state.value.fileName)
    }

    // NOTA-02 AC 2: digitação contínua reinicia o prazo
    @Test
    fun continuousTypingRestartsTheDelay() = runTest {
        val vm = EditorViewModel(repository, fileName = null)
        vm.onTextChange("I")
        wait(600)
        vm.onTextChange("Id")
        wait(600)
        vm.onTextChange("Ideia")
        wait(999)
        assertEquals(emptyList<String>(), mdNames())
        wait(1)
        assertEquals(listOf("Ideia.md"), mdNames())
        assertEquals("Ideia", File(root, "Ideia.md").readText())
    }

    // NOTA-02 AC 3: sair do editor grava imediatamente
    @Test
    fun saveNowSavesImmediately() = runTest {
        val vm = EditorViewModel(repository, fileName = null)
        vm.onTextChange("Saindo\nagora")
        vm.saveNow()
        runCurrent()
        assertEquals("Saindo\nagora", File(root, "Saindo.md").readText())
        assertEquals("Saindo.md", vm.state.value.fileName)
    }

    // Edge case: debounce + sair juntos → um único arquivo com o conteúdo final
    @Test
    fun pendingAutoSaveAndSaveNowLeaveOneFile() = runTest {
        val vm = EditorViewModel(repository, fileName = null)
        vm.onTextChange("Nota\nv1")
        wait(1_000)
        vm.onTextChange("Nota renomeada\nv2")
        vm.saveNow()
        vm.saveNow()
        advanceUntilIdle()
        assertEquals(listOf("Nota renomeada.md"), mdNames())
        assertEquals("Nota renomeada\nv2", File(root, "Nota renomeada.md").readText())
    }

    // NOTA-04 AC 7: nova nota vazia não deixa arquivo
    @Test
    fun emptyNewNoteLeavesNoFile() = runTest {
        val vm = EditorViewModel(repository, fileName = null)
        vm.saveNow()
        advanceUntilIdle()
        assertEquals(emptyList<String>(), mdNames())
    }

    // NOTA-04 AC 7: apagar todo o texto e sair remove o arquivo desta nota
    @Test
    fun clearingTextAndLeavingRemovesFile() = runTest {
        val vm = EditorViewModel(repository, fileName = null)
        vm.onTextChange("Rascunho")
        wait(1_000)
        assertEquals(listOf("Rascunho.md"), mdNames())
        vm.onTextChange("")
        vm.saveNow()
        advanceUntilIdle()
        assertEquals(emptyList<String>(), mdNames())
        assertNull(vm.state.value.fileName)
    }

    // PASTA-02 AC 4: falha mantém o texto, marca saveFailed; a próxima gravação tenta de novo
    @Test
    fun failedSaveKeepsTextAndRetriesOnNextSave() = runTest {
        val vm = EditorViewModel(repository, fileName = null)
        root.setWritable(false)
        vm.onTextChange("Nota\nimportante")
        wait(1_000)
        assertTrue(vm.state.value.saveFailed)
        assertEquals("Nota\nimportante", vm.state.value.text)
        assertEquals(emptyList<String>(), mdNames())

        root.setWritable(true)
        vm.saveNow()
        advanceUntilIdle()
        assertFalse(vm.state.value.saveFailed)
        assertEquals("Nota\nimportante", File(root, "Nota.md").readText())
        assertEquals("Nota.md", vm.state.value.fileName)
    }

    // NOTA-05 AC 11: abrir nota existente carrega o texto do arquivo
    @Test
    fun openingExistingNoteLoadsItsText() = runTest {
        File(root, "Reunião.md").writeText("# Reunião\nPauta")
        repository.refresh()
        val vm = EditorViewModel(repository, fileName = "Reunião.md")
        assertEquals("# Reunião\nPauta", vm.state.value.text)
        assertEquals("Reunião.md", vm.state.value.fileName)
    }

    // Edge case: UTF-8 inválido não é regravado até o usuário editar
    @Test
    fun invalidUtf8FileIsNotRewrittenUntilEdited() = runTest {
        val bytes = "Ruim\na".toByteArray() + byteArrayOf(0xFF.toByte()) + "b".toByteArray()
        val file = File(root, "Ruim.md").apply { writeBytes(bytes) }
        repository.refresh()
        val vm = EditorViewModel(repository, fileName = "Ruim.md")
        assertEquals("Ruim\na\uFFFDb", vm.state.value.text)

        vm.saveNow()
        advanceUntilIdle()
        assertArrayEquals(bytes, file.readBytes())

        vm.onTextChange("Ruim\na\uFFFDbc")
        vm.saveNow()
        advanceUntilIdle()
        assertEquals("Ruim\na\uFFFDbc", file.readText())
    }
}
