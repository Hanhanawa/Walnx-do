package com.hanhanawa.walnxdo.ui.screen.settings

import android.graphics.Color as AndroidColor
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScrollProgress
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconToggleButton
import androidx.wear.compose.material3.IconToggleButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.TransformedContainerPainterScope
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.SliderCard
import com.hanhanawa.walnxdo.ui.component.currentViewportSize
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
import com.hanhanawa.walnxdo.ui.theme.themeSeedColor
import com.materialkolor.dynamiccolor.ColorSpec
import kotlin.math.roundToInt

// Color page and transitions adapted from BakaSU Wear DisplayPages.kt (Hanhan_awa, 2026/10/1).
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
    val resources = LocalResources.current
    val swatches = remember(resources) {
        resources.obtainTypedArray(R.array.wear_theme_swatches).run {
            try {
                List(length()) { getColor(it, 0) }
            } finally {
                recycle()
            }
        }
    }
    val round = LocalConfiguration.current.isScreenRound
    val manualColorExpansion = colorExpansion(settings.dynamicColor)
    val hex = themeSeedColor(settings).toHex()
    Box(Modifier.fillMaxSize()) {
        val columns = if (currentViewportSize().width >= 225.dp) 4 else 3
        ScreenList(pageTitle = stringResource(R.string.theme_settings_title), onBack = onBack, itemSpacing = 0.dp) { spec ->
            item {
                ColorPageItem(spec) { itemSpec ->
                    SettingsSwitchWidget(
                        itemSpec,
                        stringResource(R.string.theme_dynamic_color),
                        settings.dynamicColor,
                        { onSettingsChanged(settings.copy(dynamicColor = it)) },
                        icon = Icons.Rounded.Palette,
                        secondaryLabel = stringResource(R.string.theme_dynamic_color_desc),
                    )
                }
            }
            lazySegmentedColumn(listOf("Palette", "ColorSpec"), { it }) { selection ->
                val isPalette = selection == "Palette"
                ColorPageItem(spec) { itemSpec ->
                    SettingsJumpPageWidget(
                        itemSpec,
                        stringResource(if (isPalette) R.string.theme_palette_style else R.string.theme_color_spec),
                        onClick = if (isPalette) onOpenPalette else onOpenColorSpec,
                        icon = Icons.Rounded.Palette,
                        description = if (isPalette) paletteLabel(settings.compatiblePaletteStyle) else colorSpecLabel(settings.colorSpec),
                    )
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    ColorPageItem(spec) { itemSpec ->
                        SettingsSwitchWidget(
                            itemSpec,
                            stringResource(R.string.theme_high_contrast),
                            settings.highContrast,
                            { onSettingsChanged(settings.copy(highContrast = it)) },
                            icon = Icons.Rounded.Contrast,
                            secondaryLabel = stringResource(R.string.theme_high_contrast_desc),
                        )
                    }
                }
            }
            if (manualColorExpansion > 0f) {
                item(key = "manual-color-header") {
                    ColorPageItem(spec, manualColorExpansion) { itemSpec ->
                        SectionHeader(itemSpec, stringResource(R.string.theme_select_seed))
                    }
                }
                swatches.chunked(columns).forEachIndexed { index, row ->
                    item(key = "swatches-$index") {
                        ColorPageItem(spec, manualColorExpansion) { itemSpec ->
                            ScaledItem(
                                transformationSpec = itemSpec,
                                content = {
                                    Row(Modifier.fillMaxWidth()) {
                                        row.forEach { value ->
                                            Box(Modifier.weight(1f).heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                                                ColorSwatch(Color(value), !settings.dynamicColor && settings.seedColor == value) {
                                                    onSettingsChanged(settings.copy(dynamicColor = false, seedColor = value))
                                                }
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
                item(key = "custom-color-header") {
                    ColorPageItem(spec, manualColorExpansion) { itemSpec ->
                        SectionHeader(itemSpec, stringResource(R.string.theme_custom_color))
                    }
                }
                item(key = "custom-color") {
                    ColorPageItem(spec, manualColorExpansion) { itemSpec ->
                        HexColorButton(itemSpec, hex, onOpenCustomColor)
                    }
                }
            }
            if (!round) item(key = "color-footer-gap") { Spacer(Modifier.height(4.dp)) }
        }
    }
}

@Composable
private fun colorExpansion(useDynamicColor: Boolean, reduceMotion: Boolean = LocalReduceMotion.current): Float {
    val expansion by animateFloatAsState(
        targetValue = if (useDynamicColor) 0f else 1f,
        animationSpec = if (reduceMotion) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
    )
    return expansion
}

@Composable
private fun TransformingLazyColumnItemScope.ColorPageItem(
    spec: TransformationSpec,
    expansion: Float = 1f,
    content: @Composable (TransformationSpec) -> Unit,
) {
    val spacing = with(LocalDensity.current) { 4.dp.roundToPx() }
    val reduceMotion = LocalReduceMotion.current
    val transformation = remember(spec, spacing) { ColorItemTransformation(spec, spacing) }
    fun GraphicsLayerScope.hiddenHeight(): Float {
        if (reduceMotion) return 0f
        return size.height - transformation.revealedHeight(size.height.roundToInt(), scrollProgress, expansion)
    }

    Layout(
        content = { content(transformation) },
        modifier = Modifier.transformedHeight { height, scrollProgress ->
            transformation.revealedHeight(height, scrollProgress, expansion)
        }.minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding).graphicsLayer {
            // Move the clip's bottom edge to the list's revealed height without remeasuring the item.
            clip = !reduceMotion
            translationY = -hiddenHeight()
        }.graphicsLayer {
            translationY = hiddenHeight()
            transformOrigin = TransformOrigin(0.5f, 0f)
            scaleY = expansion
            alpha = expansion
            clip = !reduceMotion
        },
    ) { measurables, constraints ->
        val placeable = measurables.single().measure(constraints)
        transformation.contentHeight = placeable.height
        layout(placeable.width, placeable.height + spacing) {
            placeable.placeRelative(0, spacing)
        }
    }
}

private class ColorItemTransformation(private val spec: TransformationSpec, private val spacing: Int) : TransformationSpec by spec {
    var contentHeight = 0

    fun contentProgress(progress: TransformingLazyColumnItemScrollProgress): TransformingLazyColumnItemScrollProgress {
        if (progress.isUnspecified) return progress
        val spacingFraction = (progress.bottomOffsetFraction - progress.topOffsetFraction) * spacing / (contentHeight + spacing)
        return TransformingLazyColumnItemScrollProgress(progress.topOffsetFraction + spacingFraction, progress.bottomOffsetFraction)
    }

    fun revealedHeight(height: Int, progress: TransformingLazyColumnItemScrollProgress, expansion: Float): Int {
        val content = getTransformedHeight(height - spacing, progress)
        return (content * expansion).roundToInt() + (spacing * expansion).roundToInt()
    }

    override fun getTransformedHeight(measuredHeight: Int, scrollProgress: TransformingLazyColumnItemScrollProgress): Int =
        spec.getTransformedHeight(measuredHeight, contentProgress(scrollProgress))

    override fun GraphicsLayerScope.applyContainerTransformation(scrollProgress: TransformingLazyColumnItemScrollProgress) {
        with(spec) { applyContainerTransformation(contentProgress(scrollProgress)) }
    }

    override fun GraphicsLayerScope.applyContentTransformation(scrollProgress: TransformingLazyColumnItemScrollProgress) {
        with(spec) { applyContentTransformation(contentProgress(scrollProgress)) }
    }

    override fun TransformedContainerPainterScope.createTransformedContainerPainter(
        painter: Painter,
        shape: Shape,
        border: BorderStroke?,
    ): Painter {
        val originalScope = this
        val contentScope = object : TransformedContainerPainterScope by originalScope {
            override val DrawScope.scrollProgress: TransformingLazyColumnItemScrollProgress
                get() = contentProgress(with(originalScope) { scrollProgress })
        }
        return with(spec) { with(contentScope) { createTransformedContainerPainter(painter, shape, border) } }
    }
}

@Composable
private fun ColorSwatch(color: Color, selected: Boolean, onSelect: () -> Unit) {
    val contentColor = if (color.luminance() > 0.5f) Color.Black else Color.White
    IconToggleButton(
        checked = selected,
        onCheckedChange = { onSelect() },
        modifier = Modifier.fillMaxWidth(0.9f).heightIn(min = 48.dp),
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
private fun TransformingLazyColumnItemScope.HexColorButton(spec: TransformationSpec, hex: String, onClick: () -> Unit) {
    SettingsJumpPageWidget(
        spec = spec,
        title = hex,
        onClick = onClick,
        description = stringResource(R.string.theme_hex_color),
        iconContent = {
            Box(Modifier.size(ButtonDefaults.IconSize).background(Color(hex.toColorInt()), CircleShape))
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
    val context = LocalContext.current
    val initialColor = themeSeedColor(settings)
    var hsv by rememberSaveable(initialColor) { mutableStateOf(initialColor.toColorHsv()) }
    val (hue, saturation, brightness) = hsv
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
            onSettingsChanged(settings.copy(dynamicColor = false, seedColor = color))
            Toast.makeText(context, R.string.theme_color_applied, Toast.LENGTH_SHORT).show()
            onBack()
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
                    if (input.matches(hexPattern)) hsv = ("#" + input.removePrefix("#")).toColorInt().toColorHsv()
                },
                iconContent = {
                    Box(
                        Modifier
                            .size(ButtonDefaults.IconSize)
                            .background(Color(color), CircleShape),
                    )
                },
                isError = !valid,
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
