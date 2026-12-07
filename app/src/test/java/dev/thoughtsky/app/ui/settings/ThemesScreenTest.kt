package dev.thoughtsky.app.ui.settings

import dev.thoughtsky.app.str
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.core.view.WindowCompat
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.domain.ThemeId
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.editor.EDITOR_FIELD_TAG
import dev.thoughtsky.app.ui.theme.colors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+notnight")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemesScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private val stored get() = app.container.settingsStore.settings.value

    private val order = listOf(ThemeId.PAPEL, ThemeId.NOITE, ThemeId.ARDOSIA, ThemeId.ALTO_CONTRASTE)

    @Before
    fun openThemes() {
        app.note("Ideia.md", "Ideia\nmais texto")
        app.launch()
        rule.runOnUiThread { app.navController.navigate(Routes.SETTINGS) }
        rule.waitForIdle()
        rule.runOnUiThread { app.navController.navigate(Routes.settings(SettingsSection.THEMES)) }
        rule.waitForIdle()
    }

    private fun assertStored(expected: Settings) {
        rule.waitUntil(5_000) { stored == expected }
        assertEquals(expected, stored)
        rule.waitForIdle()
    }

    private fun card(theme: ThemeId) = rule.onNodeWithTag(themeCardTag(theme))

    private fun inCard(theme: ThemeId) = hasAnyAncestor(hasTestTag(themeCardTag(theme)))

    private fun assertMarked(theme: ThemeId) {
        order.forEach {
            if (it == theme) card(it).performScrollTo().assertIsSelected() else card(it).performScrollTo().assertIsNotSelected()
        }
        rule.onNode(hasTestTag(THEME_CHECK_TAG) and inCard(theme), useUnmergedTree = true).assertExists()
        assertEquals(1, rule.onAllNodesWithTag(THEME_CHECK_TAG, useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    /** Every text and content description on the screen (merged and unmerged trees). */
    private fun allLabels(): List<String> = listOf(false, true).flatMap { unmerged ->
        rule.onAllNodes(SemanticsMatcher("any node") { true }, useUnmergedTree = unmerged).fetchSemanticsNodes().flatMap { node ->
            node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text } +
                node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
        }
    }

    /** The window drawn into a bitmap (captureToImage needs PixelCopy, which Robolectric lacks). */
    private fun screen(): Bitmap {
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        return bitmap
    }

    /** Color of the app background, sampled at the left edge halfway down the screen. */
    private fun appBackground(): Color = screen().let { Color(it.getPixel(1, it.height / 2)) }

    private fun lightStatusBarIcons(): Boolean {
        val window = rule.activity.window
        return WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars
    }

    private fun lightNavigationBarIcons(): Boolean {
        val window = rule.activity.window
        return WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars
    }

    private fun SemanticsNodeInteraction.textColor(): Color {
        val results = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(results)
        return results.single().layoutInput.style.color
    }

    // TEMA-02 AC 1: 4 cartões na ordem, cada um com o nome e a prévia nas cores do tema; o cartão
    // inteiro é um botão de opção com o nome do tema
    @Test
    fun showsTheFourThemeCardsInOrderWithPreview() {
        order.forEach { theme ->
            card(theme).performScrollTo().assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
                .assert(hasContentDescription(theme.label.str(), substring = false))
                .assertHasClickAction()
            rule.onNode(hasText(theme.label.str()) and inCard(theme), useUnmergedTree = true).assertIsDisplayed()
            val palette = theme.colors()
            val bounds = rule.onNodeWithTag(themePreviewTag(theme), useUnmergedTree = true).performScrollTo()
                .fetchSemanticsNode().boundsInWindow
            val pixel = Color(screen().getPixel(bounds.right.toInt() - 6, bounds.center.y.toInt()))
            assertEquals("${theme.label} preview background", palette.background, pixel)
            val text = rule.onNode(hasText("Ideias soltas") and hasAnyAncestor(hasTestTag(themePreviewTag(theme))), useUnmergedTree = true)
            assertEquals("${theme.label} preview text", palette.text, text.textColor())
        }
        // Reading order (no scrolling between the reads)
        val unscrolled = order.map { card(it).getBoundsInRoot().let { b -> b.top to b.left } }
        assertEquals(unscrolled.sortedWith(compareBy({ it.first }, { it.second })), unscrolled)
    }

    // TEMA-02 AC 1 (AD-005): nenhum botão ☀/☾ nem texto sobre modo claro ou escuro
    @Test
    fun hasNoLightOrDarkModeButtonsOrTexts() {
        order.forEach { card(it).performScrollTo() }
        val labels = allLabels()
        assertTrue("screen has labels", labels.contains(ThemeId.ARDOSIA.label.str()))
        listOf("modo claro", "modo escuro", "☀", "☾").forEach { banned ->
            assertTrue("no \"$banned\" in $labels", labels.none { it.contains(banned, ignoreCase = true) })
        }
        // Each card has exactly one click target: itself
        order.forEach { theme ->
            assertEquals(0, rule.onAllNodes(hasClickAction() and inCard(theme), useUnmergedTree = true).fetchSemanticsNodes().size)
        }
    }

    // TEMA-02 AC 2: Papel marcado por padrão (borda de destaque e check)
    @Test
    fun papelIsMarkedByDefault() {
        assertEquals(ThemeId.PAPEL, stored.theme)
        assertMarked(ThemeId.PAPEL)
        val papel = card(ThemeId.PAPEL).performScrollTo().fetchSemanticsNode().boundsInWindow
        val border = Color(screen().getPixel(papel.center.x.toInt(), papel.top.toInt() + 1))
        assertEquals("accent border on the card in use", ThemeId.PAPEL.colors().accent, border)
    }

    // TEMA-02 AC 2 + AC 3 + AC 5: tocar em Ardósia grava, marca e muda o app inteiro na hora, inclusive o editor
    @Test
    fun tappingArdosiaSavesMarksAndSwitchesTheWholeAppLive() {
        assertEquals(Color(0xFFFBFAF7), appBackground())
        card(ThemeId.ARDOSIA).performScrollTo().performClick()
        assertStored(Settings(theme = ThemeId.ARDOSIA))
        assertMarked(ThemeId.ARDOSIA)
        assertEquals(Color(0xFF1E2A2A), appBackground())

        rule.onNodeWithContentDescription("Fechar").performClick()
        rule.waitForIdle()
        assertEquals(Routes.NOTES, app.route)
        assertEquals(Color(0xFF1E2A2A), appBackground())

        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertIsDisplayed()
        assertEquals(Color(0xFF1E2A2A), appBackground())
    }

    // T11: os ícones das barras do sistema seguem a paleta, não o modo do Android
    @Test
    fun systemBarIconsFollowThePalette() {
        assertTrue("dark icons on Papel", lightStatusBarIcons())
        assertTrue(lightNavigationBarIcons())
        card(ThemeId.ARDOSIA).performScrollTo().performClick()
        assertStored(Settings(theme = ThemeId.ARDOSIA))
        assertFalse("light icons on Ardósia", lightStatusBarIcons())
        assertFalse(lightNavigationBarIcons())
        card(ThemeId.ALTO_CONTRASTE).performScrollTo().performClick()
        assertStored(Settings(theme = ThemeId.ALTO_CONTRASTE))
        assertTrue("dark icons on Alto contraste", lightStatusBarIcons())
    }

    // TEMA-02 AC 4 (Independent Test): no modo escuro do Android vale Papel por padrão e Ardósia ao escolher
    @Test
    @Config(qualifiers = "+night")
    fun inDarkSystemModeTheChosenThemeIsUsed() {
        assertEquals(Color(0xFFFBFAF7), appBackground())
        assertTrue("dark icons on Papel in dark mode", lightStatusBarIcons())
        assertMarked(ThemeId.PAPEL)
        card(ThemeId.ARDOSIA).performScrollTo().performClick()
        assertStored(Settings(theme = ThemeId.ARDOSIA))
        assertEquals(Color(0xFF1E2A2A), appBackground())
        assertFalse("light icons on Ardósia", lightStatusBarIcons())
    }
}
