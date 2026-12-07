package dev.thoughtsky.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import dev.thoughtsky.app.R
import dev.thoughtsky.app.domain.TextFont
import dev.thoughtsky.app.domain.ThemeId

/** The app palette. The app uses the one of the chosen theme (Papel by default), whatever the system mode. */
@Immutable
data class ThoughtskyColors(
    val background: Color,
    val drawer: Color,
    val surface: Color,
    val text: Color,
    val secondary: Color,
    val syntax: Color,
    val accent: Color,
    /** Content drawn on [accent] (the FAB icon). */
    val onAccent: Color,
    /** Background of the selected drawer item. */
    val selected: Color,
    /** Content of the selected drawer item. */
    val onSelected: Color,
    val divider: Color,
    /** Background of the trash swipe action. */
    val danger: Color,
    /** Background of the pin swipe action (dark blue). */
    val pinAction: Color,
    /** Links between notes (Obsidian-like purple), at least 4.5:1 on [background] and [surface]. */
    val link: Color,
)

val PapelColors = ThoughtskyColors(
    background = Color(0xFFFBFAF7),
    drawer = Color(0xFFF4F2ED),
    surface = Color(0xFFF4F2ED),
    text = Color(0xFF1F2026),
    secondary = Color(0xFF6B6E78),
    syntax = Color(0xFFB9BBC2),
    accent = Color(0xFF3F5BD9),
    onAccent = Color.White,
    selected = Color(0x1A3F5BD9),
    onSelected = Color(0xFF3F5BD9),
    divider = Color(0xFFECE9E2),
    danger = Color(0xFFB5473F),
    pinAction = Color(0xFF2C3E8C),
    link = Color(0xFF7C4DDB),
)

val NoiteColors = ThoughtskyColors(
    background = Color(0xFF1C1D21),
    drawer = Color(0xFF16171A),
    surface = Color(0xFF26272C),
    text = Color(0xFFE8E8EA),
    secondary = Color(0xFF9C9EA6),
    syntax = Color(0xFF55585F),
    accent = Color(0xFF8FA2FF),
    onAccent = Color(0xFF14151A),
    selected = Color(0xFF4A63D8),
    onSelected = Color.White,
    divider = Color(0xFF2A2C31),
    danger = Color(0xFFB5473F),
    pinAction = Color(0xFF34479E),
    link = Color(0xFFA88BFA),
)

val ArdosiaColors = ThoughtskyColors(
    background = Color(0xFF1E2A2A),
    drawer = Color(0xFF182222),
    surface = Color(0xFF2A3838),
    text = Color(0xFFE3ECEA),
    secondary = Color(0xFF9DB3AF),
    syntax = Color(0xFF58706B),
    accent = Color(0xFF9ED8CF),
    onAccent = Color(0xFF10201E),
    selected = Color(0xFF2F5752),
    onSelected = Color(0xFFE3ECEA),
    divider = Color(0xFF2F3E3D),
    danger = Color(0xFFF2857B),
    pinAction = Color(0xFF2B4A46),
    link = Color(0xFFB9A4FF),
)

val AltoContrasteColors = ThoughtskyColors(
    background = Color(0xFFFFFFFF),
    drawer = Color(0xFFF2F2F2),
    surface = Color(0xFFEDEDED),
    text = Color(0xFF000000),
    secondary = Color(0xFF3D3D3D),
    syntax = Color(0xFF8A8A8A),
    accent = Color(0xFF1C3FBF),
    onAccent = Color(0xFFFFFFFF),
    selected = Color(0xFF1C3FBF),
    onSelected = Color(0xFFFFFFFF),
    divider = Color(0xFFBDBDBD),
    danger = Color(0xFFB3261E),
    pinAction = Color(0xFF1C3FBF),
    link = Color(0xFF5B2AB8),
)

/** The palette of this theme. */
fun ThemeId.colors(): ThoughtskyColors = when (this) {
    ThemeId.PAPEL -> PapelColors
    ThemeId.NOITE -> NoiteColors
    ThemeId.ARDOSIA -> ArdosiaColors
    ThemeId.ALTO_CONTRASTE -> AltoContrasteColors
}

@OptIn(ExperimentalTextApi::class)
private fun variable(resId: Int, weight: Int, style: FontStyle = FontStyle.Normal) = Font(
    resId = resId,
    weight = FontWeight(weight),
    style = style,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

private val weights = listOf(400, 500, 600, 700)

/** Interface font. */
val InterFamily = FontFamily(weights.map { variable(R.font.inter, it) })

/** Font of the note text. */
val LiterataFamily = FontFamily(
    weights.map { variable(R.font.literata, it) } +
        weights.map { variable(R.font.literata_italic, it, FontStyle.Italic) },
)

/** The font family of the note text [TextFont]. */
fun TextFont.family(): FontFamily = when (this) {
    TextFont.LITERATA -> LiterataFamily
    TextFont.INTER -> InterFamily
    TextFont.SYSTEM_SANS -> FontFamily.SansSerif
    TextFont.SYSTEM_SERIF -> FontFamily.Serif
    TextFont.SYSTEM_MONO -> FontFamily.Monospace
}

private fun TextStyle.inter() = copy(fontFamily = InterFamily)

private val ThoughtskyTypography = Typography().run {
    copy(
        displayLarge = displayLarge.inter(), displayMedium = displayMedium.inter(), displaySmall = displaySmall.inter(),
        headlineLarge = headlineLarge.inter(), headlineMedium = headlineMedium.inter(), headlineSmall = headlineSmall.inter(),
        titleLarge = titleLarge.inter(), titleMedium = titleMedium.inter(), titleSmall = titleSmall.inter(),
        bodyLarge = bodyLarge.inter(), bodyMedium = bodyMedium.inter(), bodySmall = bodySmall.inter(),
        labelLarge = labelLarge.inter(), labelMedium = labelMedium.inter(), labelSmall = labelSmall.inter(),
    )
}

private val LocalThoughtskyColors = staticCompositionLocalOf { PapelColors }

object ThoughtskyTheme {
    val colors: ThoughtskyColors
        @Composable @ReadOnlyComposable get() = LocalThoughtskyColors.current
}

private fun ThoughtskyColors.toMaterial(dark: Boolean) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = accent,
    onPrimary = onAccent,
    background = background,
    onBackground = text,
    surface = background,
    onSurface = text,
    surfaceVariant = surface,
    onSurfaceVariant = secondary,
    surfaceContainerLowest = background,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surface,
    surfaceContainerHighest = surface,
    outline = syntax,
    outlineVariant = divider,
    error = danger,
)

/**
 * The chosen [theme] (Papel by default), never the system light or dark mode (AD-005);
 * Inter on the interface.
 */
@Composable
fun ThoughtskyTheme(
    theme: ThemeId = ThemeId.PAPEL,
    content: @Composable () -> Unit,
) {
    val colors = theme.colors()
    SystemBarsFollow(colors)
    CompositionLocalProvider(LocalThoughtskyColors provides colors) {
        MaterialTheme(
            // The Material base follows the palette brightness, not the system mode.
            colorScheme = colors.toMaterial(dark = colors.background.luminance() < 0.5f),
            typography = ThoughtskyTypography,
            content = content,
        )
    }
}

/**
 * Status and navigation bar icons follow the palette, not the system mode: dark icons on a light
 * palette, light icons on a dark one.
 */
@Composable
private fun SystemBarsFollow(colors: ThoughtskyColors) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val lightBars = colors.background.luminance() >= 0.5f
    SideEffect {
        val window = view.context.findActivity()?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = lightBars
            isAppearanceLightNavigationBars = lightBars
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
