package dev.thouthsky.app.ui.settings

import dev.thouthsky.app.str
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.thouthsky.app.domain.NewNoteStart
import dev.thouthsky.app.domain.OpenAtStart
import androidx.compose.ui.test.assertTextEquals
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

    private val newNoteLabels = listOf(
        "Data", "Data (ISO 8601)", "Data e hora", "Data e hora (ISO 8601)", "Vazio",
    )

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

    // INI-01 AC 1: "Ao abrir o app" abre a lista das opções; escolher uma grava
    @Test
    fun openAtStartListSavesTheChoice() {
        rule.onNodeWithTag(OPEN_AT_START_TAG).performScrollTo().assertTextEquals("Mostrar a lista").performClick()
        rule.onNodeWithTag(openAtStartOptionTag(OpenAtStart.LIST)).assertIsSelected()
        rule.onNodeWithTag(openAtStartOptionTag(OpenAtStart.LAST_NOTE)).performClick()
        assertStored(Settings(openAtStart = OpenAtStart.LAST_NOTE))
        rule.onNodeWithTag(openAtStartOptionTag(OpenAtStart.LIST)).assertDoesNotExist()
        rule.onNodeWithTag(OPEN_AT_START_TAG).assertTextEquals("Abrir a última nota")
    }

    // GER-01 AC 1: os 8 estilos, cada um com o desenho do ícone e o nome, na ordem do canvas
    @Test
    fun listsTheEightTitleIconStylesWithDrawingAndName() {
        rule.onNodeWithText("Ícone de título").performScrollTo().assertIsDisplayed()
        val names = listOf("Atual", "Barras finas", "H1", "H₁", "#", "T", "Etiqueta H1", "¶")
        assertEquals(names, TitleIconStyle.entries.map { it.label.str() })
        TitleIconStyle.entries.forEach { style ->
            icon(style)
                .assertIsDisplayed()
                .assert(hasText(style.label.str()))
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
        // GER-07 AC 1 (antes GER-02 AC 3, "Texto"): o padrão passou a ser "Vazio"
        row("Vazio").assertIsSelected()
        newNoteLabels.filter { it != "Vazio" }.forEach { row(it).assertIsNotSelected() }
        // GER-08 AC 6: ligada por padrão
        row("Manter etiquetas na exportação").assertIsOn()
        row("Ocultar markdown").assertIsOn()
        row("Autocompletar tags").assertIsOn()
        row("Usar datas ISO 8601").assertIsOff()
        row("Mover tarefas concluídas para o fim").assertIsOff()
        row("Mostrar números das linhas").assertIsOff()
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

    // GER-02 AC 3 (GER-07 AC 1: "Texto" passou a "Vazio"): "Data" e de volta "Vazio" gravam no store
    @Test
    fun choosingNewNoteStartSavesIt() {
        row("Data").performClick()
        assertStored(Settings(newNoteStart = NewNoteStart.DATE))
        rule.waitForIdle()
        row("Data").assertIsSelected()
        row("Vazio").assertIsNotSelected()

        row("Vazio").performClick()
        assertStored(Settings(newNoteStart = NewNoteStart.EMPTY))
        rule.waitForIdle()
        row("Vazio").assertIsSelected()
    }

    // GER-07 AC 1: "Criar novas notas com" lista as 5 opções (sem Título 1–4), nesta ordem
    @Test
    fun newNoteStartListsTheFiveOptionsInOrder() {
        rule.onNodeWithText("Criar novas notas com").performScrollTo()
        listOf("Título 1", "Título 2", "Título 3", "Título 4").forEach { rule.onNodeWithText(it).assertDoesNotExist() }
        rule.onNodeWithText("Criar novas notas com").performScrollTo().assertIsDisplayed()
        newNoteLabels.forEach { row(it).assertIsDisplayed() }
        // Positions read without scrolling in between
        val tops = newNoteLabels.map { rule.onNodeWithText(it).getBoundsInRoot().top }
        assertEquals(tops.sorted(), tops)
        assertEquals(tops.size, tops.toSet().size)
    }

    // GER-07 AC 1 + AC 10: escolher cada opção grava a opção certa e só ela fica marcada
    @Test
    fun choosingEachNewNoteStartSavesIt() {
        val expected = listOf(
            "Data" to NewNoteStart.DATE, "Data (ISO 8601)" to NewNoteStart.DATE_ISO,
            "Data e hora" to NewNoteStart.DATE_TIME, "Data e hora (ISO 8601)" to NewNoteStart.DATE_TIME_ISO,
            "Vazio" to NewNoteStart.EMPTY,
        )
        for ((label, start) in expected) {
            row(label).performClick()
            assertStored(Settings(newNoteStart = start))
            rule.waitForIdle()
            row(label).assertIsSelected()
            newNoteLabels.filter { it != label }.forEach { row(it).assertIsNotSelected() }
        }
    }

    // GER-08 AC 6 + GER-07 AC 10: desligar e religar "Manter etiquetas na exportação" grava no store
    @Test
    fun keepTagsOnExportSwitchSavesIt() {
        row("Manter etiquetas na exportação").performClick()
        assertStored(Settings(keepTagsOnExport = false))
        rule.waitForIdle()
        row("Manter etiquetas na exportação").assertIsOff()
        row("Manter etiquetas na exportação").performClick()
        assertStored(Settings(keepTagsOnExport = true))
        rule.waitForIdle()
        row("Manter etiquetas na exportação").assertIsOn()
    }

    // ANX-07 AC 5: a tela não tem mais "Adicionar tags em" nem as opções dele
    @Test
    fun addTagsAtOptionIsGone() {
        listOf("Adicionar tags em", "No cursor", "No início da nota", "No final da nota").forEach {
            rule.onAllNodesWithText(it).assertCountEquals(0)
        }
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

    // LIN-01 AC 1: a chave "Mostrar números das linhas", no grupo Editor, grava no store
    @Test
    fun lineNumbersSwitchSavesIt() {
        row("Mostrar números das linhas").performClick()
        assertStored(Settings(lineNumbers = true))
        rule.waitForIdle()
        row("Mostrar números das linhas").assertIsOn()
        row("Mostrar números das linhas").performClick()
        assertStored(Settings())
    }
}
