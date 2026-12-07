package dev.thoughtsky.app.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.editor.EDITOR_FIELD_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneOffset

/** MOD-01..03: modelos pela tela (a fiação; as regras estão em TemplatesTest e TemplateStoreTest). */
@RunWith(RobolectricTestRunner::class)
class TemplatesScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val templates get() = File(app.root, "Modelos")

    private fun launch() {
        app.launch()
        app.container.wallClock = { LocalDateTime.of(2026, 12, 5, 9, 7).toInstant(ZoneOffset.UTC).toEpochMilli() }
        app.container.zone = { ZoneOffset.UTC }
    }

    private fun holdNewNote() {
        rule.onNodeWithTag(NEW_NOTE_BUTTON_TAG).performTouchInput { longClick() }
        rule.waitForIdle()
    }

    // MOD-02: segurar o ✎ abre os modelos; escolher um abre a nota nova com as variáveis trocadas
    @Test
    fun holdingNewNoteOpensTheTemplatesAndOneStartsANote() {
        templates.mkdirs()
        File(templates, "Reunião.md").writeText("Reunião {{date}}\n## Pauta")
        launch()
        holdNewNote()
        rule.onNodeWithTag(templateRowTag("Reunião")).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Reunião 05/12/2026\n## Pauta")
    }

    // MOD-02: sem modelos, a lista explica como criar um
    @Test
    fun withoutTemplatesItSaysHowToMakeOne() {
        launch()
        holdNewNote()
        rule.onNodeWithText("Nenhum modelo ainda. Em uma nota, toque em ⋮ › Salvar como modelo.").assertExists()
    }

    // MOD-03: a lixeira do modelo pergunta e apaga o arquivo
    @Test
    fun deletingATemplateAsksAndRemovesIt() {
        templates.mkdirs()
        File(templates, "Compras.md").writeText("Compras")
        launch()
        holdNewNote()
        rule.onNodeWithContentDescription("Apagar o modelo Compras").performClick()
        rule.onNodeWithText("Apagar").performClick()
        rule.waitUntil(5_000) { !File(templates, "Compras.md").exists() }
        rule.onNodeWithTag(templateRowTag("Compras")).assertDoesNotExist()
    }

    // MOD-01: ⋮ › Salvar como modelo grava o texto da nota em Modelos/
    @Test
    fun saveAsTemplateWritesTheNoteIntoTheFolder() {
        app.note("Diário.md", "Diário\n- humor: ")
        launch()
        rule.runOnUiThread { app.navController.navigate(Routes.editor("Diário.md")) }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.onNodeWithText("Salvar como modelo").performClick()
        rule.waitUntil(5_000) { File(templates, "Diário.md").exists() }
        assertEquals("Diário\n- humor: ", File(templates, "Diário.md").readText())
        rule.onNodeWithText("Modelo \"Diário\" salvo").assertExists()
        // The template folder is not a note
        assertFalse(app.container.repository.notes.value.any { it.fileName.contains("Modelos") })
    }
}
