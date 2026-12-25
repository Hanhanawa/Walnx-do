package com.hanhanawa.walnxdo.ui.screen.settings

import android.content.Context
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.state.PrefValues

internal fun Context.fontSizeLabel(value: String): String = getString(
    when (value) {
        PrefValues.FontSmall -> R.string.pref_small
        PrefValues.FontLarge -> R.string.pref_large
        PrefValues.FontExtraLarge -> R.string.pref_xlarge
        else -> R.string.pref_standard
    },
)

internal fun Context.lineHeightLabel(value: String): String = getString(
    when (value) {
        PrefValues.LineCompact -> R.string.pref_compact
        PrefValues.LineLoose -> R.string.pref_loose
        else -> R.string.pref_comfort
    },
)

internal fun Context.contentWidthLabel(value: String): String = getString(
    when (value) {
        PrefValues.WidthNarrow -> R.string.pref_width_narrow
        PrefValues.WidthFull -> R.string.pref_width_full
        else -> R.string.pref_width_adaptive
    },
)

internal fun Context.codeStyleLabel(value: String): String = getString(
    when (value) {
        PrefValues.CodeScroll -> R.string.pref_code_scroll
        PrefValues.CodeFold -> R.string.pref_code_fold
        else -> R.string.pref_code_wrap
    },
)

internal fun Context.densityLabel(value: String): String = getString(
    when (value) {
        PrefValues.DensityCompact -> R.string.pref_compact
        PrefValues.DensityLoose -> R.string.pref_loose
        else -> R.string.pref_comfort
    },
)

internal fun Context.quoteStyleLabel(value: String): String = getString(
    if (value == PrefValues.QuoteCard) R.string.pref_quote_card else R.string.pref_quote_line,
)
