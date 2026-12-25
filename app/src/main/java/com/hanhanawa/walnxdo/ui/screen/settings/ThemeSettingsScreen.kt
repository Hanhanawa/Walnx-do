package com.hanhanawa.walnxdo.ui.screen.settings

import androidx.core.graphics.toColorInt
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconToggleButton
import androidx.wear.compose.material3.IconToggleButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.SliderCard
import com.hanhanawa.walnxdo.ui.component.screenContentWidth
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsTextFieldWidget
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.theme.PaletteStyle
import com.hanhanawa.walnxdo.ui.theme.ThemeSettings
import com.hanhanawa.walnxdo.ui.theme.availablePaletteStyles
import com.hanhanawa.walnxdo.ui.theme.coerceCompatibleWith
import com.hanhanawa.walnxdo.ui.theme.colorSpecLabel
import com.hanhanawa.walnxdo.ui.theme.paletteLabel
import com.hanhanawa.walnxdo.ui.theme.supportedColorSpecs
import com.hanhanawa.walnxdo.ui.theme.themeSwatches
import com.materialkolor.dynamiccolor.ColorSpec
import kotlin.math.roundToInt

private fun Int.toHex(): String = "#%06X".format(this and 0xFFFFFF)

private fun Int.toColorHsv(): FloatArray = FloatArray(3).also { AndroidColor.colorToHSV(this, it) }

@Composable
fun ThemeSettingsScreen(
    settings: ThemeSettings,
    onSettingsChanged: (ThemeSettings) -> Unit,
    onOpenPalette: () -> Unit,
    onOpenColorSpec: () -> Unit,
    onOpenCustomColor: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val swatches = themeSwatches
    val columns = (screenContentWidth() / 48.dp).toInt().coerceIn(1, 3)
    val style = settings.compatiblePaletteStyle
    val hex = settings.seedColor.toHex()
    ScreenList(pageTitle = stringResource(R.string.theme_settings_title), onBack = onBack) { spec ->
        item {
            SettingsSwitchWidget(
                transformationSpec = spec,
                label = stringResource(R.string.theme_dynamic_color),
                checked = settings.dynamicColor,
                onCheckedChange = { enabled ->
                    onSettingsChanged(settings.copy(dynamicColor = enabled))
                },
                icon = Icons.Rounded.Palette,
            )
        }
        lazySegmentedColumn(listOf("Palette", "ColorSpec"), { it }) { selection ->
            if (selection == "Palette") {
                SettingsJumpPageWidget(
                    spec,
                    stringResource(R.string.theme_palette_style),
                    onClick = onOpenPalette,
                    icon = Icons.Rounded.Palette,
                    description = paletteLabel(style),
                )
            } else {
                SettingsJumpPageWidget(
                    spec,
                    stringResource(R.string.theme_color_spec),
                    onClick = onOpenColorSpec,
                    icon = Icons.Rounded.Tune,
                    description = colorSpecLabel(settings.colorSpec),
                )
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            item {
                SettingsSwitchWidget(
                    transformationSpec = spec,
                    label = stringResource(R.string.theme_high_contrast),
                    secondaryLabel = stringResource(R.string.theme_high_contrast_desc),
                    checked = settings.highContrast,
                    onCheckedChange = { enabled ->
                        onSettingsChanged(settings.copy(highContrast = enabled))
                    },
                    icon = Icons.Rounded.Contrast,
                )
            }
        }
        if (!settings.dynamicColor) {
            item(key = "manual-color-header") {
                SectionHeader(spec, stringResource(R.string.theme_select_seed))
            }
            swatches.chunked(columns).forEachIndexed { index, row ->
                item(key = "swatches-$index") {
                    ScaledItem(transformationSpec = spec) {
                        Row(Modifier.fillMaxWidth()) {
                            row.forEach { value ->
                                Box(
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ColorSwatch(
                                        color = Color(value),
                                        selected = !settings.dynamicColor && settings.seedColor == value,
                                    ) {
                                        onSettingsChanged(
                                            settings.copy(dynamicColor = false, seedColor = value),
                                        )
                                    }
                                }
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            item(key = "custom-color-header") {
                SectionHeader(spec, stringResource(R.string.theme_custom_color))
            }
            item(key = "custom-color") {
                HexColorButton(spec, hex, onOpenCustomColor)
            }
        }
    }
}

@Composable
private fun ColorSwatch(color: Color, selected: Boolean, onSelect: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val luminance = color.luminance()
    fun contrast(candidate: Color): Float {
        val other = candidate.luminance()
        return (maxOf(luminance, other) + 0.05f) / (minOf(luminance, other) + 0.05f)
    }
    val contentColor = if (contrast(scheme.background) > contrast(scheme.onBackground)) {
        scheme.background
    } else scheme.onBackground
    IconToggleButton(
        checked = selected,
        onCheckedChange = { onSelect() },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = IconToggleButtonDefaults.colors(
            checkedContainerColor = color,
            checkedContentColor = contentColor,
            uncheckedContainerColor = color,
            uncheckedContentColor = contentColor,
        ),
        shapes = IconToggleButtonDefaults.variantAnimatedShapes(),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface) else null,
    ) {
        Icon(
            Icons.Rounded.Check,
            contentDescription = stringResource(R.string.theme_color_swatch_desc, color.toArgb().toHex()),
            tint = if (selected) contentColor else Color.Transparent,
        )
    }
}

@Composable
private fun androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope.HexColorButton(
    spec: androidx.wear.compose.material3.lazy.TransformationSpec,
    hex: String,
    onClick: () -> Unit,
) {
    SettingsJumpPageWidget(
        spec = spec,
        title = hex,
        onClick = onClick,
        description = stringResource(R.string.theme_hex_color),
        iconContent = {
            Box(
                Modifier
                    .size(ButtonDefaults.IconSize)
                    .background(Color(hex.toColorInt()), CircleShape),
            )
        },
    )
}

@Composable
fun ThemePaletteScreen(
    settings: ThemeSettings,
    onSettingsChanged: (ThemeSettings) -> Unit,
    onBack: () -> Unit,
) {
    ChoicePage(
        title = stringResource(R.string.theme_palette_style),
        choices = settings.colorSpec.availablePaletteStyles().map { it.name to paletteLabel(it) },
        selected = settings.compatiblePaletteStyle.name,
        onBack = onBack,
    ) { name ->
        onSettingsChanged(settings.copy(paletteStyle = PaletteStyle.valueOf(name)))
    }
}

@Composable
fun ThemeColorSpecScreen(
    settings: ThemeSettings,
    onSettingsChanged: (ThemeSettings) -> Unit,
    onBack: () -> Unit,
) {
    ChoicePage(
        title = stringResource(R.string.theme_color_spec),
        choices = supportedColorSpecs.map { it.name to colorSpecLabel(it) },
        selected = settings.colorSpec.name,
        onBack = onBack,
    ) { name ->
        val colorSpec = ColorSpec.SpecVersion.valueOf(name)
        val paletteStyle = settings.paletteStyle.coerceCompatibleWith(colorSpec)
        onSettingsChanged(settings.copy(colorSpec = colorSpec, paletteStyle = paletteStyle))
    }
}

@Composable
fun ThemeCustomColorScreen(
    settings: ThemeSettings,
    onSettingsChanged: (ThemeSettings) -> Unit,
    onBack: () -> Unit,
) {
    val initialColor = settings.seedColor
    var hsv by rememberSaveable(initialColor) {
        mutableStateOf(initialColor.toColorHsv().let { floatArrayOf(it[0], it[1], it[2]) })
    }
    val hue = hsv[0]
    val saturation = hsv[1]
    val brightness = hsv[2]
    val color = AndroidColor.HSVToColor(hsv)
    var hex by rememberSaveable(initialColor) { mutableStateOf(color.toHex()) }
    val hexPattern = remember { Regex("#?[0-9a-fA-F]{6}") }
    val valid = hex.trim().matches(hexPattern)
    fun updateSlider(value: FloatArray) {
        hex = AndroidColor.HSVToColor(value).toHex()
        hsv = value
    }
    ScreenList(
        pageTitle = stringResource(R.string.theme_custom_color),
        onBack = onBack,
        onConfirm = {
            if (valid) {
                val input = hex.trim()
                val normalized = if (input.startsWith("#")) input else "#$input"
                val parsed = try {
                    normalized.toColorInt()
                } catch (_: IllegalArgumentException) {
                    color
                }
                onSettingsChanged(settings.copy(dynamicColor = false, seedColor = parsed))
            }
        },
        confirmLabel = stringResource(R.string.theme_confirm),
        confirmEnabled = valid,
    ) { spec ->
        item {
            SettingsTextFieldWidget(
                spec,
                title = stringResource(R.string.theme_hex_color),
                value = hex,
                onValueChange = { value ->
                    hex = value
                    val input = value.trim()
                    if (input.matches(hexPattern)) {
                        val normalized = if (input.startsWith("#")) input else "#$input"
                        hsv = normalized.toColorInt().toColorHsv()
                    }
                },
                iconContent = {
                    Box(
                        Modifier
                            .size(ButtonDefaults.IconSize)
                            .background(Color(color), CircleShape),
                    )
                },
                errorHint = if (valid) null else stringResource(R.string.settings_invalid_color),
            )
        }
        item {
            SliderCard(
                spec,
                Icons.Rounded.Palette,
                stringResource(R.string.theme_hue),
                "${hue.roundToInt()}°",
                hue,
                { updateSlider(floatArrayOf(it, saturation, brightness)) },
                0f..360f,
                359,
            )
        }
        item {
            SliderCard(
                spec,
                Icons.Rounded.Opacity,
                stringResource(R.string.theme_saturation),
                "${(saturation * 100).roundToInt()}%",
                saturation,
                { updateSlider(floatArrayOf(hue, it, brightness)) },
                0f..1f,
                99,
            )
        }
        item {
            SliderCard(
                spec,
                Icons.Rounded.LightMode,
                stringResource(R.string.theme_brightness),
                "${(brightness * 100).roundToInt()}%",
                brightness,
                { updateSlider(floatArrayOf(hue, saturation, it)) },
                0f..1f,
                99,
            )
        }
    }
}