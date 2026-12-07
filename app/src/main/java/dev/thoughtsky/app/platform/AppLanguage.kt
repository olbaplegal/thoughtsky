package dev.thoughtsky.app.platform

import androidx.core.content.edit
import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/** The languages of the app (PERF-02); each name is written in its own language. */
enum class AppLanguage(val tag: String, val label: String) {
    PT_BR("pt-BR", "Português do Brasil"),
    EN("en", "English");

    companion object {
        /** The language the app shows for [locale]: English for English, otherwise Portuguese (the default texts). */
        fun of(locale: Locale): AppLanguage = if (locale.language == "en") EN else PT_BR
    }
}

/** Changes the language of the app ("Idioma" of Perfil). */
fun interface LanguageChanger {
    fun change(language: AppLanguage)
}

/** Before the activity is set. */
object NoLanguageChanger : LanguageChanger {
    override fun change(language: AppLanguage) = Unit
}

private const val PREFS = "thoughtsky_language"
private const val KEY = "language"

/**
 * Android 13+: the per-app language of the system (also in Android's settings of the app); the
 * activity is recreated by the system. Before: kept here and applied by [withAppLanguage] on recreate.
 */
class AndroidLanguageChanger(private val activity: Activity) : LanguageChanger {
    override fun change(language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(language.tag)
        } else {
            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString(KEY, language.tag) }
            activity.recreate()
        }
    }
}

/** [base] in the language chosen in Perfil, on Android 12 and older (13+ does it by itself). */
fun withAppLanguage(base: Context): Context {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
    val tag = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return base
    val config = Configuration(base.resources.configuration).apply { setLocales(LocaleList.forLanguageTags(tag)) }
    return base.createConfigurationContext(config)
}
