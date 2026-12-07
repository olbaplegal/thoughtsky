package dev.thoughtsky.app.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.notes.NOTE_LIST_TAG
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** ANX-03 AC 1 + AC 2: a tap on an attachment opens it in the system app. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "+w411dp-h1000dp")
class OpenAttachmentTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private fun openNote(text: String, vararg files: String) {
        File(app.root, "anexos").mkdirs()
        files.forEach { File(app.root, "anexos/$it").writeBytes(byteArrayOf(1, 2, 3)) }
        app.note("Nota.md", text)
        app.launch()
        rule.onNode(hasText("Nota") and hasAnyAncestor(hasTestTag(NOTE_LIST_TAG))).performClick()
        rule.waitForIdle()
    }

    // ANX-03 AC 1: tocar na imagem abre anexos/a.png
    @Test
    fun tappingTheImageOpensIt() {
        openNote("Nota\n![](anexos/a.png)\nfim", "a.png")
        rule.onNodeWithTag("attachment_image:a.png").performClick()
        rule.waitForIdle()
        assertEquals(listOf("anexos/a.png"), app.fileOpener.opened.map { it.path })
    }

    // ANX-03 AC 1: tocar no cartão abre o PDF (o nome com espaço vem decodificado)
    @Test
    fun tappingTheCardOpensThePdf() {
        openNote("Nota\n[meu contrato.pdf](anexos/meu%20contrato.pdf)", "meu contrato.pdf")
        rule.onNodeWithTag("attachment_card:meu contrato.pdf").performClick()
        rule.waitForIdle()
        assertEquals(listOf("anexos/meu contrato.pdf"), app.fileOpener.opened.map { it.path })
    }

    // ANX-03 AC 2: nenhum app abre o tipo → "Nenhum app para abrir este arquivo"
    @Test
    fun noAppSaysSo() {
        app.fileOpener.opens = false
        openNote("Nota\n[c.xyz](anexos/c.xyz)", "c.xyz")
        rule.onNodeWithTag("attachment_card:c.xyz").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Nenhum app para abrir este arquivo").assertIsDisplayed()
    }

    // ANX-03 AC 3: "Abrir" do menu do toque longo abre
    @Test
    fun openFromTheMenu() {
        openNote("Nota\n![](anexos/a.png)", "a.png")
        rule.onNodeWithTag("attachment_image:a.png").performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNodeWithText("Abrir").performClick()
        rule.waitForIdle()
        assertEquals(listOf("anexos/a.png"), app.fileOpener.opened.map { it.path })
    }

    // ANX-03 AC 6: o cartão "Arquivo não encontrado" não abre nada
    @Test
    fun missingFileOpensNothing() {
        openNote("Nota\n![](anexos/sumiu.png)")
        rule.onNodeWithTag("attachment_missing:sumiu.png").performClick()
        rule.waitForIdle()
        assertEquals(emptyList<String>(), app.fileOpener.opened.map { it.path })
    }
}
