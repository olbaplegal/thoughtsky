package dev.thouthsky.app.ui.settings

import androidx.compose.runtime.Composable
import dev.thouthsky.app.domain.RelockAfter
import dev.thouthsky.app.domain.Settings

/** "Privacidade": how long an unlocked note stays unlocked after leaving it (photo 17). */
@Composable
fun PrivacyScreen(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    SettingsScaffold(SettingsSection.PRIVACY.title, onBack, onClose) {
        SettingsGroup("Bloquear notas depois de") {
            RelockAfter.entries.forEachIndexed { index, option ->
                if (index > 0) GroupDivider()
                ChoiceRow(option.label, settings.relockAfter == option, { onUpdate { it.copy(relockAfter = option) } })
            }
        }
    }
}
