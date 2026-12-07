package dev.thoughtsky.app.ui.attachments

import dev.thoughtsky.app.data.FileStorage
import dev.thoughtsky.app.data.StoredFile
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import android.view.View
import androidx.compose.ui.platform.LocalView
import dev.thoughtsky.app.ui.ViewPixels
import kotlinx.coroutines.runBlocking
import java.io.File
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** ANX-01 AC 6, ANX-02 AC 4, ANX-03 AC 3 + AC 6: how an attachment is drawn and touched. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AttachmentBlockTest {

    @get:Rule
    val rule = createComposeRule()

    private var opens = 0
    private var removes = 0
    private var view: View? = null

    private fun show(kind: AttachmentKind, name: String, removable: Boolean = true, bitmap: ImageBitmap? = ImageBitmap(10, 10)) {
        rule.setContent {
            view = LocalView.current.rootView
            ThoughtskyTheme {
                Box(Modifier.width(300.dp)) {
                    AttachmentBlock(
                        kind = kind,
                        name = name,
                        bitmap = { bitmap },
                        onOpen = { opens++ },
                        onRemove = if (removable) ({ removes++ }) else null,
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    // ANX-01 AC 6: imagem 1000×500 numa largura de 300dp → 300×150dp
    @Test
    fun imageFillsTheWidthKeepingItsProportion() {
        show(AttachmentKind.Image(1000, 500), "a.png")
        rule.onNodeWithTag("attachment_image:a.png").assertWidthIsEqualTo(300.dp).assertHeightIsEqualTo(150.dp)
    }

    // ANX-01 AC 6: imagem em pé 500×2000 → altura de 400dp
    @Test
    fun tallImageIsAtMost400dp() {
        show(AttachmentKind.Image(500, 2000), "alta.jpg")
        rule.onNodeWithTag("attachment_image:alta.jpg").assertHeightIsEqualTo(400.dp)
    }

    // ANX-01 AC 6: a imagem alta reduzida para 400dp mantém a proporção e fica centralizada (faixas dos lados, sem esticar)
    @Test
    fun tallImageKeepsItsProportionCentered() {
        val file = File.createTempFile("alta", ".jpg").apply { deleteOnExit() }
        val bitmap = runBlocking { FakeAttachmentImages(sizes = mapOf(file.name to (500 to 2000))).bitmap(StoredFile(FileStorage(file.parentFile!!), file.name), 64) }
        show(AttachmentKind.Image(500, 2000), "alta.jpg", bitmap = bitmap)
        val pixels = ViewPixels(view!!, rule.onNodeWithTag("attachment_image:alta.jpg").fetchSemanticsNode().boundsInWindow)
        val middle = pixels.height / 2
        // 300×400dp com uma imagem 1:4 → 100dp de largura no centro: as bordas ficam sem imagem.
        assertEquals(FAKE_IMAGE_COLOR, pixels[pixels.width / 2, middle])
        assertTrue(pixels[pixels.width / 20, middle] != FAKE_IMAGE_COLOR)
        assertTrue(pixels[pixels.width * 19 / 20, middle] != FAKE_IMAGE_COLOR)
    }

    @Test
    fun blockHeights() {
        assertEquals(150.dp, attachmentBlockHeight(AttachmentKind.Image(1000, 500), 300.dp))
        assertEquals(400.dp, attachmentBlockHeight(AttachmentKind.Image(500, 2000), 300.dp))
        assertEquals(56.dp, attachmentBlockHeight(AttachmentKind.File, 300.dp))
        assertEquals(56.dp, attachmentBlockHeight(AttachmentKind.Missing, 300.dp))
    }

    // ANX-02 AC 4: o cartão mostra o nome e tem 56dp; o toque abre
    @Test
    fun cardShowsTheNameAndOpens() {
        show(AttachmentKind.File, "contrato.pdf")
        rule.onNodeWithTag("attachment_card:contrato.pdf").assertHeightIsEqualTo(56.dp).assertIsDisplayed()
        rule.onNodeWithText("contrato.pdf").assertIsDisplayed()
        rule.onNodeWithTag("attachment_card:contrato.pdf").performClick()
        assertEquals(1, opens)
    }

    // ANX-01: tocar na imagem abre
    @Test
    fun tappingTheImageOpens() {
        show(AttachmentKind.Image(100, 100), "a.png")
        rule.onNodeWithTag("attachment_image:a.png").performClick()
        assertEquals(1, opens)
    }

    // Edge case: imagem que não decodifica vira o cartão de arquivo com o nome
    @Test
    fun undecodableImageIsDrawnAsTheFileCard() {
        show(AttachmentKind.Image(100, 100), "quebrada.png", bitmap = null)
        rule.onNodeWithTag("attachment_image:quebrada.png").assertDoesNotExist()
        rule.onNodeWithTag("attachment_card:quebrada.png").assertIsDisplayed()
        rule.onNodeWithText("quebrada.png").assertIsDisplayed()
    }

    // ANX-03 AC 6: não encontrado mostra "Arquivo não encontrado" + nome, e o toque não chama nada
    @Test
    fun missingFileShowsItAndTapDoesNothing() {
        show(AttachmentKind.Missing, "sumiu.pdf")
        rule.onNodeWithText("Arquivo não encontrado").assertIsDisplayed()
        rule.onNodeWithText("sumiu.pdf").assertIsDisplayed()
        rule.onNodeWithTag("attachment_missing:sumiu.pdf").performClick()
        rule.waitForIdle()
        assertEquals(0, opens)
        rule.onNodeWithText("Abrir").assertDoesNotExist()
    }

    // Desvio aceito na validação: o cartão "Arquivo não encontrado" tem toque longo só com "Remover da nota"
    @Test
    fun missingCardLongPressOffersOnlyRemove() {
        show(AttachmentKind.Missing, "sumiu.pdf")
        rule.onNodeWithTag("attachment_missing:sumiu.pdf").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithText("Abrir").assertDoesNotExist()
        rule.onNodeWithText("Remover da nota").performClick()
        assertEquals(1, removes)
        assertEquals(0, opens)
    }

    // ANX-03 AC 3: o toque longo mostra "Abrir" e "Remover da nota", nessa ordem
    @Test
    fun longPressShowsOpenThenRemove() {
        show(AttachmentKind.Image(1000, 500), "a.png")
        rule.onNodeWithTag("attachment_image:a.png").performTouchInput { longClick() }
        rule.waitForIdle()

        val open = rule.onNodeWithText("Abrir").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val remove = rule.onNodeWithText("Remover da nota").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(open.top < remove.top)
        assertEquals(0, opens)
    }

    @Test
    fun menuItemsOpenAndRemove() {
        show(AttachmentKind.File, "c.pdf")
        rule.onNodeWithTag("attachment_card:c.pdf").performTouchInput { longClick() }
        rule.onNodeWithText("Abrir").performClick()
        rule.waitForIdle()
        assertEquals(1, opens)
        rule.onNodeWithText("Abrir").assertDoesNotExist()

        rule.onNodeWithTag("attachment_card:c.pdf").performTouchInput { longClick() }
        rule.onNodeWithText("Remover da nota").performClick()
        rule.waitForIdle()
        assertEquals(1, removes)
        assertEquals(1, opens)
    }

    // Sem onRemove (nota na lixeira), o toque longo não mostra menu
    @Test
    fun withoutRemoveLongPressShowsNoMenu() {
        show(AttachmentKind.Image(1000, 500), "a.png", removable = false)
        rule.onNodeWithTag("attachment_image:a.png").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithText("Abrir").assertDoesNotExist()
        rule.onNodeWithText("Remover da nota").assertDoesNotExist()
    }
}
