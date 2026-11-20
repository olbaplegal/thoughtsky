package dev.thouthsky.app.data

import dev.thouthsky.app.domain.RelockAfter
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.domain.ThemeId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SettingsStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val file by lazy { File(tmp.root, "thouthsky_settings.preferences_pb") }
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
        runBlocking { store.update { it.copy(darkTheme = ThemeId.ARDOSIA, fontSize = 20, relockAfter = RelockAfter.ONE_MINUTE) } }
        scope.close()

        val (again, _) = open()
        assertEquals(
            Settings(darkTheme = ThemeId.ARDOSIA, fontSize = 20, relockAfter = RelockAfter.ONE_MINUTE),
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
}
