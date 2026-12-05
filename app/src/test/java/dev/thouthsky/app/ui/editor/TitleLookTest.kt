package dev.thouthsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.editor.TitleLook
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.notes.NOTE_LIST_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** TIT-01: in the editor, the title is larger than the body, with a gap down to it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TitleLookTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val text = "Mercado\nleite\npão"

    private fun open() {
        app.note("Mercado.md", text)
        app.launch()
        rule.onNode(hasText("Mercado") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun fieldLayout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.single()
    }

    private fun px(sp: Float) = with(rule.density) { sp * fontScale * density }

    // TIT-01 AC 1 + AC 3: the title's line is the title's line height (with the gap); the body's lines keep theirs
    @Test
    fun titleLineIsTallerByTheLargerSizeAndTheGap() {
        open()
        val settings = Settings()
        val look = TitleLook.of(settings.fontSize, settings.lineHeight)
        val layout = fieldLayout()
        val title = layout.getLineBottom(0) - layout.getLineTop(0)
        val body = layout.getLineBottom(1) - layout.getLineTop(1)
        assertEquals(px(look.lineHeight.value), title, 1.5f)
        assertEquals(px(settings.fontSize * settings.lineHeight), body, 1.5f)
        assertTrue(title - body >= px(look.gap.value) - 1f)
    }

    // TIT-01 AC 4: the icon covers the title's text, not the gap below it
    @Test
    fun titleIconLeavesTheGapOut() {
        open()
        val settings = Settings()
        val look = TitleLook.of(settings.fontSize, settings.lineHeight)
        val layout = fieldLayout()
        val icon = rule.onNodeWithTag(LINE_INDICATOR_TAG).fetchSemanticsNode().boundsInRoot
        assertEquals(layout.getLineBottom(0) - layout.getLineTop(0) - px(look.gap.value), icon.height, 1.5f)
    }

    // TIT-01 AC 5: only the look changes, never the file
    @Test
    fun fileKeepsItsText() {
        open()
        rule.waitForIdle()
        assertEquals(text, File(tmp.root, "Thouthsky/Mercado.md").readText())
    }
}
