package dev.thoughtsky.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.thoughtsky.app.domain.ThemeId
import dev.thoughtsky.app.ui.editor.toEditorColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** LINK-01, LINK-05: the link color of each theme. */
class LinkColorTest {

    private fun contrast(a: Color, b: Color): Double {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05) / (dark + 0.05)
    }

    @Test
    fun linkHasAtLeast45To1OnBackgroundAndSurface() {
        ThemeId.entries.forEach { theme ->
            val colors = theme.colors()
            assertTrue("$theme background", contrast(colors.link, colors.background) >= 4.5)
            assertTrue("$theme surface", contrast(colors.link, colors.surface) >= 4.5)
        }
    }

    @Test
    fun linkIsNeitherTheAccentNorTheText() {
        ThemeId.entries.forEach { theme ->
            val colors = theme.colors()
            assertNotEquals("$theme accent", colors.accent, colors.link)
            assertNotEquals("$theme text", colors.text, colors.link)
        }
    }

    @Test
    fun linkIsPurple() {
        ThemeId.entries.forEach { theme ->
            val link = theme.colors().link
            assertTrue("$theme", link.blue > link.red && link.red > link.green)
        }
    }

    @Test
    fun editorColorsCarryTheLink() {
        ThemeId.entries.forEach { theme ->
            assertEquals("$theme", theme.colors().link, theme.colors().toEditorColors().link)
        }
    }
}
