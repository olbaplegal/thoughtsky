package dev.thoughtsky.app.ui.editor

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.time.Duration

/** GER-04 (tag suggestions in the editor) and GER-06 (done tasks to the end). */
@RunWith(RobolectricTestRunner::class)
class TagSuggestionsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private fun settings(change: (Settings) -> Settings) {
        runBlocking { app.container.settingsStore.update(change) }
        rule.waitForIdle()
    }

    private fun field() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    private fun openNewNoteAndType(text: String) {
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
        field().performTextInput(text)
        rule.waitForIdle()
    }

    private fun suggestionsShown() = rule.onAllNodesWithTag(TAG_SUGGESTIONS_TAG).fetchSemanticsNodes().size

    private fun suggestion(option: String) = rule.onNode(hasText(option) and hasAnyAncestor(hasTestTag(TAG_SUGGESTIONS_TAG)))

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        rule.waitForIdle()
    }

    // GER-04 AC 4 + AC 5: "#id" mostra só a tag existente que começa assim; tocar completa com a tag e um espaço
    @Test
    fun typingHashAndLettersSuggestsExistingTagsAndTapCompletes() {
        app.note("Outra.md", "Outra\n#ideias e #trabalho")
        app.launch()
        openNewNoteAndType("Nota #id")

        suggestion("#ideias").assertExists()
        rule.onAllNodesWithTag(TAG_SUGGESTIONS_TAG).fetchSemanticsNodes().single()
        assertEquals(0, rule.onAllNodes(hasText("#trabalho") and hasAnyAncestor(hasTestTag(TAG_SUGGESTIONS_TAG))).fetchSemanticsNodes().size)

        suggestion("#ideias").performClick()
        rule.waitForIdle()
        field().assertTextEquals("Nota #ideias ")
        assertEquals(0, suggestionsShown())
        // the cursor is after the space
        field().performTextInput("x")
        field().assertTextEquals("Nota #ideias x")
    }

    // GER-04 AC 5: completar é um passo próprio do desfazer
    @Test
    fun completingIsOneUndoStep() {
        app.note("Outra.md", "Outra\n#ideias")
        app.launch()
        openNewNoteAndType("Nota #id")
        suggestion("#ideias").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Desfazer").performClick()
        rule.waitForIdle()
        field().assertTextEquals("Nota #id")
    }

    // GER-04 AC 4: só "#" (sem letra) não mostra sugestões, mesmo com tags existentes
    @Test
    fun hashWithoutALetterShowsNothing() {
        app.note("Outra.md", "Outra\n#ideias")
        app.launch()
        openNewNoteAndType("Nota #")
        assertEquals(0, suggestionsShown())
        field().performTextInput("2")
        assertEquals(0, suggestionsShown())
    }

    // GER-04 AC 6: desligado, não mostra sugestões
    @Test
    fun turnedOffShowsNothing() {
        app.note("Outra.md", "Outra\n#ideias")
        app.launch()
        settings { it.copy(autocompleteTags = false) }
        openNewNoteAndType("Nota #id")
        assertEquals(0, suggestionsShown())
    }

    // Edge case: sem nenhuma tag nas notas, a barra de sugestões não aparece (nem pela tag sendo digitada)
    @Test
    fun noTagsShowsNothing() {
        app.note("Outra.md", "Outra\nsem tags")
        app.launch()
        openNewNoteAndType("Nota #id")
        assertEquals(0, suggestionsShown())
        idle() // saved: the term being typed is not an existing tag of its own
        assertEquals(0, suggestionsShown())
    }

    private val tasks = "Tarefas\n- [ ] um\n- [ ] dois\n- [ ] tres\nfim"

    private fun openTasks() {
        app.note("Tarefas.md", tasks)
        app.launch()
    }

    private fun tapBox(text: String, marker: String) {
        rule.runOnUiThread { app.navController.navigate(Routes.editor("Tarefas.md")) }
        rule.waitForIdle()
        val results = mutableListOf<TextLayoutResult>()
        field().fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        val box = results.single().getBoundingBox(text.indexOf(marker)).center
        field().performTouchInput { click(box) }
        rule.waitForIdle()
        idle()
    }

    // GER-06 AC 8: ligado, marcar a 1ª de 3 tarefas a leva para o fim do bloco, no campo e no arquivo
    @Test
    fun checkingFirstOfThreeMovesItToTheEndOfTheBlock() {
        openTasks()
        settings { it.copy(moveDoneTasks = true) }
        tapBox(tasks, "[ ] um")
        val moved = "Tarefas\n- [ ] dois\n- [ ] tres\n- [x] um\nfim"
        field().assertTextEquals(moved)
        assertEquals(moved, File(app.root, "Tarefas.md").readText())
    }

    // GER-06 AC 9: desmarcar não move a linha
    @Test
    fun uncheckingDoesNotMove() {
        val text = "Tarefas\n- [x] um\n- [ ] dois\n- [ ] tres\nfim"
        app.note("Tarefas.md", text)
        app.launch()
        settings { it.copy(moveDoneTasks = true) }
        tapBox(text, "[x] um")
        val unchecked = "Tarefas\n- [ ] um\n- [ ] dois\n- [ ] tres\nfim"
        field().assertTextEquals(unchecked)
        assertEquals(unchecked, File(app.root, "Tarefas.md").readText())
    }

    // GER-06 AC 8 (padrão desligado): marcar não move
    @Test
    fun turnedOffCheckingDoesNotMove() {
        openTasks()
        tapBox(tasks, "[ ] um")
        val checked = "Tarefas\n- [x] um\n- [ ] dois\n- [ ] tres\nfim"
        field().assertTextEquals(checked)
        assertEquals(checked, File(app.root, "Tarefas.md").readText())
    }

    // Edge case: a tarefa marcada já é a última do bloco → nada se move
    @Test
    fun checkingTheLastTaskOfTheBlockMovesNothing() {
        openTasks()
        settings { it.copy(moveDoneTasks = true) }
        tapBox(tasks, "[ ] tres")
        val checked = "Tarefas\n- [ ] um\n- [ ] dois\n- [x] tres\nfim"
        field().assertTextEquals(checked)
        assertEquals(checked, File(app.root, "Tarefas.md").readText())
    }
}
