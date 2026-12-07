package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.domain.NoteMeta
import dev.thoughtsky.app.ui.TestApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** ARQ-02 edge case: the editor's tag autocomplete leaves out tags that only archived notes have. */
@RunWith(RobolectricTestRunner::class)
class ArchivedTagSuggestionsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private fun suggested(option: String) =
        rule.onAllNodes(hasText(option) and hasAnyAncestor(hasTestTag(TAG_SUGGESTIONS_TAG))).fetchSemanticsNodes().size

    @Test
    fun tagsOnlyInArchivedNotesAreNotSuggested() {
        val typed = TextFieldValue("Nova #tra", TextRange(9))
        val notes = listOf(
            Note("Ativa.md", "Ativa\n#trabalho", 0),
            Note("Velha.md", "Velha\n#tralha #trabalho", 0),
        )
        val archived = NoteMeta(archived = setOf("Velha.md"))
        assertEquals(listOf("#trabalho"), editorTagSuggestions(typed, notes, null, archived)?.options)
        // the same notes, none archived: both tags are suggested
        assertEquals(listOf("#trabalho", "#tralha"), editorTagSuggestions(typed, notes, null, NoteMeta())?.options)
        // only an archived note has the tag: no suggestion at all
        assertNull(editorTagSuggestions(TextFieldValue("Nova #tral", TextRange(10)), notes, null, archived))
    }

    @Test
    fun editorDoesNotSuggestTagsOfArchivedNotes() {
        app.note("Ativa.md", "Ativa\n#trabalho")
        app.note("Velha.md", "Velha\n#tralha")
        File(app.root, ".thoughtsky.json").writeText("""{"version":1,"pinned":[],"locked":[],"archived":["Velha.md"]}""")
        app.launch()
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Nota #tra")
        rule.waitForIdle()

        assertEquals(1, suggested("#trabalho"))
        assertEquals(0, suggested("#tralha"))
    }
}
