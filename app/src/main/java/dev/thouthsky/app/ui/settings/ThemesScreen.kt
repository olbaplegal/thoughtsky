package dev.thouthsky.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.domain.ThemeId
import dev.thouthsky.app.ui.theme.LiterataFamily
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme
import dev.thouthsky.app.ui.theme.colors

const val USE_IN_LIGHT_MODE = "Usar no modo claro"
const val USE_IN_DARK_MODE = "Usar no modo escuro"

/** Test tag of the card of [theme]. */
fun themeCardTag(theme: ThemeId) = "settings:theme:${theme.name}"

/** Test tag of the preview (drawn in the colors of [theme]) inside its card. */
fun themePreviewTag(theme: ThemeId) = "settings:theme:preview:${theme.name}"

/** Text of the theme previews. */
const val THEME_PREVIEW_TEXT = "Ideias soltas"

/**
 * "Temas": a card per theme with a preview in its colors and ☀ ("Usar no modo claro") and
 * ☾ ("Usar no modo escuro"); the themes in use are filled with the accent (photo 10).
 */
@Composable
fun ThemesScreen(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    SettingsScaffold(SettingsSection.THEMES.title, onBack, onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeId.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { theme ->
                        ThemeCard(
                            theme,
                            usedInLight = settings.lightTheme == theme,
                            usedInDark = settings.darkTheme == theme,
                            onUseInLight = { onUpdate { it.copy(lightTheme = theme) } },
                            onUseInDark = { onUpdate { it.copy(darkTheme = theme) } },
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
    usedInLight: Boolean,
    usedInDark: Boolean,
    onUseInLight: () -> Unit,
    onUseInDark: () -> Unit,
    modifier: Modifier,
) {
    val colors = ThouthskyTheme.colors
    val palette = theme.colors()
    val shape = RoundedCornerShape(16.dp)
    val inUse = usedInLight || usedInDark
    Column(
        modifier
            .clip(shape)
            .background(colors.surface)
            .border(if (inUse) 2.dp else 1.dp, if (inUse) colors.accent else colors.divider, shape)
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
            Text(THEME_PREVIEW_TEXT, color = palette.text, fontFamily = LiterataFamily, fontSize = 13.sp, maxLines = 1)
            Text("#tag", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        Text(theme.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.text, maxLines = 1, modifier = Modifier.padding(top = 10.dp, start = 2.dp))
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeButton(ThouthskyIcons.Sun, USE_IN_LIGHT_MODE, usedInLight, onUseInLight)
            ModeButton(ThouthskyIcons.Moon, USE_IN_DARK_MODE, usedInDark, onUseInDark)
        }
    }
}

/** ☀ or ☾: filled with the accent when the theme is the one in use in that mode. */
@Composable
private fun ModeButton(icon: ImageVector, description: String, selected: Boolean, onClick: () -> Unit) {
    val colors = ThouthskyTheme.colors
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (selected) colors.accent else colors.background)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = if (selected) colors.onAccent else colors.secondary, modifier = Modifier.size(18.dp))
    }
}
