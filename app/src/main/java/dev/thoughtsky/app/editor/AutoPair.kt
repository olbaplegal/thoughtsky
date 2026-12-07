package dev.thoughtsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** Each opening character and its closing one (PAR-01). */
private val PAIRS = mapOf('(' to ')', '[' to ']', '{' to '}', '"' to '"', '`' to '`')
private val CLOSERS = PAIRS.values.toSet()

/**
 * "Pares automáticos" (PAR-01), applied to each edit of the editor, comparing [old] and [new]:
 * - an opening character typed at the cursor also gets its closing one, with the cursor between them,
 *   when the next character is a space, a line end, the end or a closing one (and, for `"` and `` ` ``,
 *   the previous one is not a letter, a digit or the same quote);
 * - a closing character typed right before the same one just moves over it;
 * - an opening character typed over a selection wraps it (the selection stays on the same text);
 * - Backspace between an empty pair deletes both.
 * Any other edit is returned unchanged.
 */
fun autoPair(old: TextFieldValue, new: TextFieldValue): TextFieldValue {
    val text = old.text
    val sel = old.selection
    // One character typed in place of the selection (or at the cursor)
    if (new.text.length == text.length - sel.length + 1 && new.selection == TextRange(sel.min + 1) &&
        new.text.startsWith(text.substring(0, sel.min)) && new.text.endsWith(text.substring(sel.max))
    ) {
        val c = new.text[sel.min]
        val close = PAIRS[c]
        if (!sel.collapsed) {
            if (close == null) return new
            val wrapped = text.substring(0, sel.min) + c + text.substring(sel.min, sel.max) + close + text.substring(sel.max)
            return TextFieldValue(wrapped, TextRange(sel.min + 1, sel.max + 1))
        }
        val at = sel.min
        val next = text.getOrNull(at)
        if (c in CLOSERS && next == c) return TextFieldValue(text, TextRange(at + 1))
        if (close == null) return new
        if (next != null && !next.isWhitespace() && next !in CLOSERS) return new
        val previous = text.getOrNull(at - 1)
        if (c == close && previous != null && (previous.isLetterOrDigit() || previous == c)) return new
        return TextFieldValue(text.substring(0, at) + c + close + text.substring(at), TextRange(at + 1))
    }
    // Backspace right after an opening character whose closing one follows
    val at = sel.min
    if (sel.collapsed && at > 0 && new.text.length == text.length - 1 && new.selection == TextRange(at - 1) &&
        new.text == text.removeRange(at - 1, at) && text.getOrNull(at)?.let { PAIRS[text[at - 1]] == it } == true
    ) {
        return TextFieldValue(text.removeRange(at - 1, at + 1), TextRange(at - 1))
    }
    return new
}
