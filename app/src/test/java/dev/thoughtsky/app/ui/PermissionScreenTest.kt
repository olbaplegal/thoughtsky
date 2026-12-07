package dev.thoughtsky.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import dev.thoughtsky.app.platform.AndroidStoragePermission
import dev.thoughtsky.app.platform.StoragePermission
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File

@RunWith(RobolectricTestRunner::class)
class PermissionScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    /** Simulated permission; the intent is the real one. */
    private inner class FakePermission(var granted: Boolean) : StoragePermission {
        override fun isGranted() = granted
        override fun requestIntent(): Intent = AndroidStoragePermission(rule.activity, root).requestIntent()
    }

    private lateinit var permission: FakePermission
    private val root by lazy { File(tmp.root, "Thoughtsky") }

    private fun launch(granted: Boolean) {
        permission = FakePermission(granted)
        val container = AppContainer(
            root, permission, Dispatchers.Unconfined,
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

    // PASTA-01 AC 1
    @Test
    fun withoutPermissionShowsPermissionScreen() {
        launch(granted = false)
        rule.onNodeWithText("Permitir acesso às notas").assertIsDisplayed()
        rule.onNodeWithText("Permitir").assertIsDisplayed()
    }

    // PASTA-01 AC 2
    @Test
    fun tappingAllowOpensAllFilesAccessSettingsForThisApp() {
        launch(granted = false)
        rule.onNodeWithText("Permitir").performClick()
        val started = shadowOf(rule.activity).nextStartedActivity
        assertEquals(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, started.action)
        assertEquals(Uri.parse("package:dev.thoughtsky.app"), started.data)
    }

    // PASTA-01 AC 3: volta com permissão concedida → cria a pasta e mostra a lista
    @Test
    fun comingBackWithPermissionCreatesFolderAndShowsList() {
        launch(granted = false)
        assertTrue(!root.exists())
        permission.granted = true
        leaveAndComeBack()
        assertTrue(File(root, ".lixeira").isDirectory)
        rule.onNodeWithTag(TOP_TITLE_TAG).assertIsDisplayed().assertTextEquals("Notas")
        assertEquals(0, rule.onAllNodesWithTextCount("Permitir acesso às notas"))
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
