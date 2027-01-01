package com.hanhanawa.walnxdo.ui.theme

import android.content.Context
import android.os.Build
import android.util.TypedValue
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.TextStyle
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme
import androidx.wear.compose.material3.Typography
import androidx.wear.compose.material3.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.dynamiccolor.Variant
import com.materialkolor.hct.Hct
import com.materialkolor.palettes.TonalPalette

data class ThemeSettings(
    val dynamicColor: Boolean = true,
    val highContrast: Boolean = false,
    val seedColor: Int = DefaultSeedColor,
    val paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
    val colorSpec: ColorSpec.SpecVersion = ColorSpec.SpecVersion.SPEC_2021,
) {
    val compatiblePaletteStyle: PaletteStyle
        get() = paletteStyle.coerceCompatibleWith(colorSpec)
}

val DefaultSeedColor: Int = 0xFF9FCAFF.toInt()

// Adapted from BakaSU Wear Theme.kt (Hanhan_awa, 2026/10/1).
internal fun Context.themePrimaryColor(): Int {
    val value = TypedValue()
    if (!theme.resolveAttribute(android.R.attr.colorPrimary, value, true)) return DefaultSeedColor
    return when {
        value.type in TypedValue.TYPE_FIRST_COLOR_INT..TypedValue.TYPE_LAST_COLOR_INT -> value.data
        value.resourceId != 0 -> try {
            getColor(value.resourceId)
        } catch (_: android.content.res.Resources.NotFoundException) {
            DefaultSeedColor
        }
        else -> DefaultSeedColor
    }
}

@Composable
internal fun themeSeedColor(settings: ThemeSettings): Int = when {
    !settings.dynamicColor -> settings.seedColor
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> colorResource(android.R.color.system_accent1_500).toArgb()
    else -> LocalContext.current.themePrimaryColor()
}

private fun DynamicScheme.themeColors(): ColorScheme {
    val useFixedColors = specVersion == ColorSpec.SpecVersion.SPEC_2021
    val surface = Hct.fromInt(surfaceContainer)
    val seedChroma = (sourceColorHct.chroma / 3).coerceAtMost(24.0)
    val surfaces = TonalPalette.fromHueAndChroma(
        surface.hue,
        if (variant == Variant.MONOCHROME) surface.chroma else maxOf(surface.chroma, seedChroma),
    )
    return ColorScheme(
        primary = Color(if (useFixedColors) primaryFixed else primary),
        primaryDim = Color(primaryDim ?: primaryFixedDim),
        primaryContainer = Color(primaryContainer),
        onPrimary = Color(if (useFixedColors) onPrimaryFixed else onPrimary),
        onPrimaryContainer = Color(onPrimaryContainer),
        secondary = Color(if (useFixedColors) secondaryFixed else secondary),
        secondaryDim = Color(secondaryDim ?: secondaryFixedDim),
        secondaryContainer = Color(secondaryContainer),
        onSecondary = Color(if (useFixedColors) onSecondaryFixed else onSecondary),
        onSecondaryContainer = Color(onSecondaryContainer),
        tertiary = Color(if (useFixedColors) tertiaryFixed else tertiary),
        tertiaryDim = Color(tertiaryDim ?: tertiaryFixedDim),
        tertiaryContainer = Color(tertiaryContainer),
        onTertiary = Color(if (useFixedColors) onTertiaryFixed else onTertiary),
        onTertiaryContainer = Color(onTertiaryContainer),
        surfaceContainerLow = Color(surfaces.tone(15)),
        surfaceContainer = Color(surfaces.tone(20)),
        surfaceContainerHigh = Color(surfaces.tone(30)),
        onSurface = Color(onSurface),
        onSurfaceVariant = Color(onSurfaceVariant),
        outline = Color(outline),
        outlineVariant = Color(outlineVariant),
        background = Color.Black,
        onBackground = Color(onBackground),
        error = Color(error),
        errorDim = Color(errorDim ?: Hct.fromInt(errorContainer).withTone(68.0).toInt()),
        errorContainer = Color(errorContainer),
        onError = Color(onError),
        onErrorContainer = Color(onErrorContainer),
    )
}

@Composable
fun WalnxDoTheme(
    settings: ThemeSettings,
    content: @Composable () -> Unit,
) {
    val system = if (settings.dynamicColor) dynamicColorScheme(LocalContext.current) else null
    val seed = themeSeedColor(settings)
    val style = settings.compatiblePaletteStyle
    val spec = settings.colorSpec
    val highContrast = settings.highContrast
    val colors = remember(system, settings.dynamicColor, seed, style, spec, highContrast) {
        val standard = style == PaletteStyle.TonalSpot && spec == ColorSpec.SpecVersion.SPEC_2021
        val palette = when {
            settings.dynamicColor && standard && system != null -> system.copy(background = Color.Black)
            else -> style.createScheme(
                Hct.fromInt(seed),
                true,
                if (highContrast) 1.0 else 0.0,
                spec,
                DynamicScheme.Platform.WATCH,
            ).themeColors()
        }
        if (highContrast) palette.copy(onSurfaceVariant = palette.onSurface, outlineVariant = palette.outline) else palette
    }
    MaterialTheme(
        colorScheme = colors,
        typography = managerTypography(highContrast),
        motionScheme = MotionScheme.expressive(),
    ) {
        // Foundation 1.13.1 can detach an overscroll delegate twice when recycling rows.
        CompositionLocalProvider(LocalOverscrollFactory provides null, content = content)
    }
}

@Composable
private fun managerTypography(highContrast: Boolean): Typography {
    val original = MaterialTheme.typography
    if (!highContrast) return original
    fun TextStyle.withContrast() = copy(shadow = Shadow(Color.Black.copy(alpha = 0.7f), Offset(1.5f, 1.5f), 0f))
    return original.copy(
        displayLarge = original.displayLarge.withContrast(),
        displayMedium = original.displayMedium.withContrast(),
        displaySmall = original.displaySmall.withContrast(),
        titleLarge = original.titleLarge.withContrast(),
        titleMedium = original.titleMedium.withContrast(),
        titleSmall = original.titleSmall.withContrast(),
        labelLarge = original.labelLarge.withContrast(),
        labelMedium = original.labelMedium.withContrast(),
        labelSmall = original.labelSmall.withContrast(),
        bodyLarge = original.bodyLarge.withContrast(),
        bodyMedium = original.bodyMedium.withContrast(),
        bodySmall = original.bodySmall.withContrast(),
        bodyExtraSmall = original.bodyExtraSmall.withContrast(),
        numeralExtraLarge = original.numeralExtraLarge.withContrast(),
        numeralLarge = original.numeralLarge.withContrast(),
        numeralMedium = original.numeralMedium.withContrast(),
        numeralSmall = original.numeralSmall.withContrast(),
        numeralExtraSmall = original.numeralExtraSmall.withContrast(),
    )
}
