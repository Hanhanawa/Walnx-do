package com.hanhanawa.walnxdo.ui.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.ColorSpec.SpecVersion.SPEC_2021
import com.materialkolor.dynamiccolor.ColorSpec.SpecVersion.SPEC_2025
import com.materialkolor.dynamiccolor.ColorSpec.SpecVersion.SPEC_2026
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeCmf
import com.materialkolor.scheme.SchemeContent
import com.materialkolor.scheme.SchemeExpressive
import com.materialkolor.scheme.SchemeFidelity
import com.materialkolor.scheme.SchemeFruitSalad
import com.materialkolor.scheme.SchemeMonochrome
import com.materialkolor.scheme.SchemeNeutral
import com.materialkolor.scheme.SchemeRainbow
import com.materialkolor.scheme.SchemeTonalSpot
import com.materialkolor.scheme.SchemeVibrant

enum class PaletteStyle(
    @param:StringRes val label: Int,
    val createScheme: (Hct, Boolean, Double, ColorSpec.SpecVersion, DynamicScheme.Platform) -> DynamicScheme,
    val specs: Set<ColorSpec.SpecVersion> = setOf(SPEC_2021),
) {
    TonalSpot(R.string.palette_tonal_spot, ::SchemeTonalSpot, setOf(SPEC_2021, SPEC_2025)),
    Neutral(R.string.palette_neutral, ::SchemeNeutral, setOf(SPEC_2021, SPEC_2025)),
    Vibrant(R.string.palette_vibrant, ::SchemeVibrant, setOf(SPEC_2021, SPEC_2025)),
    Expressive(R.string.palette_expressive, ::SchemeExpressive, setOf(SPEC_2021, SPEC_2025)),
    Rainbow(R.string.palette_rainbow, ::SchemeRainbow),
    FruitSalad(R.string.palette_fruit_salad, ::SchemeFruitSalad),
    Monochrome(R.string.palette_monochrome, ::SchemeMonochrome),
    Fidelity(R.string.palette_fidelity, ::SchemeFidelity),
    Content(R.string.palette_content, ::SchemeContent),
    Cmf(R.string.palette_cmf, ::SchemeCmf, setOf(SPEC_2026)),
}

val supportedColorSpecs = ColorSpec.SpecVersion.entries.filter { spec -> PaletteStyle.entries.any { spec in it.specs } }

fun ColorSpec.SpecVersion.availablePaletteStyles(): List<PaletteStyle> = PaletteStyle.entries.filter { this in it.specs }

fun PaletteStyle.coerceCompatibleWith(spec: ColorSpec.SpecVersion): PaletteStyle = if (spec in specs) this else spec.availablePaletteStyles().first()

@Composable
fun paletteLabel(style: PaletteStyle) = stringResource(style.label)

@Composable
fun colorSpecLabel(spec: ColorSpec.SpecVersion) = stringResource(R.string.color_spec, spec.name.removePrefix("SPEC_"))
