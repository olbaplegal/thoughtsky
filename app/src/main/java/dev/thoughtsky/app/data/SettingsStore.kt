package dev.thoughtsky.app.data

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.domain.settingsFrom
import dev.thoughtsky.app.domain.toRaw
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.IOException

/**
 * The [Settings] kept on the device (DataStore Preferences in [file], outside the notes folder).
 * Only the app writes the file, so [settings] changes only through [update].
 * Only one store may be open per file at a time; cancel [scope] to close it.
 */
class SettingsStore(file: File, scope: CoroutineScope) {
    private val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        scope = scope,
        produceFile = { file },
    )

    // Read once here (a tiny file) so the first frame already has the chosen theme.
    private val state = MutableStateFlow(settingsFrom(runBlocking { read() }.raw()))

    val settings: StateFlow<Settings> = state.asStateFlow()

    /** Saves [transform] of the current settings; [settings] has the new value when this returns. */
    suspend fun update(transform: (Settings) -> Settings) {
        val saved = dataStore.updateData { prefs ->
            prefs.toMutablePreferences().apply {
                clear()
                write(transform(settingsFrom(prefs.raw())).toRaw())
            }
        }
        state.value = settingsFrom(saved.raw())
    }

    private suspend fun read(): Preferences = try {
        dataStore.data.first()
    } catch (e: IOException) {
        Log.w(TAG, "Could not read the settings; using the defaults", e)
        emptyPreferences()
    }

    private companion object {
        const val TAG = "SettingsStore"
    }
}

private fun Preferences.raw(): Map<String, Any?> = asMap().mapKeys { it.key.name }

private fun MutablePreferences.write(raw: Map<String, Any>) {
    for ((name, value) in raw) {
        when (value) {
            is Boolean -> this[booleanPreferencesKey(name)] = value
            is Int -> this[intPreferencesKey(name)] = value
            is Float -> this[floatPreferencesKey(name)] = value
            is String -> this[stringPreferencesKey(name)] = value
            else -> error("Unsupported settings value for $name: $value")
        }
    }
}
