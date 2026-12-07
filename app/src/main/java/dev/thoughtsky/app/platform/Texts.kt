package dev.thoughtsky.app.platform

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

/** The app's texts outside the screens (messages of view models and data actions), in the language in use. */
interface Texts {
    fun get(@StringRes id: Int, vararg args: Any): String
    fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String

    /**
     * [id] for [n] things, with [n] in it: its "one" text only for 1. (Android's own rule for Portuguese
     * also takes 0 as "one": "0 nota".)
     */
    fun count(@PluralsRes id: Int, n: Int): String = plural(id, if (n == 1) 1 else 2, n)
}

/** [Texts] from the app's resources, read at each call so a change of language shows at once. */
class AndroidTexts(private val context: Context) : Texts {
    override fun get(id: Int, vararg args: Any): String = context.resources.getString(id, *args)
    override fun plural(id: Int, count: Int, vararg args: Any): String = context.resources.getQuantityString(id, count, *args)
}
