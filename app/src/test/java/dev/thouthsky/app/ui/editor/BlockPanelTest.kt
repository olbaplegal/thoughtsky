package dev.thouthsky.app.ui.editor

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dev.thouthsky.app.ui.TestApp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.time.Duration

/** BAR-03 and EDTOP-01 AC 5: the blocks panel, opened by Formatação or by the line indicator. */
@RunWith(RobolectricTestRunner::class)
class BlockPanelTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    private val field get() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    private val names = listOf(
        "Título 1", "Título 2", "Título 3", "Lista", "Lista numerada",
        "Tarefa", "Citação", "Bloco de código", "Linha divisória", "Link",
    )

    private fun openNewNote() {
        app.launch()
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
    }

    private fun tap(description: String) {
        rule.onNodeWithContentDescription(description).performClick()
        rule.waitForIdle()
    }

    /** Chooses the panel item [name]. */
    private fun choose(name: String) {
        rule.onNode(hasText(name) and hasClickAction() and hasAnyAncestor(hasTestTag(BLOCK_PANEL_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun assertListsTheTenBlocks() {
        rule.onNodeWithTag(BLOCK_PANEL_TAG).assertIsDisplayed()
        names.forEach {
            rule.onNode(hasText(it) and hasClickAction() and hasAnyAncestor(hasTestTag(BLOCK_PANEL_TAG))).assertIsDisplayed()
        }
        val count = rule.onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag(BLOCK_PANEL_TAG))).fetchSemanticsNodes().size
        assertEquals(10, count)
    }

    // BAR-03 AC 7: Formatação abre o painel com os 10 blocos, com o teclado aberto
    @Test
    fun formatButtonOpensThePanelWithTheTenBlocks() {
        openNewNote()
        rule.onNodeWithTag(BLOCK_PANEL_TAG).assertDoesNotExist()
        tap("Formatação")
        assertListsTheTenBlocks()
        field.assertIsFocused()
    }

    // EDTOP-01 AC 5: tocar no indicador abre o painel de blocos
    @Test
    fun indicatorOpensThePanel() {
        openNewNote()
        field.performTextInput("Plano")
        rule.onNodeWithTag(LINE_INDICATOR_TAG).performClick()
        rule.waitForIdle()
        assertListsTheTenBlocks()
        field.assertIsFocused()
    }

    // BAR-03 AC 8: Título 2 grava `## ` no arquivo, fecha o painel e o indicador passa a "≡2"
    @Test
    fun choosingHeading2WritesTheMarkerAndClosesThePanel() {
        openNewNote()
        field.performTextInput("Plano\nfazer")
        rule.onNodeWithTag(LINE_INDICATOR_TAG).assertTextEquals("≡")
        tap("Formatação")
        choose("Título 2")

        rule.onNodeWithTag(BLOCK_PANEL_TAG).assertDoesNotExist()
        field.assertTextEquals("Plano\n## fazer")
        field.assertIsFocused()
        rule.onNodeWithTag(LINE_INDICATOR_TAG).assertTextEquals("≡2")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        assertEquals("Plano\n## fazer", File(app.root, "Plano.md").readText())

        tap("Desfazer")
        field.assertTextEquals("Plano\nfazer")
    }

    // BAR-03 AC 8 (antes EDIT-02 AC 11–13 na barra antiga): Título 1, Tarefa e Lista pelo painel, # pela barra
    @Test
    fun panelBlocksAndHashEditTheText() {
        openNewNote()
        field.performTextInput("Plano")
        tap("Formatação")
        choose("Título 1")
        field.performTextInput("\nfazer")
        tap("Formatação")
        choose("Tarefa")
        field.performTextInput(" ")
        tap("Tag")
        field.performTextInput("casa\nver")
        tap("Formatação")
        choose("Lista")

        // the field shows the task box in place of "[ ]"; the file keeps the markdown
        field.assertTextEquals("# Plano\n- ☐   fazer #casa\n- ver")
        pressBack()
        assertEquals("# Plano\n- [ ] fazer #casa\n- ver", File(app.root, "Plano.md").readText())
    }

    // BAR-03 AC 8: Linha divisória e Link
    @Test
    fun dividerAndLinkAreInserted() {
        openNewNote()
        field.performTextInput("Plano")
        tap("Formatação")
        choose("Linha divisória")
        tap("Formatação")
        choose("Link")
        field.performTextInput("site")

        field.assertTextEquals("Plano\n\n---\n[site](url)")
        pressBack()
        assertEquals("Plano\n\n---\n[site](url)", File(app.root, "Plano.md").readText())
    }
}
