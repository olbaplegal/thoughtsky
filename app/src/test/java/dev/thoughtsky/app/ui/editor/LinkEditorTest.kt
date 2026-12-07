package dev.thoughtsky.app.ui.editor

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.theme.PapelColors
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

/** LINK-01 AC 1, 4 and LINK-02, LINK-03 in the editor: suggestions, colors and text changed outside. */
@RunWith(RobolectricTestRunner::class)
class LinkEditorTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private fun field() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        rule.waitForIdle()
    }

    private fun settings(change: (Settings) -> Settings) {
        runBlocking { app.container.settingsStore.update(change) }
        rule.waitForIdle()
    }

    private fun sevenNotes() {
        listOf("Plano", "Explicação", "Ação", "Meu plano", "Compras", "Planilha", "Diário").forEachIndexed { i, name ->
            app.note("$name.md", name, modified = 1_000_000_000_000L - i * 1_000L)
        }
    }

    private fun openNewNoteAndType(text: String) {
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
        field().performTextInput(text)
        rule.waitForIdle()
    }

    private fun open(fileName: String) {
        rule.runOnUiThread { app.navController.navigate(Routes.editor(fileName)) }
        rule.waitForIdle()
    }

    private fun barShown() = rule.onAllNodesWithTag(LINK_SUGGESTIONS_TAG).fetchSemanticsNodes().size == 1

    private fun options() = rule.onNodeWithTag(LINK_SUGGESTIONS_TAG).onChildren().fetchSemanticsNodes()
        .map { it.config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString() }

    private fun pick(name: String) {
        rule.onNode(hasText(name) and hasAnyAncestor(hasTestTag(LINK_SUGGESTIONS_TAG))).performClick()
        rule.waitForIdle()
    }

    // LINK-02 AC 1
    @Test
    fun typingOpenBracketsShowsTheFiveMostRecent() {
        sevenNotes()
        app.launch()
        openNewNoteAndType("Nota [[")
        assertEquals(listOf("Plano", "Explicação", "Ação", "Meu plano", "Compras"), options())
    }

    // LINK-02 AC 2 + AC 3: filtra; tocar deixa [[Plano]] com o cursor depois
    @Test
    fun typingFiltersAndTapCompletes() {
        sevenNotes()
        app.launch()
        openNewNoteAndType("Nota [[pla")
        assertEquals(listOf("Plano", "Planilha", "Meu plano"), options())

        pick("Plano")
        field().assertTextEquals("Nota [[Plano]]")
        assertEquals(false, barShown())
        field().performTextInput(" x")
        field().assertTextEquals("Nota [[Plano]] x")
    }

    // LINK-02 AC 3: completar é um passo próprio do desfazer
    @Test
    fun completingIsOneUndoStep() {
        sevenNotes()
        app.launch()
        openNewNoteAndType("Nota [[pl")
        pick("Plano")
        rule.onNodeWithContentDescription("Desfazer").performClick()
        rule.waitForIdle()
        field().assertTextEquals("Nota [[pl")
    }

    // LINK-02 AC 4 + AC 5
    @Test
    fun closingOrNoMatchHidesTheBar() {
        sevenNotes()
        app.launch()
        openNewNoteAndType("Nota [[Pla")
        assertEquals(true, barShown())
        field().performTextInput("]]")
        assertEquals(false, barShown())
        field().performTextInput(" [[xyz")
        assertEquals(false, barShown())
    }

    // LINK-02: independe de "Autocompletar tags"
    @Test
    fun barShowsWithTagAutocompleteOff() {
        sevenNotes()
        app.launch()
        settings { it.copy(autocompleteTags = false) }
        openNewNoteAndType("Nota [[pl")
        assertEquals(true, barShown())
    }

    // LINK-03 Edge case: a renomeação reescreve a nota aberta; o campo mostra o texto novo e o desfazer recomeça
    @Test
    fun textChangedOutsideIsShownAndUndoStartsOver() {
        app.note("A.md", "A\nVeja [[B]]")
        app.note("B.md", "B")
        app.launch()
        open("A.md")
        field().performClick()
        // At the end of the text: where the tap puts the cursor depends on the layout.
        field().performTextInputSelection(TextRange("A\nVeja [[B]]".length))
        field().performTextInput(" fim")
        idle()
        rule.onNodeWithContentDescription("Desfazer").assertIsEnabled()

        runBlocking { app.container.repository.save("B.md", "C") }
        idle()

        field().assertTextEquals("A\nVeja [[C]] fim")
        rule.onNodeWithContentDescription("Desfazer").assertIsNotEnabled()
        field().performTextInput("!")
        field().assertTextEquals("A\nVeja [[C]] fim!")
    }

    // LINK-01 AC 1 + AC 4: o link que acha a nota é roxo; o quebrado é roxo e tracejado
    @Test
    fun existingLinkIsPurpleAndBrokenOneIsDashed() {
        app.note("Plano.md", "Plano")
        app.note("N.md", "N\n[[Plano]] e [[Nada]]")
        app.launch()
        open("N.md")

        val results = mutableListOf<TextLayoutResult>()
        field().fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        val shown = results.single().layoutInput.text
        fun colorAt(i: Int) = shown.spanStyles.filter { i >= it.start && i < it.end }.mapNotNull { it.item.color.takeIf { c -> c.isSpecified } }.last()
        assertEquals(PapelColors.link, colorAt(shown.text.indexOf("Plano")))
        assertEquals(PapelColors.link, colorAt(shown.text.indexOf("Nada")))

        val text = "N\n[[Plano]] e [[Nada]]"
        val broken = field().fetchSemanticsNode().config[BrokenLinkRanges]
        assertEquals(listOf(text.indexOf("Nada") until text.indexOf("Nada") + 4), broken)
    }
}
