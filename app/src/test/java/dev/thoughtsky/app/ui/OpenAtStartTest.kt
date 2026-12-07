package dev.thoughtsky.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import dev.thoughtsky.app.data.SettingsStore
import dev.thoughtsky.app.domain.OpenAtStart
import dev.thoughtsky.app.ui.editor.EDITOR_FIELD_TAG
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** INI-01: "Ao abrir o app" mostra a lista, a última nota aberta ou uma nota nova. */
@RunWith(RobolectricTestRunner::class)
class OpenAtStartTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val lastNoteFile get() = File(app.settingsFile.parentFile, "thoughtsky_last_note")

    /** Opens the app from scratch with "Ao abrir o app" set to [option] and [lastNote] as the last note opened. */
    private fun launch(option: OpenAtStart, lastNote: String? = null) {
        val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        runBlocking { SettingsStore(app.settingsFile, scope).update { it.copy(openAtStart = option) } }
        scope.cancel()
        lastNote?.let { lastNoteFile.writeText(it) }
        app.launch()
        rule.waitForIdle()
    }

    private fun onEditor() = app.navController.currentDestination?.route?.startsWith("editor") == true

    // AC 2: abre a última nota, com a lista por baixo (Voltar leva à lista)
    @Test
    fun lastNoteOpensOnTopOfTheList() {
        app.note("Mercado.md", "Mercado\nleite")
        app.note("Outra.md", "Outra")
        launch(OpenAtStart.LAST_NOTE, lastNote = "Mercado.md")
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Mercado\nleite")
        app.navController.popBackStack()
        rule.waitForIdle()
        rule.onNodeWithTag(NOTE_LIST_TAG).assertExists()
    }

    // AC 3: a última nota apagada (ou na lixeira) → a lista
    @Test
    fun missingLastNoteShowsTheList() {
        app.note("Outra.md", "Outra")
        launch(OpenAtStart.LAST_NOTE, lastNote = "Mercado.md")
        assertEquals(false, onEditor())
        rule.onNodeWithTag(NOTE_LIST_TAG).assertExists()
    }

    // AC 4: bloqueada pede o desbloqueio; recusado, fica na lista
    @Test
    fun lockedLastNoteAsksAndRefusedStaysOnTheList() {
        app.note("Segredo.md", "Segredo\nsenha")
        File(app.root, ".thoughtsky.json").writeText("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""")
        app.authenticator.succeeds = false
        launch(OpenAtStart.LAST_NOTE, lastNote = "Segredo.md")
        rule.waitUntil(5_000) { app.authenticator.prompts.isNotEmpty() }
        rule.waitForIdle()
        assertEquals(listOf("Desbloquear nota"), app.authenticator.prompts)
        assertEquals(false, onEditor())
        rule.onNodeWithTag(NOTE_LIST_TAG).assertExists()
    }

    // AC 4: desbloqueada, abre
    @Test
    fun lockedLastNoteOpensOnceUnlocked() {
        app.note("Segredo.md", "Segredo\nsenha")
        File(app.root, ".thoughtsky.json").writeText("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""")
        launch(OpenAtStart.LAST_NOTE, lastNote = "Segredo.md")
        rule.waitUntil(5_000) { onEditor() }
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Segredo\nsenha")
        assertEquals(listOf("Desbloquear nota"), app.authenticator.prompts)
    }

    // AC 5: "Criar uma nota nova" abre o editor vazio
    @Test
    fun newNoteOpensAnEmptyEditor() {
        app.note("Outra.md", "Outra")
        launch(OpenAtStart.NEW_NOTE)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("")
    }

    // AC 1: a nota aberta fica guardada como a última, com o nome novo se o título mudar
    @Test
    fun openingANoteRecordsItEvenAfterARename() {
        app.note("Mercado.md", "Mercado\nleite")
        launch(OpenAtStart.LIST)
        rule.onNode(hasText("Mercado") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitUntil(5_000) { lastNoteFile.readTextOrNull() == "Mercado.md" }
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextReplacement("Feira\nleite")
        app.navController.popBackStack()
        rule.waitUntil(5_000) { lastNoteFile.readTextOrNull() == "Feira.md" }
    }

    private fun File.readTextOrNull() = takeIf { it.isFile }?.readText()
}
