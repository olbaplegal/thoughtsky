package dev.thoughtsky.app.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Undo/redo history of the open note, up to [limit] steps (the oldest is dropped).
 *
 * Steps are grouped by word: characters typed one after another join the same step. A typed
 * space or line break, a deletion, a paste or a toolbar action starts a new step; the letters
 * typed right after a space or line break join that step, so undo goes back word by word.
 * A new instance starts empty.
 */
class EditHistory(private val limit: Int = 100) {
    private val undoStack = ArrayDeque<TextFieldValue>()
    private val redoStack = ArrayDeque<TextFieldValue>()

    /** Where the last typed character ended, or -1 when the last change was not a single typed character. */
    private var typedEnd = -1

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    /**
     * Records the edit from [old] to [new]. [action] marks a toolbar action, which always starts
     * a new step. Cursor moves without text change are not steps, but end the current word.
     */
    fun record(old: TextFieldValue, new: TextFieldValue, action: Boolean = false) {
        if (old.text == new.text) {
            if (old.selection != new.selection) typedEnd = -1
            return
        }
        val at = old.selection.start
        val typed = !action && isSingleInsertion(old, new)
        val joins = typed && at == typedEnd && !new.text[at].isWhitespace()
        if (!joins) {
            undoStack.addLast(old)
            if (undoStack.size > limit) undoStack.removeFirst()
            redoStack.clear()
        }
        typedEnd = if (typed) at + 1 else -1
    }

    /** Returns the value before the last step (and keeps [current] for redo), or null if there is none. */
    fun undo(current: TextFieldValue): TextFieldValue? {
        val previous = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(current)
        typedEnd = -1
        return previous
    }

    /** Returns the value of the last undone step (and keeps [current] for undo), or null if there is none. */
    fun redo(current: TextFieldValue): TextFieldValue? {
        val next = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(current)
        typedEnd = -1
        return next
    }

    /** Forgets every step, e.g. after the text changed from outside (undo must not bring old links back). */
    fun clear() {
        undoStack.clear()
        redoStack.clear()
        typedEnd = -1
    }

    private fun isSingleInsertion(old: TextFieldValue, new: TextFieldValue): Boolean {
        val at = old.selection.start
        return old.selection.collapsed &&
            new.text.length == old.text.length + 1 &&
            new.selection == TextRange(at + 1) &&
            new.text.startsWith(old.text.substring(0, at)) &&
            new.text.endsWith(old.text.substring(at))
    }
}
