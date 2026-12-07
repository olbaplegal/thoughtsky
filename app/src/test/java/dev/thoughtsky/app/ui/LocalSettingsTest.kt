package dev.thoughtsky.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.thoughtsky.app.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class LocalSettingsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    // CFG-02: a raiz fornece as opções guardadas e acompanha cada mudança
    @Test
    fun rootProvidesTheStoredSettingsAndFollowsChanges() {
        val store = SettingsStore(
            File(tmp.root, "thoughtsky_settings.preferences_pb"),
            CoroutineScope(Dispatchers.Unconfined + SupervisorJob()),
        )
        runBlocking { store.update { it.copy(fontSize = 20) } }
        rule.setContent { ProvideSettings(store) { Text("tamanho ${LocalSettings.current.fontSize}") } }
        rule.onNodeWithText("tamanho 20").assertExists()

        runBlocking { store.update { it.copy(fontSize = 21) } }
        rule.onNodeWithText("tamanho 21").assertExists()
    }
}
