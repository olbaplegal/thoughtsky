package dev.thoughtsky.app.ui.editor

import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import dev.thoughtsky.app.editor.Style
import dev.thoughtsky.app.ui.theme.LiterataFamily
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val STYLE_PANEL_TAG = "style_panel"

/** Items of the styles panel, in order, with their names. */
val STYLE_ITEMS = listOf(
    Style.BOLD to R.string.style_bold,
    Style.ITALIC to R.string.style_italic,
    Style.UNDERLINE to R.string.style_underline,
    Style.STRIKE to R.string.style_strike,
    Style.CODE to R.string.style_code,
    Style.HIGHLIGHT to R.string.style_highlight,
)

/** Row of the 6 styles, shown above the bar (BIU) while the keyboard stays open. */
@Composable
fun StylePanel(onChoose: (Style) -> Unit) {
    val highlight = ThoughtskyTheme.colors.accent.copy(alpha = 0.25f)
    PanelCard(Modifier.testTag(STYLE_PANEL_TAG)) {
        Row(Modifier.fillMaxWidth()) {
            STYLE_ITEMS.forEach { (style, name) ->
                val glyph = when (style) {
                    Style.BOLD -> styled("B", SpanStyle(fontWeight = FontWeight.Bold))
                    Style.ITALIC -> styled("I", SpanStyle(fontStyle = FontStyle.Italic, fontFamily = LiterataFamily))
                    Style.UNDERLINE -> styled("U", SpanStyle(textDecoration = TextDecoration.Underline))
                    Style.STRIKE -> styled("S", SpanStyle(textDecoration = TextDecoration.LineThrough))
                    Style.CODE -> styled("<>", SpanStyle(fontFamily = FontFamily.Monospace))
                    Style.HIGHLIGHT -> styled("A", SpanStyle(background = highlight))
                }
                PanelItem(stringResource(name), Modifier.weight(1f), onClick = { onChoose(style) }) { PanelGlyph(glyph) }
            }
        }
    }
}

private fun styled(text: String, style: SpanStyle) = AnnotatedString(text, style)
