package dev.thoughtsky.app.ui.settings

import dev.thoughtsky.app.R
import dev.thoughtsky.app.ui.text
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.domain.Settings
import dev.thoughtsky.app.domain.ThemeId
import dev.thoughtsky.app.ui.theme.LiterataFamily
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import dev.thoughtsky.app.ui.theme.colors

/** Test tag of the card of [theme]. */
fun themeCardTag(theme: ThemeId) = "settings:theme:${theme.name}"

/** Test tag of the preview (drawn in the colors of [theme]) inside its card. */
fun themePreviewTag(theme: ThemeId) = "settings:theme:preview:${theme.name}"

/** Test tag of the check mark of the card in use. */
const val THEME_CHECK_TAG = "settings:theme:check"

/**
 * "Temas": a card per theme with a preview in its colors (photo 10). Tapping a card makes it the
 * theme of the app (AD-005); the card in use has an accent border and a check.
 */
@Composable
fun ThemesScreen(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    SettingsScaffold(SettingsSection.THEMES.title.text(), onBack, onClose) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeId.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { theme ->
                        ThemeCard(
                            theme,
                            inUse = settings.theme == theme,
                            onUse = { onUpdate { it.copy(theme = theme) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(
    theme: ThemeId,
    inUse: Boolean,
    onUse: () -> Unit,
    modifier: Modifier,
) {
    val colors = ThoughtskyTheme.colors
    val palette = theme.colors()
    val themeName = theme.label.text()
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .findable(themeName)
            .clip(shape)
            .background(colors.surface)
            .border(if (inUse) 2.dp else 1.dp, if (inUse) colors.accent else colors.divider, shape)
            .selectable(selected = inUse, role = Role.RadioButton, onClick = onUse)
            .semantics(mergeDescendants = true) { contentDescription = themeName }
            .padding(10.dp)
            .testTag(themeCardTag(theme)),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.background)
                .border(1.dp, palette.divider, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag(themePreviewTag(theme)),
        ) {
            Text("Aa", color = palette.text, fontFamily = LiterataFamily, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.theme_preview_text), color = palette.text, fontFamily = LiterataFamily, fontSize = 13.sp, maxLines = 1)
            Text("#tag", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        Row(Modifier.padding(top = 10.dp, start = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(themeName, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.text, maxLines = 1, modifier = Modifier.weight(1f))
            if (inUse) {
                Icon(ThoughtskyIcons.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp).testTag(THEME_CHECK_TAG))
            } else {
                Spacer(Modifier.size(18.dp))
            }
        }
    }
}
