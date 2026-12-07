package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.TimeZone

/** INFO-01: the (i) sheet of the editor. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h1000dp")
class NoteInfoSheetTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private lateinit var savedZone: TimeZone

    /** 19/11/2026 14:05 and 20/11/2026 09:30 in São Paulo (UTC−3). */
    private val created = 1_795_107_900_000L
    private val modified = 1_795_177_800_000L

    @Before
    fun phoneInSaoPaulo() {
        savedZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))
    }

    @After
    fun restoreZone() = TimeZone.setDefault(savedZone)

    private fun openNote(fileName: String, text: String, title: String) {
        app.note(fileName, text, modified)
        app.creationTimeOf = { created }
        app.launch()
        rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun openInfo() {
        rule.onNodeWithContentDescription("Informações").performClick()
        rule.waitForIdle()
    }

    /** Each row of the sheet as its texts: the label, then the value(s). */
    private fun rows(): List<List<String>> =
        rule.onAllNodesWithTag(INFO_ROW_TAG).fetchSemanticsNodes().map { node -> node.config[SemanticsProperties.Text].map { it.text } }

    // INFO-01 AC 1–5 + Independent Test: "# Reunião\nlevar a pauta #trabalho" → 4 palavras, "1 min", arquivo
    // "Reunião.md", tag "trabalho"; datas no formato 19/11/2026 14:05
    @Test
    fun sheetShowsTheRowsInOrderWithTheValuesOfTheNote() {
        openNote("Reunião.md", "# Reunião\nlevar a pauta #trabalho", "Reunião")
        openInfo()
        assertEquals(
            listOf(
                listOf("Palavras", "4"),
                listOf("Caracteres", "20"),
                listOf("Parágrafos", "2"),
                listOf("Tempo de leitura", "1 min"),
                listOf("Criada em", "19/11/2026 14:05"),
                listOf("Modificada em", "20/11/2026 09:30"),
                listOf("Arquivo", "Reunião.md"),
                listOf("Tags", "trabalho"),
            ),
            rows(),
        )
    }

    // INFO-01 AC 5: várias tags aparecem como etiquetas; sem tags, "Nenhuma"
    @Test
    fun tagsAreListedOrNone() {
        openNote("Plano.md", "Plano\n#casa e #ideias/app", "Plano")
        openInfo()
        assertEquals(listOf("Tags", "casa", "ideias/app"), rows().last())
    }

    @Test
    fun noteWithoutTagsShowsNone() {
        openNote("Solta.md", "Solta\nsem nada", "Solta")
        openInfo()
        assertEquals(listOf("Tags", "Nenhuma"), rows().last())
    }

    // INFO-01 AC 4: "Criada em" cai para a data de modificação quando o sistema não fornece a de criação
    @Test
    fun createdFallsBackToModifiedWhenTheSystemHasNoCreationTime() {
        app.note("Solta.md", "Solta\nsem nada", modified)
        app.creationTimeOf = { null }
        app.launch()
        rule.onNode(hasText("Solta") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
        openInfo()
        assertEquals(listOf("Criada em", "20/11/2026 09:30"), rows()[4])
    }

    // Edge case: nota nova sem arquivo mostra "—" em Criada em, Modificada em e Arquivo (AC 3: "0 min" com 0 palavras)
    @Test
    fun newNoteWithoutFileShowsDashes() {
        app.launch()
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
        openInfo()
        assertEquals(
            listOf(
                listOf("Palavras", "0"),
                listOf("Caracteres", "0"),
                listOf("Parágrafos", "0"),
                listOf("Tempo de leitura", "0 min"),
                listOf("Criada em", "—"),
                listOf("Modificada em", "—"),
                listOf("Arquivo", "—"),
                listOf("Tags", "Nenhuma"),
            ),
            rows(),
        )
    }

    // INFO-01 AC 6: com o painel aberto, editar a nota atualiza os números
    @Test
    fun editingWithTheSheetOpenUpdatesTheNumbers() {
        openNote("Reunião.md", "# Reunião\nlevar a pauta #trabalho", "Reunião")
        openInfo()
        assertEquals(listOf("Palavras", "4"), rows()[0])
        val field = rule.onNodeWithTag(EDITOR_FIELD_TAG)
        field.performTextInputSelection(TextRange("# Reunião\nlevar a pauta #trabalho".length))
        field.performTextInput("\nmais duas #casa")
        rule.waitForIdle()

        assertEquals(listOf("Palavras", "6"), rows()[0])
        assertEquals(listOf("Caracteres", "29"), rows()[1])
        assertEquals(listOf("Parágrafos", "3"), rows()[2])
        assertEquals(listOf("Tags", "trabalho", "casa"), rows().last())
    }

    // INFO-01 AC 7 + MENU-01 AC 6: nenhum botão do editor mostra "Em breve"
    @Test
    fun noEditorButtonShowsComingSoon() {
        openNote("Reunião.md", "# Reunião\nlevar a pauta #trabalho", "Reunião")
        openInfo()
        assertEquals(0, app.count("Em breve"))
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
        assertEquals(0, app.count("Em breve"))
    }
}
