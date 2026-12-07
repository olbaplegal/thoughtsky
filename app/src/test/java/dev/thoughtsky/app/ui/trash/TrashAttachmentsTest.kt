package dev.thoughtsky.app.ui.trash

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** ANX-01, ANX-02: attachments of a note in the trash. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TrashAttachmentsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private fun openTrashedNote() {
        File(app.root, "anexos").apply { mkdirs() }.resolve("foto.jpg").writeBytes(byteArrayOf(1, 2, 3))
        app.trashedNote("Velha.md", "Velha\nantes\n![](anexos/foto.jpg)\ndepois")
        app.launch()
        app.openTrash()
        rule.onNode(hasText("Velha")).performClick()
        rule.waitForIdle()
        assertEquals(Routes.TRASH_NOTE, app.route)
    }

    @Test
    fun showsTheImageAndTheTextAround() {
        openTrashedNote()
        rule.onNodeWithTag("attachment_image:foto.jpg").assertIsDisplayed()
        rule.onNodeWithText("Velha\nantes").assertIsDisplayed()
        rule.onNodeWithText("depois").assertIsDisplayed()
    }

    @Test
    fun tapOpensTheFile() {
        openTrashedNote()
        rule.onNodeWithTag("attachment_image:foto.jpg").performClick()
        assertEquals(listOf("foto.jpg"), app.fileOpener.opened.map { it.name })
    }

    @Test
    fun longPressShowsNoMenu() {
        openTrashedNote()
        rule.onNodeWithTag("attachment_image:foto.jpg").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithText("Remover da nota").assertDoesNotExist()
        rule.onNodeWithText("Abrir").assertDoesNotExist()
    }
}
