package dev.thoughtsky.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * NAV-01: screens slide (300 ms) and never fade. The clock is paused halfway through each
 * transition; every pixel of a screen must keep its exact color (no alpha < 1).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppTransitionsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var nav: NavHostController

    /** Two full-screen destinations of opposite colors, with the app's transitions. */
    private fun launchBlackAndWhite() {
        rule.setContent {
            nav = rememberNavController()
            NavHost(
                nav,
                startDestination = "black",
                enterTransition = AppTransitions.enter,
                exitTransition = AppTransitions.exit,
                popEnterTransition = AppTransitions.popEnter,
                popExitTransition = AppTransitions.popExit,
            ) {
                composable("black") { Box(Modifier.fillMaxSize().background(Color.Black).testTag("black")) }
                composable("white") { Box(Modifier.fillMaxSize().background(Color.White).testTag("white")) }
            }
        }
        rule.waitForIdle()
    }

    private fun left(tag: String) = rule.onNodeWithTag(tag).getBoundsInRoot().left
    private fun right(tag: String) = rule.onNodeWithTag(tag).getBoundsInRoot().right

    private fun pixel(x: Dp, y: Dp = 200.dp): Int {
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        val density = rule.activity.resources.displayMetrics.density
        return bitmap.getPixel((x.value * density).toInt(), (y.value * density).toInt())
    }

    // NAV-01 AC 1 + AC 3: abrir desliza da direita, sem mudar a opacidade
    @Test
    fun openingSlidesInFromTheRightWithoutFade() {
        launchBlackAndWhite()
        val screen = right("black")
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { nav.navigate("white") }
        rule.mainClock.advanceTimeBy(150)

        val whiteLeft = left("white")
        assertTrue("white should be mid-slide, was $whiteLeft", whiteLeft > 0.dp && whiteLeft < screen)
        assertTrue("black should move left, was ${left("black")}", left("black") < 0.dp)
        assertEquals(Color.White.toArgb(), pixel(screen - 2.dp))
        assertEquals(Color.Black.toArgb(), pixel(2.dp))

        rule.mainClock.advanceTimeBy(200)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(0.dp, left("white"))
    }

    // NAV-01 AC 2 + AC 3: voltar desliza para a direita revelando a anterior, sem fade
    @Test
    fun goingBackSlidesOutToTheRightWithoutFade() {
        launchBlackAndWhite()
        val screen = right("black")
        rule.runOnUiThread { nav.navigate("white") }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { nav.popBackStack() }
        rule.mainClock.advanceTimeBy(150)

        val whiteLeft = left("white")
        assertTrue("white should be mid-slide, was $whiteLeft", whiteLeft > 0.dp && whiteLeft < screen)
        assertTrue("black should come from the left, was ${left("black")}", left("black") < 0.dp)
        assertEquals(Color.White.toArgb(), pixel(screen - 2.dp))
        assertEquals(Color.Black.toArgb(), pixel(2.dp))

        rule.mainClock.advanceTimeBy(200)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(0.dp, left("black"))
        rule.onNodeWithTag("white").assertDoesNotExist()
    }

    // NAV-01 AC 1 + AC 2 no app: abrir uma nota e voltar deslizam (300 ms)
    @Test
    fun appOpensAndClosesNoteSliding() {
        val app = TestApp(rule, File(tmp.root, "Thoughtsky"))
        app.note("Ideia.md", "Ideia\nguardar")
        app.launch()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Ideia").performClick()
        rule.mainClock.advanceTimeBy(150)
        val midOpen = rule.onNodeWithContentDescription("Voltar").getBoundsInRoot().left

        rule.mainClock.advanceTimeBy(200)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        val settled = rule.onNodeWithContentDescription("Voltar").getBoundsInRoot().left
        assertTrue("editor should be mid-slide: $midOpen vs $settled", midOpen > settled + 50.dp)

        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.mainClock.advanceTimeBy(150)
        val midBack = rule.onNodeWithContentDescription("Voltar").getBoundsInRoot().left
        val menuMid = rule.onNodeWithContentDescription("Abrir tags").getBoundsInRoot().left
        assertTrue("editor should slide right: $midBack vs $settled", midBack > settled + 50.dp)
        rule.mainClock.advanceTimeBy(200)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        val menuSettled = rule.onNodeWithContentDescription("Abrir tags").getBoundsInRoot().left
        assertTrue("list should come from the left: $menuMid vs $menuSettled", menuMid < menuSettled)
        rule.onNodeWithContentDescription("Voltar").assertDoesNotExist()
    }
}
