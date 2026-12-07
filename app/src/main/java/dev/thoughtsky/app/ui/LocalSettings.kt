package dev.thoughtsky.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import dev.thoughtsky.app.data.SettingsStore
import dev.thoughtsky.app.domain.Settings

/** The user's preferences, provided at the root of the app; the defaults outside it. */
val LocalSettings = staticCompositionLocalOf { Settings() }

/** Provides [store]'s settings as [LocalSettings] to [content], following every change. */
@Composable
fun ProvideSettings(store: SettingsStore, content: @Composable () -> Unit) {
    val settings by store.settings.collectAsState()
    CompositionLocalProvider(LocalSettings provides settings, content = content)
}
