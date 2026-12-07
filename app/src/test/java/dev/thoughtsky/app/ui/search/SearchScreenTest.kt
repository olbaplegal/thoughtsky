package dev.thoughtsky.app.ui.search

import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.TOP_TITLE_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** SRCH-01 / SRCH-04 AC 9: abrir e fechar a busca. */
@RunWith(RobolectricTestRunner::class)
class SearchScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    /** Records the keyboard requests the search makes. */
    private class FakeKeyboard : SoftwareKeyboardController {
        var shows = 0
        override fun show() { shows++ }
        override fun hide() {}
    }

    private fun openSearch() {
        rule.onNodeWithContentDescription("Buscar").performClick()
        rule.waitForIdle()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun field() = rule.onNodeWithTag(SEARCH_FIELD_TAG)

    // SRCH-01 AC 1: lupa circular "Buscar" à direita do título da lista
    @Test
    fun magnifierIsAtTheRightOfTheTitle() {
        app.note("Ideia.md", "Ideia\ntexto")
        app.launch()
        val title = rule.onNodeWithTag(TOP_TITLE_TAG).fetchSemanticsNode().boundsInRoot
        val magnifier = rule.onNodeWithContentDescription("Buscar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(magnifier.left >= title.right)
        assertTrue(magnifier.top < title.bottom && magnifier.bottom > title.top)
        assertEquals(magnifier.width, magnifier.height, 0.5f)
    }

    // SRCH-01 AC 2: tocar na lupa abre a busca com o campo "Buscar" focado e o teclado aberto
    @Test
    fun magnifierOpensSearchWithFocusAndKeyboard() {
        val keyboard = FakeKeyboard()
        app.launch(keyboard)
        openSearch()

        assertEquals(Routes.SEARCH, app.route)
        field().assertIsDisplayed().assertIsFocused().assertTextEquals("")
        rule.onNodeWithText("Buscar").assertIsDisplayed()
        assertEquals(1, keyboard.shows)
    }

    // SRCH-01 AC 3: "Cancelar" volta para a lista
    @Test
    fun cancelReturnsToList() {
        app.launch()
        openSearch()
        rule.onNodeWithText("Cancelar").performClick()
        rule.waitForIdle()
        assertEquals(Routes.NOTES, app.route)
    }

    // SRCH-01 AC 3: voltar retorna à lista
    @Test
    fun backReturnsToList() {
        app.launch()
        openSearch()
        pressBack()
        assertEquals(Routes.NOTES, app.route)
    }

    // SRCH-01 AC 4: ao reabrir, o campo está vazio (por Cancelar e por voltar)
    @Test
    fun reopeningStartsEmpty() {
        app.note("Ideia.md", "Ideia\ntexto")
        app.launch()
        openSearch()
        field().performTextInput("ideia")
        rule.onNodeWithText("Cancelar").performClick()
        rule.waitForIdle()
        openSearch()
        field().assertTextEquals("")
        rule.onNodeWithText("Busque no título e no texto das notas").assertIsDisplayed()

        field().performTextInput("ideia")
        pressBack()
        openSearch()
        field().assertTextEquals("")
        rule.onNodeWithText("Busque no título e no texto das notas").assertIsDisplayed()
    }

    // SRCH-04 AC 9: campo vazio ou só com espaços mostra a mensagem e nenhum resultado
    @Test
    fun blankFieldShowsHint() {
        app.note("Ideia.md", "Ideia\ntexto")
        app.launch()
        openSearch()
        rule.onNodeWithText("Busque no título e no texto das notas").assertIsDisplayed()
        assertEquals(0, app.count("Ideia"))

        field().performTextInput("   ")
        rule.onNodeWithText("Busque no título e no texto das notas").assertIsDisplayed()
        assertEquals(0, app.count("Ideia"))

        field().performTextInput("ide")
        assertEquals(0, app.count("Busque no título e no texto das notas"))
    }

    // Design (SearchScreen): "Limpar" esvazia o campo
    @Test
    fun clearEmptiesTheField() {
        app.launch()
        openSearch()
        rule.onNodeWithContentDescription("Limpar").assertDoesNotExist()
        field().performTextInput("ideia")
        rule.onNodeWithContentDescription("Limpar").performClick()
        rule.waitForIdle()
        field().assertTextEquals("")
        rule.onNodeWithText("Busque no título e no texto das notas").assertIsDisplayed()
    }
}
