package dev.thoughtsky.app.ui.settings

import dev.thoughtsky.app.TestThoughtskyApplication
import dev.thoughtsky.app.R
import dev.thoughtsky.app.str
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import dev.thoughtsky.app.MainActivity
import dev.thoughtsky.app.ThoughtskyApplication
import dev.thoughtsky.app.domain.Adjustment
import dev.thoughtsky.app.domain.NewNoteStart
import dev.thoughtsky.app.domain.RelockAfter
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.domain.TagOrder
import dev.thoughtsky.app.domain.NoteSort
import android.os.Environment
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.onChildren
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import dev.thoughtsky.app.ui.notes.TOP_TITLE_BUTTON_TAG
import java.io.File
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import dev.thoughtsky.app.ui.notes.DRAWER_MENU_ITEM_TAG
import dev.thoughtsky.app.domain.TextFont
import dev.thoughtsky.app.domain.ThemeId
import dev.thoughtsky.app.domain.TitleIconChoice
import dev.thoughtsky.app.ui.editor.TitleIconStyle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** L-002: the real app (MainActivity) keeps the chosen settings when the activity is recreated. */
@RunWith(RobolectricTestRunner::class)
class SettingsRecreateTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val app get() = ApplicationProvider.getApplicationContext<ThoughtskyApplication>()

    private val stored get() = app.container.settingsStore.settings.value

    /** Picks the notes folder, comes back to the list and opens [section] from the drawer. */
    private fun open(section: SettingsSection) {
        ApplicationProvider.getApplicationContext<TestThoughtskyApplication>().folderPicked = true
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Configurações").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText(section.title.str()).performClick()
        rule.waitForIdle()
    }

    private fun recreate() {
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()
    }

    private fun assertStored(expected: Settings) {
        rule.waitUntil(5_000) { stored == expected }
        assertEquals(expected, stored)
    }

    // CFG-02 AC 6 + GER-01/02/03: as escolhas de Geral continuam depois de recriar a activity
    @Test
    fun generalChoicesSurviveRecreation() {
        open(SettingsSection.GENERAL)
        rule.onNodeWithTag(titleIconOptionTag(TitleIconStyle.H1_TEXT)).performScrollTo().performClick()
        rule.onNodeWithTag(NEW_NOTE_START_TAG).performScrollTo().performClick()
        rule.onNodeWithTag(newNoteStartOptionTag(NewNoteStart.DATE_TIME)).performClick()
        rule.onNodeWithText("Ocultar markdown").performScrollTo().performClick()
        val expected = Settings(titleIcon = TitleIconChoice.H1_TEXT, newNoteStart = NewNoteStart.DATE_TIME, hideMarkdown = false)
        assertStored(expected)

        recreate()

        rule.onNodeWithTag(SETTINGS_TITLE_TAG).assertTextEquals("Geral")
        rule.onNodeWithTag(titleIconOptionTag(TitleIconStyle.H1_TEXT)).performScrollTo().assertIsSelected()
        rule.onNodeWithTag(titleIconOptionTag(TitleIconStyle.THIN_BARS)).performScrollTo().assertIsNotSelected()
        rule.onNodeWithTag(NEW_NOTE_START_TAG).performScrollTo().assertTextEquals("Data e hora")
        rule.onNodeWithText("Ocultar markdown").performScrollTo().assertIsOff()
        assertEquals(expected, stored)
    }

    // GER-07 AC 10 + GER-08 + GER-09 (L-002): as novas opções de Geral continuam depois de recriar a activity
    @Test
    fun newGeneralOptionsSurviveRecreation() {
        open(SettingsSection.GENERAL)
        rule.onNodeWithTag(NEW_NOTE_START_TAG).performScrollTo().performClick()
        rule.onNodeWithTag(newNoteStartOptionTag(NewNoteStart.DATE_TIME_ISO)).performClick()
        rule.onNodeWithText("Manter etiquetas na exportação").performScrollTo().performClick()
        val expected = Settings(newNoteStart = NewNoteStart.DATE_TIME_ISO, keepTagsOnExport = false)
        assertStored(expected)

        recreate()

        rule.onNodeWithTag(SETTINGS_TITLE_TAG).assertTextEquals("Geral")
        rule.onNodeWithTag(NEW_NOTE_START_TAG).performScrollTo().assertTextEquals("Data e hora (ISO 8601)")
        rule.onNodeWithText("Manter etiquetas na exportação").performScrollTo().assertIsOff()
        assertEquals(expected, stored)
    }

    // CFG-02 AC 6 + TIP-01: fonte e tamanho continuam depois de recriar a activity
    @Test
    fun typographyChoicesSurviveRecreation() {
        open(SettingsSection.TYPOGRAPHY)
        rule.onNodeWithTag(TEXT_FONT_TAG).performScrollTo().performClick()
        rule.onNodeWithTag(textFontOptionTag(TextFont.INTER)).performClick()
        rule.onNodeWithContentDescription(str(R.string.increase, "tamanho da fonte")).performScrollTo().performClick()
        val expected = Settings(font = TextFont.INTER, fontSize = 18)
        assertStored(expected)

        recreate()

        rule.onNodeWithTag(SETTINGS_TITLE_TAG).assertTextEquals("Tipografia")
        rule.onNodeWithTag(TEXT_FONT_TAG).performScrollTo().assertTextEquals("Inter")
        rule.onNodeWithTag(adjustmentValueTag(Adjustment.FONT_SIZE)).performScrollTo().assertTextEquals("18")
        assertEquals(expected, stored)
    }

    // CFG-02 AC 6 + TEMA-02: o tema escolhido continua marcado depois de recriar a activity
    @Test
    fun themeChoiceSurvivesRecreation() {
        open(SettingsSection.THEMES)
        rule.onNodeWithTag(themeCardTag(ThemeId.ARDOSIA)).performScrollTo().performClick()
        val expected = Settings(theme = ThemeId.ARDOSIA)
        assertStored(expected)

        recreate()

        rule.onNodeWithTag(SETTINGS_TITLE_TAG).assertTextEquals("Temas")
        rule.onNodeWithTag(themeCardTag(ThemeId.ARDOSIA)).performScrollTo().assertIsSelected()
        rule.onNodeWithTag(themeCardTag(ThemeId.PAPEL)).performScrollTo().assertIsNotSelected()
        assertEquals(expected, stored)
    }

    // CFG-02 AC 6 + PRIV-01: o tempo escolhido continua marcado depois de recriar a activity
    @Test
    fun privacyChoiceSurvivesRecreation() {
        open(SettingsSection.PRIVACY)
        rule.onNodeWithTag(RELOCK_TAG).performScrollTo().performClick()
        rule.onNodeWithTag(relockOptionTag(RelockAfter.FIVE_MINUTES)).performClick()
        val expected = Settings(relockAfter = RelockAfter.FIVE_MINUTES)
        assertStored(expected)

        recreate()

        rule.onNodeWithTag(SETTINGS_TITLE_TAG).assertTextEquals("Privacidade")
        rule.onNodeWithTag(RELOCK_TAG).performScrollTo().assertTextEquals("5 minutos")
        assertEquals(expected, stored)
    }

    // IMP-01 AC 7 (L-002): as chaves de Importação continuam ligadas depois de recriar a activity
    @Test
    fun importChoicesSurviveRecreation() {
        open(SettingsSection.IMPORT)
        rule.onNodeWithText("Usar nome do arquivo como título").performScrollTo().performClick()
        rule.onNodeWithText("Evitar etiquetas involuntárias").performScrollTo().performClick()
        val expected = Settings(importUseFileName = true, importAvoidAccidentalTags = true)
        assertStored(expected)

        recreate()

        rule.onNodeWithTag(SETTINGS_TITLE_TAG).assertTextEquals("Importação")
        rule.onNodeWithText("Usar nome do arquivo como título").performScrollTo().assertIsOn()
        rule.onNodeWithText("Evitar etiquetas involuntárias").performScrollTo().assertIsOn()
        assertEquals(expected, stored)
    }

    /** Picks the notes folder, comes back to the list and opens the drawer's tag order submenu. */
    private fun openTagOrders() {
        ApplicationProvider.getApplicationContext<TestThoughtskyApplication>().folderPicked = true
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Mais opções da gaveta").performClick()
        rule.waitForIdle()
        menuItem("Ordem da lista de etiquetas").performClick()
        rule.waitForIdle()
    }

    private fun menuItem(label: String) = rule.onNode(hasTestTag(DRAWER_MENU_ITEM_TAG) and hasText(label))

    // VIS-06 AC 6 (L-002): a ordem das etiquetas fica guardada depois de recriar a activity
    @Test
    fun tagOrderSurvivesRecreation() {
        openTagOrders()
        menuItem("Número de notas").performClick()
        assertStored(Settings(tagOrder = TagOrder.COUNT))

        recreate()

        assertEquals(Settings(tagOrder = TagOrder.COUNT), stored)
        openTagOrders()
        menuItem("Número de notas").assertIsSelected()
        menuItem("Título").assertIsNotSelected()
    }

    // SORT-01 AC 6 (L-002): a ordem das notas fica guardada e vale ao reabrir
    @Test
    fun noteSortSurvivesRecreation() {
        val root = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Thoughtsky").apply { mkdirs() }
        File(root, "Casa.md").apply { writeText("Casa") }.setLastModified(3_000_000L)
        File(root, "banana.md").apply { writeText("banana") }.setLastModified(2_000_000L)
        File(root, "Árvore.md").apply { writeText("Árvore") }.setLastModified(1_000_000L)
        ApplicationProvider.getApplicationContext<TestThoughtskyApplication>().folderPicked = true
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        fun listed() = rule.onNodeWithTag(NOTE_LIST_TAG).onChildren().fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.Text].first().text }
        rule.waitUntil(5_000) { listed().size == 3 }
        assertEquals(listOf("Casa", "banana", "Árvore"), listed())
        rule.onNodeWithTag(TOP_TITLE_BUTTON_TAG).performClick()
        rule.waitForIdle()
        menuItem("Título (A–Z)").performClick()
        assertStored(Settings(noteSort = NoteSort.TITLE))

        recreate()

        assertEquals(Settings(noteSort = NoteSort.TITLE), stored)
        rule.waitUntil(5_000) { listed().size == 3 }
        assertEquals(listOf("Árvore", "banana", "Casa"), listed())
    }
}
