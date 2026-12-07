package dev.thoughtsky.app.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.background
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Icon
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.R
import dev.thoughtsky.app.platform.AppLanguage
import dev.thoughtsky.app.ui.text
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

/** Where "Obter ajuda" goes (PERF-03): a new issue of the app's repository. */
const val HELP_URL = "https://github.com/olbaplegal/thoughtsky/issues/new"

const val PROFILE_VERSION_TAG = "settings:profile:version"
const val PROFILE_HELP_TAG = "settings:profile:help"
const val PROFILE_LANGUAGE_TAG = "settings:profile:language"

/** Test tag of the option of [language] in the list that "Idioma" opens. */
fun languageOptionTag(language: AppLanguage) = "settings:language:${language.name}"

/** The app's version name and code, as installed. */
fun appVersion(context: Context): Pair<String, Long> {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return (info.versionName ?: "?") to info.longVersionCode
}

/** Opens "Obter ajuda" in the browser; false when there is no app for it. */
fun openHelp(context: Context): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, HELP_URL.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
}

/**
 * "Perfil" (PERF-01..04): the app's [version], "Idioma" with Português do Brasil and English
 * ([onLanguage]), "Obter ajuda" ([onHelp]) and "Compartilhar dados do aplicativo" ([onShare]).
 */
@Composable
fun ProfileScreen(
    version: Pair<String, Long>,
    onLanguage: (AppLanguage) -> Unit,
    onHelp: () -> Unit,
    onShare: () -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = ThoughtskyTheme.colors
    val current = AppLanguage.of(LocalConfiguration.current.locales[0])
    SettingsScaffold(SettingsSection.PROFILE.title.text(), onBack, onClose) {
        SettingsGroup {
            Text(
                stringResource(R.string.profile_version, version.first, version.second),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.text,
                modifier = Modifier.fillMaxWidth().padding(16.dp).testTag(PROFILE_VERSION_TAG),
            )
            GroupDivider()
            val language = stringResource(R.string.language)
            Column(Modifier.findable(language)) {
                Heading(language, stringResource(R.string.language_description))
                ChoiceButton(
                    options = AppLanguage.entries,
                    selected = current,
                    label = { it.label },
                    onChoose = { if (it != current) onLanguage(it) },
                    buttonTag = PROFILE_LANGUAGE_TAG,
                    optionTag = ::languageOptionTag,
                )
            }
            Spacer(Modifier.height(16.dp))
            GroupDivider()
            val help = stringResource(R.string.get_help)
            Column(Modifier.findable(help).padding(bottom = 16.dp)) {
                Heading(help, stringResource(R.string.get_help_description))
                PillButton(Modifier.testTag(PROFILE_HELP_TAG), onClick = onHelp, centered = true) {
                    Text(stringResource(R.string.open), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.text)
                }
            }
        }
        SettingsGroup {
            ActionRow(stringResource(R.string.share_app_data), colors.text, onShare)
        }
    }
}
