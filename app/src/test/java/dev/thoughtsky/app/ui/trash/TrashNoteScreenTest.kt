package dev.thoughtsky.app.ui.trash

import androidx.compose.ui.test.onRoot
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.DRAWER_ALL_TAG
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import dev.thoughtsky.app.ui.theme.LiterataFamily
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.TextFont
import dev.thoughtsky.app.ui.theme.InterFamily
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class TrashNoteScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private val text = "Ideia velha\nalgo que não serve mais"

    /** Trash → tap the note, as the user does. */
    private fun openTrashedNote() {
        app.trashedNote("Ideia velha.md", text)
        app.launch()
        app.openTrash()
        rule.onNode(hasText("Ideia velha")).performClick()
        rule.waitForIdle()
        assertEquals(Routes.TRASH_NOTE, app.route)
    }

    // LIX-02 AC 5: só leitura, com as duas ações
    @Test
    fun showsTextReadOnlyWithRestoreAndDeleteActions() {
        openTrashedNote()
        rule.onNodeWithTag(TRASH_NOTE_TEXT_TAG)
            .assertIsDisplayed()
            .assertTextEquals(text)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.EditableText))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetText))
        rule.onNodeWithText("Restaurar").assertIsDisplayed()
        rule.onNodeWithText("Apagar para sempre").assertIsDisplayed()
    }

    // TEMA-01 AC 4: o texto da nota na lixeira também usa Literata
    @Test
    fun trashedNoteTextUsesLiterata() {
        openTrashedNote()
        val layouts = mutableListOf<TextLayoutResult>()
        rule.onNodeWithTag(TRASH_NOTE_TEXT_TAG).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals(LiterataFamily, layouts.single().layoutInput.style.fontFamily)
    }

    // LIX-02 AC 6: restaurar devolve o arquivo e a nota aparece na lista
    @Test
    fun restoreMovesFileBackAndShowsNoteInList() {
        openTrashedNote()
        rule.onNodeWithText("Restaurar").performClick()
        rule.waitForIdle()
        assertEquals(text, File(app.root, "Ideia velha.md").readText())
        assertFalse(File(app.trashDir, "Ideia velha.md").exists())
        assertEquals(Routes.NOTES, app.route)
        // The list stays on "Lixeira" (VIS-04), now empty; the note is back under "Notas".
        rule.onNodeWithText("Oba! A lixeira está vazia!").assertIsDisplayed()
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(DRAWER_ALL_TAG).performClick()
        rule.waitForIdle()
        rule.onNode(hasText("Ideia velha")).assertIsDisplayed()
    }

    // LIX-02 AC 6: nome ocupado → " 2"
    @Test
    fun restoreUsesNextFreeNameWhenTaken() {
        app.note("Ideia velha.md", "Ideia velha\noutra nota com o mesmo título")
        openTrashedNote()
        rule.onNodeWithText("Restaurar").performClick()
        rule.waitForIdle()
        assertEquals(text, File(app.root, "Ideia velha 2.md").readText())
        assertEquals("Ideia velha\noutra nota com o mesmo título", File(app.root, "Ideia velha.md").readText())
    }

    // LIX-02 AC 7: pede confirmação e então exclui o arquivo
    @Test
    fun deleteForeverAsksForConfirmationThenDeletesFile() {
        openTrashedNote()
        rule.onNodeWithText("Apagar para sempre").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Apagar para sempre?").assertIsDisplayed()
        assertTrue(File(app.trashDir, "Ideia velha.md").exists())

        rule.onNodeWithText("Apagar").performClick()
        rule.waitForIdle()
        assertFalse(File(app.trashDir, "Ideia velha.md").exists())
        assertFalse(File(app.root, "Ideia velha.md").exists())
        app.assertOnTrashList()
        rule.onNodeWithText("Oba! A lixeira está vazia!").assertIsDisplayed()
    }

    // LIX-02 AC 7: cancelar não exclui
    @Test
    fun cancellingDeleteKeepsFile() {
        openTrashedNote()
        rule.onNodeWithText("Apagar para sempre").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Cancelar").performClick()
        rule.waitForIdle()
        assertTrue(File(app.trashDir, "Ideia velha.md").exists())
        assertEquals(Routes.TRASH_NOTE, app.route)
    }

    // TIP-01 AC 4: a nota aberta da lixeira usa a fonte, o tamanho, a altura da linha e a margem escolhidos
    @Test
    fun trashedNoteUsesTheChosenTypography() {
        openTrashedNote()
        runBlocking {
            app.container.settingsStore.update { it.copy(font = TextFont.INTER, fontSize = 20, lineHeight = 1.8f, margin = 32) }
        }
        rule.waitForIdle()
        val layouts = mutableListOf<TextLayoutResult>()
        rule.onNodeWithTag(TRASH_NOTE_TEXT_TAG).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val style = layouts.single().layoutInput.style
        assertEquals(InterFamily, style.fontFamily)
        assertEquals(20.sp, style.fontSize)
        assertEquals(36f, style.lineHeight.value, 0.01f)
        assertEquals(32f, rule.onNodeWithTag(TRASH_NOTE_TEXT_TAG).getBoundsInRoot().left.value, 0.5f)
        val rootRight = rule.onRoot().getBoundsInRoot().right.value
        assertEquals(32f, rootRight - rule.onNodeWithTag(TRASH_NOTE_TEXT_TAG).getBoundsInRoot().right.value, 0.5f)
    }
}
