package dev.thoughtsky.app.ui.settings

import androidx.compose.ui.test.assertIsSelected
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.thoughtsky.app.platform.AppLanguage
import dev.thoughtsky.app.ui.TestApp
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File

/** PERF-01..03: Configurações › Perfil (the wiring; the translations are checked by StringsTest). */
@RunWith(RobolectricTestRunner::class)
class ProfileScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    @Before
    fun open() {
        app.launch()
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Configurações").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(settingsItemTag(SettingsSection.PROFILE)).performScrollTo().performClick()
        rule.waitForIdle()
    }

    // PERF-01 AC 2: a versão instalada
    @Test
    fun showsTheVersion() {
        val (name, code) = appVersion(rule.activity)
        rule.onNodeWithTag(PROFILE_VERSION_TAG).assertTextEquals("Versão $name ($code)")
    }

    // PERF-02 AC 3: o botão "Idioma" abre a lista; o idioma em uso não muda nada, English muda
    @Test
    fun choosingALanguageChangesIt() {
        rule.onNodeWithTag(PROFILE_LANGUAGE_TAG).assertTextEquals("Português do Brasil").performClick()
        rule.onNodeWithTag(languageOptionTag(AppLanguage.PT_BR)).assertIsSelected().performClick()
        rule.onNodeWithTag(languageOptionTag(AppLanguage.EN)).assertDoesNotExist()
        rule.onNodeWithTag(PROFILE_LANGUAGE_TAG).performClick()
        rule.onNodeWithTag(languageOptionTag(AppLanguage.EN)).performClick()
        rule.waitForIdle()
        assertEquals(listOf(AppLanguage.EN), app.languageChanger.changes)
    }

    // PERF-03 AC 1: "Abrir" leva à página de nova issue do GitHub
    @Test
    fun helpOpensTheNewIssuePage() {
        rule.onNodeWithTag(PROFILE_HELP_TAG).performScrollTo().performClick()
        rule.waitForIdle()
        val intent = shadowOf(rule.activity.application).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(HELP_URL, intent.dataString)
    }
}
