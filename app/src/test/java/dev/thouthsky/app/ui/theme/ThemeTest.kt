package dev.thouthsky.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.font.FontFamily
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
    private fun themeColors(): Seen {
        var seen: Seen? = null
        rule.setContent {
            ThouthskyTheme {
                val scheme = MaterialTheme.colorScheme
                seen = Seen(scheme.background, scheme.onBackground, scheme.primary, MaterialTheme.typography.bodyLarge.fontFamily)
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
}
