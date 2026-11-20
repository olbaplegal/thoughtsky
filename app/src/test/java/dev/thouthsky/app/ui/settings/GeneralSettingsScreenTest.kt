package dev.thouthsky.app.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.thouthsky.app.domain.NewNoteStart
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.domain.TitleIconChoice
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.editor.TitleIconStyle
import dev.thouthsky.app.ui.editor.TitleIconStyleKey
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class GeneralSettingsScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    private val stored get() = app.container.settingsStore.settings.value

    @Before
    fun openGeneral() {
        app.launch()
        rule.runOnUiThread { app.navController.navigate(Routes.settings(SettingsSection.GENERAL)) }
        rule.waitForIdle()
    }

    private fun row(label: String) = rule.onNodeWithText(label).performScrollTo()

    private fun icon(style: TitleIconStyle) = rule.onNodeWithTag(titleIconOptionTag(style)).performScrollTo()

    /** Waits for the store to save [expected] (it is written off the UI thread), then checks it exactly. */
    private fun assertStored(expected: Settings) {
        rule.waitUntil(5_000) { stored == expected }
        assertEquals(expected, stored)
    }

    // GER-01 AC 1: os 8 estilos, cada um com o desenho do ícone e o nome, na ordem do canvas
    @Test
    fun listsTheEightTitleIconStylesWithDrawingAndName() {
        rule.onNodeWithText("Ícone de título").performScrollTo().assertIsDisplayed()
        val names = listOf("Atual", "Barras finas", "H1", "H₁", "#", "T", "Etiqueta H1", "¶")
        assertEquals(names, TitleIconStyle.entries.map { it.label })
        TitleIconStyle.entries.forEach { style ->
            icon(style)
                .assertIsDisplayed()
                .assert(hasText(style.label))
                .assert(SemanticsMatcher.expectValue(TitleIconStyleKey, style))
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        }
        // Positions read without scrolling in between
        val positions = TitleIconStyle.entries.map { style ->
            rule.onNodeWithTag(titleIconOptionTag(style)).getBoundsInRoot().let { it.top to it.left }
        }
        // Reading order: row by row, left to right
        assertEquals(positions.sortedWith(compareBy({ it.first }, { it.second })), positions)
    }

    // GER-01 AC 1, GER-02 AC 3, opções AC 1: padrões marcados conforme o spec
    @Test
    fun defaultsAreMarked() {
        icon(TitleIconStyle.THIN_BARS).assertIsSelected()
        TitleIconStyle.entries.filter { it != TitleIconStyle.THIN_BARS }.forEach { icon(it).assertIsNotSelected() }
        rule.onNodeWithText("Criar novas notas com").performScrollTo().assertIsDisplayed()
        row("Texto").assertIsSelected()
        row("Título 1").assertIsNotSelected()
        row("Ocultar markdown").assertIsOn()
        row("Autocompletar tags").assertIsOn()
        row("Usar datas ISO 8601").assertIsOff()
        row("Mover tarefas concluídas para o fim").assertIsOff()
    }

    // GER-01 AC 1: escolher cada estilo grava no store e passa a ser o marcado
    @Test
    fun choosingEachTitleIconStyleSavesIt() {
        for (style in TitleIconStyle.entries.reversed()) {
            icon(style).performClick()
            assertStored(Settings(titleIcon = TitleIconChoice.valueOf(style.name)))
            rule.waitForIdle()
            icon(style).assertIsSelected()
            TitleIconStyle.entries.filter { it != style }.forEach { icon(it).assertIsNotSelected() }
        }
    }

    // GER-02 AC 3: "Título 1" e de volta "Texto" gravam no store
    @Test
    fun choosingNewNoteStartSavesIt() {
        row("Título 1").performClick()
        assertStored(Settings(newNoteStart = NewNoteStart.HEADING1))
        rule.waitForIdle()
        row("Título 1").assertIsSelected()
        row("Texto").assertIsNotSelected()

        row("Texto").performClick()
        assertStored(Settings(newNoteStart = NewNoteStart.TEXT))
        rule.waitForIdle()
        row("Texto").assertIsSelected()
    }

    // Opções AC 1 (GER-03..06): cada chave grava no store e mostra o novo estado
    @Test
    fun eachSwitchSavesItsValue() {
        row("Ocultar markdown").performClick()
        assertStored(Settings(hideMarkdown = false))
        row("Autocompletar tags").performClick()
        assertStored(Settings(hideMarkdown = false, autocompleteTags = false))
        row("Usar datas ISO 8601").performClick()
        assertStored(Settings(hideMarkdown = false, autocompleteTags = false, isoDates = true))
        row("Mover tarefas concluídas para o fim").performClick()
        assertStored(Settings(hideMarkdown = false, autocompleteTags = false, isoDates = true, moveDoneTasks = true))
        rule.waitForIdle()
        row("Ocultar markdown").assertIsOff()
        row("Autocompletar tags").assertIsOff()
        row("Usar datas ISO 8601").assertIsOn()
        row("Mover tarefas concluídas para o fim").assertIsOn()

        row("Ocultar markdown").performClick()
        assertStored(Settings(autocompleteTags = false, isoDates = true, moveDoneTasks = true))
        rule.waitForIdle()
        row("Ocultar markdown").assertIsOn()
    }
}
