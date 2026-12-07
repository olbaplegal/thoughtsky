package dev.thoughtsky.app.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import dev.thoughtsky.app.R
import dev.thoughtsky.app.domain.RelockAfter
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.ui.text

const val RELOCK_TAG = "settings:relock"
const val LOCK_APP_TAG = "settings:lock_app"

/** Test tag of [option] in the list that "Bloquear notas depois de" opens. */
fun relockOptionTag(option: RelockAfter) = "settings:relock:${option.name}"

/**
 * "Privacidade": "Bloquear o app" (APP-LOCK-01; [onLockApp] asks for biometrics/PIN before turning it on, and
 * without a credential on the phone, [canLockApp] false, the switch is off and disabled) and how long an unlocked
 * note stays unlocked after leaving it (photo 17), in a button that opens the list of times (as "Idioma").
 */
@Composable
fun PrivacyScreen(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
    canLockApp: Boolean = true,
    onLockApp: (Boolean) -> Unit = { on -> onUpdate { it.copy(lockApp = on) } },
) {
    SettingsScaffold(SettingsSection.PRIVACY.title.text(), onBack, onClose) {
        SettingsGroup {
            val title = stringResource(R.string.lock_app)
            Column(Modifier.padding(bottom = 6.dp)) {
                SwitchRow(title, settings.lockApp && canLockApp, enabled = canLockApp, tag = LOCK_APP_TAG, onCheckedChange = onLockApp)
                Text(
                    stringResource(if (canLockApp) R.string.lock_app_description else R.string.lock_app_unavailable),
                    fontSize = 13.sp,
                    color = ThoughtskyTheme.colors.secondary,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                )
            }
        }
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
