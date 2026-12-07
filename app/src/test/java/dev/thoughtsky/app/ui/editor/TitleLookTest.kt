package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.onNodeWithContentDescription
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.editor.TitleLook
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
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

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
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
    fun titleLineHasTheTitleLineHeightWithTheGap() {
        open()
        val settings = Settings()
        val look = TitleLook.of(settings.fontSize, settings.lineHeight)
        val layout = fieldLayout()
        val title = layout.getLineBottom(0) - layout.getLineTop(0)
        val body = layout.getLineBottom(1) - layout.getLineTop(1)
        assertEquals(px(look.lineHeight.value), title, 1.5f)
        assertEquals(px(settings.fontSize * settings.lineHeight), body, 1.5f)
    }

    // TIT-01 AC 4: the icon covers the title's text, not the gap below it
    @Test
    fun titleIconLeavesTheGapOut() {
        open()
        val settings = Settings()
        val look = TitleLook.of(settings.fontSize, settings.lineHeight)
        val layout = fieldLayout()
        // Its whole size: once the note goes up to center the title on the icon, part of it can be above the screen's top.
        val icon = rule.onNodeWithTag(LINE_INDICATOR_TAG).fetchSemanticsNode().size
        assertEquals(layout.getLineBottom(0) - layout.getLineTop(0) - px(look.gap.value), icon.height.toFloat(), 1.5f)
    }

    // TIT-01 AC 4: o meio do ícone fica no meio das letras minúsculas do título: acima da linha de base,
    // a menos de meia letra dela (a altura exata do "x" depende da fonte; conferida no celular)
    @Test
    fun titleIconIsOnTheMiddleOfTheLowercaseLetters() {
        open()
        val field = rule.onNodeWithTag(EDITOR_FIELD_TAG).fetchSemanticsNode().positionInRoot
        val baseline = field.y + fieldLayout().getLineBaseline(0)
        val icon = rule.onNodeWithTag(TITLE_ICON_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val size = px(TitleLook.of(Settings().fontSize, Settings().lineHeight).fontSize.value)
        assertTrue("icon middle ${icon.center.y}, baseline $baseline, size $size", icon.center.y < baseline && icon.center.y > baseline - size * 0.5f)
    }

    // TIT-01 AC 5: only the look changes, never the file
    @Test
    fun fileKeepsItsText() {
        open()
        rule.waitForIdle()
        assertEquals(text, File(tmp.root, "Thoughtsky/Mercado.md").readText())
    }

    private fun iconBounds() = rule.onNodeWithTag(LINE_INDICATOR_TAG).fetchSemanticsNode().boundsInRoot

    // TIT-01 AC 4: o ícone não muda de lugar quando a primeira letra é digitada numa nota nova
    @Test
    fun titleIconStaysPutOnTheFirstLetter() {
        app.launch()
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
        val empty = iconBounds()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("su")
        rule.waitForIdle()
        val typed = iconBounds()
        assertEquals(empty.top, typed.top, 0.5f)
        assertEquals(empty.height, typed.height, 0.5f)
    }

    private fun fieldBounds() = rule.onNodeWithTag(EDITOR_FIELD_TAG).fetchSemanticsNode().boundsInRoot

    private fun selection() = rule.onNodeWithTag(EDITOR_FIELD_TAG).fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]

    private fun tapField(x: Float, y: Float) {
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTouchInput { click(Offset(x, y)) }
        rule.waitForIdle()
    }

    // TIT-02: tocar na linha do título depois do texto põe o cursor no fim do título, não no corpo
    @Test
    fun tapPastTheTitleTextPutsTheCursorAtTheEndOfTheTitle() {
        open()
        val layout = fieldLayout()
        tapField(fieldBounds().width - 10f, (layout.getLineTop(0) + layout.getLineBottom(0)) / 2)
        assertEquals(TextRange("Mercado".length), selection())
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("!")
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Mercado!\nleite\npão")
    }

    // TIT-03: numa nota só com título, tocar abaixo do texto abre a primeira linha do corpo
    @Test
    fun tapBelowATitleOnlyNoteStartsTheBody() {
        app.note("Ideia.md", "Ideia")
        app.launch()
        rule.onNode(hasText("Ideia") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
        val layout = fieldLayout()
        val textBottom = layout.getLineBottom(layout.lineCount - 1)
        assertTrue("the field reaches below the text", fieldBounds().height > textBottom + 100f)
        tapField(fieldBounds().width / 2, textBottom + 60f)
        assertEquals(TextRange("Ideia\n".length), selection())
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("corpo")
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Ideia\ncorpo")
    }

    // TIT-03: com corpo, tocar abaixo do texto põe o cursor no fim, sem linha nova
    @Test
    fun tapBelowTheTextGoesToTheEndOfTheBody() {
        open()
        val layout = fieldLayout()
        tapField(fieldBounds().width / 2, layout.getLineBottom(layout.lineCount - 1) + 60f)
        assertEquals(TextRange(text.length), selection())
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(text)
    }

    @Test
    fun toBodyAddsALineOnlyWhenThereIsNoBody() {
        assertEquals(TextFieldValue("su\n", TextRange(3)), toBody(TextFieldValue("su", TextRange(1))))
        assertEquals(TextFieldValue("\n", TextRange(1)), toBody(TextFieldValue("")))
        assertEquals(TextFieldValue("su\nab", TextRange(5)), toBody(TextFieldValue("su\nab", TextRange(0))))
    }

    private fun cursor() = rule.onNodeWithTag(EDITOR_FIELD_TAG).fetchSemanticsNode().config.getOrElseNullable(TextCursorRect) { null }

    // TIT-04: no título, o cursor tem a altura da fonte do título, não a da linha (que inclui o espaço)
    @Test
    fun cursorInTheTitleIsAsTallAsItsFont() {
        open()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInputSelection(TextRange(3))
        rule.waitForIdle()
        val layout = fieldLayout()
        val rect = cursor()!!
        val settings = Settings()
        val look = TitleLook.of(settings.fontSize, settings.lineHeight)
        // Not the line's height, which includes the gap down to the body. (Robolectric's font is taller
        // than its size, so how the cursor compares with the text part of the line is left to the device.)
        assertTrue("cursor ${rect.height} as tall as the line", rect.height < layout.getLineBottom(0) - layout.getLineTop(0))
        assertTrue(rect.height > px(look.fontSize.value) * 0.9f)
        assertTrue(rect.top >= layout.getLineTop(0) && rect.bottom <= layout.getLineBaseline(0) + px(look.fontSize.value) * 0.5f)
    }

    // TIT-04: na linha vazia do corpo logo depois do título, o cursor tem a altura da fonte do corpo
    @Test
    fun cursorOnTheEmptyBodyLineIsAsTallAsTheBodyFont() {
        app.launch()
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("eu\n")
        rule.waitForIdle()
        val rect = cursor()!!
        val settings = Settings()
        assertTrue("cursor ${rect.height}", rect.height < px(settings.fontSize * 1.5f))
        assertTrue(rect.height > px(settings.fontSize.toFloat()) * 0.9f)
        val layout = fieldLayout()
        assertTrue("below the title", rect.top >= layout.getLineBottom(0) - 0.5f)
    }

    @Test
    fun noCursorWithoutFocus() {
        open()
        assertEquals(null, cursor())
    }

    // TIT-04: digitando e apagando no fim do título, o cursor fica na linha do título
    @Test
    fun cursorStaysOnTheTitleWhileTypingAndDeletingThere() {
        open()
        val field = rule.onNodeWithTag(EDITOR_FIELD_TAG)
        field.performTextInputSelection(TextRange("Mercado".length))
        field.performTextInput("s")
        rule.waitForIdle()
        var layout = fieldLayout()
        assertTrue(cursor()!!.bottom <= layout.getLineBottom(0))
        field.performKeyInput { pressKey(androidx.compose.ui.input.key.Key.Backspace) }
        rule.waitForIdle()
        layout = fieldLayout()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(text)
        assertTrue(cursor()!!.bottom <= layout.getLineBottom(0))
    }
}
