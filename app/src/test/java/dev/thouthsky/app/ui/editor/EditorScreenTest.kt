package dev.thouthsky.app.ui.editor

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import dev.thouthsky.app.ui.notes.NOTE_LIST_TAG
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import org.junit.After
import dev.thouthsky.app.ui.theme.LiterataFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
class EditorScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    @After
    fun restoreFolder() {
        app.root.setWritable(true)
    }

    private fun openNewNote() {
        app.launch()
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun mdFiles() = app.root.listFiles()!!.filter { it.isFile }.map { it.name }.sorted()

    // NOTA-01 AC 1: nova nota abre vazia com o cursor no texto
    @Test
    fun newNoteOpensEmptyWithFocusOnTheText() {
        openNewNote()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertIsDisplayed().assertIsFocused().assertTextEquals("")
    }

    /** Records the keyboard requests the editor makes. */
    private class FakeKeyboard : SoftwareKeyboardController {
        var shows = 0
        override fun show() { shows++ }
        override fun hide() {}
    }

    // NOTA-01 AC 1: nova nota pede o teclado aberto
    @Test
    fun newNoteOpensTheKeyboard() {
        val keyboard = FakeKeyboard()
        app.launch(keyboard)
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
        assertEquals(1, keyboard.shows)
    }

    // NOTA-02 AC 3 + AC 8: sair (voltar) grava o texto exato no arquivo
    @Test
    fun typingThenBackWritesTheFile() {
        openNewNote()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Reunião de sexta\nlevar café ☕")
        pressBack()

        assertEquals(Routes.NOTES, app.route)
        assertEquals(listOf("Reunião de sexta.md"), mdFiles())
        assertEquals("Reunião de sexta\nlevar café ☕", File(app.root, "Reunião de sexta.md").readText(Charsets.UTF_8))
        rule.onNode(hasText("Reunião de sexta")).assertIsDisplayed()
    }

    // NOTA-02 AC 3: o botão Voltar da barra também grava
    @Test
    fun backButtonWritesTheFile() {
        openNewNote()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Ideia\ntexto")
        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.waitForIdle()

        assertEquals(Routes.NOTES, app.route)
        assertEquals("Ideia\ntexto", File(app.root, "Ideia.md").readText())
    }

    // NOTA-02 AC 3: ir para segundo plano (onStop) grava na hora
    @Test
    fun goingToBackgroundWritesTheFile() {
        openNewNote()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Plano\npasso 1")
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)

        assertEquals("Plano\npasso 1", File(app.root, "Plano.md").readText())
    }

    // NOTA-02 AC 2: 1 s depois de parar de digitar o arquivo é gravado, sem sair do editor
    @Test
    fun savesOneSecondAfterTypingStops() {
        openNewNote()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Rascunho\nalgo")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(999))
        assertEquals(emptyList<String>(), mdFiles())

        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1))
        assertEquals("Rascunho\nalgo", File(app.root, "Rascunho.md").readText())
    }

    // NOTA-04 AC 7: sair sem texto não deixa arquivo
    @Test
    fun leavingEmptyNoteLeavesNoFile() {
        openNewNote()
        pressBack()
        assertEquals(emptyList<String>(), mdFiles())
    }

    // NOTA-05 AC 11: abrir nota mostra o texto do arquivo
    @Test
    fun openingNoteShowsFileText() {
        app.note("Livro.md", "Livro\nler o capítulo 3")
        app.launch()
        rule.onNode(hasText("Livro")).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Livro\nler o capítulo 3")
    }

    // PASTA-02 AC 4: falha mantém o texto e mostra a mensagem; a próxima gravação tenta de novo
    @Test
    fun saveFailureKeepsTextShowsMessageAndRetries() {
        openNewNote()
        app.root.setWritable(false)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Falha\ntexto")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        rule.waitForIdle()

        rule.onNodeWithText("Não foi possível salvar. Tentaremos de novo.").assertIsDisplayed()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Falha\ntexto")
        assertFalse(File(app.root, "Falha.md").exists())

        app.root.setWritable(true)
        pressBack()
        assertEquals("Falha\ntexto", File(app.root, "Falha.md").readText())
    }

    private fun fieldLayout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.single()
    }

    // TEMA-01 AC 4: o texto da nota usa Literata
    @Test
    fun noteTextUsesLiterata() {
        openNewNote()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Ideia\ntexto")
        assertEquals(LiterataFamily, fieldLayout().layoutInput.style.fontFamily)
    }

    private val toolbarButtons = listOf("Título", "Negrito", "Itálico", "Lista", "Tarefa", "Tag")

    // EDIT-02 AC 8: a barra aparece com o campo focado (teclado aberto), com os 6 botões
    @Test
    fun toolbarShowsWhileFieldIsFocused() {
        openNewNote()
        rule.onNodeWithTag(FORMAT_TOOLBAR_TAG).assertIsDisplayed()
        toolbarButtons.forEach { rule.onNodeWithContentDescription(it).assertIsDisplayed() }
    }

    // EDIT-02 AC 8: sem foco (teclado fechado) a barra não aparece; tocar no texto a mostra
    @Test
    fun toolbarHiddenUntilFieldIsFocused() {
        app.note("Livro.md", "Livro\nler")
        app.launch()
        rule.onNode(hasText("Livro")).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(FORMAT_TOOLBAR_TAG).assertDoesNotExist()

        rule.onNodeWithTag(EDITOR_FIELD_TAG).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(FORMAT_TOOLBAR_TAG).assertIsDisplayed()
    }

    /** Sends window insets with the IME [visible] or hidden to the app's views. */
    private fun setIme(visible: Boolean) {
        rule.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, if (visible) 150 else 0))
                .setVisible(WindowInsetsCompat.Type.ime(), visible)
                .build()
            ViewCompat.dispatchApplyWindowInsets(rule.activity.findViewById(android.R.id.content), insets)
        }
        rule.waitForIdle()
    }

    // EDIT-02 AC 8: o teclado fecha → o campo perde o foco e a barra some
    @Test
    fun toolbarHidesWhenKeyboardCloses() {
        openNewNote()
        setIme(visible = true)
        rule.onNodeWithTag(FORMAT_TOOLBAR_TAG).assertIsDisplayed()

        setIme(visible = false)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertIsNotFocused()
        rule.onNodeWithTag(FORMAT_TOOLBAR_TAG).assertDoesNotExist()
    }

    // EDIT-02 AC 9: Negrito envolve a seleção em ** e isso vai para o arquivo
    @Test
    fun boldButtonWrapsSelectionAndIsSaved() {
        openNewNote()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Ideia\numa forte")
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInputSelection(TextRange(10, 15))
        rule.onNodeWithContentDescription("Negrito").performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Ideia\numa **forte**")
        pressBack()
        assertEquals("Ideia\numa **forte**", File(app.root, "Ideia.md").readText())
    }

    // EDIT-02 AC 11–13: os outros botões aplicam a ação na linha/cursor atual
    @Test
    fun otherToolbarButtonsEditTheText() {
        openNewNote()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Plano")
        rule.onNodeWithContentDescription("Título").performClick()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("\nfazer")
        rule.onNodeWithContentDescription("Tarefa").performClick()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput(" ")
        rule.onNodeWithContentDescription("Tag").performClick()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("casa\nver")
        rule.onNodeWithContentDescription("Lista").performClick()
        rule.waitForIdle()

        // the field shows the task box in place of "[ ]"; the file keeps the markdown
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("# Plano\n- ☐   fazer #casa\n- ver")
        pressBack()
        assertEquals("# Plano\n- [ ] fazer #casa\n- ver", File(app.root, "Plano.md").readText())
    }

    // EDIT-01 AC 4 + AC 5: a linha de tarefa aparece como caixa; tocar nela grava [x] no arquivo
    @Test
    fun tappingTaskBoxChecksItAndSavesTheFile() {
        val text = "Tarefas\n- [ ] ligar"
        app.note("Tarefas.md", text)
        app.launch()
        rule.onNode(hasText("Tarefas") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()

        val layout = fieldLayout()
        assertEquals("Tarefas\n- ☐   ligar", layout.layoutInput.text.text)
        val box = layout.getBoundingBox(text.indexOf("[ ]")).center
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTouchInput { click(box) }
        rule.waitForIdle()

        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Tarefas\n- ☑   ligar")
        pressBack()
        assertEquals("Tarefas\n- [x] ligar", File(app.root, "Tarefas.md").readText())
    }

    // EDIT-01 AC 5: tocar de novo desmarca; tocar no texto da tarefa não muda nada
    @Test
    fun tappingBoxAgainUnchecksAndTappingTextDoesNot() {
        val text = "Tarefas\n- [x] ligar para a escola"
        app.note("Tarefas.md", text)
        app.launch()
        rule.onNode(hasText("Tarefas") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()

        val layout = fieldLayout()
        val words = layout.getBoundingBox(text.indexOf("escola")).center
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTouchInput { click(words) }
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Tarefas\n- ☑   ligar para a escola")

        val box = layout.getBoundingBox(text.indexOf("[x]")).center
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTouchInput { click(box) }
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Tarefas\n- ☐   ligar para a escola")
        pressBack()
        assertEquals("Tarefas\n- [ ] ligar para a escola", File(app.root, "Tarefas.md").readText())
    }

    // EDIT-03 AC 14 + AC 15: Enter numa linha de lista continua o marcador; Enter na linha vazia o remove
    @Test
    fun enterOnListLineContinuesMarker() {
        openNewNote()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Compras\n- pão")
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("\n")
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Compras\n- pão\n- ")

        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("leite")
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("\n")
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Compras\n- pão\n- leite\n- ")
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("\n")
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Compras\n- pão\n- leite\n")

        pressBack()
        assertEquals("Compras\n- pão\n- leite\n", File(app.root, "Compras.md").readText())
    }
}
