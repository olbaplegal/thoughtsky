package dev.thouthsky.app.ui.editor

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import dev.thouthsky.app.domain.AddTagsAt
import dev.thouthsky.app.domain.NewNoteStart
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

/** GER-07 AC 2–4 and GER-09 AC 9 in the editor: how a new note starts and where the # button puts the tag. */
@RunWith(RobolectricTestRunner::class)
class NewNoteOptionsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }
    private val zone = ZoneId.of("America/Sao_Paulo")

    /** 20/11/2026 15:21 in [zone]. */
    private val now = ZonedDateTime.of(2026, 11, 20, 15, 21, 30, 0, zone).toInstant().toEpochMilli()

    private val field get() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    private fun launch(change: (Settings) -> Settings) {
        app.launch()
        app.container.wallClock = { now }
        app.container.zone = { zone }
        runBlocking { app.container.settingsStore.update(change) }
        rule.waitForIdle()
    }

    private fun openNewNote() {
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        rule.waitForIdle()
    }

    private fun cursor() = field.fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]

    private fun mdFiles() = app.root.listFiles()!!.filter { it.isFile && it.name.endsWith(".md") }

    private fun assertNewNoteStarts(start: NewNoteStart, text: String, cursor: Int) {
        launch { it.copy(newNoteStart = start) }
        openNewNote()
        field.assertTextEquals(text)
        assertEquals(TextRange(cursor), cursor())
    }

    // GER-07 AC 2: "Título 2" começa com "## " e o cursor depois dele
    @Test
    fun heading2StartsWithItsMarker() = assertNewNoteStarts(NewNoteStart.H2, "## ", 3)

    // GER-07 AC 2: "Título 4" começa com "#### " e o cursor depois dele
    @Test
    fun heading4StartsWithItsMarker() = assertNewNoteStarts(NewNoteStart.H4, "#### ", 5)

    // GER-07 AC 3: "Data (ISO 8601)" começa com "2026-11-20" e o cursor no início da linha seguinte
    @Test
    fun isoDateStartsWithTheDateLine() = assertNewNoteStarts(NewNoteStart.DATE_ISO, "2026-11-20\n", 11)

    // GER-07 AC 3: "Data e hora" começa com "20/11/2026 15:21" e o cursor no início da linha seguinte
    @Test
    fun dateTimeStartsWithTheDateTimeLine() = assertNewNoteStarts(NewNoteStart.DATE_TIME, "20/11/2026 15:21\n", 17)

    // GER-07 AC 3: o que se digita vai para a linha depois da data, e a nota é gravada com as duas
    @Test
    fun typingAfterTheDateSavesBothLines() {
        launch { it.copy(newNoteStart = NewNoteStart.DATE_ISO) }
        openNewNote()
        field.performTextInput("Reunião")
        pressBack()
        assertEquals(listOf("2026-11-20\nReunião"), mdFiles().map { it.readText() })
    }

    // GER-07 AC 4: sair de uma nota nova só com a data não deixa arquivo
    @Test
    fun leavingANewNoteWithOnlyTheDateLeavesNoFile() {
        launch { it.copy(newNoteStart = NewNoteStart.DATE_TIME_ISO) }
        openNewNote()
        field.assertTextEquals("2026-11-20 15:21\n")
        pressBack()
        assertEquals(Routes.NOTES, app.route)
        assertEquals(emptyList<File>(), mdFiles())
    }

    // GER-07 AC 4: sair de uma nota nova só com "#### " não deixa arquivo
    @Test
    fun leavingANewNoteWithOnlyTheHeading4LeavesNoFile() {
        launch { it.copy(newNoteStart = NewNoteStart.H4) }
        openNewNote()
        pressBack()
        assertEquals(emptyList<File>(), mdFiles())
    }

    // GER-07 AC 4: digitar e desfazer até voltar só à data também não deixa arquivo
    @Test
    fun newNoteEditedBackToOnlyTheDateLeavesNoFile() {
        launch { it.copy(newNoteStart = NewNoteStart.DATE) }
        openNewNote()
        field.performTextInput("a")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        rule.waitForIdle()
        assertEquals(listOf("20/11/2026\na"), mdFiles().map { it.readText() })
        rule.onNodeWithContentDescription("Desfazer").performClick()
        field.assertTextEquals("20/11/2026\n")
        pressBack()
        assertEquals(emptyList<File>(), mdFiles())
    }

    /** Types "Ideia\ncorpo\nfim", puts the cursor before "corpo", taps # and types "casa"; returns the saved file. */
    private fun tagWith(place: AddTagsAt): String {
        launch { it.copy(addTagsAt = place) }
        openNewNote()
        field.performTextInput("Ideia\ncorpo\nfim")
        field.performTextInputSelection(TextRange(6))
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Tag").performClick()
        rule.waitForIdle()
        field.performTextInput("casa")
        pressBack()
        return File(app.root, "Ideia.md").readText()
    }

    // GER-09 AC 8 (padrão "No cursor"): # insere no cursor
    @Test
    fun hashAtTheCursor() = assertEquals("Ideia\n#casacorpo\nfim", tagWith(AddTagsAt.CURSOR))

    // GER-09 AC 9: "No início da nota" insere numa linha nova logo depois do título, com o cursor depois do #
    @Test
    fun hashAtTheStartOfTheNote() = assertEquals("Ideia\n#casa\ncorpo\nfim", tagWith(AddTagsAt.START))

    // GER-09 AC 9: "No final da nota" insere numa nova última linha, com o cursor depois do #
    @Test
    fun hashAtTheEndOfTheNote() = assertEquals("Ideia\ncorpo\nfim\n#casa", tagWith(AddTagsAt.END))
}
