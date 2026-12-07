package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dev.thoughtsky.app.platform.AttachmentSource
import dev.thoughtsky.app.platform.PickResult
import dev.thoughtsky.app.ui.TestApp
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneOffset

/** ANX-01, ANX-02, ANX-04: the attach card inserts an image, a photo or a file. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the inserted image is drawn with a real bitmap
class AttachPanelTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private val field get() = rule.onNodeWithTag(EDITOR_FIELD_TAG)

    private val anexos get() = File(app.root, "anexos")

    /** A new note titled "Nota", cursor at the end of the title, the attach card open. */
    private fun openCard() {
        app.launch()
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
        field.performTextInput("Nota")
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Anexar").performClick()
        rule.waitForIdle()
    }

    private fun choose(name: String) {
        rule.onNode(hasText(name) and hasClickAction() and hasAnyAncestor(hasTestTag(ATTACH_PANEL_TAG))).performClick()
        rule.waitForIdle()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private fun saved() = File(app.root, "Nota.md").readText()

    private fun files() = anexos.listFiles()?.map { it.name }?.sorted().orEmpty()

    // ANX-01 AC 1: o cartão mostra "Imagem", "Câmera" e "Arquivo", nessa ordem
    @Test
    fun cardListsImageCameraAndFileInOrder() {
        openCard()
        val items = rule.onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag(ATTACH_PANEL_TAG))).fetchSemanticsNodes()
            .sortedBy { it.boundsInRoot.left }
            .map { node -> node.config[SemanticsProperties.Text].joinToString { it.text } }
        assertEquals(listOf("Imagem", "Câmera", "Arquivo"), items)
    }

    // ANX-01 AC 2, 3, 5: Imagem pede só imagens, copia byte a byte e insere o link numa linha própria
    @Test
    fun imageIsCopiedAndLinkedOnItsOwnLine() {
        openCard()
        val bytes = byteArrayOf(9, 8, 7, 6, 5)
        app.attachmentPicker.picked("praia.jpg", bytes)
        choose("Imagem")

        assertEquals(listOf(AttachmentSource.IMAGE), app.attachmentPicker.requests)
        assertArrayEquals(bytes, File(anexos, "praia.jpg").readBytes())
        field.assertTextEquals("Nota\n![](anexos/praia.jpg)\n")
        rule.onNodeWithTag(ATTACH_PANEL_TAG).assertDoesNotExist()
        assertEquals(1, app.attachmentPicker.cleanups)
        pressBack()
        assertEquals("Nota\n![](anexos/praia.jpg)\n", saved())
    }

    // ANX-01 AC 5: salva a nota logo depois de inserir, sem sair do editor
    @Test
    fun insertingSavesTheNote() {
        openCard()
        app.attachmentPicker.picked("praia.jpg")
        choose("Imagem")
        assertEquals("Nota\n![](anexos/praia.jpg)\n", saved())
    }

    // ANX-01 AC 4 + AC 5: nome repetido vira "praia 2.jpg", com o espaço escrito como %20
    @Test
    fun repeatedNameGetsANumber() {
        anexos.mkdirs()
        File(anexos, "Praia.JPG").writeBytes(byteArrayOf(1))
        openCard()
        app.attachmentPicker.picked("praia.jpg", byteArrayOf(4, 2))
        choose("Imagem")

        assertArrayEquals(byteArrayOf(4, 2), File(anexos, "praia 2.jpg").readBytes())
        field.assertTextEquals("Nota\n![](anexos/praia%202.jpg)\n")
    }

    // ANX-02 AC 1 + AC 2: Arquivo PDF vira link de arquivo
    @Test
    fun pdfBecomesAFileLink() {
        openCard()
        app.attachmentPicker.picked("contrato.pdf")
        choose("Arquivo")

        assertEquals(listOf(AttachmentSource.FILE), app.attachmentPicker.requests)
        assertEquals(listOf("contrato.pdf"), files())
        field.assertTextEquals("Nota\n[contrato.pdf](anexos/contrato.pdf)\n")
    }

    // ANX-02 AC 3: Arquivo que é imagem vira link de imagem
    @Test
    fun imageChosenAsFileBecomesAnImageLink() {
        openCard()
        app.attachmentPicker.picked("mapa.PNG")
        choose("Arquivo")
        field.assertTextEquals("Nota\n![](anexos/mapa.PNG)\n")
    }

    // ANX-04 AC 1 + AC 2: a foto da câmera se chama "Foto AAAA-MM-DD HH-mm-ss.jpg" (hora local)
    @Test
    fun cameraPhotoIsNamedByItsTime() {
        openCard()
        app.container.wallClock = { LocalDateTime.of(2026, 11, 23, 14, 5, 33).toInstant(ZoneOffset.UTC).toEpochMilli() }
        app.container.zone = { ZoneOffset.UTC }
        app.attachmentPicker.picked(null, byteArrayOf(3))
        choose("Câmera")

        assertEquals(listOf(AttachmentSource.CAMERA), app.attachmentPicker.requests)
        assertEquals(listOf("Foto 2026-11-23 14-05-33.jpg"), files())
        field.assertTextEquals("Nota\n![](anexos/Foto%202026-11-23%2014-05-33.jpg)\n")
    }

    // ANX-01 AC 8 + ANX-04 AC 3: cancelar deixa o texto igual e não cria arquivo
    @Test
    fun cancellingChangesNothing() {
        openCard()
        app.attachmentPicker.result = PickResult.Cancelled
        choose("Imagem")
        field.assertTextEquals("Nota")
        assertEquals(emptyList<String>(), files())

        rule.onNodeWithContentDescription("Anexar").performClick()
        rule.waitForIdle()
        choose("Câmera")
        field.assertTextEquals("Nota")
        assertEquals(emptyList<String>(), files())
    }

    // ANX-01 AC 9: a cópia falha → mensagem exata e texto igual, sem arquivo
    @Test
    fun failedCopyShowsMessageAndKeepsText() {
        openCard()
        app.attachmentPicker.pickedUnreadable("praia.jpg")
        choose("Imagem")

        rule.onNodeWithText("Não foi possível anexar o arquivo").assertIsDisplayed()
        field.assertTextEquals("Nota")
        assertEquals(emptyList<String>(), files())
        assertEquals(1, app.attachmentPicker.cleanups)
    }

    // Desvio aceito na validação: sem app de galeria ou de arquivos → "Não foi possível anexar o arquivo"
    @Test
    fun noGalleryOrFilesAppCannotAttach() {
        openCard()
        app.attachmentPicker.result = PickResult.NoApp
        choose("Imagem")
        rule.onNodeWithText("Não foi possível anexar o arquivo").assertIsDisplayed()
        field.assertTextEquals("Nota")
        assertEquals(emptyList<String>(), files())
    }

    @Test
    fun noFilesAppCannotAttach() {
        openCard()
        app.attachmentPicker.result = PickResult.NoApp
        choose("Arquivo")
        rule.onNodeWithText("Não foi possível anexar o arquivo").assertIsDisplayed()
        field.assertTextEquals("Nota")
        assertEquals(emptyList<String>(), files())
    }

    // ANX-04 AC 4: sem app de câmera → "Nenhum app de câmera"
    @Test
    fun noCameraAppSaysSo() {
        openCard()
        app.attachmentPicker.result = PickResult.NoApp
        choose("Câmera")

        rule.onNodeWithText("Nenhum app de câmera").assertIsDisplayed()
        field.assertTextEquals("Nota")
    }

    // Inserir é um passo de Desfazer: Desfazer tira o link (o arquivo fica)
    @Test
    fun undoTakesTheLinkOut() {
        openCard()
        app.attachmentPicker.picked("praia.jpg")
        choose("Imagem")
        rule.onNodeWithContentDescription("Desfazer").performClick()
        rule.waitForIdle()

        field.assertTextEquals("Nota")
        assertFalse(files().isEmpty())
        pressBack()
        assertEquals("Nota", saved())
    }
}
