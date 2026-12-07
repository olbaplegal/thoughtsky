package dev.thoughtsky.app.ui.notes

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.activity.ComponentActivity
import dev.thoughtsky.app.domain.TagOrder
import dev.thoughtsky.app.domain.ThemeId
import dev.thoughtsky.app.platform.DataActions
import dev.thoughtsky.app.platform.FakeDocumentPicker
import dev.thoughtsky.app.ui.TestApp
import dev.thoughtsky.app.ui.theme.colors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
class DrawerMenuTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }

    private class FakeDataActions : DataActions {
        val calls = mutableListOf<String>()
        override fun backup(show: (String) -> Unit) { calls += "backup" }
        override fun restore(show: (String) -> Unit) { calls += "restore" }
        override fun import(show: (String) -> Unit) { calls += "import" }
    }

    private fun launchWithNotes() {
        // Counts: zeta 3, beta 2, alfa 1; most recent note: alfa (C), then beta (B), then zeta (A).
        app.note("A.md", "A\n#zeta #beta", 1_000_000L)
        app.note("B.md", "B\n#zeta #beta/sub/fundo", 2_000_000L)
        app.note("D.md", "D\n#zeta", 500_000L)
        app.note("C.md", "C\n#alfa", 3_000_000L)
        app.launch()
        openDrawer()
    }

    private fun openDrawer() {
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
    }

    private fun openMenu() {
        rule.onNodeWithContentDescription("Mais opções da gaveta").performScrollTo().performClick()
        rule.waitForIdle()
    }

    private fun menuLabels() = rule.onAllNodesWithTag(DRAWER_MENU_ITEM_TAG).fetchSemanticsNodes()
        .map { it.config[SemanticsProperties.Text].single().text }

    private fun item(label: String) = rule.onNode(hasTestTag(DRAWER_MENU_ITEM_TAG) and hasText(label))

    /** Unclipped position: rows below the visible part of the drawer still have their place. */
    private fun top(path: String) = rule.onNodeWithTag(drawerTagTestTag(path)).fetchSemanticsNode().positionInRoot.y

    private fun tagOrderOnScreen(vararg paths: String) = paths.map { top(it) }.zipWithNext().all { (a, b) -> a < b }

    // VIS-01 AC 1: ⋮ circular "Mais opções da gaveta" à esquerda; sem logo nem "Thoughtsky"
    @Test
    fun topHasTheMoreButtonOnTheLeftAndNoLogoNorName() {
        launchWithNotes()
        val more = rule.onNodeWithContentDescription("Mais opções da gaveta").assertIsDisplayed().getBoundsInRoot()
        val drawer = rule.onNodeWithTag(DRAWER_TAG).getBoundsInRoot()
        assertTrue(more.left - drawer.left < (drawer.right - drawer.left) / 4)
        assertEquals(more.right - more.left, more.bottom - more.top)
        assertEquals(0, app.count("Thoughtsky"))
        assertTrue(more.bottom < rule.onNodeWithTag(DRAWER_ALL_TAG).getBoundsInRoot().top)
    }

    // VIS-06 AC 2: os itens na ordem, com um separador antes de "Ordem da lista de etiquetas"
    @Test
    fun menuHasTheItemsInOrderWithADivider() {
        launchWithNotes()
        openMenu()
        assertEquals(
            listOf(
                "Fazer backup de todas as notas", "Restaurar backup", "Importar notas",
                "Ordem da lista de etiquetas", "Expandir todas as tags", "Recolher todas as tags",
            ),
            menuLabels(),
        )
        val divider = rule.onAllNodesWithTag(DRAWER_MENU_DIVIDER_TAG).fetchSemanticsNodes().single().boundsInRoot
        assertTrue(item("Importar notas").getBoundsInRoot().bottom.value <= divider.top + 1)
        assertTrue(divider.bottom <= item("Ordem da lista de etiquetas").getBoundsInRoot().top.value + 1)
        assertEquals(0, app.count("Trocar tema"))
    }

    // VIS-06 AC 7: backup, restaurar e importar chamam o DataActions (um de cada vez)
    @Test
    fun dataItemsCallTheDataActions() {
        val fake = FakeDataActions()
        app.dataActions = fake
        launchWithNotes()
        listOf("Fazer backup de todas as notas" to "backup", "Restaurar backup" to "restore", "Importar notas" to "import")
            .forEachIndexed { i, (label, call) ->
                if (i > 0) openDrawer()
                openMenu()
                item(label).performClick()
                rule.waitForIdle()
                assertEquals(call, fake.calls.last())
                assertEquals(i + 1, fake.calls.size)
            }
    }

    // VIS-06 AC 7 + BKP-02 AC 1 (funcionalidade `dados`): o padrão é o fluxo real, que abre o seletor de .zip
    @Test
    fun defaultRestoreOpensThePicker() {
        val picker = FakeDocumentPicker()
        launchWithNotes()
        app.container.documentPicker = picker
        openMenu()
        item("Restaurar backup").performClick()
        rule.waitForIdle()
        assertEquals(listOf("open" to listOf("application/zip", "application/x-zip-compressed", "application/octet-stream")), picker.requests)
        assertEquals(0, app.count("Disponível em breve"))
    }

    // VIS-06 AC 5: o submenu mostra as 3 ordens com a atual marcada (padrão "Título")
    @Test
    fun tagOrderSubmenuShowsTheOrdersWithTheCurrentChecked() {
        launchWithNotes()
        openMenu()
        item("Ordem da lista de etiquetas").performClick()
        rule.waitForIdle()
        assertEquals(listOf("Ordem da lista de etiquetas", "Título", "Número de notas", "Mais usada primeiro"), menuLabels())
        item("Título").assertIsSelected()
        item("Número de notas").assertIsNotSelected()
        item("Mais usada primeiro").assertIsNotSelected()
    }

    // VIS-06 AC 6: escolher a ordem reordena a gaveta e grava a escolha
    @Test
    fun choosingATagOrderReordersTheDrawerAndSavesIt() {
        launchWithNotes()
        assertTrue(listOf("alfa", "beta", "zeta").map { top(it) }.toString(), tagOrderOnScreen("alfa", "beta", "zeta"))
        val labels = mapOf(TagOrder.COUNT to "Número de notas", TagOrder.RECENT to "Mais usada primeiro", TagOrder.TITLE to "Título")
        listOf(
            TagOrder.COUNT to listOf("zeta", "beta", "alfa"),
            TagOrder.RECENT to listOf("alfa", "beta", "zeta"),
            TagOrder.TITLE to listOf("alfa", "beta", "zeta"),
        ).forEach { (order, expected) ->
            openMenu()
            item("Ordem da lista de etiquetas").performClick()
            rule.waitForIdle()
            item(labels.getValue(order)).performClick()
            rule.waitUntil(5_000) { app.container.settingsStore.settings.value.tagOrder == order }
            rule.waitForIdle()
            assertTrue("$order", tagOrderOnScreen(*expected.toTypedArray()))
            openMenu()
            item("Ordem da lista de etiquetas").performClick()
            rule.waitForIdle()
            item(labels.getValue(order)).assertIsSelected()
            rule.onNodeWithText("Ordem da lista de etiquetas").performClick() // back to the main list
            rule.waitForIdle()
            item("Recolher todas as tags").performClick()
            rule.waitForIdle()
        }
    }

    // VIS-01 AC 3: expandir mostra todas as subtags (todos os níveis); recolher esconde todas
    @Test
    fun expandAndCollapseAllTags() {
        launchWithNotes()
        assertEquals(0, app.count("sub"))
        openMenu()
        item("Expandir todas as tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(drawerTagTestTag("beta/sub")).performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag(drawerTagTestTag("beta/sub/fundo")).performScrollTo().assertIsDisplayed()
        openMenu()
        item("Recolher todas as tags").performClick()
        rule.waitForIdle()
        assertEquals(0, app.count("sub"))
        assertEquals(0, app.count("fundo"))
        rule.onNodeWithTag(drawerTagTestTag("beta")).performScrollTo().assertIsDisplayed()
    }

    // VIS-02 AC 4: o item selecionado tem fundo `selected` e texto/ícone `onSelected`; os outros não
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun selectedRowIsFilledWithTheSelectionColors() {
        launchWithNotes()
        runBlocking { app.container.settingsStore.update { it.copy(theme = ThemeId.NOITE) } }
        rule.waitForIdle()
        val palette = ThemeId.NOITE.colors()
        rule.onNodeWithTag(drawerTagTestTag("zeta")).performScrollTo().performClick()
        rule.waitForIdle()
        openDrawer()
        val zeta = rule.onNodeWithTag(drawerTagTestTag("zeta")).performScrollTo()
        assertEquals(palette.selected to palette.onSelected, zeta.fetchSemanticsNode().config[DrawerRowColorsKey])
        assertEquals(palette.selected.toArgb(), zeta.pixelAtStart())
        val all = rule.onNodeWithTag(DRAWER_ALL_TAG).performScrollTo()
        assertEquals(palette.drawer to palette.text, all.fetchSemanticsNode().config[DrawerRowColorsKey])
        assertEquals(palette.drawer.toArgb(), all.pixelAtStart())
    }

    /** Pixel of the window 4 px inside the row's left edge, halfway down (row background, before the icon). */
    private fun SemanticsNodeInteraction.pixelAtStart(): Int {
        val bounds = fetchSemanticsNode().boundsInRoot
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        return bitmap.getPixel(bounds.left.toInt() + 4, bounds.center.y.toInt())
    }
}
