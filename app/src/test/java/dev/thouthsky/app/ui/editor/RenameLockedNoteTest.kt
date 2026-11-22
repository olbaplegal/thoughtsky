package dev.thouthsky.app.ui.editor

import android.Manifest
import android.app.Activity
import android.app.Application.ActivityLifecycleCallbacks
import android.os.Bundle
import android.os.Environment
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import dev.thouthsky.app.MainActivity
import dev.thouthsky.app.ThouthskyApplication
import dev.thouthsky.app.platform.FakeAuthenticator
import dev.thouthsky.app.ui.notes.NOTE_LIST_TAG
import dev.thouthsky.app.ui.notes.UNLOCK_PROMPT_TITLE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File

/** Edge case: a locked note renamed while open (unlocked) stays unlocked under its new name. */
@RunWith(RobolectricTestRunner::class)
class RenameLockedNoteTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val root = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Thoughtsky")
    private val container get() = ApplicationProvider.getApplicationContext<ThouthskyApplication>().container
    private val authenticator = FakeAuthenticator()

    // Renomear pelo título com a nota aberta e então recriar a tela (girar) mantém o texto, sem pedir de novo
    @Test
    fun renamingOpenLockedNoteThenRecreatingKeepsItOpen() {
        root.mkdirs()
        File(root, "Segredo.md").writeText("Segredo\nsenha do cofre")
        File(root, ".thouthsky.json").writeText("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""")
        val application = ApplicationProvider.getApplicationContext<ThouthskyApplication>()
        shadowOf(application).grantPermissions(Manifest.permission.MANAGE_EXTERNAL_STORAGE)
        // Every MainActivity, right after onCreate sets the real prompt, sees the fake one instead
        application.registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityPostCreated(activity: Activity, savedInstanceState: Bundle?) {
                container.authenticator = authenticator
            }
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        rule.activityRule.scenario.recreate()
        rule.waitUntil(5_000) { rule.onAllNodes(hasText("Segredo") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).fetchSemanticsNodes().isNotEmpty() }

        rule.onNode(hasText("Segredo") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextReplacement("Cofre\nsenha do cofre")
        // The screen stops (saving right away): the file takes the new title
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.waitUntil(5_000) { File(root, "Cofre.md").exists() && container.repository.meta.value.isLocked("Cofre.md") }
        rule.waitForIdle()

        rule.activityRule.scenario.recreate()
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()

        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Cofre\nsenha do cofre")
        assertEquals(listOf(UNLOCK_PROMPT_TITLE), authenticator.prompts)
        assertTrue(container.lockSession.isUnlocked("Cofre.md"))
        assertFalse(File(root, "Segredo.md").exists())
    }
}
