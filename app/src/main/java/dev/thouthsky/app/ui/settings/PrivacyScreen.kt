package dev.thouthsky.app.ui.settings

import dev.thouthsky.app.R
import dev.thouthsky.app.ui.text
import androidx.compose.ui.res.stringResource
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
    SettingsScaffold(SettingsSection.PRIVACY.title.text(), onBack, onClose) {
        SettingsGroup(stringResource(R.string.relock)) {
            RelockAfter.entries.forEachIndexed { index, option ->
                if (index > 0) GroupDivider()
                ChoiceRow(option.label.text(), settings.relockAfter == option, { onUpdate { it.copy(relockAfter = option) } })
            }
        }
    }
}
