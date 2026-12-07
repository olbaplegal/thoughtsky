package dev.thoughtsky.app.ui.notes

import dev.thoughtsky.app.data.hasNoMarks
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import dev.thoughtsky.app.ui.Routes
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.trash.TRASH_LIST_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** SEL-04: swiping a note, to either side, reveals nothing and changes nothing. */
@RunWith(RobolectricTestRunner::class)
class NoSwipeActionsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val metaFile get() = File(app.root, ".thoughtsky.json")

    private fun row(list: String, title: String): SemanticsNodeInteraction =
        rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(list)))

    private fun titles(list: String) = rule.onNodeWithTag(list).onChildren().fetchSemanticsNodes()
        .map { it.config[SemanticsProperties.Text].first().text }

    /** Nodes of [list] that a revealed action would add (the old "Fixar"/"Desafixar"/"Lixeira" blocks). */
    private fun revealedActions(list: String) = listOf("Fixar", "Desafixar", "Lixeira").sumOf { label ->
        rule.onAllNodes(hasText(label) and hasAnyAncestor(hasTestTag(list))).fetchSemanticsNodes().size
    } + rule.onAllNodes(hasContentDescription("Mover para lixeira") and hasAnyAncestor(hasTestTag(list))).fetchSemanticsNodes().size

    private fun swipe(list: String, title: String, gesture: TouchInjectionScope.() -> Unit) {
        val before = row(list, title).fetchSemanticsNode().boundsInRoot
        row(list, title).performTouchInput(gesture)
        rule.waitForIdle()
        assertEquals(0, revealedActions(list))
        // The row did not move aside.
        assertEquals(before.left, row(list, title).fetchSemanticsNode().boundsInRoot.left)
    }

    // SEL-04 AC 1: na lista, deslizar para a esquerda ou para a direita não revela botões nem muda a nota
    @Test
    fun swipingANoteOfTheListDoesNothing() {
        app.note("Ideia.md", "Ideia\nguardar", 2_000_000L)
        app.note("Livro.md", "Livro\nler", 1_000_000L)
        app.launch()

        swipe(NOTE_LIST_TAG, "Livro") { swipeLeft() }
        swipe(NOTE_LIST_TAG, "Livro") { swipeLeft(startX = centerX, endX = left) }
        assertEquals(Routes.NOTES, app.route)
        swipe(NOTE_LIST_TAG, "Ideia") { swipeRight(startX = centerX, endX = right) }

        assertEquals(listOf("Ideia", "Livro"), titles(NOTE_LIST_TAG))
        assertEquals("Ideia\nguardar", File(app.root, "Ideia.md").readText())
        assertEquals("Livro\nler", File(app.root, "Livro.md").readText())
        assertEquals(emptyList<String>(), app.trashDir.list()!!.toList())
        assertTrue(metaFile.hasNoMarks())
        assertEquals(Routes.NOTES, app.route)
    }

    // SEL-04 AC 1: na Lixeira, deslizar para os dois lados também não faz nada
    @Test
    fun swipingANoteOfTheTrashDoesNothing() {
        app.trashedNote("Velha.md", "Velha\njogada fora", 2_000_000L)
        app.trashedNote("Antiga.md", "Antiga\nmais ainda", 1_000_000L)
        app.launch()
        app.openTrash()

        swipe(TRASH_LIST_TAG, "Antiga") { swipeLeft() }
        swipe(TRASH_LIST_TAG, "Velha") { swipeRight(startX = centerX, endX = right) }

        assertEquals(listOf("Velha", "Antiga"), titles(TRASH_LIST_TAG))
        assertEquals("Velha\njogada fora", File(app.trashDir, "Velha.md").readText())
        assertEquals("Antiga\nmais ainda", File(app.trashDir, "Antiga.md").readText())
        assertEquals(emptyList<String>(), app.root.list()!!.filter { it.endsWith(".md") })
        assertTrue(metaFile.hasNoMarks())
    }
}
