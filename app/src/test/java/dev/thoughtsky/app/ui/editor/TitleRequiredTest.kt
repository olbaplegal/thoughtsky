package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import dev.thoughtsky.app.data.SettingsStore
import dev.thoughtsky.app.domain.MissingTitle
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** TITULO-01 and TITULO-02 wiring: the editor keeps a note without a valid title open and says why. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h1000dp")
class TitleRequiredTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val field get() = rule.onNodeWithTag(EDITOR_FIELD_TAG)
    private val missing = "Falta o título"

    private fun open(title: String, text: String, check: MissingTitle = MissingTitle.WARN) {
        if (check != MissingTitle.WARN) {
            val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
            runBlocking { SettingsStore(app.settingsFile, scope).update { it.copy(missingTitle = check) } }
            scope.cancel()
        }
        app.note("$title.md".replace('/', '-'), text)
        app.launch()
        rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
        assertEquals(Routes.EDITOR, app.route)
    }

    private fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun warningCount() = rule.onAllNodes(hasTestTag(TITLE_WARNING_TAG)).fetchSemanticsNodes().size

    // TITULO-01 AC 1, 3: "Avisar": Voltar sem título fica na nota, mostra o aviso e põe o cursor no título;
    // com o título escrito o aviso some e Voltar sai
    @Test
    fun backWithoutTitleStaysUntilOneIsWritten() {
        open("Ideia", "Ideia\nguardar")
        field.performTextReplacement("\nguardar")
        rule.waitForIdle()
        assertEquals(0, warningCount())

        back()
        assertEquals(Routes.EDITOR, app.route)
        rule.onNodeWithTag(TITLE_WARNING_TAG).assertIsDisplayed()
        rule.onNodeWithText(missing).assertIsDisplayed()
        assertEquals(TextRange(0), field.fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])

        field.performTextInput("Nova")
        rule.waitForIdle()
        assertEquals(0, warningCount())
        back()
        assertEquals(Routes.NOTES, app.route)
        assertEquals("Nova\nguardar", File(app.root, "Nova.md").readText())
    }

    // TITULO-01 AC 5: "Usar o começo do texto": Voltar sem título escreve o título com o começo do corpo e sai
    @Test
    fun fromBodyOptionWritesTheTitleAndLeaves() {
        open("Ideia", "Ideia\nguardar", MissingTitle.FROM_BODY)
        field.performTextReplacement("\nComprei pão, depois fui")
        rule.waitForIdle()
        back()
        assertEquals(Routes.NOTES, app.route)
        assertEquals("Comprei pão\nComprei pão, depois fui", File(app.root, "Comprei pão.md").readText())
        assertFalse(File(app.root, "Ideia.md").exists())
    }

    // TITULO-02 AC 1, 2: um caractere proibido mostra o aviso na hora e "Arquivar" não sai da nota
    @Test
    fun forbiddenCharacterWarnsAtOnceAndBlocksArchive() {
        open("Ideia", "Ideia\nguardar")
        field.performTextInputSelection(TextRange("Ideia".length))
        field.performTextInput("/x")
        rule.waitForIdle()
        rule.onNodeWithTag(TITLE_WARNING_TAG).assertIsDisplayed()
        rule.onNodeWithText("O título não pode ter nenhum destes caracteres: \\ / : * ? \" < > | [ ]").assertIsDisplayed()

        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Arquivar").performClick()
        rule.waitForIdle()
        assertEquals(Routes.EDITOR, app.route)
        assertFalse(File(app.root, ".thoughtsky.json").let { it.exists() && "archived" in it.readText() })
    }

    // TITULO-01 AC 6: uma nota antiga com título inválido, aberta e não mexida, sai sem aviso
    @Test
    fun uneditedNoteLeavesWithoutWarning() {
        open("a/b", "a/b\ncorpo")
        back()
        assertEquals(Routes.NOTES, app.route)
        assertEquals(0, warningCount())
    }

    // TITULO-03 AC 1, 2: o título de outra nota mostra o aviso e Voltar fica na nota; quem já existe não é renomeado
    @Test
    fun titleOfAnotherNoteWarnsAndStays() {
        app.note("Livro.md", "Livro\nler")
        open("Ideia", "Ideia\nguardar")
        field.performTextReplacement("Livro\nguardar")
        rule.waitForIdle()
        rule.onNodeWithText("Já existe um arquivo com o mesmo nome").assertIsDisplayed()
        back()
        assertEquals(Routes.EDITOR, app.route)
        assertEquals("Livro\nler", File(app.root, "Livro.md").readText())
    }
}
