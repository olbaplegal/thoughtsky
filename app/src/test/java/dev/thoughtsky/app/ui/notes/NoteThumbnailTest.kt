package dev.thoughtsky.app.ui.notes

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertHeightIsEqualTo
import dev.thoughtsky.app.ui.ViewPixels
import dev.thoughtsky.app.ui.attachments.FAKE_IMAGE_COLOR
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.attachments.FakeAttachmentImages
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** ANX-05: thumbnail of the first image on the note card. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NoteThumbnailTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private fun attachment(name: String) {
        File(app.root, "anexos").apply { mkdirs() }.resolve(name).writeBytes(byteArrayOf(1, 2, 3))
    }

    private fun thumbnails() = rule.onAllNodesWithTag(NOTE_THUMBNAIL_TAG, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun launchAndWait() {
        app.launch()
        rule.waitForIdle()
    }

    @Test
    fun noteWithImageShowsA48dpSquareThumbnail() {
        attachment("foto.jpg")
        app.note("Com.md", "Com\ntexto\n![](anexos/foto.jpg)")
        launchAndWait()
        rule.onNodeWithTag(NOTE_THUMBNAIL_TAG, useUnmergedTree = true).assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
    }

    // ANX-05 AC 1: a miniatura é recortada no centro: uma foto 2:1 preenche o quadrado todo (sem faixas)
    @Test
    fun thumbnailIsCenterCropped() {
        attachment("foto.jpg")
        app.note("Com.md", "Com\ntexto\n![](anexos/foto.jpg)")
        launchAndWait()
        val node = rule.onNodeWithTag(NOTE_THUMBNAIL_TAG, useUnmergedTree = true).fetchSemanticsNode()
        val pixels = ViewPixels(rule.activity.window.decorView, node.boundsInWindow)
        // Topo e base no meio da largura: fora dos cantos arredondados, e onde o "Fit" deixaria faixas vazias.
        assertEquals(FAKE_IMAGE_COLOR, pixels[pixels.width / 2, pixels.height / 10])
        assertEquals(FAKE_IMAGE_COLOR, pixels[pixels.width / 2, pixels.height * 9 / 10])
    }

    @Test
    fun noteWithoutImageHasNoThumbnail() {
        app.note("Sem.md", "Sem\ntexto")
        launchAndWait()
        assertEquals(0, thumbnails())
    }

    @Test
    fun linkToMissingImageHasNoThumbnail() {
        app.note("Falta.md", "Falta\n![](anexos/sumiu.jpg)")
        launchAndWait()
        assertEquals(0, thumbnails())
    }

    @Test
    fun undecodableImageHasNoThumbnail() {
        attachment("ruim.jpg")
        app.attachmentImages = FakeAttachmentImages(undecodable = setOf("ruim.jpg"))
        app.note("Ruim.md", "Ruim\n![](anexos/ruim.jpg)")
        launchAndWait()
        assertEquals(0, thumbnails())
    }

    @Test
    fun lockedNoteHasNoThumbnail() {
        attachment("foto.jpg")
        app.note("Segredo.md", "Segredo\n![](anexos/foto.jpg)")
        File(app.root, ".thoughtsky.json").writeText("""{"version":1,"pinned":[],"locked":["Segredo.md"]}""")
        launchAndWait()
        assertEquals(0, thumbnails())
    }

    // ANX-05 AC 2: nota bloqueada na Lixeira também não mostra miniatura (a desbloqueada mostra)
    @Test
    fun lockedNoteInTheTrashHasNoThumbnail() {
        attachment("foto.jpg")
        app.trashedNote("Segredo.md", "Segredo\n![](anexos/foto.jpg)")
        app.trashedNote("Aberta.md", "Aberta\n![](anexos/foto.jpg)")
        File(app.root, ".thoughtsky.json").writeText("""{"version":1,"pinned":[],"locked":[".lixeira/Segredo.md"]}""")
        launchAndWait()
        app.openTrash()
        rule.waitForIdle()
        assertEquals(1, thumbnails())
    }
}
