package com.hanhanawa.walnxdo.ui.theme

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
    val label: String,
    val createScheme: (Hct, Boolean, Double, ColorSpec.SpecVersion, DynamicScheme.Platform) -> DynamicScheme,
    val specs: Set<ColorSpec.SpecVersion> = setOf(SPEC_2021),
) {
    TonalSpot("Tonal Spot", ::SchemeTonalSpot, setOf(SPEC_2021, SPEC_2025)),
    Neutral("Neutral", ::SchemeNeutral, setOf(SPEC_2021, SPEC_2025)),
    Vibrant("Vibrant", ::SchemeVibrant, setOf(SPEC_2021, SPEC_2025)),
    Expressive("Expressive", ::SchemeExpressive, setOf(SPEC_2021, SPEC_2025)),
    Rainbow("Rainbow", ::SchemeRainbow),
    FruitSalad("Fruit Salad", ::SchemeFruitSalad),
    Monochrome("Monochrome", ::SchemeMonochrome),
    Fidelity("Fidelity", ::SchemeFidelity),
    Content("Content", ::SchemeContent),
    Cmf("CMF", ::SchemeCmf, setOf(SPEC_2026)),
}

val supportedColorSpecs: List<ColorSpec.SpecVersion> =
    ColorSpec.SpecVersion.entries.filter { spec -> PaletteStyle.entries.any { spec in it.specs } }

fun ColorSpec.SpecVersion.availablePaletteStyles(): List<PaletteStyle> = PaletteStyle.entries.filter { this in it.specs }

fun PaletteStyle.coerceCompatibleWith(spec: ColorSpec.SpecVersion): PaletteStyle =
    if (spec in specs) this else spec.availablePaletteStyles().first()

fun paletteLabel(style: PaletteStyle): String = style.label

fun colorSpecLabel(spec: ColorSpec.SpecVersion): String = "Spec ${spec.name.removePrefix("SPEC_")}"
