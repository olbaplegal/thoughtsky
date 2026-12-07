package dev.thoughtsky.app.ui.editor

import dev.thoughtsky.app.data.hasNoMarks
import dev.thoughtsky.app.data.marksText
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.DRAWER_ARCHIVE_TAG
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import dev.thoughtsky.app.ui.theme.PapelColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** MENU-01: the ⋮ menu of the editor (items, order, dividers, danger color, pin, lock and trash). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h1000dp")
class EditorMenuTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val metaFile get() = File(app.root, ".thoughtsky.json")

    private fun openNote(title: String = "Ideia", meta: String? = null, fromArchive: Boolean = false) {
        app.note("Ideia.md", "Ideia\nguardar", 2_000_000L)
        app.note("Livro.md", "Livro\nler", 3_000_000L)
        if (meta != null) metaFile.writeText(meta)
        app.launch()
        if (fromArchive) {
            rule.onNodeWithContentDescription("Abrir tags").performClick()
            rule.waitForIdle()
            rule.onNodeWithTag(DRAWER_ARCHIVE_TAG).performClick()
            rule.waitForIdle()
        }
        rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
        assertEquals(Routes.EDITOR, app.route)
    }

    private fun openMenu() {
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
    }

    private fun choose(item: String) {
        openMenu()
        rule.onNodeWithText(item).performClick()
        rule.waitForIdle()
    }

    private fun menuLabels(): List<String> =
        rule.onAllNodesWithTag(EDITOR_MENU_ITEM_TAG).fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].single().text }

    private fun itemNode(label: String) =
        rule.onAllNodesWithTag(EDITOR_MENU_ITEM_TAG).fetchSemanticsNodes().single { it.config[SemanticsProperties.Text].single().text == label }

    private fun listedTitles(): List<String> =
        rule.onNodeWithTag(NOTE_LIST_TAG).onChildren().fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].first().text }

    // MENU-01 AC 1 + AC 6 (+ MOD-01): os 8 itens nesta ordem, e o ⋮ não mostra mais "Em breve"
    @Test
    fun menuShowsTheEightItemsInOrder() {
        openNote()
        openMenu()
        assertEquals(
            listOf("Compartilhar", "Copiar como", "Exportar", "Salvar como modelo", "Fixar no topo", "Arquivar", "Bloquear", "Mover para lixeira"),
            menuLabels(),
        )
        assertEquals(0, app.count("Em breve"))
    }

    // MENU-01 AC 1: numa nota fixada, arquivada e bloqueada os rótulos viram Desafixar, Desarquivar e Desbloquear
    @Test
    fun menuOfPinnedArchivedLockedNoteShowsTheOppositeLabels() {
        openNote(meta = """{"version":1,"pinned":["Ideia.md"],"locked":["Ideia.md"],"archived":["Ideia.md"]}""", fromArchive = true)
        openMenu()
        assertEquals(
            listOf("Compartilhar", "Copiar como", "Exportar", "Salvar como modelo", "Desafixar", "Desarquivar", "Desbloquear", "Mover para lixeira"),
            menuLabels(),
        )
    }

    // MENU-01 AC 2: separadores antes de "Fixar no topo" e antes de "Mover para lixeira"; a lixeira na cor de perigo
    @Test
    fun menuHasTwoDividersAndTrashInDangerColor() {
        openNote()
        openMenu()
        val dividers = rule.onAllNodesWithTag(EDITOR_MENU_DIVIDER_TAG).fetchSemanticsNodes().map { it.boundsInRoot }
        assertEquals(2, dividers.size)
        fun bounds(label: String) = itemNode(label).boundsInRoot
        assertTrue(bounds("Exportar").bottom <= dividers[0].top && dividers[0].bottom <= bounds("Fixar no topo").top)
        assertTrue(bounds("Bloquear").bottom <= dividers[1].top && dividers[1].bottom <= bounds("Mover para lixeira").top)

        assertEquals(PapelColors.danger, itemNode("Mover para lixeira").config[MenuLabelColorKey])
        listOf("Compartilhar", "Copiar como", "Exportar", "Salvar como modelo", "Fixar no topo", "Arquivar", "Bloquear").forEach {
            assertEquals(it, PapelColors.text, itemNode(it).config[MenuLabelColorKey])
        }
        assertTrue(PapelColors.danger != PapelColors.text)
    }

    // MENU-01 AC 3: "Fixar no topo" fixa como na lista (grava e a nota vai ao topo com o alfinete); "Desafixar" desfaz
    @Test
    fun pinFromEditorPinsTheNoteInTheList() {
        openNote()
        choose("Fixar no topo")
        assertEquals("""{"version":1,"pinned":["Ideia.md"],"locked":[]}""", metaFile.marksText())
        openMenu()
        rule.onNodeWithText("Desafixar").assertIsDisplayed()
        rule.onNodeWithText("Desafixar").performClick()
        rule.waitForIdle()
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.marksText())
        choose("Fixar no topo")

        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.waitForIdle()
        assertEquals(listOf("Ideia", "Livro"), listedTitles())
        val row = rule.onNode(hasText("Ideia") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).fetchSemanticsNode()
        assertEquals(listOf("Fixada"), row.config[SemanticsProperties.ContentDescription])
    }

    // MENU-01 AC 4: "Bloquear" grava sem pedir autenticação
    @Test
    fun lockFromEditorLocksTheNote() {
        openNote()
        choose("Bloquear")
        assertEquals("""{"version":1,"pinned":[],"locked":["Ideia.md"]}""", metaFile.marksText())
        assertEquals(emptyList<String>(), app.authenticator.prompts)
        openMenu()
        rule.onNodeWithText("Desbloquear").assertIsDisplayed()
    }

    // MENU-01 AC 4: "Desbloquear" pede autenticação ("Desbloquear nota") e, com sucesso, desbloqueia
    @Test
    fun unlockFromEditorAsksAndUnlocks() {
        openNote(meta = """{"version":1,"pinned":[],"locked":["Ideia.md"]}""")
        app.authenticator.prompts.clear()
        choose("Desbloquear")
        assertEquals(listOf("Desbloquear nota"), app.authenticator.prompts)
        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.marksText())
    }

    // MENU-01 AC 4: autenticação cancelada mantém a nota bloqueada
    @Test
    fun unlockCancelledKeepsTheNoteLocked() {
        openNote(meta = """{"version":1,"pinned":[],"locked":["Ideia.md"]}""")
        app.authenticator.prompts.clear()
        app.authenticator.succeeds = false
        choose("Desbloquear")
        assertEquals(listOf("Desbloquear nota"), app.authenticator.prompts)
        assertEquals("""{"version":1,"pinned":[],"locked":["Ideia.md"]}""", metaFile.marksText())
        assertEquals(Routes.EDITOR, app.route)
    }

    // MENU-01 AC 4: sem credencial, "Bloquear" mostra a mensagem do menu da lista e não bloqueia
    @Test
    fun lockWithoutCredentialExplainsAndDoesNotLock() {
        openNote()
        app.authenticator.available = false
        choose("Bloquear")
        rule.onNodeWithText("Configure um bloqueio de tela no Android para bloquear notas.").assertIsDisplayed()
        assertTrue(metaFile.hasNoMarks())
    }

    // MENU-01 AC 4: sem credencial, "Desbloquear" mostra a mesma mensagem e mantém a nota bloqueada
    @Test
    fun unlockWithoutCredentialExplainsAndKeepsLocked() {
        openNote(meta = """{"version":1,"pinned":[],"locked":["Ideia.md"]}""")
        app.authenticator.prompts.clear()
        app.authenticator.available = false
        choose("Desbloquear")
        rule.onNodeWithText("Configure um bloqueio de tela no Android para bloquear notas.").assertIsDisplayed()
        assertEquals(emptyList<String>(), app.authenticator.prompts)
        assertEquals("""{"version":1,"pinned":[],"locked":["Ideia.md"]}""", metaFile.marksText())
    }

    // MENU-01 AC 5: "Mover para lixeira" grava o texto, manda a nota para a lixeira, volta para a lista e mostra
    // "Nota movida para a lixeira" com "Desfazer"; "Desfazer" devolve a nota
    @Test
    fun trashFromEditorGoesBackToListWithUndo() {
        openNote()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInputSelection(TextRange("Ideia\nguardar".length))
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput(" agora")
        choose("Mover para lixeira")

        assertEquals(Routes.NOTES, app.route)
        assertFalse(File(app.root, "Ideia.md").exists())
        assertEquals("Ideia\nguardar agora", File(app.trashDir, "Ideia.md").readText())
        assertEquals(listOf("Livro"), listedTitles())
        rule.onNodeWithText("Nota movida para a lixeira").assertIsDisplayed()
        rule.onNodeWithText("Desfazer").performClick()
        rule.waitForIdle()

        assertEquals("Ideia\nguardar agora", File(app.root, "Ideia.md").readText())
        assertFalse(File(app.trashDir, "Ideia.md").exists())
        assertEquals(listOf("Ideia", "Livro"), listedTitles())
    }
}
