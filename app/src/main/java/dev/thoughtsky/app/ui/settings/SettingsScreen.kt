package dev.thoughtsky.app.ui.settings

import androidx.compose.ui.platform.LocalResources
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.thoughtsky.app.R
import dev.thoughtsky.app.ui.Txt
import dev.thoughtsky.app.ui.text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.SolidColor
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.ui.notes.CircleIconButton
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

/** Test tag of the title of every settings screen. */
const val SETTINGS_TITLE_TAG = "settings:title"

/** Test tag of the row of [section] in "Configurações". */
fun settingsItemTag(section: SettingsSection) = "settings:item:${section.path}"

/** The sections of "Configurações", in screen order. */
enum class SettingsSection(@StringRes titleId: Int, val path: String, val icon: ImageVector) {
    PROFILE(R.string.section_profile, "perfil", ThoughtskyIcons.Person),
    GENERAL(R.string.section_general, "geral", ThoughtskyIcons.Sliders),
    TYPOGRAPHY(R.string.section_typography, "tipografia", ThoughtskyIcons.Type),
    THEMES(R.string.section_themes, "temas", ThoughtskyIcons.Palette),
    PRIVACY(R.string.section_privacy, "privacidade", ThoughtskyIcons.Lock),
    IMPORT(R.string.section_import, "importacao", ThoughtskyIcons.Import),
    ADVANCED(R.string.section_advanced, "avancado", ThoughtskyIcons.Info);

    val title: Txt = Txt.res(titleId)
}

const val SETTINGS_SEARCH_TAG = "settings:search"

/** Test tag of the search result of the setting [entry]. */
fun settingResultTag(entry: SettingEntry) = "settings:result:${entry.section.path}:${entry.label.raw ?: entry.label.id}"

/**
 * "Configurações": "Localizar configurações" (CFG-03), Perfil in its own group (PERF-01) and, below,
 * Geral, Tipografia, Temas, Privacidade, Importação and Avançado in a rounded group (photo 8, ADV-01 AC 1). While there is a
 * search, the settings it finds take the place of the sections; tapping one runs [onOpenSetting].
 */
@Composable
fun SettingsScreen(onOpen: (SettingsSection) -> Unit, onOpenSetting: (SettingEntry) -> Unit, onClose: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    // Back from the setting a result opened, the search starts over (CFG-03 AC 4).
    var clearOnReturn by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        if (clearOnReturn) {
            query = ""
            clearOnReturn = false
        }
        onPauseOrDispose { }
    }
    val colors = ThoughtskyTheme.colors
    SettingsScaffold(stringResource(R.string.settings_title), onBack = null, onClose = onClose) {
        SettingsSearchField(query, { query = it })
        if (query.isBlank()) {
            SettingsGroup { SectionRow(SettingsSection.PROFILE, onOpen) }
            SettingsGroup {
                SettingsSection.entries.drop(1).forEachIndexed { index, section ->
                    if (index > 0) GroupDivider()
                    SectionRow(section, onOpen)
                }
            }
        } else {
            val resources = LocalResources.current
            val found = searchSettings(query, resources::getString)
            if (found.isEmpty()) {
                Text(
                    stringResource(R.string.no_setting_found),
                    fontSize = 15.sp,
                    color = colors.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                )
            } else {
                SettingsGroup {
                    found.forEachIndexed { index, entry ->
                        if (index > 0) GroupDivider()
                        SettingResult(entry) {
                            clearOnReturn = true
                            onOpenSetting(entry)
                        }
                    }
                }
            }
        }
    }
}

/** The row of [section] in "Configurações". */
@Composable
private fun SectionRow(section: SettingsSection, onOpen: (SettingsSection) -> Unit) {
    val colors = ThoughtskyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onOpen(section) }
            .padding(horizontal = 16.dp)
            .testTag(settingsItemTag(section)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(section.icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
        Text(section.title.text(), fontSize = 15.sp, color = colors.text, modifier = Modifier.weight(1f))
        Icon(ThoughtskyIcons.ChevronRight, contentDescription = null, tint = colors.syntax, modifier = Modifier.size(16.dp))
    }
}

/** A found setting: its name and, below, where it is ("Geral › Editor"). */
@Composable
private fun SettingResult(entry: SettingEntry, onClick: () -> Unit) {
    val colors = ThoughtskyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag(settingResultTag(entry)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(entry.label.text(), fontSize = 15.sp, color = colors.text)
            Text(entry.path(LocalResources.current::getString), fontSize = 13.sp, color = colors.secondary)
        }
        Icon(ThoughtskyIcons.ChevronRight, contentDescription = null, tint = colors.syntax, modifier = Modifier.size(16.dp))
    }
}

/** Rounded field with the magnifier, "Localizar configurações..." and "Limpar" while there is text. */
@Composable
private fun SettingsSearchField(value: String, onValueChange: (String) -> Unit) {
    val colors = ThoughtskyTheme.colors
    Row(
        Modifier.fillMaxWidth().height(44.dp).background(colors.surface, RoundedCornerShape(22.dp)).padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ThoughtskyIcons.Search, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text(stringResource(R.string.settings_search_placeholder), fontSize = 15.sp, color = colors.secondary, maxLines = 1)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 15.sp, color = colors.text),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth().testTag(SETTINGS_SEARCH_TAG),
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(40.dp)) {
                Icon(ThoughtskyIcons.Clear, contentDescription = stringResource(R.string.clear), tint = colors.secondary, modifier = Modifier.size(16.dp))
            }
        } else {
            Spacer(Modifier.width(14.dp))
        }
    }
}

/**
 * A settings screen: back (‹, "Voltar") on the left when [onBack] is given, [title] centered and
 * close (✕, "Fechar") on the right; [content] scrolls below.
 */
@Composable
fun SettingsScaffold(title: String, onBack: (() -> Unit)?, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = ThoughtskyTheme.colors
    Column(Modifier.fillMaxSize().background(colors.background).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) CircleIconButton(ThoughtskyIcons.Back, stringResource(R.string.back), onBack) else Spacer(Modifier.size(44.dp))
            Text(
                title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).testTag(SETTINGS_TITLE_TAG).semantics { heading() },
            )
            CircleIconButton(ThoughtskyIcons.Clear, stringResource(R.string.close), onClose)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            content = content,
        )
    }
}

/** Rows on a rounded surface, under an optional small-caps [header]. */
@Composable
fun SettingsGroup(header: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = ThoughtskyTheme.colors
    Column(if (header != null) Modifier.findable(header) else Modifier) {
        if (header != null) {
            Text(
                header,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                color = colors.secondary,
                style = SmallCaps,
                modifier = Modifier.padding(start = 6.dp, bottom = 8.dp).semantics { heading() },
            )
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surface), content = content)
    }
}

/** Small capitals where the font has them (Inter does); the text itself keeps its case. */
private val SmallCaps = TextStyle(fontFeatureSettings = "c2sc, smcp")

/** Thin line between two rows of a [SettingsGroup]. */
@Composable
fun GroupDivider() = HorizontalDivider(Modifier.padding(start = 16.dp), color = ThoughtskyTheme.colors.divider)

/** A row with a Material switch tinted with the accent; tapping anywhere on the row toggles it (unless not [enabled]). */
@Composable
fun SwitchRow(label: String, checked: Boolean, enabled: Boolean = true, tag: String? = null, onCheckedChange: (Boolean) -> Unit) {
    val colors = ThoughtskyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .findable(label)
            .heightIn(min = 52.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 15.sp, color = colors.text, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = colors.accent,
                checkedThumbColor = colors.onAccent,
                checkedBorderColor = colors.accent,
                uncheckedTrackColor = colors.background,
                uncheckedThumbColor = colors.syntax,
                uncheckedBorderColor = colors.syntax,
            ),
        )
    }
}

/** One of several options (a radio row): a check in the accent marks the [selected] one. */
@Composable
fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit, fontFamily: FontFamily? = null) {
    val colors = ThoughtskyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 15.sp, color = colors.text, fontFamily = fontFamily, modifier = Modifier.weight(1f))
        if (selected) Icon(ThoughtskyIcons.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
    }
}
