package dev.thouthsky.app.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * A text shown to the user: a string resource (translated) or a [raw] text that is the same in every
 * language (a font's name, "H1"). Lets non-composable code (the settings search) name texts.
 */
class Txt private constructor(@StringRes val id: Int, val raw: String?) {
    /** The text, with [get] reading string resources (`resources::getString`). */
    fun resolve(get: (Int) -> String): String = raw ?: get(id)

    companion object {
        fun res(@StringRes id: Int) = Txt(id, null)
        fun raw(text: String) = Txt(0, text)
    }
}

/** The text in the app's language. */
@Composable
fun Txt.text(): String = raw ?: stringResource(id)
