package dev.thoughtsky.app.ui.settings

import dev.thoughtsky.app.str
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertTextEquals
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.thoughtsky.app.domain.RelockAfter
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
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

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private val stored get() = app.container.settingsStore.settings.value

    private val options = listOf("Imediatamente", "1 minuto", "5 minutos", "15 minutos")

    @Before
    fun openPrivacy() {
        app.launch()
        rule.runOnUiThread { app.navController.navigate(Routes.settings(SettingsSection.PRIVACY)) }
        rule.waitForIdle()
    }

    private fun button() = rule.onNodeWithTag(RELOCK_TAG).performScrollTo()

    // PRIV-01 AC 1: o botão de "Bloquear notas depois de" mostra "Imediatamente" (padrão) e abre as 4 opções nesta ordem
    @Test
    fun buttonOpensTheFourOptionsInOrder() {
        rule.onNodeWithText("Bloquear notas depois de").assertIsDisplayed()
        button().assertTextEquals("Imediatamente").performClick()
        assertEquals(options, RelockAfter.entries.map { it.label.str() })
        val tops = RelockAfter.entries.map { rule.onNodeWithTag(relockOptionTag(it)).assertTextEquals(it.label.str()).getBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        rule.onNodeWithTag(relockOptionTag(RelockAfter.IMMEDIATELY)).assertIsSelected()
        RelockAfter.entries.drop(1).forEach { rule.onNodeWithTag(relockOptionTag(it)).assertIsNotSelected() }
    }

    // PRIV-01 AC 1: escolher cada opção na lista grava no store e o botão passa a mostrá-la
    @Test
    fun choosingEachOptionSavesIt() {
        for (value in RelockAfter.entries.reversed()) {
            button().performClick()
            rule.onNodeWithTag(relockOptionTag(value)).performClick()
            rule.waitUntil(5_000) { stored == Settings(relockAfter = value) }
            assertEquals(Settings(relockAfter = value), stored)
            button().assertTextEquals(value.label.str())
        }
    }
}
