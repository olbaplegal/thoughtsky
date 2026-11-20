package dev.thouthsky.app.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.notes.DRAWER_TAG
import dev.thouthsky.app.ui.notes.DRAWER_TRASH_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    @Before
    fun launch() {
        app.note("Ideia.md", "Ideia\n#ideias")
        app.launch()
    }

    private fun openDrawer() {
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
    }

    private fun openSettings() {
        openDrawer()
        rule.onNodeWithContentDescription("Configurações").performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun title() = rule.onNodeWithTag(SETTINGS_TITLE_TAG)

    // CFG-01 AC 1: botão circular "Configurações" no rodapé da gaveta, à direita
    @Test
    fun drawerHasTheSettingsButtonInTheFooterOnTheRight() {
        openDrawer()
        val drawer = rule.onNodeWithTag(DRAWER_TAG).getBoundsInRoot()
        val button = rule.onNodeWithContentDescription("Configurações").performScrollTo().assertIsDisplayed().getBoundsInRoot()
        val trash = rule.onNodeWithTag(DRAWER_TRASH_TAG).getBoundsInRoot()
        assertTrue("below the drawer items", button.top > trash.bottom)
        assertTrue("at the bottom of the drawer", drawer.bottom - button.bottom < 80.dp)
        assertTrue("on the right half of the drawer", button.left > drawer.left + (drawer.right - drawer.left) / 2)
    }

    // CFG-01 AC 2: abre "Configurações" com Geral, Tipografia, Temas e Privacidade nesta ordem
    @Test
    fun settingsListsTheFourSectionsInOrder() {
        openSettings()
        assertEquals(Routes.SETTINGS, app.route)
        title().assertTextEquals("Configurações")
        val tops = listOf("Geral", "Tipografia", "Temas", "Privacidade").map {
            rule.onNodeWithText(it).assertIsDisplayed().getBoundsInRoot().top
        }
        assertEquals(tops.sorted(), tops)
        assertEquals(4, tops.distinct().size)
    }

    // CFG-01 AC 3 e 4: cada item abre a subtela com o título, Voltar e Fechar; Voltar volta à lista
    @Test
    fun eachItemOpensItsScreenAndBackReturnsToSettings() {
        openSettings()
        for (name in listOf("Geral", "Tipografia", "Temas", "Privacidade")) {
            rule.onNodeWithText(name).performClick()
            rule.waitForIdle()
            title().assertTextEquals(name)
            rule.onNodeWithContentDescription("Fechar").assertIsDisplayed()
            rule.onNodeWithContentDescription("Voltar").assertIsDisplayed().performClick()
            rule.waitForIdle()
            assertEquals(Routes.SETTINGS, app.route)
            title().assertTextEquals("Configurações")
        }
    }

    // CFG-01 AC 5: Fechar numa subtela volta para a lista de notas
    @Test
    fun closeOnASubscreenReturnsToTheNotes() {
        openSettings()
        rule.onNodeWithText("Temas").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Fechar").performClick()
        rule.waitForIdle()
        assertEquals(Routes.NOTES, app.route)
        rule.onNodeWithText("Ideia").assertIsDisplayed()
        // The settings screens are not left below the list
        assertTrue(app.navController.currentBackStack.value.none { it.destination.route?.startsWith(Routes.SETTINGS) == true })
    }

    // CFG-01 AC 5: Fechar na própria "Configurações" também volta às notas
    @Test
    fun closeOnSettingsReturnsToTheNotes() {
        openSettings()
        rule.onNodeWithContentDescription("Fechar").performClick()
        rule.waitForIdle()
        assertEquals(Routes.NOTES, app.route)
        rule.onNodeWithText("Ideia").assertIsDisplayed()
    }
}
