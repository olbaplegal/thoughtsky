package dev.thouthsky.app.ui.notes

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.longClick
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

/** LIX-01 from the list (SEL-04: no more swiping; the long press reaches the trash). */
@RunWith(RobolectricTestRunner::class)
class TrashFromListTest {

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

    private fun trashFromList(title: String) {
        rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performTouchInput { longClick() }
        rule.waitForIdle()
        // SEL-01: the long press selects the note; its actions are in the selection bar's ⋮.
        rule.onNodeWithContentDescription(MORE_OPTIONS_DESCRIPTION).performClick()
        rule.waitForIdle()
        // With the clock paused, let the menu open.
        if (!rule.mainClock.autoAdvance) rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Mover para lixeira").performClick()
        rule.waitForIdle()
    }

    // LIX-01 AC 1 (SEL-04: pelo toque longo, não por deslizar) + AC 2
    @Test
    fun trashMovesFileToTrashAndShowsUndoMessage() {
        trashFromList("Ideia")

        assertFalse(File(app.root, "Ideia.md").exists())
        assertEquals("Ideia\nguardar", File(app.trashDir, "Ideia.md").readText())
        assertEquals(0, app.count("Ideia"))
        rule.onNodeWithText("Nota movida para a lixeira").assertIsDisplayed()
        rule.onNodeWithText("Desfazer").assertIsDisplayed()
    }

    // LIX-01 AC 3
    @Test
    fun undoPutsFileBackWithSameName() {
        trashFromList("Ideia")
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
        trashFromList("Ideia")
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
