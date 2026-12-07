package dev.thoughtsky.app.ui.editor

import android.Manifest
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Environment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import dev.thoughtsky.app.MainActivity
import dev.thoughtsky.app.ThoughtskyApplication
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The real app (MainActivity) going through a system light → dark configuration change (AD-005). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+notnight")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemeChangeTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val root = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Thoughtsky")

    /** Grants all files access and comes back to the app, which then shows the list. */
    private fun grantAndReturn() {
        shadowOf(ApplicationProvider.getApplicationContext<ThoughtskyApplication>())
            .grantPermissions(Manifest.permission.MANAGE_EXTERNAL_STORAGE)
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
    }

    /** Color of the editor background, sampled in the left margin beside the text. */
    private fun editorBackground(): Color {
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        return Color(bitmap.getPixel(2, bitmap.height / 2))
    }

    private fun mdFiles() = root.listFiles()!!.filter { it.isFile && it.name.endsWith(".md") }.map { it.name }.sorted()

    // TEMA-01 AC 3 + TEMA-02 edge case: o modo do Android muda com a nota aberta → continua Papel,
    // texto em edição intacto
    @Test
    fun switchingToDarkModeKeepsTheThemeAndTheTextBeingEdited() {
        grantAndReturn()
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("Viagem\nmalas")
        assertEquals(Color(0xFFFBFAF7), editorBackground())

        RuntimeEnvironment.setQualifiers("+night")
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()

        // The system really is in dark mode now, and the app still draws Papel
        assertEquals(
            Configuration.UI_MODE_NIGHT_YES,
            rule.activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK,
        )
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Viagem\nmalas")
        assertEquals(Color(0xFFFBFAF7), editorBackground())

        // Same note after the change: more text goes to the same file, no duplicate
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput(" e mapa")
        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.waitForIdle()
        assertEquals(listOf("Viagem.md"), mdFiles())
        assertEquals("Viagem\nmalas e mapa", File(root, "Viagem.md").readText())
    }
}
