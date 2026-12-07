package com.miftahulqiraat.app.utils

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object LanguageManager {

    const val ENGLISH = "en"
    const val URDU = "ur"

    /** The language the app is showing right now. */
    fun current(): String {
        val locales = AppCompatDelegate.getApplicationLocales()
        val language =
            if (!locales.isEmpty()) locales.get(0)?.language else Locale.getDefault().language
        return if (language == URDU) URDU else ENGLISH
    }

    /** Switches the app language. Android restarts the screen and flips to right-to-left for Urdu. */
    fun apply(languageTag: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
    }
}