package dev.thouthsky.app.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.thouthsky.app.R
import dev.thouthsky.app.domain.RelockAfter
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.ui.text

const val RELOCK_TAG = "settings:relock"

/** Test tag of [option] in the list that "Bloquear notas depois de" opens. */
fun relockOptionTag(option: RelockAfter) = "settings:relock:${option.name}"

/**
 * "Privacidade": how long an unlocked note stays unlocked after leaving it (photo 17), in a button
 * that opens the list of times (as "Idioma").
 */
@Composable
fun PrivacyScreen(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    SettingsScaffold(SettingsSection.PRIVACY.title.text(), onBack, onClose) {
        SettingsGroup {
            val title = stringResource(R.string.relock)
            Column(Modifier.findable(title).padding(bottom = 16.dp)) {
                Heading(title, stringResource(R.string.relock_description))
                ChoiceButton(
                    options = RelockAfter.entries,
                    selected = settings.relockAfter,
                    label = { it.label.text() },
                    onChoose = { option -> onUpdate { it.copy(relockAfter = option) } },
                    buttonTag = RELOCK_TAG,
                    optionTag = ::relockOptionTag,
                )
            }
        }
    }
}
