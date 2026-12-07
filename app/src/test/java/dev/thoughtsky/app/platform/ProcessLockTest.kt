package dev.thoughtsky.app.platform

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import dev.thoughtsky.app.ui.TestApp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** LOCK-02 AC 6 through the app container: the whole app going to the background locks every note. */
@RunWith(RobolectricTestRunner::class)
class ProcessLockTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun appGoingToBackgroundLocksEverything() {
        val app = TestApp(rule, File(tmp.root, "Thoughtsky"))
        app.launch()
        app.container.lockSession.unlock("Segredo.md")

        app.goToBackground()
        assertFalse(app.container.lockSession.isUnlocked("Segredo.md"))

        app.comeBack()
        app.container.lockSession.unlock("Segredo.md")
        assertTrue(app.container.lockSession.isUnlocked("Segredo.md"))
    }
}
