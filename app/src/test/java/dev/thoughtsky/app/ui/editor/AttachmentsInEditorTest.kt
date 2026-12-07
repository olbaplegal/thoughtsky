package dev.thoughtsky.app.ui.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.roundToInt

/** ANX-01 AC 6 + AC 7, ANX-02 AC 4, ANX-03 AC 6: images and cards drawn inside the editor's text. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "+w411dp-h1000dp")
class AttachmentsInEditorTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private val field get() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    private val image = "![](anexos/a.png)"

    /** Opens the note "Nota" holding [text], with the files [files] in `anexos/`. */
    private fun openNote(text: String, vararg files: String) {
        File(app.root, "anexos").mkdirs()
        files.forEach { File(app.root, "anexos/$it").writeBytes(byteArrayOf(1, 2, 3)) }
        app.note("Nota.md", text)
        app.launch()
        rule.onNode(hasText("Nota") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
    }

    /** Focuses the field by a tap at the end of its last line, then puts the cursor at [cursor]. */
    private fun placeCursor(cursor: Int) {
        field.performTouchInput { click(Offset(width - 2f, height - 2f)) }
        rule.waitForIdle()
        field.performTextInputSelection(TextRange(cursor))
        rule.waitForIdle()
    }

    private fun fieldLayout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        field.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.single()
    }

    private fun lineHeight(layout: TextLayoutResult, line: Int) = layout.getLineBottom(line) - layout.getLineTop(line)

    private fun px(dp: Float) = dp * rule.density.density

    // ANX-01 AC 6: a linha só com o link mostra a imagem na largura do texto, e não o texto do link
    @Test
    fun imageLineShowsTheImageAndNotTheLinkText() {
        val text = "Nota\n$image\nfim"
        openNote(text, "a.png")

        val node = rule.onNodeWithTag("attachment_image:a.png").assertIsDisplayed().fetchSemanticsNode()
        val layout = fieldLayout()
        val start = text.indexOf(image)
        assertEquals(text.length, layout.layoutInput.text.length)
        assertTrue(layout.layoutInput.text.spanStyles.any { it.item.color == Color.Transparent && it.start <= start && it.end >= start + image.length })
        // The line reserves the image's height (1000×500 → half the width); the next line comes below it.
        val width = layout.size.width.toFloat()
        val line = layout.getLineForOffset(start)
        assertEquals(width / 2, lineHeight(layout, line), 2f)
        assertEquals(width, node.size.width.toFloat(), 1f)
        assertEquals(width / 2, node.size.height.toFloat(), 2f)
        val fieldTop = field.fetchSemanticsNode().positionInRoot.y
        assertEquals(layout.getLineTop(line), node.positionInRoot.y - fieldTop, 2f)
        assertTrue(layout.getLineTop(layout.getLineForOffset(text.indexOf("fim"))) >= layout.getLineBottom(line) - 1)
    }

    // ANX-01 AC 7: com o cursor na linha, o texto do link aparece e a imagem continua, logo abaixo dele
    @Test
    fun cursorOnTheLineShowsTheLinkTextAboveTheImage() {
        val text = "Nota\n$image\nfim"
        openNote(text, "a.png")
        val start = text.indexOf(image)
        val end = start + image.length
        placeCursor(start + 3)

        val layout = fieldLayout()
        assertEquals(text.length + 2, layout.layoutInput.text.length)
        assertTrue(layout.layoutInput.text.spanStyles.none { it.item.color == Color.Transparent && it.start <= start && it.end >= end })
        val textLine = layout.getLineForOffset(start)
        val blockLine = layout.getLineForOffset(end + 1)
        assertEquals(textLine + 1, blockLine)
        assertTrue(lineHeight(layout, textLine) < px(60f))
        assertEquals(layout.size.width / 2f, lineHeight(layout, blockLine), 2f)
        val node = rule.onNodeWithTag("attachment_image:a.png").assertIsDisplayed().fetchSemanticsNode()
        val fieldTop = field.fetchSemanticsNode().positionInRoot.y
        assertEquals(layout.getLineTop(blockLine), node.positionInRoot.y - fieldTop, 2f)
        field.assertTextEquals(text)
    }

    // Edge case: texto além do link na linha → texto comum, sem imagem
    @Test
    fun linkWithOtherTextIsPlainText() {
        val text = "Nota\nveja $image"
        openNote(text, "a.png")
        rule.onNodeWithTag("attachment_image:a.png").assertDoesNotExist()
        assertEquals(text.length, fieldLayout().layoutInput.text.length)
    }

    // ANX-02 AC 4: link para arquivo que não é imagem → cartão com o nome
    @Test
    fun fileLinkIsACard() {
        openNote("Nota\n[contrato.pdf](anexos/contrato.pdf)", "contrato.pdf")
        rule.onNodeWithTag("attachment_card:contrato.pdf").assertIsDisplayed()
    }

    // ANX-03 AC 6: link para arquivo que não existe → cartão "Arquivo não encontrado"
    @Test
    fun missingFileIsTheNotFoundCard() {
        openNote("Nota\n![](anexos/sumiu.png)")
        rule.onNodeWithTag("attachment_missing:sumiu.png").assertIsDisplayed()
    }

    // Edge case: imagem que não decodifica → cartão de arquivo
    @Test
    fun undecodableImageIsAFileCard() {
        app.attachmentImages = dev.thoughtsky.app.ui.attachments.FakeAttachmentImages(undecodable = setOf("a.png"))
        openNote("Nota\n$image", "a.png")
        rule.onNodeWithTag("attachment_card:a.png").assertIsDisplayed()
        rule.onNodeWithTag("attachment_image:a.png").assertDoesNotExist()
    }

    // Com o cursor na linha da imagem, tocar na caixa de uma tarefa abaixo marca a tarefa certa
    @Test
    fun taskBelowTheImageTogglesWithTheCursorOnTheImageLine() {
        val text = "Nota\n$image\n- [ ] ligar\n- [ ] pagar"
        openNote(text, "a.png")
        placeCursor(text.indexOf(image) + 3)

        val layout = fieldLayout()
        assertEquals(text.length + 2, layout.layoutInput.text.length)
        val task = text.indexOf("- [ ] ligar")
        val box = layout.getBoundingBox(task + 2 + 2) // the box glyph, 2 characters later on screen
        val slop = px(12f)
        val tap = Offset(box.right + slop / 2, box.center.y)
        // Discriminating: an unmapped offset lands 2 characters earlier, whose box ends far to the left.
        assertTrue(tap.x > layout.getBoundingBox(task + 2).right + slop)
        field.performTouchInput { click(tap) }
        rule.waitForIdle()

        field.assertTextEquals("Nota\n$image\n- [x] ligar\n- [ ] pagar")
    }

    // A divisória abaixo da imagem continua na linha dela com o cursor na linha da imagem
    @Test
    fun dividerBelowTheImageStaysOnItsLine() {
        val text = "Nota\n$image\n---\nfim"
        openNote(text, "a.png")
        val end = text.indexOf(image) + image.length
        placeCursor(end - 2)

        val layout = fieldLayout()
        assertEquals(text.length + 2, layout.layoutInput.text.length)
        val dividerLine = layout.getLineForOffset(text.indexOf("---") + 2)
        val blockLine = layout.getLineForOffset(end + 1)
        assertNotEquals(blockLine, dividerLine)
        val screen = screenshot()
        val origin = field.fetchSemanticsNode().positionInWindow
        val x = (origin.x + layout.size.width * 0.75f).roundToInt()
        fun pixel(y: Float) = Color(screen.getPixel(x, (origin.y + y).roundToInt()))
        val background = pixel(layout.getLineTop(dividerLine) + 1)
        val dividerY = (layout.getLineTop(dividerLine) + layout.getLineBottom(dividerLine)) / 2
        assertTrue("no divider on its line", (-1..1).any { pixel(dividerY + it) != background })
        val blockY = (layout.getLineTop(blockLine) + layout.getLineBottom(blockLine)) / 2
        // The fake image is solid, so no divider means the same color as just above the middle of the block.
        val imageColor = pixel(blockY - 5)
        assertTrue("divider drawn over the image", (-1..1).all { pixel(blockY + it) == imageColor })
    }

    private fun screenshot(): Bitmap {
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        return bitmap
    }
}
