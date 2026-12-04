package dev.thouthsky.app.ui

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import dev.thouthsky.app.ui.editor.EDITOR_FIELD_TAG
import dev.thouthsky.app.ui.editor.OPEN_LINK_ACTION
import dev.thouthsky.app.ui.notes.UNLOCK_PROMPT_TITLE
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.time.Duration

/** LINK-01 AC 5, 6, 8: links open notes on top of the one that cites them. */
@RunWith(RobolectricTestRunner::class)
class LinkNavigationTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    private fun field() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        rule.waitForIdle()
    }

    private fun openNote(fileName: String) {
        rule.runOnUiThread { app.navController.navigate(Routes.editor(fileName)) }
        rule.waitForIdle()
    }

    private fun openLink(shown: String) {
        val actions = field().fetchSemanticsNode().config[SemanticsActions.CustomActions]
        rule.runOnUiThread { actions.single { it.label == "$OPEN_LINK_ACTION $shown" }.action() }
        idle()
    }

    private fun back() {
        rule.onNodeWithContentDescription("Voltar").performClick()
        idle()
    }

    @Test
    fun titleIsEncodedAndDecodedBack() {
        val title = "50% de a/b? sim & não #1"
        app.launch()
        assertTrue(Routes.editor(null, title).startsWith("editor?title="))
        assertTrue(' ' !in Routes.editor(null, title))
        rule.runOnUiThread { app.navController.navigate(Routes.editor(null, title)) }
        rule.waitForIdle()
        assertEquals(Routes.EDITOR, app.route)
        assertEquals(title, app.argument("title"))
        assertEquals(null, app.argument("file"))
        field().assertTextEquals(title)
    }

    @Test
    fun existingRoutesKeepWorking() {
        assertEquals("editor", Routes.editor())
        assertEquals("editor?file=A%20b.md", Routes.editor("A b.md"))
    }

    // LINK-01 AC 5: abre a nota citada, empilhada; Voltar volta à de origem
    @Test
    fun linkOpensTheNoteAndBackReturns() {
        app.note("Plano.md", "Plano\ncorpo do plano")
        app.note("A.md", "A\nveja [[Plano]]")
        app.launch()
        openNote("A.md")

        openLink("Plano")

        assertEquals("Plano.md", app.argument("file"))
        field().assertTextEquals("Plano\ncorpo do plano")
        back()
        assertEquals("A.md", app.argument("file"))
        field().assertTextEquals("A\nveja [[Plano]]")
        back()
        assertEquals(Routes.NOTES, app.route)
    }

    // LINK-01 AC 6 + Edge case: link quebrado abre nota nova com o alvo; sair sem digitar mantém a nota
    @Test
    fun brokenLinkOpensANewNoteWithTheTitleThatIsKept() {
        app.note("A.md", "A\nveja [[Ideia nova]]")
        app.launch()
        openNote("A.md")

        openLink("Ideia nova")

        assertEquals(null, app.argument("file"))
        field().assertTextEquals("Ideia nova")
        back()
        assertEquals("A.md", app.argument("file"))
        assertEquals("Ideia nova", File(app.root, "Ideia nova.md").readText())
        // Now the link finds the note.
        openLink("Ideia nova")
        assertEquals("Ideia nova.md", app.argument("file"))
    }

    // LINK-01 AC 8: nota bloqueada pede o desbloqueio de sempre
    @Test
    fun lockedNoteAsksToUnlock() {
        app.note("Segredo.md", "Segredo\noculto")
        app.note("A.md", "A\n[[Segredo]]")
        app.launch()
        runBlocking { app.container.repository.setLocked("Segredo.md", true) }
        openNote("A.md")

        app.authenticator.succeeds = false
        openLink("Segredo")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), app.authenticator.prompts)
        assertEquals("A.md", app.argument("file"))

        app.authenticator.succeeds = true
        openLink("Segredo")
        assertEquals(2, app.authenticator.prompts.size)
        assertEquals("Segredo.md", app.argument("file"))
        field().assertTextEquals("Segredo\noculto")
    }
}
