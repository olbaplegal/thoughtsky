package dev.thouthsky.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import dev.thouthsky.app.R

/** The app palette. Papel follows the light system mode, Noite the dark one. */
@Immutable
data class ThouthskyColors(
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
)

val PapelColors = ThouthskyColors(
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
)

val NoiteColors = ThouthskyColors(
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
)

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

private fun TextStyle.inter() = copy(fontFamily = InterFamily)

private val ThouthskyTypography = Typography().run {
    copy(
        displayLarge = displayLarge.inter(), displayMedium = displayMedium.inter(), displaySmall = displaySmall.inter(),
        headlineLarge = headlineLarge.inter(), headlineMedium = headlineMedium.inter(), headlineSmall = headlineSmall.inter(),
        titleLarge = titleLarge.inter(), titleMedium = titleMedium.inter(), titleSmall = titleSmall.inter(),
        bodyLarge = bodyLarge.inter(), bodyMedium = bodyMedium.inter(), bodySmall = bodySmall.inter(),
        labelLarge = labelLarge.inter(), labelMedium = labelMedium.inter(), labelSmall = labelSmall.inter(),
    )
}

private val LocalThouthskyColors = staticCompositionLocalOf { PapelColors }

object ThouthskyTheme {
    val colors: ThouthskyColors
        @Composable @ReadOnlyComposable get() = LocalThouthskyColors.current
}

private fun ThouthskyColors.toMaterial(dark: Boolean) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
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

/** Papel in light mode and Noite in dark mode, following the system; Inter on the interface. */
@Composable
fun ThouthskyTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) NoiteColors else PapelColors
    CompositionLocalProvider(LocalThouthskyColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toMaterial(darkTheme),
            typography = ThouthskyTypography,
            content = content,
        )
    }
}
