package dev.thoughtsky.app.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import dev.thoughtsky.app.platform.AndroidTexts
import dev.thoughtsky.app.platform.Texts
import androidx.compose.ui.res.stringResource

/**
 * A text shown to the user: a string resource (translated) or a [raw] text that is the same in every
 * language (a font's name, "H1"). Lets non-composable code (the settings search) name texts.
 */
class Txt private constructor(@StringRes val id: Int, val raw: String?) {
    /** The text, with [get] reading string resources (`resources::getString`). */
    fun resolve(get: (Int) -> String): String = raw ?: get(id)

    override fun equals(other: Any?) = other is Txt && other.id == id && other.raw == raw

    override fun hashCode() = 31 * id + raw.hashCode()

    override fun toString() = raw ?: "Txt(#$id)"

    companion object {
        fun res(@StringRes id: Int) = Txt(id, null)
        fun raw(text: String) = Txt(0, text)
    }
}

/** The text in the app's language. */
@Composable
fun Txt.text(): String = raw ?: stringResource(id)

/** The app's [Texts] for code that runs outside composition (snackbars, callbacks), in the language in use. */
@Composable
fun rememberTexts(): Texts {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration) { AndroidTexts(context) }
}
