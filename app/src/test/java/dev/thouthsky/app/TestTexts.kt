package dev.thouthsky.app

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import dev.thouthsky.app.platform.AndroidTexts
import dev.thouthsky.app.platform.Texts
import org.robolectric.RuntimeEnvironment

/** The app's texts in the tests' language (Portuguese, see robolectric.properties). */
fun appTexts(): Texts = AndroidTexts(RuntimeEnvironment.getApplication())

/** A string resource as the user reads it. */
fun str(@StringRes id: Int, vararg args: Any): String = RuntimeEnvironment.getApplication().getString(id, *args)

/** A plurals resource as the user reads it. */
fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String =
    RuntimeEnvironment.getApplication().resources.getQuantityString(id, count, *args)

/** A [dev.thouthsky.app.ui.Txt] as the user reads it. */
fun dev.thouthsky.app.ui.Txt.str(): String = resolve { str(it) }
