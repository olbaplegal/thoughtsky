package dev.thoughtsky.app.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.theme.InterFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
class NotesScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private fun titlesInListOrder(): List<String> =
        rule.onNodeWithTag(NOTE_LIST_TAG).onChildren().fetchSemanticsNodes().map { node ->
            node.config[SemanticsProperties.Text].first().text
        }

    // NOTA-05 AC 9 + AC 10: título, prévia sem markdown, data relativa; mais recente primeiro
    @Test
    fun showsNotesNewestFirstWithTitlePreviewAndDate() {
        val now = System.currentTimeMillis()
        app.note("Antiga.md", "Antiga\ntexto velho", now - 3 * 86_400_000L)
        app.note("Reunião de sexta.md", "# Reunião de sexta\n**Pauta**: _orçamento_\n- [ ] ligar", now)
        app.note("Do meio.md", "Do meio\nalgo", now - 86_400_000L * 30)
        app.launch()

        assertEquals(listOf("Reunião de sexta", "Antiga", "Do meio"), titlesInListOrder())
        rule.onNodeWithText("Pauta: orçamento ligar").assertIsDisplayed()
        rule.onNodeWithText("Agora").assertIsDisplayed()
        rule.onNodeWithText("3 dias atrás").assertIsDisplayed()
    }

    // NOTA-05 AC 9: prévia em até 2 linhas (layout de texto real só no modo gráfico nativo)
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun longPreviewIsCutAtTwoLines() {
        val long = "palavra ".repeat(80).trim()
        app.note("Longa.md", "Longa\n$long")
        app.launch()
        val layouts = mutableListOf<TextLayoutResult>()
        rule.onNodeWithText("palavra palavra", substring = true, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals(2, layouts.single().lineCount)
        assertTrue(layouts.single().hasVisualOverflow)
    }

    // TEMA-01 AC 4: a interface (título do topo e título da nota na lista) usa Inter
    @Test
    fun interfaceTextUsesInter() {
        app.note("Ideia.md", "Ideia\ntexto")
        app.launch()
        listOf(rule.onNodeWithTag(TOP_TITLE_TAG), rule.onNodeWithText("Ideia", useUnmergedTree = true)).forEach { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertEquals(InterFamily, layouts.single().layoutInput.style.fontFamily)
        }
    }

    // NOTA-05 AC 13
    @Test
    fun emptyFolderShowsEmptyStateAndNewNoteButton() {
        app.launch()
        rule.onNodeWithText("Nenhuma nota ainda").assertIsDisplayed()
        rule.onNodeWithContentDescription("Nova nota").assertIsDisplayed()
    }

    // NOTA-01 AC 1 (navegação): o botão abre o editor de uma nota nova
    @Test
    fun newNoteButtonOpensEditorForNewNote() {
        app.launch()
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
        assertEquals(Routes.EDITOR, app.route)
        assertNull(app.argument("file"))
    }

    // NOTA-05 AC 11 (navegação): tocar na nota abre o editor com o arquivo dela
    @Test
    fun tappingNoteOpensEditorWithItsFile() {
        app.note("Reunião de sexta.md", "Reunião de sexta\npauta")
        app.launch()
        rule.onNode(hasText("Reunião de sexta")).performClick()
        rule.waitForIdle()
        assertEquals(Routes.EDITOR, app.route)
        assertEquals("Reunião de sexta.md", app.argument("file"))
    }
}
