package dev.thoughtsky.app.ui.editor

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
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import dev.thoughtsky.app.ui.TestApp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** BAR-04 AC 9–11: the styles panel opened by BIU. */
@RunWith(RobolectricTestRunner::class)
class StylePanelTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private val field get() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    private fun openNewNote() {
        app.launch()
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
    }

    private fun openStyles() {
        rule.onNodeWithContentDescription("Estilos").performClick()
        rule.waitForIdle()
    }

    private fun choose(name: String) {
        rule.onNode(hasText(name) and hasClickAction() and hasAnyAncestor(hasTestTag(STYLE_PANEL_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    // BAR-04 AC 9: BIU abre o painel com os 6 estilos, com o teclado aberto
    @Test
    fun biuOpensThePanelWithTheSixStyles() {
        openNewNote()
        rule.onNodeWithTag(STYLE_PANEL_TAG).assertDoesNotExist()
        openStyles()

        rule.onNodeWithTag(STYLE_PANEL_TAG).assertIsDisplayed()
        listOf("Negrito", "Itálico", "Sublinhado", "Riscado", "Código", "Marca-texto").forEach {
            rule.onNode(hasText(it) and hasClickAction() and hasAnyAncestor(hasTestTag(STYLE_PANEL_TAG))).assertIsDisplayed()
        }
        val count = rule.onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag(STYLE_PANEL_TAG))).fetchSemanticsNodes().size
        assertEquals(6, count)
        field.assertIsFocused()
    }

    // BAR-04 AC 10: Riscado com seleção envolve em ~~ e grava no arquivo; o painel fecha
    @Test
    fun strikeWrapsTheSelectionAndIsSaved() {
        openNewNote()
        field.performTextInput("Ideia\numa velha")
        field.performTextInputSelection(TextRange(10, 15))
        openStyles()
        choose("Riscado")

        rule.onNodeWithTag(STYLE_PANEL_TAG).assertDoesNotExist()
        field.assertTextEquals("Ideia\numa ~~velha~~")
        pressBack()
        assertEquals("Ideia\numa ~~velha~~", File(app.root, "Ideia.md").readText())
    }

    // BAR-04 AC 10 (antes EDIT-02 AC 9 no botão Negrito da barra antiga): Negrito envolve em **
    @Test
    fun boldWrapsTheSelectionAndIsSaved() {
        openNewNote()
        field.performTextInput("Ideia\numa forte")
        field.performTextInputSelection(TextRange(10, 15))
        openStyles()
        choose("Negrito")

        field.assertTextEquals("Ideia\numa **forte**")
        pressBack()
        assertEquals("Ideia\numa **forte**", File(app.root, "Ideia.md").readText())
    }

    // BAR-04 AC 11: sem seleção insere o par com o cursor no meio
    @Test
    fun withoutSelectionInsertsThePairWithTheCursorInside() {
        openNewNote()
        field.performTextInput("Ideia\numa ")
        openStyles()
        choose("Riscado")
        field.performTextInput("velha")

        field.assertTextEquals("Ideia\numa ~~velha~~")
        pressBack()
        assertEquals("Ideia\numa ~~velha~~", File(app.root, "Ideia.md").readText())
    }

    // BAR-04 AC 10: Sublinhado usa <u></u> e Marca-texto usa ==
    @Test
    fun underlineAndHighlightUseTheirMarkers() {
        openNewNote()
        field.performTextInput("Ideia\nisto aquilo")
        field.performTextInputSelection(TextRange(6, 10))
        openStyles()
        choose("Sublinhado")
        field.performTextInputSelection(TextRange(18, 24))
        openStyles()
        choose("Marca-texto")

        pressBack()
        assertEquals("Ideia\n<u>isto</u> ==aquilo==", File(app.root, "Ideia.md").readText())
    }
}
