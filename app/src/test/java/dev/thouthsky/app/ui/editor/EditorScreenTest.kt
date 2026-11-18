package dev.thouthsky.app.ui.editor

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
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
}
