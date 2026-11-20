package dev.thouthsky.app.ui.settings

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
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
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.domain.ThemeId
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.editor.EDITOR_FIELD_TAG
import dev.thouthsky.app.ui.theme.colors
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
@Config(qualifiers = "notnight")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemesScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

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

    private fun button(theme: ThemeId, description: String) =
        rule.onNode(hasContentDescription(description) and hasAnyAncestor(hasTestTag(themeCardTag(theme)))).performScrollTo()

    private fun sun(theme: ThemeId) = button(theme, "Usar no modo claro")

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

    // TEMA-02 AC 1: 4 cartões na ordem, cada um com o nome, a prévia nas cores do tema e ☀ ☾
    @Test
    fun showsTheFourThemeCardsInOrderWithPreviewAndButtons() {
        order.forEach { theme ->
            card(theme).performScrollTo().assertIsDisplayed()
            rule.onNode(hasText(theme.label) and hasAnyAncestor(hasTestTag(themeCardTag(theme)))).assertIsDisplayed()
            sun(theme).assertIsDisplayed()
            val palette = theme.colors()
            val bounds = rule.onNodeWithTag(themePreviewTag(theme)).performScrollTo().fetchSemanticsNode().boundsInWindow
            val pixel = Color(screen().getPixel(bounds.right.toInt() - 6, bounds.center.y.toInt()))
            assertEquals("${theme.label} preview background", palette.background, pixel)
            val text = rule.onNode(hasText(THEME_PREVIEW_TEXT) and hasAnyAncestor(hasTestTag(themePreviewTag(theme))), useUnmergedTree = true)
            assertEquals("${theme.label} preview text", palette.text, text.textColor())
        }
        // Reading order (no scrolling between the reads)
        val unscrolled = order.map { card(it).getBoundsInRoot().let { b -> b.top to b.left } }
        assertEquals(unscrolled.sortedWith(compareBy({ it.first }, { it.second })), unscrolled)
    }

    // TEMA-02 AC 2: Papel marcado por padrão
    @Test
    fun papelIsMarkedByDefault() {
        sun(ThemeId.PAPEL).assertIsSelected()
        order.filter { it != ThemeId.PAPEL }.forEach { sun(it).assertIsNotSelected() }
    }

    // TEMA-02 AC 3 + AC 5: ☀ em Ardósia (modo claro) muda o app inteiro na hora, inclusive o editor
    @Test
    fun choosingTheLightThemeSwitchesTheWholeAppLive() {
        assertEquals(Color(0xFFFBFAF7), appBackground())
        sun(ThemeId.ARDOSIA).performClick()
        assertStored(Settings(theme = ThemeId.ARDOSIA))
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
        sun(ThemeId.ARDOSIA).performClick()
        assertStored(Settings(theme = ThemeId.ARDOSIA))
        assertFalse("light icons on Ardósia in light mode", lightStatusBarIcons())
        assertFalse(lightNavigationBarIcons())
        sun(ThemeId.ALTO_CONTRASTE).performClick()
        assertStored(Settings(theme = ThemeId.ALTO_CONTRASTE))
        assertTrue("dark icons on Alto contraste", lightStatusBarIcons())
    }
}
