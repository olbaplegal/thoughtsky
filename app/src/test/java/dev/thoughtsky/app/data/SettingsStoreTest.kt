package dev.thoughtsky.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import dev.thoughtsky.app.domain.RelockAfter
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.domain.ThemeId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SettingsStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val file by lazy { File(tmp.root, "thoughtsky_settings.preferences_pb") }
    private val scopes = mutableListOf<CoroutineScope>()

    /** A store over [file]; [close] it before opening another one on the same file. */
    private fun open(): Pair<SettingsStore, CoroutineScope> {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob()).also { scopes += it }
        return SettingsStore(file, scope) to scope
    }

    private fun CoroutineScope.close() {
        val job = coroutineContext[Job]!!
        job.cancel()
        runBlocking { job.join() }
    }

    @After
    fun closeAll() = scopes.forEach { it.cancel() }

    // CFG-02 AC 7: sem arquivo, valem os padrões
    @Test
    fun noFileGivesDefaults() {
        val (store, _) = open()
        assertEquals(Settings(), store.settings.value)
    }

    // CFG-02 AC 6: a opção guardada continua depois de fechar e abrir o app (nova instância)
    @Test
    fun updatePersistsAcrossInstances() {
        val (store, scope) = open()
        runBlocking { store.update { it.copy(theme = ThemeId.ARDOSIA, fontSize = 20, relockAfter = RelockAfter.ONE_MINUTE) } }
        scope.close()

        val (again, _) = open()
        assertEquals(
            Settings(theme = ThemeId.ARDOSIA, fontSize = 20, relockAfter = RelockAfter.ONE_MINUTE),
            again.settings.value,
        )
    }

    // CFG-02 AC 7: arquivo corrompido não impede abrir; valem os padrões
    @Test
    fun corruptedFileGivesDefaults() {
        file.writeBytes(byteArrayOf(0x7f, 0x00, 0x13, 0x42, 0x55, 0x01, 0x02))
        val (store, _) = open()
        assertEquals(Settings(), store.settings.value)
    }

    // A mudança aparece no flow assim que update termina (o app muda na hora)
    @Test
    fun flowEmitsTheChange() {
        val (store, _) = open()
        runBlocking { store.update { it.copy(isoDates = true) } }
        assertEquals(Settings(isoDates = true), store.settings.value)
        runBlocking { store.update { it.copy(isoDates = false, margin = 24) } }
        assertEquals(Settings(margin = 24), store.settings.value)
    }

    /** Writes [hideMarkdown] to [file] the way an earlier version of the app left it. */
    private fun storedBefore(hideMarkdown: Boolean) {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val old = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        runBlocking { old.edit { it[booleanPreferencesKey("hideMarkdown")] = hideMarkdown } }
        scope.close()
    }

    // markdown-vivo (aparelhos que já salvaram a opção): "Ocultar markdown" desligado e já gravado
    // continua desligado, também depois de mudar outra opção
    @Test
    fun storedHideMarkdownOffIsKept() {
        storedBefore(hideMarkdown = false)
        val (store, _) = open()
        assertFalse(store.settings.value.hideMarkdown)
        runBlocking { store.update { it.copy(fontSize = 20) } }
        assertFalse(store.settings.value.hideMarkdown)
    }

    // markdown-vivo + LIVE-01 AC 6: sem nada gravado, "Ocultar markdown" vem ligado
    @Test
    fun nothingStoredGivesHideMarkdownOn() {
        val (store, _) = open()
        assertTrue(store.settings.value.hideMarkdown)
    }
}
