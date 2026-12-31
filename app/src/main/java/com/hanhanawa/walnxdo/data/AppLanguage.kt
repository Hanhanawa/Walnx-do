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

internal val appLanguages = mapOf(
    "en" to Locale.ENGLISH,
    "zh_CN" to Locale.SIMPLIFIED_CHINESE,
    "zh_TW" to Locale.TRADITIONAL_CHINESE,
)

internal fun supportedLanguage(preferred: Locale): String? {
    val matches = appLanguages.filterValues { LocaleListCompat.matchesLanguageAndScript(it, preferred) }
    return matches.entries.firstOrNull { it.value == preferred }?.key
        ?: matches.entries.firstOrNull { it.value.country == preferred.country }?.key
        ?: matches.entries.firstOrNull { it.value.country.isEmpty() }?.key
        ?: matches.keys.firstOrNull()
}

internal fun Context.appLanguageTag(): String {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return startupPreferences.getString(LanguageKey, null)?.takeIf { it in appLanguages } ?: SystemLanguage
    }
    val locales = getSystemService(LocaleManager::class.java).applicationLocales
    if (locales.isEmpty) return SystemLanguage
    return supportedLanguage(locales[0]) ?: SystemLanguage
}

internal fun Context.withAppLanguage(tag: String): Context {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU || tag == SystemLanguage) return this
    return ContextThemeWrapper(this, theme).apply {
        applyOverrideConfiguration(Configuration().apply { setLocale(appLanguages.getValue(tag)) })
    }
}

internal fun Context.applyAppLanguage(tag: String) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        startupPreferences.edit { putString(LanguageKey, tag) }
        return
    }
    getSystemService(LocaleManager::class.java).applicationLocales =
        appLanguages[tag]?.let { LocaleList(it) } ?: LocaleList.getEmptyLocaleList()
}
