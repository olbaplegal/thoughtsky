package dev.thouthsky.app.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.thouthsky.app.domain.RelockAfter
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class PrivacyScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    private val stored get() = app.container.settingsStore.settings.value

    private val options = listOf("Imediatamente", "1 minuto", "5 minutos", "15 minutos")

    @Before
    fun openPrivacy() {
        app.launch()
        rule.runOnUiThread { app.navController.navigate(Routes.settings(SettingsSection.PRIVACY)) }
        rule.waitForIdle()
    }

    private fun option(label: String) = rule.onNodeWithText(label).performScrollTo()

    // PRIV-01 AC 1: "Bloquear notas depois de" com as 4 opções nesta ordem
    @Test
    fun showsTheFourOptionsInOrder() {
        rule.onNodeWithText("Bloquear notas depois de").assertIsDisplayed()
        val tops = options.map { option(it).assertIsDisplayed().getBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        assertEquals(4, tops.distinct().size)
    }

    // PRIV-01 AC 1: "Imediatamente" marcada por padrão
    @Test
    fun immediatelyIsMarkedByDefault() {
        option("Imediatamente").assertIsSelected()
        options.drop(1).forEach { option(it).assertIsNotSelected() }
    }

    // PRIV-01 AC 1: escolher cada opção grava no store e a marca
    @Test
    fun choosingEachOptionSavesIt() {
        val expected = listOf(RelockAfter.ONE_MINUTE, RelockAfter.FIVE_MINUTES, RelockAfter.FIFTEEN_MINUTES, RelockAfter.IMMEDIATELY)
        val labels = listOf("1 minuto", "5 minutos", "15 minutos", "Imediatamente")
        labels.zip(expected).forEach { (label, value) ->
            option(label).performClick()
            rule.waitUntil(5_000) { stored == Settings(relockAfter = value) }
            assertEquals(Settings(relockAfter = value), stored)
            rule.waitForIdle()
            option(label).assertIsSelected()
            options.filter { it != label }.forEach { option(it).assertIsNotSelected() }
        }
    }
}
