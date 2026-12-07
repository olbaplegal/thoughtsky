package dev.thoughtsky.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertTextEquals
import dev.thoughtsky.app.ui.notes.TOP_TITLE_TAG
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import dev.thoughtsky.app.AppContainer
import dev.thoughtsky.app.platform.FolderAccess
import dev.thoughtsky.app.data.FileStorage
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class PermissionScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    /** Simulated folder access: [picks] counts the times the system folder picker was asked for. */
    private class FakeFolder(var granted: Boolean) : FolderAccess {
        var picks = 0
        override fun isGranted() = granted
        override fun pick(onPicked: () -> Unit) {
            picks++
        }
        override fun folderName() = "Thoughtsky"
    }

    private lateinit var permission: FakeFolder
    private val root by lazy { File(tmp.root, "Thoughtsky") }

    private fun launch(granted: Boolean) {
        permission = FakeFolder(granted)
        val container = AppContainer(
            FileStorage(root), permission, Dispatchers.Unconfined,
            settingsFile = File(tmp.root, "thoughtsky_settings.preferences_pb"),
            texts = dev.thoughtsky.app.appTexts(),
        )
        rule.setContent { ThoughtskyTheme { AppNavHost(container) } }
    }

    private fun leaveAndComeBack() {
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    // PASTA-01 AC 1 (AD-011): sem pasta escolhida, a tela pede a pasta
    @Test
    fun withoutFolderShowsTheScreenThatAsksForIt() {
        launch(granted = false)
        rule.onNodeWithText("Escolher a pasta das notas").assertIsDisplayed()
        rule.onNodeWithText("Escolher pasta").assertIsDisplayed()
    }

    // PASTA-01 AC 2 (AD-011): o botão abre o seletor de pastas do Android
    @Test
    fun tappingTheButtonOpensTheFolderPicker() {
        launch(granted = false)
        rule.onNodeWithText("Escolher pasta").performClick()
        assertEquals(1, permission.picks)
    }

    // PASTA-01 AC 3: volta com a pasta escolhida → cria a lixeira e mostra a lista
    @Test
    fun comingBackWithPermissionCreatesFolderAndShowsList() {
        launch(granted = false)
        assertTrue(!root.exists())
        permission.granted = true
        leaveAndComeBack()
        assertTrue(File(root, ".lixeira").isDirectory)
        rule.onNodeWithTag(TOP_TITLE_TAG).assertIsDisplayed().assertTextEquals("Notas")
        assertEquals(0, rule.onAllNodesWithTextCount("Escolher a pasta das notas"))
    }

    // PASTA-01 AC 3 + NOTA-05 AC 9: com permissão mostra a lista com as notas da pasta
    @Test
    fun withPermissionShowsNotesOfTheFolder() {
        root.mkdirs()
        File(root, "Reunião de sexta.md").writeText("Reunião de sexta\npauta")
        launch(granted = true)
        rule.onNodeWithText("Reunião de sexta").assertIsDisplayed()
    }

    // NOTA-05 AC 12: voltar ao primeiro plano relê a pasta
    @Test
    fun resumingRereadsTheFolder() {
        root.mkdirs()
        launch(granted = true)
        File(root, "Vinda do Syncthing.md").writeText("Vinda do Syncthing\noi")
        rule.waitForIdle()
        assertEquals(0, rule.onAllNodesWithTextCount("Vinda do Syncthing"))
        leaveAndComeBack()
        rule.onNodeWithText("Vinda do Syncthing").assertIsDisplayed()
    }

    private fun androidx.compose.ui.test.junit4.ComposeTestRule.onAllNodesWithTextCount(text: String) =
        onAllNodes(androidx.compose.ui.test.hasText(text)).fetchSemanticsNodes().size
}
