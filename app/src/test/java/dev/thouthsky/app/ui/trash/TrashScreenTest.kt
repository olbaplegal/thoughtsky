package dev.thouthsky.app.ui.trash

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.thouthsky.app.domain.ThemeId
import dev.thouthsky.app.ui.Routes
import dev.thouthsky.app.ui.TestApp
import dev.thouthsky.app.ui.notes.DRAWER_MENU_ITEM_TAG
import dev.thouthsky.app.ui.notes.DRAWER_TRASH_TAG
import dev.thouthsky.app.ui.notes.DRAWER_ARCHIVE_TAG
import dev.thouthsky.app.ui.notes.NEW_NOTE_BUTTON_TAG
import dev.thouthsky.app.ui.notes.DrawerRowColorsKey
import dev.thouthsky.app.ui.notes.SEARCH_DESCRIPTION
import dev.thouthsky.app.ui.notes.SORT_MENU_TITLE_TAG
import dev.thouthsky.app.ui.notes.TOP_TITLE_ARROW_TAG
import dev.thouthsky.app.ui.notes.TOP_TITLE_BUTTON_TAG
import dev.thouthsky.app.ui.notes.TOP_TITLE_ICON_TAG
import dev.thouthsky.app.ui.notes.TOP_TITLE_TAG
import dev.thouthsky.app.ui.notes.TitleIconKey
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.colors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** VIS-04: "Lixeira" is a category of the note list (it replaced the trash screen of LIX-02). */
@RunWith(RobolectricTestRunner::class)
class TrashScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thouthsky")) }

    /** Opens "Lixeira" from the drawer, as the user does. */
    private fun openTrash() {
        app.launch()
        app.openTrash()
    }

    private fun listedTitles(): List<String> =
        rule.onNodeWithTag(TRASH_LIST_TAG).onChildren().fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.Text].first().text }

    private fun menuLabels() = rule.onAllNodesWithTag(DRAWER_MENU_ITEM_TAG).fetchSemanticsNodes()
        .map { it.config[SemanticsProperties.Text].single().text }

    /** The title menu ("Lixeira ⌄") → "Esvaziar lixeira". */
    private fun emptyFromTitleMenu() {
        rule.onNodeWithTag(TOP_TITLE_BUTTON_TAG).performClick()
        rule.waitForIdle()
        rule.onNode(hasTestTag(DRAWER_MENU_ITEM_TAG) and hasText(EMPTY_TRASH_LABEL)).performClick()
        rule.waitForIdle()
    }

    // LIX-02 AC 4 / VIS-04 AC 1: a lista mostra as notas da pasta da lixeira, na mesma tela
    @Test
    fun listsNotesOfTheTrashFolder() {
        app.note("Viva.md", "Viva\nfica na pasta")
        app.trashedNote("Velha.md", "Velha\njogada fora", 2_000_000L)
        app.trashedNote("Antiga.md", "Antiga\nmais ainda", 1_000_000L)
        openTrash()
        assertEquals(listOf("Velha", "Antiga"), listedTitles())
    }

    // VIS-04 AC 1: ☰ à esquerda, "Lixeira" com o ícone de lixeira e ⌄, lupa à direita, sem voltar
    @Test
    fun topHasMenuTitleWithTrashIconAndArrowAndSearchWithoutBack() {
        app.trashedNote("Velha.md", "Velha")
        openTrash()
        val menu = rule.onNodeWithContentDescription("Abrir tags").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val title = rule.onNodeWithTag(TOP_TITLE_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val search = rule.onNodeWithContentDescription(SEARCH_DESCRIPTION).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(menu.right <= title.left && title.right <= search.left)
        val icon = rule.onNodeWithTag(TOP_TITLE_ICON_TAG, useUnmergedTree = true).fetchSemanticsNode()
        assertEquals(ThouthskyIcons.Trash, icon.config[TitleIconKey])
        assertTrue(icon.boundsInRoot.right <= title.left)
        rule.onNodeWithTag(TOP_TITLE_ARROW_TAG, useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithContentDescription("Voltar").assertDoesNotExist()
    }

    // VIS-04 AC 2: sem a linha "N nota(s) / Esvaziar lixeira"
    @Test
    fun noCountNorEmptyButtonRow() {
        app.trashedNote("Velha.md", "Velha")
        app.trashedNote("Antiga.md", "Antiga")
        openTrash()
        assertEquals(0, app.count("2 notas"))
        assertEquals(0, app.count("1 nota"))
        assertEquals(0, app.count(EMPTY_TRASH_LABEL))
    }

    // VIS-04 AC 3: o menu do título mostra "Ordenar por" e, abaixo, "Esvaziar lixeira"
    @Test
    fun titleMenuHasSortThenEmptyTrash() {
        app.trashedNote("Velha.md", "Velha")
        openTrash()
        rule.onNodeWithTag(TOP_TITLE_BUTTON_TAG).performClick()
        rule.waitForIdle()
        assertEquals(listOf("Data de modificação", "Data de criação", "Título (A–Z)", EMPTY_TRASH_LABEL), menuLabels())
        val sortTitle = rule.onNodeWithTag(SORT_MENU_TITLE_TAG).fetchSemanticsNode().boundsInRoot
        val empty = rule.onNode(hasTestTag(DRAWER_MENU_ITEM_TAG) and hasText(EMPTY_TRASH_LABEL)).fetchSemanticsNode().boundsInRoot
        assertTrue(sortTitle.bottom <= empty.top)
    }

    // VIS-04 AC 3: nas outras listas o menu do título não tem "Esvaziar lixeira"
    @Test
    fun otherListsHaveNoEmptyTrashInTheTitleMenu() {
        app.note("Viva.md", "Viva")
        app.trashedNote("Velha.md", "Velha")
        app.launch()
        rule.onNodeWithTag(TOP_TITLE_BUTTON_TAG).performClick()
        rule.waitForIdle()
        assertEquals(listOf("Data de modificação", "Data de criação", "Título (A–Z)"), menuLabels())
    }

    // LIX-02 AC 8 / VIS-04 AC 4: pede confirmação e só então apaga os .md da lixeira
    @Test
    fun emptyTrashAsksForConfirmationThenDeletesMdFiles() {
        app.trashedNote("Velha.md", "Velha")
        File(app.trashDir, "outro.txt").writeText("não é nota")
        openTrash()

        emptyFromTitleMenu()
        rule.onNodeWithText("Esvaziar lixeira?").assertIsDisplayed()
        assertTrue(File(app.trashDir, "Velha.md").exists())

        rule.onNodeWithText("Esvaziar").performClick()
        rule.waitForIdle()
        assertFalse(File(app.trashDir, "Velha.md").exists())
        assertTrue(File(app.trashDir, "outro.txt").exists())
        rule.onNodeWithText(EMPTY_TRASH_TEXT).assertIsDisplayed()
        app.assertOnTrashList()
    }

    // LIX-02 AC 8: cancelar não apaga
    @Test
    fun cancellingTheConfirmationKeepsTheNotes() {
        app.trashedNote("Velha.md", "Velha")
        openTrash()
        emptyFromTitleMenu()
        rule.onNodeWithText("Cancelar").performClick()
        rule.waitForIdle()
        assertTrue(File(app.trashDir, "Velha.md").exists())
        assertEquals(listOf("Velha"), listedTitles())
    }

    // LIX-02 AC 9 / VIS-04 AC 6: vazia → o céu e "Oba! A lixeira está vazia!"
    @Test
    fun emptyTrashShowsTheSkyAndTheText() {
        openTrash()
        rule.onNodeWithTag(NIGHT_SKY_TAG).assertIsDisplayed()
        rule.onNodeWithText("Oba! A lixeira está vazia!").assertIsDisplayed()
        assertEquals(0, app.count("Céu limpo por aqui"))
    }

    // VIS-04 AC 5: tocar numa nota abre a nota só para leitura
    @Test
    fun tappingANoteOpensItReadOnly() {
        app.trashedNote("Velha.md", "Velha\njogada fora")
        openTrash()
        rule.onNode(hasText("Velha") and hasTestTag(TRASH_LIST_TAG).let { androidx.compose.ui.test.hasAnyAncestor(it) }).performClick()
        rule.waitForIdle()
        assertEquals(Routes.TRASH_NOTE, app.route)
        assertEquals("Velha.md", app.argument("file"))
        rule.onNodeWithText("Restaurar").assertIsDisplayed()
        rule.onNodeWithText("Apagar para sempre").assertIsDisplayed()
    }

    // VIS-04 AC 7: na Lixeira não há o botão "Nova nota"; nas outras listas (Notas, Arquivo) ele volta
    @Test
    fun noNewNoteButtonInTheTrashOnly() {
        app.note("Viva.md", "Viva")
        app.trashedNote("Velha.md", "Velha")
        app.launch()
        rule.onNodeWithContentDescription("Nova nota").assertIsDisplayed()
        app.openTrash()
        rule.onNodeWithContentDescription("Nova nota").assertDoesNotExist()
        rule.onNodeWithTag(NEW_NOTE_BUTTON_TAG).assertDoesNotExist()
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(DRAWER_ARCHIVE_TAG).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(TOP_TITLE_TAG).assertTextEquals("Arquivo")
        rule.onNodeWithContentDescription("Nova nota").assertIsDisplayed()
    }

    // VIS-02 edge case: com a Lixeira aberta, o item "Lixeira" da gaveta fica preenchido
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun trashRowIsSelectedInTheDrawer() {
        app.launch()
        runBlocking { app.container.settingsStore.update { it.copy(theme = ThemeId.NOITE) } }
        rule.waitForIdle()
        app.openTrash()
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        val palette = ThemeId.NOITE.colors()
        val row = rule.onNodeWithTag(DRAWER_TRASH_TAG).performScrollTo()
        assertEquals(palette.selected to palette.onSelected, row.fetchSemanticsNode().config[DrawerRowColorsKey])
        val bounds = row.fetchSemanticsNode().boundsInRoot
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        assertEquals(palette.selected.toArgb(), bitmap.getPixel(bounds.left.toInt() + 4, bounds.center.y.toInt()))
    }
}
