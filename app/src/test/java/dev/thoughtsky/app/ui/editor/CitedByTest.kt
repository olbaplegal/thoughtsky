package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** LINK-04: "Citada por" in the info sheet. */
@RunWith(RobolectricTestRunner::class)
class CitedByTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<String>()

    private fun show(citedBy: List<Note>) {
        rule.setContent {
            ThoughtskyTheme {
                NoteInfoSheet(
                    text = "B\ncorpo #tag",
                    fileName = "B.md",
                    createdAt = null,
                    modifiedAt = null,
                    onDismiss = {},
                    citedBy = citedBy,
                    onOpenNote = { opened += it },
                )
            }
        }
        rule.waitForIdle()
    }

    private fun citedTitles() = rule.onAllNodes(hasAnyAncestor(hasTestTag(CITED_BY_TAG)) and hasClickAction())
        .fetchSemanticsNodes().map { node -> node.config[SemanticsProperties.Text].joinToString { it.text } }

    private fun rows() = rule.onAllNodesWithTag(INFO_ROW_TAG).fetchSemanticsNodes()
        .map { node -> node.config[SemanticsProperties.Text].map { it.text } }

    @Test
    fun citingNotesAreListedInTheGivenOrder() {
        show(listOf(Note("A.md", "# Ata\nveja [[B]]", 2), Note("Z.md", "Zeta\n[[B]]", 1)))
        rule.onNodeWithTag(CITED_BY_TAG).assertExists()
        assertEquals(1, rule.onAllNodesWithText("Citada por").fetchSemanticsNodes().size)
        assertEquals(listOf("Ata", "Zeta"), citedTitles())
    }

    @Test
    fun tappingATitleOpensItsNote() {
        show(listOf(Note("A.md", "# Ata\nveja [[B]]", 2), Note("Z.md", "Zeta\n[[B]]", 1)))
        // The sheet opens half-expanded and this last row may be off screen: click through its action.
        rule.onNode(hasText("Zeta") and hasAnyAncestor(hasTestTag(CITED_BY_TAG))).performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        assertEquals(listOf("Z.md"), opened)
    }

    @Test
    fun withoutCitationsThereIsNoSection() {
        show(emptyList())
        assertEquals(0, rule.onAllNodesWithTag(CITED_BY_TAG).fetchSemanticsNodes().size)
        assertEquals(0, rule.onAllNodesWithText("Citada por").fetchSemanticsNodes().size)
    }

    @Test
    fun lockedNoteShowsOnlyItsTitle() {
        show(listOf(Note("S.md", "Segredo\nconteúdo secreto [[B]]", 1)))
        assertEquals(listOf("Segredo"), citedTitles())
        assertEquals(0, rule.onAllNodesWithText("conteúdo secreto", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun theOtherRowsDoNotChange() {
        show(listOf(Note("A.md", "Ata\n[[B]]", 2)))
        assertEquals(
            listOf("Palavras", "Caracteres", "Parágrafos", "Tempo de leitura", "Criada em", "Modificada em", "Arquivo", "Tags"),
            rows().map { it.first() },
        )
    }
}
