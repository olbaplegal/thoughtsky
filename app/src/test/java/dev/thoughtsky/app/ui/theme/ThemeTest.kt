package dev.thoughtsky.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.font.FontFamily
import dev.thoughtsky.app.domain.ThemeId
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

    /** Colors and body font the theme provides; [theme] null uses the default. */
    private fun themeColors(theme: ThemeId? = null): Seen {
        var seen: Seen? = null
        rule.setContent {
            val content = @Composable {
                val scheme = MaterialTheme.colorScheme
                seen = Seen(scheme.background, scheme.onBackground, scheme.primary, MaterialTheme.typography.bodyLarge.fontFamily)
            }
            if (theme == null) ThoughtskyTheme(content = content) else ThoughtskyTheme(theme, content = content)
        }
        rule.waitForIdle()
        return seen!!
    }

    private fun assertPapel(seen: Seen) {
        assertEquals(Color(0xFFFBFAF7), seen.background)
        assertEquals(Color(0xFF1F2026), seen.text)
        assertEquals(Color(0xFF3F5BD9), seen.accent)
        assertEquals(InterFamily, seen.bodyFont)
    }

    private fun assertArdosia(seen: Seen) {
        assertEquals(Color(0xFF1E2A2A), seen.background)
        assertEquals(Color(0xFFE3ECEA), seen.text)
        assertEquals(Color(0xFF9ED8CF), seen.accent)
        assertEquals(InterFamily, seen.bodyFont)
    }

    // TEMA-01 AC 1 + AC 4 (Inter na interface): Papel por padrão no modo claro
    @Test
    @Config(qualifiers = "+notnight")
    fun defaultIsPapelInLightSystemMode() = assertPapel(themeColors())

    // TEMA-01 AC 1 + TEMA-02 AC 4: Papel por padrão também no modo escuro do Android
    @Test
    @Config(qualifiers = "+night")
    fun defaultIsPapelInDarkSystemMode() = assertPapel(themeColors())

    // TEMA-01 AC 2: Noite escolhido → fundo, texto e destaque dele
    @Test
    @Config(qualifiers = "+notnight")
    fun noiteHasItsColors() {
        val seen = themeColors(ThemeId.NOITE)
        assertEquals(Color(0xFF1C1D21), seen.background)
        assertEquals(Color(0xFFE8E8EA), seen.text)
        assertEquals(Color(0xFF8FA2FF), seen.accent)
        assertEquals(InterFamily, seen.bodyFont)
    }

    // TEMA-02 AC 4: Ardósia escolhida vale no modo claro do Android
    @Test
    @Config(qualifiers = "+notnight")
    fun chosenArdosiaInLightSystemMode() = assertArdosia(themeColors(ThemeId.ARDOSIA))

    // TEMA-02 AC 4: Ardósia escolhida vale no modo escuro do Android
    @Test
    @Config(qualifiers = "+night")
    fun chosenArdosiaInDarkSystemMode() = assertArdosia(themeColors(ThemeId.ARDOSIA))

    // TEMA-02 AC 4: Alto contraste (claro) escolhido vale no modo escuro do Android
    @Test
    @Config(qualifiers = "+night")
    fun chosenAltoContrasteInDarkSystemMode() {
        val seen = themeColors(ThemeId.ALTO_CONTRASTE)
        assertEquals(Color(0xFFFFFFFF), seen.background)
        assertEquals(Color(0xFF000000), seen.text)
        assertEquals(Color(0xFF1C3FBF), seen.accent)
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
