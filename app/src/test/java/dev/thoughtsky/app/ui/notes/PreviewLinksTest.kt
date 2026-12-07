package dev.thoughtsky.app.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.text.AnnotatedString
import dev.thoughtsky.app.domain.Note
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.theme.PapelColors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** LINK-05: links in the preview of the note list. */
@RunWith(RobolectricTestRunner::class)
class PreviewLinksTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    /** The preview of the only note in the list, with its styles. */
    private fun preview(): AnnotatedString =
        rule.onAllNodesWithTag(NOTE_PREVIEW_TAG, useUnmergedTree = true).fetchSemanticsNodes().single()
            .config[SemanticsProperties.Text].single()

    private fun AnnotatedString.linkRanges(): List<IntRange> =
        spanStyles.filter { it.item.color == PapelColors.link }.map { it.start until it.end }

    // LINK-05 AC 1
    @Test
    fun linkShowsItsTitleInTheLinkColorWithoutBrackets() {
        app.note("A.md", "A\nVeja [[Plano]] hoje")
        app.launch()
        val shown = preview()
        assertEquals("Veja Plano hoje", shown.text)
        assertEquals(listOf(5 until 10), shown.linkRanges())
    }

    // LINK-05 AC 2
    @Test
    fun aliasShowsOnlyItsText() {
        app.note("A.md", "A\n[[Plano|meu plano]] e [[Ideia nova]]")
        app.launch()
        val shown = preview()
        assertEquals("meu plano e Ideia nova", shown.text)
        assertEquals(listOf(0 until 9, 12 until 22), shown.linkRanges())
    }

    // LINK-05 AC 3
    @Test
    fun lockedNoteShowsNoLinks() {
        app.note("A.md", "A\nVeja [[Plano]]")
        app.launch()
        runBlocking { app.container.repository.setLocked("A.md", true) }
        rule.waitForIdle()
        val shown = preview()
        assertEquals("Nota bloqueada", shown.text)
        assertEquals(emptyList<IntRange>(), shown.linkRanges())
    }

    @Test
    fun previewWithoutLinksIsUnchanged() {
        app.note("A.md", "A\n**texto** comum #tag")
        app.launch()
        val shown = preview()
        assertEquals("texto comum #tag", shown.text)
        assertEquals(emptyList<IntRange>(), shown.linkRanges())
    }

    @Test
    fun previewWithLinksPaintsEachRange() {
        val shown = previewWithLinks(Note("A.md", "A\n[[x]] y [[z|w]]", 0L), Color.Red)
        assertEquals("x y w", shown.text)
        assertEquals(listOf(0 until 1, 4 until 5), shown.spanStyles.map { it.start until it.end })
    }
}
