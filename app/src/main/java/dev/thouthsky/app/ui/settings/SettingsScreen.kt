package dev.thouthsky.app.ui.settings

import androidx.compose.foundation.background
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
import dev.thouthsky.app.ui.notes.CircleIconButton
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val SETTINGS_TITLE = "Configurações"
const val SETTINGS_BACK = "Voltar"
const val SETTINGS_CLOSE = "Fechar"

/** Test tag of the title of every settings screen. */
const val SETTINGS_TITLE_TAG = "settings:title"

/** Test tag of the row of [section] in "Configurações". */
fun settingsItemTag(section: SettingsSection) = "settings:item:${section.path}"

/** The sections of "Configurações", in screen order. */
enum class SettingsSection(val title: String, val path: String, val icon: ImageVector) {
    GENERAL("Geral", "geral", ThouthskyIcons.Sliders),
    TYPOGRAPHY("Tipografia", "tipografia", ThouthskyIcons.Type),
    THEMES("Temas", "temas", ThouthskyIcons.Palette),
    PRIVACY("Privacidade", "privacidade", ThouthskyIcons.Lock),
    IMPORT("Importação", "importacao", ThouthskyIcons.Import),
    ADVANCED("Avançado", "avancado", ThouthskyIcons.Info),
}

/** "Configurações": Geral, Tipografia, Temas, Privacidade, Importação and Avançado in a rounded group (photo 8, ADV-01 AC 1). */
@Composable
fun SettingsScreen(onOpen: (SettingsSection) -> Unit, onClose: () -> Unit) {
    SettingsScaffold(SETTINGS_TITLE, onBack = null, onClose = onClose) {
        SettingsGroup {
            SettingsSection.entries.forEachIndexed { index, section ->
                if (index > 0) GroupDivider()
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
                    val colors = ThouthskyTheme.colors
                    Icon(section.icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Text(section.title, fontSize = 15.sp, color = colors.text, modifier = Modifier.weight(1f))
                    Icon(ThouthskyIcons.ChevronRight, contentDescription = null, tint = colors.syntax, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/**
 * A settings screen: back (‹, "Voltar") on the left when [onBack] is given, [title] centered and
 * close (✕, "Fechar") on the right; [content] scrolls below.
 */
@Composable
fun SettingsScaffold(title: String, onBack: (() -> Unit)?, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = ThouthskyTheme.colors
    Column(Modifier.fillMaxSize().background(colors.background).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) CircleIconButton(ThouthskyIcons.Back, SETTINGS_BACK, onBack) else Spacer(Modifier.size(44.dp))
            Text(
                title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).testTag(SETTINGS_TITLE_TAG).semantics { heading() },
            )
            CircleIconButton(ThouthskyIcons.Clear, SETTINGS_CLOSE, onClose)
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
    val colors = ThouthskyTheme.colors
    Column {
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
fun GroupDivider() = HorizontalDivider(Modifier.padding(start = 16.dp), color = ThouthskyTheme.colors.divider)

/** A row with a Material switch tinted with the accent; tapping anywhere on the row toggles it. */
@Composable
fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = ThouthskyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 15.sp, color = colors.text, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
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
    val colors = ThouthskyTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 15.sp, color = colors.text, fontFamily = fontFamily, modifier = Modifier.weight(1f))
        if (selected) Icon(ThouthskyIcons.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
    }
}
