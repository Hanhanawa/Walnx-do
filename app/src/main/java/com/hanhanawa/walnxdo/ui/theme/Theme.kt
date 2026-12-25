package com.hanhanawa.walnxdo.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme
import androidx.wear.compose.material3.Typography
import androidx.wear.compose.material3.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.hct.Hct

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

val themeSwatches: List<Int> = listOf(
    0xFF9FCAFF.toInt(),
    0xFFBEC2FF.toInt(),
    0xFFD6BBFF.toInt(),
    0xFFBF8D9D.toInt(),
    0xFFE6ACCC.toInt(),
    0xFFFFB3A5.toInt(),
    0xFFFFD166.toInt(),
    0xFFE9EF80.toInt(),
    0xFF9ACB78.toInt(),
    0xFF75CBBA.toInt(),
    0xFF44CBE0.toInt(),
    0xFFB5C4CD.toInt(),
)

private fun DynamicScheme.themeColors(): ColorScheme {
    val useFixedColors = specVersion == ColorSpec.SpecVersion.SPEC_2021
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
        surfaceContainerLow = Color(surfaceContainerLow),
        surfaceContainer = Color(surfaceContainer),
        surfaceContainerHigh = Color(surfaceContainerHigh),
        onSurface = Color(onSurface),
        onSurfaceVariant = Color(onSurfaceVariant),
        outline = Color(outline),
        outlineVariant = Color(outlineVariant),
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
    val style = settings.compatiblePaletteStyle
    val spec = settings.colorSpec
    val highContrast = settings.highContrast
    val colors = remember(system, settings) {
        val standard = style == PaletteStyle.TonalSpot && spec == ColorSpec.SpecVersion.SPEC_2021
        val palette = when {
            // Keep the Wear black background when using watch face colors.
            settings.dynamicColor && standard -> {
                val defaults = ColorScheme()
                system?.copy(background = defaults.background) ?: defaults
            }
            else -> {
                val seed = if (settings.dynamicColor) system?.primary?.toArgb() ?: DefaultSeedColor else settings.seedColor
                style.createScheme(
                    Hct.fromInt(seed), true, if (highContrast) 1.0 else 0.0, spec, DynamicScheme.Platform.WATCH,
                ).themeColors()
            }
        }
        if (highContrast) palette.copy(onSurfaceVariant = palette.onSurface, outlineVariant = palette.outline) else palette
    }
    MaterialTheme(
        colorScheme = colors,
        typography = remember { Typography() },
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
