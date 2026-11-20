package dev.thouthsky.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.font.FontFamily
import dev.thouthsky.app.domain.ThemeId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ThemeTest {

    @get:Rule
    val rule = createComposeRule()

    private class Seen(val background: Color, val text: Color, val accent: Color, val bodyFont: FontFamily?)

    /** Colors and body font the theme provides when following the system mode. */
    private fun themeColors(light: ThemeId? = null, dark: ThemeId? = null): Seen {
        var seen: Seen? = null
        rule.setContent {
            val content = @Composable {
                val scheme = MaterialTheme.colorScheme
                seen = Seen(scheme.background, scheme.onBackground, scheme.primary, MaterialTheme.typography.bodyLarge.fontFamily)
            }
            if (light == null && dark == null) {
                ThouthskyTheme(content = content)
            } else {
                ThouthskyTheme(light ?: ThemeId.PAPEL, dark ?: ThemeId.NOITE, content = content)
            }
        }
        rule.waitForIdle()
        return seen!!
    }

    // TEMA-01 AC 1 + AC 4 (Inter na interface)
    @Test
    @Config(qualifiers = "notnight")
    fun lightSystemModeUsesPapel() {
        val seen = themeColors()
        assertEquals(Color(0xFFFBFAF7), seen.background)
        assertEquals(Color(0xFF1F2026), seen.text)
        assertEquals(Color(0xFF3F5BD9), seen.accent)
        assertEquals(InterFamily, seen.bodyFont)
    }

    // TEMA-01 AC 2
    @Test
    @Config(qualifiers = "night")
    fun darkSystemModeUsesNoite() {
        val seen = themeColors()
        assertEquals(Color(0xFF1C1D21), seen.background)
        assertEquals(Color(0xFFE8E8EA), seen.text)
        assertEquals(Color(0xFF8FA2FF), seen.accent)
        assertEquals(InterFamily, seen.bodyFont)
    }

    // TEMA-02 AC 4: Ardósia escolhida para o modo escuro → fundo, texto e destaque dela no modo escuro
    @Test
    @Config(qualifiers = "night")
    fun ardosiaForDarkModeIsUsedInDarkMode() {
        val seen = themeColors(dark = ThemeId.ARDOSIA)
        assertEquals(Color(0xFF1E2A2A), seen.background)
        assertEquals(Color(0xFFE3ECEA), seen.text)
        assertEquals(Color(0xFF9ED8CF), seen.accent)
        assertEquals(InterFamily, seen.bodyFont)
    }

    // TEMA-02 AC 4: o tema do modo escuro não muda o modo claro
    @Test
    @Config(qualifiers = "notnight")
    fun darkModeChoiceLeavesLightModeAlone() {
        val seen = themeColors(dark = ThemeId.ARDOSIA)
        assertEquals(Color(0xFFFBFAF7), seen.background)
    }

    // TEMA-02 AC 3: Alto contraste escolhido para o modo claro → fundo, texto e destaque dele no modo claro
    @Test
    @Config(qualifiers = "notnight")
    fun altoContrasteForLightModeIsUsedInLightMode() {
        val seen = themeColors(light = ThemeId.ALTO_CONTRASTE)
        assertEquals(Color(0xFFFFFFFF), seen.background)
        assertEquals(Color(0xFF000000), seen.text)
        assertEquals(Color(0xFF1C3FBF), seen.accent)
    }

    // TEMA-02 AC 3: o tema do modo claro não muda o modo escuro
    @Test
    @Config(qualifiers = "night")
    fun lightModeChoiceLeavesDarkModeAlone() {
        val seen = themeColors(light = ThemeId.ALTO_CONTRASTE)
        assertEquals(Color(0xFF1C1D21), seen.background)
    }

    // TEMA-02 edge case: o mesmo tema nos dois modos (um tema escuro no modo claro)
    @Test
    @Config(qualifiers = "notnight")
    fun sameThemeInBothModesWorksInLightMode() {
        val seen = themeColors(light = ThemeId.ARDOSIA, dark = ThemeId.ARDOSIA)
        assertEquals(Color(0xFF1E2A2A), seen.background)
        assertEquals(Color(0xFFE3ECEA), seen.text)
    }

    @Test
    @Config(qualifiers = "night")
    fun sameThemeInBothModesWorksInDarkMode() {
        val seen = themeColors(light = ThemeId.ARDOSIA, dark = ThemeId.ARDOSIA)
        assertEquals(Color(0xFF1E2A2A), seen.background)
        assertEquals(Color(0xFFE3ECEA), seen.text)
    }

    // TEMA-02 AC 1: cada tema tem a sua paleta
    @Test
    fun eachThemeIdHasItsPalette() {
        assertEquals(PapelColors, ThemeId.PAPEL.colors())
        assertEquals(NoiteColors, ThemeId.NOITE.colors())
        assertEquals(Color(0xFF1E2A2A), ThemeId.ARDOSIA.colors().background)
        assertEquals(Color(0xFFFFFFFF), ThemeId.ALTO_CONTRASTE.colors().background)
    }
}
