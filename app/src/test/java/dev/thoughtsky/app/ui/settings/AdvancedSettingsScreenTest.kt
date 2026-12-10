package dev.thoughtsky.app.ui.settings

import dev.thoughtsky.app.platform.clearFileProviderCache
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.content.IntentCompat
import dev.thoughtsky.app.domain.NewNoteStart
import dev.thoughtsky.app.domain.NoteSort
import dev.thoughtsky.app.domain.RelockAfter
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.domain.TagOrder
import dev.thoughtsky.app.domain.TextFont
import dev.thoughtsky.app.domain.ThemeId
import dev.thoughtsky.app.domain.TitleIconChoice
import dev.thoughtsky.app.domain.settingsFrom
import dev.thoughtsky.app.ui.TestApp
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File

/** ADV-01 AC 2-4: Configurações › Avançado (e "Compartilhar dados do aplicativo", em Perfil). */
@RunWith(RobolectricTestRunner::class)
class AdvancedSettingsScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app by lazy { TestApp(rule, File(tmp.root, "Thoughtsky")) }
    private val stored get() = app.container.settingsStore.settings.value

    /** Every option away from its default. */
    private val changed = Settings(
        titleIcon = TitleIconChoice.HASH,
        newNoteStart = NewNoteStart.DATE_ISO,
        hideMarkdown = false,
        autocompleteTags = false,
        isoDates = true,
        moveDoneTasks = true,
        lineNumbers = true,
        font = TextFont.INTER,
        fontSize = 20,
        lineHeight = 1.8f,
        margin = 24,
        theme = ThemeId.NOITE,
        relockAfter = RelockAfter.FIVE_MINUTES,
        noteSort = NoteSort.TITLE,
        tagOrder = TagOrder.COUNT,
        keepTagsOnExport = false,
        importUseFileName = true,
        importAvoidAccidentalTags = true,
    )

    @Before
    fun launch() {
        app.note("Ideia.md", "Ideia\n#casa")
        app.trashedNote("Velha.md", "Velha")
        File(app.root, ".thoughtsky.json").writeText("""{"version":1,"pinned":["Ideia.md"],"locked":[".lixeira/Velha.md"]}""")
        app.launch()
        runBlocking { app.container.settingsStore.update { changed } }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Abrir tags").performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Configurações").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(settingsItemTag(SettingsSection.ADVANCED)).performScrollTo().performClick()
        rule.waitForIdle()
    }

    /** Every file of the notes folder (notes, trash and `.thoughtsky.json`): relative path → bytes. */
    private fun folder(): Map<String, List<Byte>> =
        app.root.walkTopDown().filter { it.isFile }.associate { it.relativeTo(app.root).path to it.readBytes().toList() }

    // ADV-01 AC 2 (em Perfil desde PERF-04): o compartilhamento recebe thoughtsky-configuracoes.json (EXTRA_STREAM) com todas as opções
    @Test
    fun shareSendsTheSettingsFileWithEveryOption() {
        clearFileProviderCache()
        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(settingsItemTag(SettingsSection.PROFILE)).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Compartilhar dados do aplicativo").performScrollTo().performClick()
        rule.waitForIdle()

        val chooser = shadowOf(rule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val send = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("application/json", send.type)
        val uri = IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java)!!
        assertEquals("thoughtsky-configuracoes.json", uri.lastPathSegment)
        val json = rule.activity.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
        val values = Json.parseToJsonElement(json).jsonObject.mapValues { (_, v) -> v.jsonPrimitive.value() }
        assertEquals(
            setOf(
                "titleIcon", "newNoteStart", "hideMarkdown", "autocompleteTags", "autoPairs", "foldHeadings", "isoDates", "moveDoneTasks", "lineNumbers",
                "font", "fontSize", "lineHeight", "margin", "theme", "relockAfter", "lockApp", "noteSort", "tagOrder",
                "keepTagsOnExport", "importUseFileName", "importAvoidAccidentalTags", "openAtStart", "missingTitle",
            ),
            values.keys,
        )
        assertEquals("NOITE", values["theme"])
        assertEquals("INTER", values["font"])
        assertEquals(true, values["importUseFileName"])
        assertEquals(changed, settingsFrom(values))
    }

    private fun JsonPrimitive.value(): Any =
        if (isString) content else booleanOrNull ?: intOrNull ?: floatOrNull ?: content

    // ADV-01 AC 3, 4: excluir pede confirmação, volta tudo ao padrão (Papel, Literata) e não toca nas notas
    @Test
    fun deleteAsksThenResetsTheSettingsAndKeepsTheNotes() {
        val before = folder()

        rule.onNodeWithText("Excluir dados do aplicativo").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Excluir dados do aplicativo?").assertIsDisplayed()
        rule.onNodeWithText("Todas as configurações voltam ao padrão. As notas não mudam.").assertIsDisplayed()
        rule.onNodeWithText("Excluir").assertIsDisplayed()
        rule.onNodeWithText("Cancelar").assertIsDisplayed()
        assertEquals(changed, stored)

        rule.onNodeWithText("Excluir").performClick()
        rule.waitUntil(5_000) { stored == Settings() }

        assertEquals(Settings(), stored)
        assertEquals(ThemeId.PAPEL, stored.theme)
        assertEquals(TextFont.LITERATA, stored.font)
        assertEquals(before, folder())
        assertEquals(setOf("Ideia.md", ".lixeira/Velha.md", ".thoughtsky.json"), before.keys)
    }

    // ADV-01 AC 3: cancelar a confirmação não muda nenhuma opção
    @Test
    fun cancellingTheConfirmationKeepsTheSettings() {
        rule.onNodeWithText("Excluir dados do aplicativo").performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Cancelar").performClick()
        rule.waitForIdle()

        assertEquals(0, app.count("Excluir dados do aplicativo?"))
        assertEquals(changed, stored)
    }
}
