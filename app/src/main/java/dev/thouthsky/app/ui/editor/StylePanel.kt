package dev.thouthsky.app.ui.editor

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
import dev.thouthsky.app.editor.Style
import dev.thouthsky.app.ui.theme.LiterataFamily
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val STYLE_PANEL_TAG = "style_panel"

/** Items of the styles panel, in order, with their names. */
val STYLE_ITEMS = listOf(
    Style.BOLD to "Negrito",
    Style.ITALIC to "Itálico",
    Style.UNDERLINE to "Sublinhado",
    Style.STRIKE to "Riscado",
    Style.CODE to "Código",
    Style.HIGHLIGHT to "Marca-texto",
)

/** Row of the 6 styles, shown above the bar (BIU) while the keyboard stays open. */
@Composable
fun StylePanel(onChoose: (Style) -> Unit) {
    val highlight = ThouthskyTheme.colors.accent.copy(alpha = 0.25f)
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
                PanelItem(name, Modifier.weight(1f), onClick = { onChoose(style) }) { PanelGlyph(glyph) }
            }
        }
    }
}

private fun styled(text: String, style: SpanStyle) = AnnotatedString(text, style)
