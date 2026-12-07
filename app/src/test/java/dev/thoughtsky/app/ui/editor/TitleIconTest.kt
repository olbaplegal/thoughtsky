package dev.thoughtsky.app.ui.editor

import dev.thoughtsky.app.str
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** EDTOP-01 AC 7: the 8 title icon styles are ready, each fits the icon gutter, and Barras finas is the default. */
@RunWith(RobolectricTestRunner::class)
class TitleIconTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun thereAreTheEightStylesOfTheCanvas() {
        assertEquals(
            listOf("Atual", "Barras finas", "H1", "H₁", "#", "T", "Etiqueta H1", "¶"),
            TitleIconStyle.entries.map { it.label.str() },
        )
    }

    @Test
    fun defaultIsThinBars() {
        assertEquals(TitleIconStyle.THIN_BARS, TitleIconStyle.Default)
    }

    @Test
    fun everyStyleDrawsInsideTheGutter() {
        var style by mutableStateOf(TitleIconStyle.Default)
        rule.setContent { Box(Modifier.testTag("icon")) { TitleIcon(style, Color.Gray) } }
        val gutter = with(rule.density) { INDICATOR_GUTTER.toPx() }
        for (s in TitleIconStyle.entries) {
            rule.runOnIdle { style = s }
            val bounds = rule.onNodeWithTag("icon").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("${s.label.str()} must have a size", bounds.width > 0f && bounds.height > 0f)
            assertTrue("${s.label.str()} must fit the gutter", bounds.width <= gutter - with(rule.density) { 4.dp.toPx() })
        }
    }
}
