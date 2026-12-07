package dev.thoughtsky.app.ui.settings

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import dev.thoughtsky.app.R
import dev.thoughtsky.app.str
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.Adjustment
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.domain.TextFont
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.theme.InterFamily
import dev.thoughtsky.app.ui.theme.LiterataFamily
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class TypographyScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private val stored get() = app.container.settingsStore.settings.value

    @Before
    fun openTypography() {
        app.launch()
        rule.runOnUiThread { app.navController.navigate(Routes.settings(SettingsSection.TYPOGRAPHY)) }
        rule.waitForIdle()
    }

    private fun assertStored(expected: Settings) {
        rule.waitUntil(5_000) { stored == expected }
        assertEquals(expected, stored)
        rule.waitForIdle()
    }

    private fun value(adjustment: Adjustment) = rule.onNodeWithTag(adjustmentValueTag(adjustment)).performScrollTo()
    private fun plus(adjustment: Adjustment) =
        rule.onNodeWithContentDescription(str(R.string.increase, adjustment.label.str().lowercase())).performScrollTo()
    private fun minus(adjustment: Adjustment) =
        rule.onNodeWithContentDescription(str(R.string.decrease, adjustment.label.str().lowercase())).performScrollTo()

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(results)
        return results.single()
    }

    private fun preview() = rule.onNodeWithTag(TYPOGRAPHY_PREVIEW_TAG, useUnmergedTree = true).performScrollTo()

    private fun chooseFont(font: TextFont) {
        rule.onNodeWithTag(TEXT_FONT_TAG).performScrollTo().performClick()
        rule.onNodeWithTag(textFontOptionTag(font)).performClick()
        rule.waitForIdle()
    }

    private fun shownFont() = rule.onNodeWithTag(TEXT_FONT_TAG).performScrollTo()

    // TIP-01 AC 1: o botão abre as 5 fontes, Literata marcada, cada nome escrito na própria fonte
    @Test
    fun listsTheFontsEachInItsOwnFont() {
        shownFont().assertTextEquals("Literata").performClick()
        val expected = listOf(
            "Literata" to LiterataFamily,
            "Inter" to InterFamily,
            "Sans do sistema" to FontFamily.SansSerif,
            "Serifa do sistema" to FontFamily.Serif,
            "Mono do sistema" to FontFamily.Monospace,
        )
        assertEquals(expected.map { it.first }, TextFont.entries.map { it.label.str() })
        val tops = TextFont.entries.zip(expected).map { (font, pair) ->
            val (name, family) = pair
            val text = rule.onNode(hasText(name) and hasAnyAncestor(hasTestTag(textFontOptionTag(font))), useUnmergedTree = true)
            assertEquals(name, family, text.layout().layoutInput.style.fontFamily)
            text.getBoundsInRoot().top
        }
        assertEquals(tops.sorted(), tops)
        rule.onNodeWithTag(textFontOptionTag(TextFont.LITERATA)).assertIsSelected()
        TextFont.entries.drop(1).forEach { rule.onNodeWithTag(textFontOptionTag(it)).assertIsNotSelected() }
    }

    // TIP-01 AC 1: escolher uma fonte grava e marca
    @Test
    fun choosingAFontSavesIt() {
        chooseFont(TextFont.SYSTEM_MONO)
        assertStored(Settings(font = TextFont.SYSTEM_MONO))
        shownFont().assertTextEquals("Mono do sistema")
        val shown = rule.onNode(hasText("Mono do sistema") and hasAnyAncestor(hasTestTag(TEXT_FONT_TAG)), useUnmergedTree = true)
        assertEquals(FontFamily.Monospace, shown.layout().layoutInput.style.fontFamily)
    }

    // TIP-01 AC 2: rótulos e valores atuais (padrões 17, 1,6 e 16)
    @Test
    fun showsTheCurrentValues() {
        rule.onNodeWithText("Tamanho da fonte").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Altura da linha").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Margens laterais").performScrollTo().assertIsDisplayed()
        value(Adjustment.FONT_SIZE).assertTextEquals("17")
        value(Adjustment.LINE_HEIGHT).assertTextEquals("1,6")
        value(Adjustment.MARGIN).assertTextEquals("16")
    }

    // TIP-01 AC 2 + edge case: + e − mudam o valor (gravado) e desabilitam nos limites 12..24
    @Test
    fun fontSizeStepsAndStopsAtTheLimits() {
        plus(Adjustment.FONT_SIZE).performClick()
        assertStored(Settings(fontSize = 18))
        value(Adjustment.FONT_SIZE).assertTextEquals("18")
        repeat(6) { plus(Adjustment.FONT_SIZE).performClick(); rule.waitForIdle() }
        assertStored(Settings(fontSize = 24))
        value(Adjustment.FONT_SIZE).assertTextEquals("24")
        plus(Adjustment.FONT_SIZE).assertIsNotEnabled()
        minus(Adjustment.FONT_SIZE).assertIsEnabled()

        repeat(12) { minus(Adjustment.FONT_SIZE).performClick(); rule.waitForIdle() }
        assertStored(Settings(fontSize = 12))
        value(Adjustment.FONT_SIZE).assertTextEquals("12")
        minus(Adjustment.FONT_SIZE).assertIsNotEnabled()
        plus(Adjustment.FONT_SIZE).assertIsEnabled()
    }

    // TIP-01 AC 2 + edge case: altura da linha 1,2..2,0 em passos de 0,1
    @Test
    fun lineHeightStepsAndStopsAtTheLimits() {
        repeat(4) { plus(Adjustment.LINE_HEIGHT).performClick(); rule.waitForIdle() }
        assertStored(Settings(lineHeight = 2.0f))
        value(Adjustment.LINE_HEIGHT).assertTextEquals("2,0")
        plus(Adjustment.LINE_HEIGHT).assertIsNotEnabled()

        repeat(8) { minus(Adjustment.LINE_HEIGHT).performClick(); rule.waitForIdle() }
        assertStored(Settings(lineHeight = 1.2f))
        value(Adjustment.LINE_HEIGHT).assertTextEquals("1,2")
        minus(Adjustment.LINE_HEIGHT).assertIsNotEnabled()
        plus(Adjustment.LINE_HEIGHT).assertIsEnabled()
    }

    // TIP-01 AC 2 + edge case: margens 8..48 em passos de 4
    @Test
    fun marginStepsAndStopsAtTheLimits() {
        minus(Adjustment.MARGIN).performClick()
        assertStored(Settings(margin = 12))
        minus(Adjustment.MARGIN).performClick()
        assertStored(Settings(margin = 8))
        value(Adjustment.MARGIN).assertTextEquals("8")
        minus(Adjustment.MARGIN).assertIsNotEnabled()

        repeat(10) { plus(Adjustment.MARGIN).performClick(); rule.waitForIdle() }
        assertStored(Settings(margin = 48))
        value(Adjustment.MARGIN).assertTextEquals("48")
        plus(Adjustment.MARGIN).assertIsNotEnabled()
        minus(Adjustment.MARGIN).assertIsEnabled()
    }

    // TIP-01 AC 3: a prévia muda na hora com fonte, tamanho, altura e margem
    @Test
    fun previewFollowsEveryAdjustment() {
        preview().layout().layoutInput.style.let {
            assertEquals(LiterataFamily, it.fontFamily)
            assertEquals(17.sp, it.fontSize)
            assertEquals(17 * 1.6f, it.lineHeight.value, 0.01f)
        }
        chooseFont(TextFont.INTER)
        repeat(3) { plus(Adjustment.FONT_SIZE).performClick(); rule.waitForIdle() }
        repeat(2) { plus(Adjustment.LINE_HEIGHT).performClick(); rule.waitForIdle() }
        repeat(4) { plus(Adjustment.MARGIN).performClick(); rule.waitForIdle() }
        assertStored(Settings(font = TextFont.INTER, fontSize = 20, lineHeight = 1.8f, margin = 32))

        preview().layout().layoutInput.style.let {
            assertEquals(InterFamily, it.fontFamily)
            assertEquals(20.sp, it.fontSize)
            assertEquals(20 * 1.8f, it.lineHeight.value, 0.01f)
        }
        val text = preview().getBoundsInRoot()
        val box = rule.onNodeWithTag(TYPOGRAPHY_PREVIEW_BOX_TAG).getBoundsInRoot()
        assertEquals(32f, (text.left - box.left).value, 0.5f)
        assertEquals(32f, (box.right - text.right).value, 0.5f)
    }

    // TIP-01 AC 5: Restaurar padrões volta fonte, tamanho, altura e margens (e só elas)
    @Test
    fun restoreDefaultsResetsTypographyOnly() {
        runBlocking {
            app.container.settingsStore.update {
                it.copy(font = TextFont.SYSTEM_SERIF, fontSize = 22, lineHeight = 1.3f, margin = 40, isoDates = true)
            }
        }
        rule.waitForIdle()
        value(Adjustment.FONT_SIZE).assertTextEquals("22")

        rule.onNodeWithText("Restaurar padrões").performScrollTo().performClick()
        assertStored(Settings(isoDates = true))
        value(Adjustment.FONT_SIZE).assertTextEquals("17")
        value(Adjustment.LINE_HEIGHT).assertTextEquals("1,6")
        value(Adjustment.MARGIN).assertTextEquals("16")
        shownFont().assertTextEquals("Literata")
    }
}
