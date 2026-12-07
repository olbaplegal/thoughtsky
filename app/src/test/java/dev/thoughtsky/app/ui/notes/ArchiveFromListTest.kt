package dev.thoughtsky.app.ui.notes

import dev.thoughtsky.app.data.marksText
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** ARQ-01 / ARQ-02: "Arquivo" in the drawer and Arquivar/Desarquivar from the long-press menu. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h1000dp")
class ArchiveFromListTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val metaFile get() = File(app.root, ".thoughtsky.json")
    private val oldBytes = "Velha\nguardada #casa".toByteArray()

    private fun givenNotes(meta: String? = null) {
        app.note("Ideia.md", "Ideia\nfazer #casa", 2_000_000L)
        File(app.root, "Velha.md").apply { writeBytes(oldBytes) }.setLastModified(1_000_000L)
        if (meta != null) metaFile.writeText(meta)
        app.launch()
    }

    private fun openDrawer() {
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
    }

    private fun selectInDrawer(tag: String) {
        openDrawer()
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
    }

    /** Titles in the list, in order; empty when the list is not shown (no notes). */
    private fun listedTitles(): List<String> =
        if (rule.onAllNodes(hasTestTag(NOTE_LIST_TAG)).fetchSemanticsNodes().isEmpty()) emptyList()
        else rule.onNodeWithTag(NOTE_LIST_TAG).onChildren().fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.Text].first().text }

    private fun longPress(title: String, item: String) {
        rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performTouchInput { longClick() }
        rule.waitForIdle()
        // SEL-01: the long press selects the note; its actions are in the selection bar's ⋮.
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
        rule.onNodeWithText(item).performClick()
        rule.waitForIdle()
    }

    private fun drawerIcons(tag: String) =
        rule.onAllNodes(SemanticsMatcher.keyIsDefined(DrawerIconKey) and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)
            .fetchSemanticsNodes().map { it.config[DrawerIconKey] }

    // ARQ-02 AC 4: "Arquivo" logo acima de "Lixeira" (nenhuma linha entre elas), com o ícone de caixa de arquivo (L-009)
    @Test
    fun drawerShowsArchiveRightAboveTrashWithArchiveBoxIcon() {
        givenNotes()
        openDrawer()
        rule.onNodeWithTag(DRAWER_ARCHIVE_TAG).assertIsDisplayed().assert(hasText("Arquivo"))
        val pinned = rule.onNodeWithTag(DRAWER_PINNED_TAG).getBoundsInRoot()
        val archive = rule.onNodeWithTag(DRAWER_ARCHIVE_TAG).getBoundsInRoot()
        val trash = rule.onNodeWithTag(DRAWER_TRASH_TAG).getBoundsInRoot()
        assertTrue(pinned.bottom <= archive.top)
        assertTrue(archive.bottom <= trash.top)
        // adjacent rows: only the 2 dp spacing between them
        assertEquals(2f, (trash.top - archive.bottom).value, 0.5f)
        assertEquals(listOf(ThoughtskyIcons.Archive), drawerIcons(DRAWER_ARCHIVE_TAG))
        assertEquals(listOf(ThoughtskyIcons.Trash), drawerIcons(DRAWER_TRASH_TAG))
    }

    // ARQ-01 AC 1 + AC 7 + ARQ-02 AC 3 + AC 5: arquivar pelo toque longo grava no .thoughtsky.json, tira a nota
    // de Notas, da tag e da contagem, e ela aparece só em "Arquivo" (com esse título); o .md não muda
    @Test
    fun archiveFromLongPressHidesNoteAndShowsItUnderArchive() {
        givenNotes()
        assertEquals(listOf("Ideia", "Velha"), listedTitles())
        openDrawer()
        rule.onNodeWithTag(drawerTagTestTag("casa")).assert(hasText("2"))
        rule.onNodeWithTag(DRAWER_ALL_TAG).performClick()
        rule.waitForIdle()

        longPress("Velha", "Arquivar")

        assertEquals("""{"version":1,"pinned":[],"locked":[],"archived":["Velha.md"]}""", metaFile.marksText())
        assertArrayEquals(oldBytes, File(app.root, "Velha.md").readBytes())
        assertEquals(listOf("Ideia"), listedTitles())
        openDrawer()
        rule.onNodeWithTag(drawerTagTestTag("casa")).assert(hasText("1"))
        rule.onNodeWithTag(drawerTagTestTag("casa")).performClick()
        rule.waitForIdle()
        assertEquals(listOf("Ideia"), listedTitles())

        selectInDrawer(DRAWER_ARCHIVE_TAG)
        rule.onNodeWithTag(TOP_TITLE_TAG).assertTextEquals("Arquivo")
        assertEquals(listOf("Velha"), listedTitles())
    }

    // ARQ-01 AC 6: em "Arquivo" o toque longo mostra "Desarquivar"; a nota volta às listas normais
    @Test
    fun unarchiveFromArchiveReturnsNoteToNormalLists() {
        givenNotes("""{"version":1,"pinned":[],"locked":[],"archived":["Velha.md"]}""")
        assertEquals(listOf("Ideia"), listedTitles())
        selectInDrawer(DRAWER_ARCHIVE_TAG)
        assertEquals(listOf("Velha"), listedTitles())
        rule.onNode(hasText("Velha") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performTouchInput { longClick() }
        rule.waitForIdle()
        // SEL-01: the long press selects the note; its actions are in the selection bar's ⋮.
        rule.onNodeWithContentDescription("Mais opções").performClick()
        rule.waitForIdle()
        assertEquals(0, app.count("Arquivar"))
        rule.onNodeWithText("Desarquivar").performClick()
        rule.waitForIdle()

        assertEquals("""{"version":1,"pinned":[],"locked":[]}""", metaFile.marksText())
        assertEquals(emptyList<String>(), listedTitles())
        selectInDrawer(DRAWER_ALL_TAG)
        assertEquals(listOf("Ideia", "Velha"), listedTitles())
        openDrawer()
        rule.onNodeWithTag(drawerTagTestTag("casa")).assert(hasText("2"))
        assertArrayEquals(oldBytes, File(app.root, "Velha.md").readBytes())
    }
}
