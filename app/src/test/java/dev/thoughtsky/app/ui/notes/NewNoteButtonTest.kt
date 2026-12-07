package dev.thoughtsky.app.ui.notes

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import dev.thoughtsky.app.domain.ThemeId
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.theme.colors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
class NewNoteButtonTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    // VIS-03 AC 1: "Nova nota" é um círculo de 56 dp na cor de destaque, com o lápis
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun newNoteButtonIsA56dpAccentCircle() {
        app.launch()
        val button = rule.onNodeWithTag(NEW_NOTE_BUTTON_TAG).assertWidthIsEqualTo(56.dp).assertHeightIsEqualTo(56.dp)
        val bounds = button.fetchSemanticsNode().boundsInRoot
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        val palette = ThemeId.PAPEL.colors()
        val px = bounds.width / 56f
        // Halfway between the icon and the edge, on the left: inside the circle, accent color.
        assertEquals(palette.accent.toArgb(), bitmap.getPixel((bounds.left + 6 * px).toInt(), bounds.center.y.toInt()))
        // 7 dp in from the corner on the diagonal: outside a circle (29.7 dp from the center, past
        // the antialiased edge), inside a rounded square with corners of 20 dp (the old button).
        val corner = bitmap.getPixel((bounds.left + 7 * px).toInt(), (bounds.top + 7 * px).toInt())
        assertNotEquals(palette.accent.toArgb(), corner)
        assertEquals(palette.background.toArgb(), corner)
    }
}
