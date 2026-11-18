package dev.thouthsky.app.ui.trash

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.notes.DRAWER_TRASH_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class TrashScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    /** Opens "Lixeira" from the drawer, as the user does. */
    private fun openTrash() {
        app.launch()
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(DRAWER_TRASH_TAG).performClick()
        rule.waitForIdle()
        assertEquals(Routes.TRASH, app.route)
    }

    private fun listedTitles(): List<String> =
        rule.onNodeWithTag(TRASH_LIST_TAG).onChildren().fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.Text].first().text }

    // LIX-02 AC 4
    @Test
    fun listsNotesOfTheTrashFolder() {
        app.note("Viva.md", "Viva\nfica na pasta")
        app.trashedNote("Velha.md", "Velha\njogada fora", 2_000_000L)
        app.trashedNote("Antiga.md", "Antiga\nmais ainda", 1_000_000L)
        openTrash()
        assertEquals(listOf("Velha", "Antiga"), listedTitles())
    }

    // LIX-02 AC 8: pede confirmação e só então apaga os .md da lixeira
    @Test
    fun emptyTrashAsksForConfirmationThenDeletesMdFiles() {
        app.trashedNote("Velha.md", "Velha")
        File(app.trashDir, "outro.txt").writeText("não é nota")
        openTrash()

        rule.onNodeWithText("Esvaziar lixeira").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Esvaziar lixeira?").assertIsDisplayed()
        assertTrue(File(app.trashDir, "Velha.md").exists())

        rule.onNodeWithText("Esvaziar").performClick()
        rule.waitForIdle()
        assertFalse(File(app.trashDir, "Velha.md").exists())
        assertTrue(File(app.trashDir, "outro.txt").exists())
        rule.onNodeWithText("Céu limpo por aqui").assertIsDisplayed()
    }

    // LIX-02 AC 8: cancelar não apaga
    @Test
    fun cancellingTheConfirmationKeepsTheNotes() {
        app.trashedNote("Velha.md", "Velha")
        openTrash()
        rule.onNodeWithText("Esvaziar lixeira").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Cancelar").performClick()
        rule.waitForIdle()
        assertTrue(File(app.trashDir, "Velha.md").exists())
        assertEquals(listOf("Velha"), listedTitles())
    }

    // LIX-02 AC 9
    @Test
    fun emptyTrashShowsClearSky() {
        openTrash()
        rule.onNodeWithText("Céu limpo por aqui").assertIsDisplayed()
        rule.onNodeWithText("A lixeira está vazia.").assertIsDisplayed()
    }
}
