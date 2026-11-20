package dev.thouthsky.app.ui.editor

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import dev.thouthsky.app.domain.NewNoteStart
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.domain.TextFont
import dev.thouthsky.app.domain.TitleIconChoice
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.theme.InterFamily
import dev.thouthsky.app.ui.theme.LiterataFamily
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration

/** GER-01 AC 2, GER-02 AC 4–5, GER-03 and TIP-01 AC 4 in the editor. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditorSettingsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    private fun settings(change: (Settings) -> Settings) {
        runBlocking { app.container.settingsStore.update(change) }
        rule.waitForIdle()
    }

    private fun openNewNote() {
        rule.onNodeWithContentDescription("Nova nota").performClick()
        rule.waitForIdle()
    }

    private fun openNote(fileName: String) {
        rule.runOnUiThread { app.navController.navigate(Routes.editor(fileName)) }
        rule.waitForIdle()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        rule.waitForIdle()
    }

    private fun fieldLayout(): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.single()
    }

    /** Drawn width (px) of the character at [offset] of the editor text. */
    private fun width(offset: Int) = fieldLayout().getBoundingBox(offset).width

    private fun moveCursor(offset: Int) {
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInputSelection(TextRange(offset))
        rule.waitForIdle()
    }

    /** Sends window insets with the IME [visible] or hidden to the app's views. */
    private fun setIme(visible: Boolean) {
        rule.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, if (visible) 150 else 0))
                .setVisible(WindowInsetsCompat.Type.ime(), visible)
                .build()
            ViewCompat.dispatchApplyWindowInsets(rule.activity.findViewById(android.R.id.content), insets)
        }
        rule.waitForIdle()
    }

    private fun mdFiles() = app.root.listFiles()!!.filter { it.isFile && it.name.endsWith(".md") }

    private fun titleIconStyle() = rule.onNodeWithTag(LINE_INDICATOR_TAG).fetchSemanticsNode().config[TitleIconStyleKey]

    // GER-01 AC 2: o editor mostra o estilo escolhido na primeira linha, e troca na hora
    @Test
    fun editorShowsTheChosenTitleIcon() {
        app.launch()
        settings { it.copy(titleIcon = TitleIconChoice.H1_TEXT) }
        openNewNote()
        assertEquals(TitleIconStyle.H1_TEXT, titleIconStyle())

        settings { it.copy(titleIcon = TitleIconChoice.PILCROW) }
        assertEquals(TitleIconStyle.PILCROW, titleIconStyle())
    }

    // GER-02 AC 4: com "Título 1", a nota nova começa com "# " e o cursor depois dele
    @Test
    fun newNoteWithHeading1StartsWithHashAndCursorAfterIt() {
        app.launch()
        settings { it.copy(newNoteStart = NewNoteStart.HEADING1) }
        openNewNote()
        val field = rule.onNodeWithTag(EDITOR_FIELD_TAG)
        field.assertTextEquals("# ")
        assertEquals(TextRange(2), field.fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])

        field.performTextInput("Ideia")
        field.assertTextEquals("# Ideia")
        pressBack()
        assertEquals(listOf("# Ideia"), mdFiles().map { it.readText() })
    }

    // GER-02 AC 5: sair de uma nota nova que só tem "# " não deixa arquivo
    @Test
    fun leavingANewNoteWithOnlyTheHeadingLeavesNoFile() {
        app.launch()
        settings { it.copy(newNoteStart = NewNoteStart.HEADING1) }
        openNewNote()
        pressBack()
        assertEquals(Routes.NOTES, app.route)
        assertEquals(emptyList<File>(), mdFiles())
    }

    // GER-02 AC 5: apagar o que foi digitado e voltar a só "# " também não deixa arquivo
    @Test
    fun newNoteEditedBackToOnlyTheHeadingLeavesNoFile() {
        app.launch()
        settings { it.copy(newNoteStart = NewNoteStart.HEADING1) }
        openNewNote()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).performTextInput("a")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        rule.waitForIdle()
        assertEquals(1, mdFiles().size)
        rule.onNodeWithContentDescription("Desfazer").performClick()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("# ")
        pressBack()
        assertEquals(emptyList<File>(), mdFiles())
    }

    // GER-02 AC 3/4: "Título 1" vale só para nota nova; uma nota existente abre como está
    @Test
    fun heading1DoesNotChangeAnExistingNote() {
        app.note("Ideia.md", "Ideia\ntexto")
        app.launch()
        settings { it.copy(newNoteStart = NewNoteStart.HEADING1) }
        openNote("Ideia.md")
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("Ideia\ntexto")
    }

    // GER-02 AC 3: o padrão "Texto" abre a nota nova vazia
    @Test
    fun newNoteWithTextStartsEmpty() {
        app.launch()
        openNewNote()
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals("")
    }

    // TIP-01 AC 4: fonte, tamanho, altura da linha (tamanho × multiplicador) e margem nos dois lados
    @Test
    fun editorUsesTheChosenTypography() {
        app.launch()
        openNewNote()
        settings { it.copy(font = TextFont.INTER, fontSize = 20, lineHeight = 1.8f, margin = 32) }
        val style = fieldLayout().layoutInput.style
        assertEquals(InterFamily, style.fontFamily)
        assertEquals(20.sp, style.fontSize)
        assertEquals(36f, style.lineHeight.value, 0.01f)

        val field = rule.onNodeWithTag(EDITOR_FIELD_TAG).getBoundsInRoot()
        val root = rule.onRoot().getBoundsInRoot()
        assertEquals(32f, (field.left - root.left).value, 0.5f)
        assertEquals(32f, (root.right - field.right).value, 0.5f)
    }

    // TIP-01 (padrões): Literata, 17 sp, altura 1,6 × 17 e margem 16 dp
    @Test
    fun editorDefaultTypography() {
        app.launch()
        openNewNote()
        val style = fieldLayout().layoutInput.style
        assertEquals(LiterataFamily, style.fontFamily)
        assertEquals(17.sp, style.fontSize)
        assertEquals(27.2f, style.lineHeight.value, 0.01f)
        val field = rule.onNodeWithTag(EDITOR_FIELD_TAG).getBoundsInRoot()
        val root = rule.onRoot().getBoundsInRoot()
        assertEquals(16f, (field.left - root.left).value, 0.5f)
        assertEquals(16f, (root.right - field.right).value, 0.5f)
    }

    private val markdown = "# Ideias\ntexto **forte** fim"
    private val bold = markdown.indexOf("**")

    // GER-03 AC 2 + LIVE-01 AC 1–4: o # aparece só com o cursor na linha do título e os ** só com o
    // cursor na marcação; ao sair dela eles somem
    @Test
    fun hideMarkdownShowsSymbolsOnlyInTheMarkupUnderTheCursor() {
        app.note("Ideias.md", markdown)
        app.launch()
        settings { it.copy(hideMarkdown = true) }
        openNote("Ideias.md")

        moveCursor(3) // title line
        assertTrue("# on the cursor line is shown", width(0) > 1f)
        assertTrue("** without the cursor is hidden", width(bold) < 0.5f && width(bold + 1) < 0.5f)

        moveCursor(markdown.indexOf("forte") + 2) // inside **forte**
        assertTrue("# of another line is hidden", width(0) < 0.5f)
        assertTrue("** under the cursor is shown", width(bold) > 1f && width(bold + 1) > 1f)

        moveCursor(markdown.length) // after "fim": outside the markup
        assertTrue("** after leaving the markup is hidden", width(bold) < 0.5f && width(bold + 1) < 0.5f)
    }

    // LIVE-01 AC 1 + critério de sucesso: com a nota fora de foco (teclado fechado), nenhum símbolo de
    // marcação fechada aparece, mesmo com a seleção guardada dentro dela
    @Test
    fun symbolsHideWhenTheEditorLosesFocus() {
        val text = "a **forte** b"
        val open = text.indexOf("**")
        val close = text.lastIndexOf("**")
        app.note("Forte.md", text)
        app.launch()
        openNote("Forte.md")
        setIme(visible = true)
        moveCursor(text.indexOf("forte") + 2)
        assertTrue("** under the cursor is shown", width(open) > 1f && width(close) > 1f)

        setIme(visible = false)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertIsNotFocused()
        listOf(open, open + 1, close, close + 1).forEach {
            assertTrue("** @$it hidden without focus", width(it) < 0.5f)
        }
    }

    // GER-03 AC 3: o arquivo e o texto do campo continuam com todos os símbolos
    @Test
    fun hideMarkdownKeepsEverySymbolInTheText() {
        app.note("Ideias.md", markdown)
        app.launch()
        settings { it.copy(hideMarkdown = true) }
        openNote("Ideias.md")
        moveCursor(markdown.length)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(markdown)
        pressBack()
        assertEquals(markdown, File(app.root, "Ideias.md").readText())
    }

    // GER-03 AC 1 + LIVE-01 AC 6 (padrão ligado): sem mexer nas opções, os ** de uma marcação fechada
    // somem com o cursor fora dela e aparecem com o cursor dentro
    @Test
    fun closedMarkupIsHiddenByDefaultUntilTheCursorIsInIt() {
        app.note("Ideias.md", markdown)
        app.launch()
        openNote("Ideias.md")
        moveCursor(markdown.length)
        assertTrue("** hidden with the cursor elsewhere", width(bold) < 0.5f && width(bold + 1) < 0.5f)
        assertTrue("# hidden off its line", width(0) < 0.5f)
        moveCursor(bold + 3)
        assertTrue("** shown with the cursor inside", width(bold) > 1f && width(bold + 1) > 1f)
    }

    // LIVE-02 AC 1 + LIVE-01 AC 7: `**negr` sem fechamento já aparece em negrito; o arquivo guarda os símbolos
    @Test
    fun openBoldIsDrawnBoldAndTheFileKeepsTheSymbols() {
        val open = "Nota\nescrevo **negr"
        app.note("Nota.md", open)
        app.launch()
        openNote("Nota.md")
        moveCursor(open.length)
        val shown = fieldLayout().layoutInput.text
        val start = open.indexOf("negr")
        (start until open.length).forEach { i ->
            assertTrue("bold @$i", shown.spanStyles.any { it.start <= i && i < it.end && it.item.fontWeight == FontWeight.Bold })
        }
        assertTrue("open ** stays visible", width(open.indexOf("**")) > 1f)
        rule.onNodeWithTag(EDITOR_FIELD_TAG).assertTextEquals(open)
        pressBack()
        assertEquals(open, File(app.root, "Nota.md").readText())
    }

    // LIVE-01 AC 6: com a opção desligada todos os símbolos aparecem, como antes
    @Test
    fun withTheOptionOffEverySymbolShows() {
        app.note("Ideias.md", markdown)
        app.launch()
        settings { it.copy(hideMarkdown = false) }
        openNote("Ideias.md")
        moveCursor(markdown.length)
        assertTrue(width(0) > 1f)
        assertTrue(width(bold) > 1f && width(bold + 1) > 1f)
    }
}
