package dev.thouthsky.app.ui.settings

import android.Manifest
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
import dev.thouthsky.app.MainActivity
import dev.thouthsky.app.ThouthskyApplication
import dev.thouthsky.app.domain.Adjustment
import dev.thouthsky.app.domain.AddTagsAt
import dev.thouthsky.app.domain.NewNoteStart
import dev.thouthsky.app.domain.RelockAfter
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.domain.TagOrder
import dev.thouthsky.app.domain.NoteSort
import android.os.Environment
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.onChildren
import dev.thouthsky.app.ui.notes.NOTE_LIST_TAG
import dev.thouthsky.app.ui.notes.TOP_TITLE_BUTTON_TAG
import java.io.File
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import dev.thouthsky.app.ui.notes.DRAWER_MENU_ITEM_TAG
import dev.thouthsky.app.ui.notes.DRAWER_MORE_DESCRIPTION
import dev.thouthsky.app.ui.notes.TAG_ORDER_LABEL
import dev.thouthsky.app.domain.TextFont
import dev.thouthsky.app.domain.ThemeId
import dev.thouthsky.app.domain.TitleIconChoice
import dev.thouthsky.app.ui.editor.TitleIconStyle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** L-002: the real app (MainActivity) keeps the chosen settings when the activity is recreated. */
@RunWith(RobolectricTestRunner::class)
class SettingsRecreateTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val app get() = ApplicationProvider.getApplicationContext<ThouthskyApplication>()

    private val stored get() = app.container.settingsStore.settings.value

    /** Grants all files access, comes back to the list and opens [section] from the drawer. */
    private fun open(section: SettingsSection) {
        shadowOf(app).grantPermissions(Manifest.permission.MANAGE_EXTERNAL_STORAGE)
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Configurações").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText(section.title).performClick()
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
        rule.onNodeWithText("Data e hora").performScrollTo().performClick()
        rule.onNodeWithText("Ocultar markdown").performScrollTo().performClick()
        val expected = Settings(titleIcon = TitleIconChoice.H1_TEXT, newNoteStart = NewNoteStart.DATE_TIME, hideMarkdown = false)
        assertStored(expected)

        recreate()

        rule.onNodeWithTag(SETTINGS_TITLE_TAG).assertTextEquals("Geral")
        rule.onNodeWithTag(titleIconOptionTag(TitleIconStyle.H1_TEXT)).performScrollTo().assertIsSelected()
        rule.onNodeWithTag(titleIconOptionTag(TitleIconStyle.THIN_BARS)).performScrollTo().assertIsNotSelected()
        rule.onNodeWithText("Data e hora").performScrollTo().assertIsSelected()
        rule.onNodeWithText("Ocultar markdown").performScrollTo().assertIsOff()
        assertEquals(expected, stored)
    }

    // GER-07 AC 10 + GER-08 + GER-09 (L-002): as novas opções de Geral continuam depois de recriar a activity
    @Test
    fun newGeneralOptionsSurviveRecreation() {
        open(SettingsSection.GENERAL)
        rule.onNodeWithText("Data e hora (ISO 8601)").performScrollTo().performClick()
        rule.onNodeWithText("Manter etiquetas na exportação").performScrollTo().performClick()
        rule.onNodeWithText("No final da nota").performScrollTo().performClick()
        val expected = Settings(newNoteStart = NewNoteStart.DATE_TIME_ISO, keepTagsOnExport = false, addTagsAt = AddTagsAt.END)
        assertStored(expected)

        recreate()

        rule.onNodeWithTag(SETTINGS_TITLE_TAG).assertTextEquals("Geral")
        rule.onNodeWithText("Data e hora (ISO 8601)").performScrollTo().assertIsSelected()
        rule.onNodeWithText("Vazio").performScrollTo().assertIsNotSelected()
        rule.onNodeWithText("Manter etiquetas na exportação").performScrollTo().assertIsOff()
        rule.onNodeWithText("No final da nota").performScrollTo().assertIsSelected()
        rule.onNodeWithText("No cursor").performScrollTo().assertIsNotSelected()
        assertEquals(expected, stored)
    }

    // CFG-02 AC 6 + TIP-01: fonte e tamanho continuam depois de recriar a activity
    @Test
    fun typographyChoicesSurviveRecreation() {
        open(SettingsSection.TYPOGRAPHY)
        rule.onNodeWithText("Inter").performScrollTo().performClick()
        rule.onNodeWithContentDescription(increaseDescription(Adjustment.FONT_SIZE)).performScrollTo().performClick()
        val expected = Settings(font = TextFont.INTER, fontSize = 18)
        assertStored(expected)

        recreate()

        rule.onNodeWithTag(SETTINGS_TITLE_TAG).assertTextEquals("Tipografia")
        rule.onNodeWithText("Inter").performScrollTo().assertIsSelected()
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
        rule.onNodeWithText("5 minutos").performScrollTo().performClick()
        val expected = Settings(relockAfter = RelockAfter.FIVE_MINUTES)
        assertStored(expected)

        recreate()

        rule.onNodeWithTag(SETTINGS_TITLE_TAG).assertTextEquals("Privacidade")
        rule.onNodeWithText("5 minutos").performScrollTo().assertIsSelected()
        rule.onNodeWithText("Imediatamente").performScrollTo().assertIsNotSelected()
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

    /** Grants all files access, comes back to the list and opens the drawer's tag order submenu. */
    private fun openTagOrders() {
        shadowOf(app).grantPermissions(Manifest.permission.MANAGE_EXTERNAL_STORAGE)
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription(DRAWER_MORE_DESCRIPTION).performClick()
        rule.waitForIdle()
        menuItem(TAG_ORDER_LABEL).performClick()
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
        shadowOf(app).grantPermissions(Manifest.permission.MANAGE_EXTERNAL_STORAGE)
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
