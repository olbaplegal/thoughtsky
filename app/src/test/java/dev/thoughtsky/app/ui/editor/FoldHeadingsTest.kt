package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** DOBRA-01: recolher seções pela setinha dos títulos (a fiação; as regras estão em FoldsTest). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FoldHeadingsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val text = "Nota\n# A\na1\na2\n# B\nb1"

    private fun open(change: (Settings) -> Settings = { it }) {
        app.note("Nota.md", text)
        app.launch()
        runBlocking { app.container.settingsStore.update(change) }
        rule.runOnUiThread { app.navController.navigate(Routes.editor("Nota.md")) }
        rule.waitForIdle()
    }

    private fun fieldLayout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.single()
    }

    private fun lineOf(part: String) = fieldLayout().getLineForOffset(text.indexOf(part))
    private fun folded() = rule.onNodeWithTag(FOLD_GUTTER_TAG).fetchSemanticsNode().config[FoldedHeadings]
    private fun numbers() = rule.onNodeWithTag(LINE_NUMBERS_TAG).fetchSemanticsNode().config[LineNumberBaselines]

    // AC 2 e 3: a setinha esconde a seção (sem números de linha para ela) e fica guardada; reabrir mantém
    @Test
    fun arrowFoldsTheSectionAndItIsKept() {
        open { it.copy(lineNumbers = true) }
        assertEquals(5, numbers().size)
        rule.onNodeWithTag(foldArrowTag("# A")).performClick()
        rule.waitForIdle()
        assertEquals(setOf("# A"), folded())
        assertEquals(lineOf("# A"), lineOf("a2"))
        assertEquals(lineOf("# A") + 1, lineOf("# B"))
        assertEquals(3, numbers().size)
        assertEquals(setOf("# A"), app.container.folds.read("Nota.md"))

        rule.runOnUiThread { app.navController.popBackStack(); app.navController.navigate(Routes.editor("Nota.md")) }
        rule.waitForIdle()
        assertEquals(setOf("# A"), folded())
        rule.onNodeWithTag(foldArrowTag("# A")).performClick()
        rule.waitForIdle()
        assertNotEquals(lineOf("# A"), lineOf("a1"))
        assertEquals(emptySet<String>(), app.container.folds.read("Nota.md"))
    }

    // AC 4: o cursor dentro do trecho escondido abre a seção
    @Test
    fun cursorInsideTheFoldedTextOpensIt() {
        open()
        rule.onNodeWithTag(foldArrowTag("# B")).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInputSelection(TextRange(text.length))
        rule.waitForIdle()
        assertEquals(emptySet<String>(), folded())
    }

    // AC 5: desligada, não há setinhas e nada fica escondido
    @Test
    fun offShowsNoArrowsAndHidesNothing() {
        open { it.copy(foldHeadings = false) }
        rule.onNodeWithTag(foldArrowTag("# A")).assertDoesNotExist()
    }
}
