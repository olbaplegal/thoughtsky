package dev.thouthsky.app.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import dev.thouthsky.app.ui.TestApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class SwipeToTrashTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    @Before
    fun givenNotes() {
        app.note("Ideia.md", "Ideia\nguardar", 2_000_000L)
        app.note("Livro.md", "Livro\nler", 1_000_000L)
        app.launch()
    }

    private fun swipeAndTapTrash(title: String) {
        rule.onNode(hasText(title)).performTouchInput { swipeLeft() }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Mover para lixeira").performClick()
        rule.waitForIdle()
    }

    // LIX-01 AC 1 + AC 2
    @Test
    fun swipeAndTrashMovesFileToTrashAndShowsUndoMessage() {
        swipeAndTapTrash("Ideia")

        assertFalse(File(app.root, "Ideia.md").exists())
        assertEquals("Ideia\nguardar", File(app.trashDir, "Ideia.md").readText())
        assertEquals(0, app.count("Ideia"))
        rule.onNodeWithText("Nota movida para a lixeira").assertIsDisplayed()
        rule.onNodeWithText("Desfazer").assertIsDisplayed()
    }

    // LIX-01 AC 3
    @Test
    fun undoPutsFileBackWithSameName() {
        swipeAndTapTrash("Ideia")
        rule.onNodeWithText("Desfazer").performClick()
        rule.waitForIdle()

        assertEquals("Ideia\nguardar", File(app.root, "Ideia.md").readText())
        assertFalse(File(app.trashDir, "Ideia.md").exists())
        rule.onNode(hasText("Ideia")).assertIsDisplayed()
        assertEquals(0, app.count("Nota movida para a lixeira"))
    }

    // LIX-01 AC 2: a mensagem com "Desfazer" fica 4 s
    @Test
    fun undoMessageStaysForFourSeconds() {
        rule.mainClock.autoAdvance = false
        swipeAndTapTrash("Ideia")
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText("Desfazer").assertIsDisplayed()

        rule.mainClock.advanceTimeBy(2_800)
        rule.onNodeWithText("Desfazer").assertIsDisplayed()

        rule.mainClock.advanceTimeBy(1_000)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals(0, app.count("Nota movida para a lixeira"))
        assertTrue(File(app.trashDir, "Ideia.md").exists())
    }
}
