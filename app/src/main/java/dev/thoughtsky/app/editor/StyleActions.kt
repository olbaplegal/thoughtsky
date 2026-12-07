package dev.thoughtsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** Items of the styles panel, with the markdown markers around the styled text. */
enum class Style(val open: String, val close: String = open) {
    BOLD("**"),
    ITALIC("_"),
    UNDERLINE("<u>", "</u>"),
    STRIKE("~~"),
    CODE("`"),
    HIGHLIGHT("=="),
}

/**
 * Wraps the selection in the markers of [style], keeping the same text selected; without a
 * selection, inserts the pair with the cursor in the middle.
 */
fun applyStyle(value: TextFieldValue, style: Style): TextFieldValue {
    val sel = value.selection
    val text = value.text.substring(0, sel.min) + style.open + value.text.substring(sel.min, sel.max) + style.close +
        value.text.substring(sel.max)
    return TextFieldValue(text, TextRange(sel.min + style.open.length, sel.max + style.open.length))
}
