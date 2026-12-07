package dev.thoughtsky.app.ui.editor

import android.content.ClipboardManager
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/** SHARE-01: Compartilhar and Copiar como ▸ Markdown / Texto puro from the editor's ⋮ menu. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h1000dp")
class ShareCopyTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val noteText = "# Título\n**negrito** e _itálico_ #casa\n- [ ] pão\n- [x] leite"

    private fun openNote() {
        app.note("Título.md", noteText)
        app.launch()
        rule.onNode(hasText("Título") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun openMenu() {
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
    }

    private fun tap(item: String) {
        rule.onNodeWithText(item).performClick()
        rule.waitForIdle()
    }

    private fun menuLabels(): List<String> =
        rule.onAllNodesWithTag(EDITOR_MENU_ITEM_TAG).fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].single().text }

    private fun clipboardText(): String? =
        rule.activity.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString()

    /** The ACTION_SEND intent inside the chooser the app started. */
    private fun sharedIntent(): Intent {
        val started = shadowOf(rule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, started.action)
        @Suppress("DEPRECATION")
        return started.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
    }

    // SHARE-01 AC 1: Compartilhar abre o compartilhamento do Android com o markdown da nota e o título como assunto
    @Test
    fun shareOpensShareSheetWithMarkdownAndTitle() {
        openNote()
        openMenu()
        tap("Compartilhar")
        val send = sharedIntent()
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("text/plain", send.type)
        assertEquals(noteText, send.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals("Título", send.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals(noteText, File(app.root, "Título.md").readText())
    }

    // Edge case: nota nova, ainda sem arquivo, é compartilhada com o texto atual do editor
    @Test
    fun shareOfNewNoteWithoutFileUsesEditorText() {
        app.launch()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Rascunho\nainda sem arquivo")
        rule.mainClock.advanceTimeBy(100)
        assertFalse(File(app.root, "Rascunho.md").exists())
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithText("Compartilhar").performClick()
        rule.mainClock.advanceTimeBy(100)
        assertFalse(File(app.root, "Rascunho.md").exists())
        rule.mainClock.autoAdvance = true

        val send = sharedIntent()
        assertEquals("Rascunho\nainda sem arquivo", send.getStringExtra(Intent.EXTRA_TEXT))
        assertEquals("Rascunho", send.getStringExtra(Intent.EXTRA_SUBJECT))
    }

    // SHARE-01 AC 2: "Copiar como" mostra "Markdown" e "Texto puro" (sob "‹ Voltar", que volta à lista principal)
    @Test
    fun copyAsShowsMarkdownAndPlainText() {
        openNote()
        openMenu()
        tap("Copiar como")
        assertEquals(listOf("‹ Voltar", "Markdown", "Texto puro"), menuLabels())
        tap("‹ Voltar")
        assertEquals(
            listOf("Compartilhar", "Copiar como", "Exportar", "Salvar como modelo", "Fixar no topo", "Arquivar", "Bloquear", "Mover para lixeira"),
            menuLabels(),
        )
        assertNull(clipboardText())
    }

    // SHARE-01 AC 3: Markdown copia o texto exato do arquivo e mostra "Copiado"
    @Test
    fun copyMarkdownCopiesTheExactFileText() {
        openNote()
        openMenu()
        tap("Copiar como")
        tap("Markdown")
        assertEquals(noteText, clipboardText())
        rule.onNodeWithText("Copiado").assertIsDisplayed()
    }

    // SHARE-01 AC 4: Texto puro copia título e corpo sem markdown, tarefas como "☐ "/"☑ ", e mostra "Copiado"
    @Test
    fun copyPlainTextCopiesWithoutMarkdown() {
        openNote()
        openMenu()
        tap("Copiar como")
        tap("Texto puro")
        assertEquals("Título\nnegrito e itálico #casa\n☐ pão\n☑ leite", clipboardText())
        rule.onNodeWithText("Copiado").assertIsDisplayed()
    }

    // Edge case: nota nova, ainda sem arquivo, é copiada com o texto atual do editor
    @Test
    fun copyOfNewNoteUsesEditorText() {
        app.launch()
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Rascunho\n**forte**")
        openMenu()
        tap("Copiar como")
        tap("Texto puro")
        assertEquals("Rascunho\nforte", clipboardText())
    }
}
