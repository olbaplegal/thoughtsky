package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** LINK-02: link suggestions in the editor. */
@RunWith(RobolectricTestRunner::class)
class LinkSuggestionsBarTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val notes = listOf(Note("Plano.md", "Plano", 3), Note("Planilha.md", "Planilha", 2), Note("Ação.md", "Ação", 1))

    @Test
    fun collapsedSelectionGivesTheOptions() {
        val value = TextFieldValue("Veja [[pla", TextRange(10))
        assertEquals(listOf("Plano", "Planilha"), editorLinkSuggestions(value, notes, "Outra.md")?.options)
        assertEquals(listOf("Planilha"), editorLinkSuggestions(value, notes, "Plano.md")?.options)
    }

    @Test
    fun extendedSelectionGivesNothing() {
        assertNull(editorLinkSuggestions(TextFieldValue("Veja [[pla", TextRange(7, 10)), notes, null))
    }

    @Test
    fun barShowsTheOptionsInOrderAndTapPicksTheName() {
        var picked: String? = null
        rule.setContent { ThoughtskyTheme { LinkSuggestionsBar(listOf("Plano", "Planilha", "Meu plano")) { picked = it } } }

        val shown = rule.onNodeWithTag(LINK_SUGGESTIONS_TAG).onChildren().fetchSemanticsNodes()
            .map { it.config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString() }
        assertEquals(listOf("Plano", "Planilha", "Meu plano"), shown)

        rule.onNode(hasText("Planilha") and hasAnyAncestor(hasTestTag(LINK_SUGGESTIONS_TAG))).performClick()
        assertEquals("Planilha", picked)
        assertEquals(0, rule.onAllNodesWithTag(TAG_SUGGESTIONS_TAG).fetchSemanticsNodes().size)
    }
}
