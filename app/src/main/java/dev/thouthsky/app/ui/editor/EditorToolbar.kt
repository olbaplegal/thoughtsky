package dev.thouthsky.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.ui.theme.LiterataFamily
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val FORMAT_TOOLBAR_TAG = "format_toolbar"

/** Names of the bar's buttons, left to right. */
val TOOLBAR_BUTTONS = listOf("Desfazer", "Refazer", "Tag", "Esconder teclado", "Formatação", "Estilos")

/** Panels opened from the bar, shown above it. */
enum class EditorPanel { BLOCKS, STYLES }

/** Pill bar above the keyboard: Desfazer, Refazer, # | Esconder teclado | Formatação, BIU. */
@Composable
fun EditorToolbar(
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onTag: () -> Unit,
    onHideKeyboard: () -> Unit,
    onBlocks: () -> Unit,
    onStyles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ThouthskyTheme.colors
    val icon = colors.secondary
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .height(52.dp)
            .background(colors.surface, RoundedCornerShape(26.dp))
            .border(1.dp, colors.divider, RoundedCornerShape(26.dp))
            .padding(horizontal = 6.dp)
            .testTag(FORMAT_TOOLBAR_TAG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val disabled = icon.copy(alpha = 0.35f)
        ToolButton(TOOLBAR_BUTTONS[0], ThouthskyIcons.Undo, if (canUndo) icon else disabled, canUndo, onUndo)
        ToolButton(TOOLBAR_BUTTONS[1], ThouthskyIcons.Redo, if (canRedo) icon else disabled, canRedo, onRedo)
        ToolButton(TOOLBAR_BUTTONS[2], ThouthskyIcons.Hash, colors.accent, true, onTag)
        Spacer(Modifier.weight(1f))
        ToolButton(TOOLBAR_BUTTONS[3], ThouthskyIcons.HideKeyboard, icon, true, onHideKeyboard)
        Spacer(Modifier.weight(1f))
        ToolButton(TOOLBAR_BUTTONS[4], ThouthskyIcons.Document, icon, true, onBlocks)
        BiuButton(TOOLBAR_BUTTONS[5], icon, onStyles)
    }
}

@Composable
private fun ToolButton(description: String, image: ImageVector, tint: Color, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(44.dp)) {
        Icon(image, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp))
    }
}

/** "BIU" with the B bold, the I italic and the U underlined, as in the photo. */
@Composable
private fun BiuButton(description: String, tint: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(52.dp, 44.dp).semantics { contentDescription = description }) {
        val label = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("B") }
            withStyle(SpanStyle(fontStyle = FontStyle.Italic, fontFamily = LiterataFamily)) { append("I") }
            withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { append("U") }
        }
        Text(label, color = tint, fontSize = 16.sp, modifier = Modifier.clearAndSetSemantics { })
    }
}
