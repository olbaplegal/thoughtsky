package dev.thouthsky.app.platform

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

/** The app's texts outside the screens (messages of view models and data actions), in the language in use. */
interface Texts {
    fun get(@StringRes id: Int, vararg args: Any): String
    fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String
}

/** [Texts] from the app's resources, read at each call so a change of language shows at once. */
class AndroidTexts(private val context: Context) : Texts {
    override fun get(id: Int, vararg args: Any): String = context.resources.getString(id, *args)
    override fun plural(id: Int, count: Int, vararg args: Any): String = context.resources.getQuantityString(id, count, *args)
}
