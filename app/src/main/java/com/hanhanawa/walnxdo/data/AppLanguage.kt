package com.hanhanawa.walnxdo.data

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import android.view.ContextThemeWrapper
import androidx.core.content.edit
import androidx.core.os.LocaleListCompat
import java.util.Locale

internal const val SystemLanguage = "system"
private const val LanguageKey = "language"

internal val Context.startupPreferences
    get() = getSharedPreferences("walnxdo_startup", Context.MODE_PRIVATE)

internal fun Context.appLanguageTag(): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return startupPreferences.getString(LanguageKey, SystemLanguage)!!
    }
    val locales = getSystemService(LocaleManager::class.java).applicationLocales
    if (locales.isEmpty) return SystemLanguage
    val locale = locales[0]
    if (locale.language == "en") return "en"
    if (LocaleListCompat.matchesLanguageAndScript(Locale.TRADITIONAL_CHINESE, locale)) return "zh_TW"
    if (LocaleListCompat.matchesLanguageAndScript(Locale.SIMPLIFIED_CHINESE, locale)) return "zh_CN"
    return SystemLanguage
}

internal fun Context.withAppLanguage(tag: String): Context {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU || tag == SystemLanguage) return this
    val locale = Locale.forLanguageTag(tag.replace('_', '-'))
    return ContextThemeWrapper(this, theme).apply {
        applyOverrideConfiguration(Configuration().apply { setLocale(locale) })
    }
}

internal fun Context.applyAppLanguage(tag: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val tags = tag.takeUnless { it == SystemLanguage }.orEmpty().replace('_', '-')
        getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(tags)
        return
    }
    startupPreferences.edit { putString(LanguageKey, tag) }
}
