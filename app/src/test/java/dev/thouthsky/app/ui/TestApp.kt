package dev.thouthsky.app.ui

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import dev.thouthsky.app.AppContainer
import dev.thouthsky.app.platform.StoragePermission
import dev.thouthsky.app.ui.theme.ThouthskyTheme
import kotlinx.coroutines.Dispatchers
import java.io.File

private object GrantedPermission : StoragePermission {
    override fun isGranted() = true
    override fun requestIntent() = Intent()
}

/** The whole app UI over a real temporary notes folder, with the permission granted. */
class TestApp(private val rule: AndroidComposeTestRule<*, ComponentActivity>, val root: File) {
    lateinit var navController: NavHostController
    val trashDir get() = File(root, ".lixeira")

    init {
        trashDir.mkdirs()
    }

    fun note(name: String, text: String, modified: Long = System.currentTimeMillis()) {
        File(root, name).apply { writeText(text) }.setLastModified(modified)
    }

    fun trashedNote(name: String, text: String, modified: Long = System.currentTimeMillis()) {
        File(trashDir, name).apply { writeText(text) }.setLastModified(modified)
    }

    /** [keyboard], when given, replaces the software keyboard controller seen by the app. */
    fun launch(keyboard: SoftwareKeyboardController? = null) {
        val container = AppContainer(root, GrantedPermission, Dispatchers.Unconfined)
        rule.setContent {
            navController = rememberNavController()
            val content = @Composable { ThouthskyTheme { AppNavHost(container, navController) } }
            if (keyboard == null) content() else CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard, content)
        }
        rule.waitForIdle()
    }

    val route get() = navController.currentBackStackEntry?.destination?.route

    fun argument(name: String) = navController.currentBackStackEntry?.arguments?.getString(name)

    fun count(text: String) = rule.onAllNodes(hasText(text)).fetchSemanticsNodes().size
}
