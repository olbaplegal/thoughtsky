package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** ANX-03 AC 3, 4, 5: "Remover da nota" from the long press menu, undone by Desfazer. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "+w411dp-h1000dp")
class RemoveAttachmentTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private val field get() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    private val text = "Nota\n![](anexos/a.png)\nfim"

    private val file get() = File(app.root, "anexos/a.png")

    private fun openNote() {
        file.parentFile!!.mkdirs()
        file.writeBytes(byteArrayOf(1, 2, 3))
        app.note("Nota.md", text)
        app.launch()
        rule.onNode(hasText("Nota") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun remove() {
        rule.onNodeWithTag("attachment_image:a.png").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithText("Remover da nota").performClick()
        rule.waitForIdle()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    // ANX-03 AC 4: remover tira a linha do texto salvo e o arquivo continua em anexos/
    @Test
    fun removingDeletesTheLineAndKeepsTheFile() {
        openNote()
        remove()

        field.assertTextEquals("Nota\nfim")
        rule.onNodeWithTag("attachment_image:a.png").assertDoesNotExist()
        pressBack()
        assertEquals("Nota\nfim", File(app.root, "Nota.md").readText())
        assertArrayEquals(byteArrayOf(1, 2, 3), file.readBytes())
    }

    // ANX-03 AC 5: Desfazer logo depois devolve a linha, e a imagem aparece de novo
    @Test
    fun undoBringsTheLineAndTheImageBack() {
        openNote()
        field.performTouchInput { click(Offset(width - 2f, height - 2f)) }
        rule.waitForIdle()
        remove()
        field.assertTextEquals("Nota\nfim")

        rule.onNodeWithContentDescription("Desfazer").performClick()
        rule.waitForIdle()

        field.assertTextEquals(text)
        rule.onNodeWithTag("attachment_image:a.png").assertIsDisplayed()
        pressBack()
        assertEquals(text, File(app.root, "Nota.md").readText())
    }
}
