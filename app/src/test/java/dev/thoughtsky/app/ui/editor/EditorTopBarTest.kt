package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import dev.thoughtsky.app.ui.TestApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** EDTOP-01: the editor top (back, (i) ⋮) and the title icon fixed on the first line. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditorTopBarTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private fun openNewNote() {
        app.launch()
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
    }

    private fun fieldLayout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.single()
    }

    private fun moveCursor(offset: Int) {
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInputSelection(TextRange(offset))
        rule.waitForIdle()
    }

    /** Asserts there is exactly one title icon, showing "1", at the top of the note's first line. */
    private fun assertTitleIconOnFirstLine() {
        rule.onAllNodesWithTag(LINE_INDICATOR_TAG).assertCountEquals(1)
        val icon = rule.onNodeWithTag(LINE_INDICATOR_TAG)
        icon.assertIsDisplayed().assertTextEquals("1").assertContentDescriptionEquals("Título")
        assertEquals(TitleIconStyle.THIN_BARS, icon.fetchSemanticsNode().config[TitleIconStyleKey])
        val layout = fieldLayout()
        val fieldTop = rule.onNodeWithTag(EDITOR_FIELD_TAG).fetchSemanticsNode().boundsInRoot.top
        assertEquals(fieldTop + layout.getLineTop(0), icon.fetchSemanticsNode().boundsInRoot.top, 1f)
    }

    // EDTOP-01 AC 1: voltar à esquerda e a pílula (i) ⋮ à direita
    @Test
    fun topShowsBackOnTheLeftAndInfoAndMoreOnTheRight() {
        openNewNote()
        val back = rule.onNodeWithContentDescription("Voltar").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val info = rule.onNodeWithContentDescription("Informações").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val more = rule.onNodeWithContentDescription("Mais opções").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(back.right < info.left)
        assertTrue(info.right <= more.left)
    }

    // LIVE-03 AC 1: (i) e ⋮ são cada um uma metade da pílula — juntos ocupam toda a largura — com pelo menos
    // 44 dp de toque, e cada metade é um botão
    @Test
    fun infoAndMoreAreTheTwoHalvesOfThePill() {
        openNewNote()
        val min = with(rule.density) { 44.dp.toPx() }
        val pill = rule.onNodeWithTag(EDITOR_PILL_TAG).fetchSemanticsNode().boundsInRoot
        val nodes = listOf("Informações", "Mais opções").map { rule.onNodeWithContentDescription(it).fetchSemanticsNode() }
        val (info, more) = nodes.map { it.boundsInRoot }
        listOf(info, more).forEach {
            assertTrue("width ${it.width} >= $min", it.width >= min - 0.5f)
            assertTrue("height ${it.height} >= $min", it.height >= min - 0.5f)
        }
        assertEquals(pill.left, info.left, 0.5f)
        assertEquals(info.right, more.left, 0.5f)
        assertEquals(pill.right, more.right, 0.5f)
        assertEquals(info.width, more.width, 0.5f)
        nodes.forEach { assertEquals(Role.Button, it.config[SemanticsProperties.Role]) }
    }

    // EDTOP-01 AC 2, replaced by INFO-01 AC 1 + AC 7: tocar em (i) abre o painel da nota, sem "Em breve"
    @Test
    fun infoOpensTheInfoSheetWithoutComingSoon() {
        openNewNote()
        rule.onNodeWithContentDescription("Informações").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Palavras").assertIsDisplayed()
        assertEquals(0, app.count("Em breve"))
    }

    // EDTOP-01 AC 2, replaced by MENU-01 AC 1 + AC 6: tocar em ⋮ abre o menu da nota, sem "Em breve"
    @Test
    fun moreOpensTheNoteMenuWithoutComingSoon() {
        openNewNote()
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Compartilhar").assertIsDisplayed()
        rule.onNodeWithText("Mover para lixeira").assertIsDisplayed()
        assertEquals(0, app.count("Em breve"))
    }

    // EDTOP-01 AC 3 + AC 4: o ícone de título fica fixo na primeira linha, onde quer que esteja o cursor
    @Test
    fun titleIconStaysOnTheFirstLineWhereverTheCursorIs() {
        openNewNote()
        val text = "Reunião\n## Pauta\nparágrafo\n" + "palavra ".repeat(12).trim()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput(text)

        moveCursor(0)
        assertTitleIconOnFirstLine()
        moveCursor(text.indexOf("Pauta"))
        assertTitleIconOnFirstLine()
        moveCursor(text.indexOf("parágrafo") + 3)
        assertTitleIconOnFirstLine()
        moveCursor(text.length)
        val layout = fieldLayout()
        assertTrue("the last line must wrap", layout.getLineForOffset(text.length) > layout.getLineForOffset(text.indexOf("palavra")))
        assertTitleIconOnFirstLine()
    }

    // EDTOP-01 AC 3: o ícone aparece já na nota vazia, na primeira linha
    @Test
    fun titleIconShowsOnAnEmptyNote() {
        openNewNote()
        assertTitleIconOnFirstLine()
    }

    // EDTOP-01 AC 6: da segunda linha em diante (e na continuação quebrada da primeira) o texto
    // começa na reta da borda esquerda do ícone; só a primeira linha começa depois do ícone
    @Test
    fun textBelowTheTitleStartsInLineWithTheIcon() {
        openNewNote()
        val title = "ola " + "palavra ".repeat(10).trim()
        val text = "$title\nisso e um teste"
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput(text)
        moveCursor(text.length)

        val icon = rule.onNodeWithTag(LINE_INDICATOR_TAG).fetchSemanticsNode().boundsInRoot
        val fieldLeft = rule.onNodeWithTag(EDITOR_FIELD_TAG).fetchSemanticsNode().boundsInRoot.left
        val layout = fieldLayout()
        val secondLine = text.indexOf("isso")
        assertTrue("the title must wrap", layout.getLineForOffset(title.length) > 0)
        val wrapStart = layout.getLineStart(1)

        assertEquals(icon.left, fieldLeft + layout.getHorizontalPosition(secondLine, true), 1f)
        assertEquals(icon.left, fieldLeft + layout.getHorizontalPosition(wrapStart, true), 1f)
        assertTrue("the first line starts after the icon", fieldLeft + layout.getHorizontalPosition(0, true) >= icon.right)
        // the indent must not add an empty line between the title and the next line
        val titleLastLine = layout.getLineForOffset(title.length)
        assertEquals(titleLastLine + 1, layout.getLineForOffset(secondLine))
        assertEquals(layout.getLineBottom(titleLastLine), layout.getLineTop(titleLastLine + 1), 0.5f)
    }
}
