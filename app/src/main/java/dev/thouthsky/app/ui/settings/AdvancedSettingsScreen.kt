package dev.thouthsky.app.ui.settings

import androidx.compose.runtime.Composable

/** "Avançado" (ADV-01). */
@Composable
fun AdvancedSettingsScreen(onBack: () -> Unit, onClose: () -> Unit) {
    SettingsScaffold(SettingsSection.ADVANCED.title, onBack, onClose) {}
}
