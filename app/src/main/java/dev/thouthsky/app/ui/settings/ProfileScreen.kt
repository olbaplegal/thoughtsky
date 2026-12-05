package dev.thouthsky.app.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.background
import dev.thouthsky.app.ui.theme.ThouthskyIcons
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
import dev.thouthsky.app.R
import dev.thouthsky.app.platform.AppLanguage
import dev.thouthsky.app.ui.text
import dev.thouthsky.app.ui.theme.ThouthskyTheme

/** Where "Obter ajuda" goes (PERF-03): a new issue of the app's repository. */
const val HELP_URL = "https://github.com/olbaplegal/thouthsky/issues/new"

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
    val colors = ThouthskyTheme.colors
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
                var choosing by remember { mutableStateOf(false) }
                PillButton(Modifier.testTag(PROFILE_LANGUAGE_TAG), onClick = { choosing = true }) {
                    Text(current.label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.text, modifier = Modifier.weight(1f))
                    Icon(ThouthskyIcons.ChevronUpDown, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(16.dp))
                }
                if (choosing) {
                    LanguageList(current, onDismiss = { choosing = false }) { option ->
                        choosing = false
                        if (option != current) onLanguage(option)
                    }
                }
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

/** A setting's name and, below it, what it does. */
@Composable
private fun Heading(title: String, description: String) {
    val colors = ThouthskyTheme.colors
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.text)
        Text(description, fontSize = 13.sp, color = colors.secondary, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Rounded full-width button of the Perfil, like the ones of the Obsidian "Sobre". */
@Composable
private fun PillButton(modifier: Modifier, onClick: () -> Unit, centered: Boolean = false, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(ThouthskyTheme.colors.background)
            .clickable(role = Role.Button, onClick = onClick)
            .then(modifier)
            .padding(horizontal = 18.dp),
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** The list "Idioma" opens (PERF-02): every language, by its own name, with the one in use marked. */
@Composable
private fun LanguageList(current: AppLanguage, onDismiss: () -> Unit, onChoose: (AppLanguage) -> Unit) {
    val colors = ThouthskyTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surface).padding(vertical = 8.dp)) {
            AppLanguage.entries.forEachIndexed { index, option ->
                if (index > 0) GroupDivider()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(selected = option == current, role = Role.RadioButton, onClick = { onChoose(option) })
                        .testTag(languageOptionTag(option))
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(option.label, fontSize = 17.sp, color = colors.text, modifier = Modifier.weight(1f))
                    RadioButton(
                        selected = option == current,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(selectedColor = colors.accent, unselectedColor = colors.secondary),
                    )
                }
            }
        }
    }
}
