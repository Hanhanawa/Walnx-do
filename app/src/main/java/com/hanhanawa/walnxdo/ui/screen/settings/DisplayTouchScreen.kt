package com.hanhanawa.walnxdo.ui.screen.settings

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BackHand
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Square
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.ButtonDefaults
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.SliderCard
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import java.util.Locale
import kotlin.math.roundToInt

private enum class DisplayChoice {
    TimeDisplay,
    ScreenShape,
}

private enum class AnimationSpeed(
    val multiplier: Float,
    @StringRes val labelRes: Int,
    @StringRes val shortLabelRes: Int,
) {
    Off(0f, R.string.anim_off, R.string.anim_off),
    Half(0.5f, R.string.anim_half, R.string.anim_half),
    ThreeQuarters(0.75f, R.string.anim_three_quarters, R.string.anim_three_quarters),
    Normal(1f, R.string.anim_follow_system, R.string.anim_1x),
    OneAndQuarter(1.25f, R.string.anim_one_and_quarter, R.string.anim_one_and_quarter),
    OneAndHalf(1.5f, R.string.anim_one_and_half, R.string.anim_one_and_half),
    Double(2f, R.string.anim_double, R.string.anim_double),
}

@Composable
private fun timeDisplayLabel(mode: String): String = stringResource(
    when (mode) {
        "title" -> R.string.time_display_title
        "hidden" -> R.string.time_display_hidden
        else -> R.string.time_display_time
    },
)

@Composable
private fun screenShapeLabel(shape: String): String = stringResource(
    when (shape) {
        "round" -> R.string.screen_shape_round
        "square" -> R.string.screen_shape_square
        else -> R.string.screen_shape_auto
    },
)

private fun screenShapeIcon(shape: String): ImageVector = when (shape) {
    "round" -> Icons.Rounded.Circle
    "square" -> Icons.Rounded.Square
    else -> Icons.Rounded.AutoAwesome
}

@Composable
fun DisplayTouchScreen(onBack: (() -> Unit)? = null) = SubNavigation { page, open, back ->
    val context = rememberAppContext()
    when (page) {
        DisplayChoice.TimeDisplay.name -> ChoicePage(
            title = context.getString(R.string.time_component_title),
            choices = listOf(
                "time" to timeDisplayLabel("time"),
                "title" to timeDisplayLabel("title"),
                "hidden" to timeDisplayLabel("hidden"),
            ),
            selected = AppPreferences.timeDisplay,
            onBack = back,
        ) { AppPreferences.timeDisplay = it; back() }

        DisplayChoice.ScreenShape.name -> ChoicePage(
            title = context.getString(R.string.screen_shape),
            choices = listOf(
                "auto" to screenShapeLabel("auto"),
                "round" to screenShapeLabel("round"),
                "square" to screenShapeLabel("square"),
            ),
            selected = AppPreferences.screenShape,
            onBack = back,
            icon = { screenShapeIcon(it) },
        ) { AppPreferences.screenShape = it; back() }
        else -> ScreenList(pageTitle = context.getString(R.string.display_touch_title), onBack = onBack) { spec ->
            item {
                SettingsJumpPageWidget(
                    spec, context.getString(R.string.time_component_title),
                    onClick = { open(DisplayChoice.TimeDisplay.name) },
                    icon = Icons.Rounded.Schedule,
                    description = timeDisplayLabel(AppPreferences.timeDisplay),
                )
            }
            item {
                SettingsSwitchWidget(
                    transformationSpec = spec,
                    label = context.getString(R.string.immersive_time),
                    checked = AppPreferences.immersiveTime,
                    onCheckedChange = { AppPreferences.immersiveTime = it },
                    enabled = AppPreferences.timeDisplay != "hidden",
                    icon = Icons.Rounded.Schedule,
                    secondaryLabel = context.getString(R.string.immersive_time_desc),
                )
            }
            item(key = "marquee") {
                SettingsSwitchWidget(
                    spec, context.getString(R.string.settings_text_marquee),
                    checked = AppPreferences.marqueeEnabled,
                    onCheckedChange = AppPreferences::changeMarquee,
                    icon = Icons.Rounded.SwapHoriz,
                )
            }
            item {
                val preset = AnimationSpeed.entries.minBy { kotlin.math.abs(it.multiplier - AppPreferences.animationSpeed) }
                SliderCard(
                    transformationSpec = spec,
                    icon = Icons.Rounded.Speed,
                    label = context.getString(R.string.display_animation_speed),
                    valueText = if (preset.multiplier == AppPreferences.animationSpeed) {
                        context.getString(preset.shortLabelRes)
                    } else {
                        String.format(Locale.ROOT, "%.2f×", AppPreferences.animationSpeed)
                    },
                    value = preset.ordinal.toFloat(),
                    onValueChange = {
                        AppPreferences.animationSpeed = AnimationSpeed.entries[it.roundToInt()].multiplier
                    },
                    valueRange = 0f..AnimationSpeed.entries.lastIndex.toFloat(),
                    steps = AnimationSpeed.entries.size - 2,
                )
            }
            item {
                SettingsJumpPageWidget(
                    spec = spec,
                    title = context.getString(R.string.screen_shape),
                    onClick = { open(DisplayChoice.ScreenShape.name) },
                    icon = Icons.Rounded.AspectRatio,
                    description = screenShapeLabel(AppPreferences.screenShape),
                )
            }
            item { SectionHeader(spec, context.getString(R.string.display_screen_layout)) }
            item {
                SliderCard(
                    transformationSpec = spec,
                    icon = Icons.Rounded.FormatSize,
                    label = context.getString(R.string.display_dpi),
                    valueText = uiScaleText(AppPreferences.uiScale),
                    value = AppPreferences.uiScale,
                    onValueChange = { AppPreferences.uiScale = it },
                    valueRange = AppPreferences.uiScaleRange,
                    steps = AppPreferences.UiScaleSteps,
                )
            }
            item {
                ActionButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.Check,
                    label = context.getString(R.string.display_apply_dpi),
                    onClick = { AppPreferences.appliedUiScale = AppPreferences.uiScale },
                    enabled = AppPreferences.uiScale != AppPreferences.appliedUiScale,
                colors = ButtonDefaults.filledTonalButtonColors(),
                )
            }
            item {
                ActionButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.History,
                    label = context.getString(R.string.follow_system),
                    onClick = {
                        AppPreferences.uiScale = 1f
                        AppPreferences.appliedUiScale = 1f
                    },
                    enabled = AppPreferences.uiScale != 1f || AppPreferences.appliedUiScale != 1f,
                    secondaryText = uiScaleText(1f),
                    colors = ButtonDefaults.filledTonalButtonColors(),
                )
            }
            item { SectionHeader(spec, context.getString(R.string.display_behavior_feedback)) }
            val switches = listOf(
                Triple("keep_on", context.getString(R.string.display_keep_screen_on), Icons.Rounded.LightMode),
                Triple("haptics", context.getString(R.string.display_long_press_haptics), Icons.Rounded.Vibration),
                Triple("block_back", context.getString(R.string.display_block_back), Icons.Rounded.BackHand),
                Triple("swipe_back", context.getString(R.string.display_disable_swipe_back), Icons.Rounded.Swipe),
            )
            lazySegmentedColumn(switches, { it.first }) { (key, label, icon) ->
                val checked = when (key) {
                    "haptics" -> AppPreferences.longPressHaptics
                    "keep_on" -> AppPreferences.keepScreenOn
                    "block_back" -> AppPreferences.blockBackKey
                    else -> AppPreferences.disableSwipeBack
                }
                SettingsSwitchWidget(
                    transformationSpec = spec,
                    label = label,
                    checked = checked,
                    onCheckedChange = { value ->
                        when (key) {
                            "haptics" -> AppPreferences.changeLongPressHaptics(value)
                            "keep_on" -> AppPreferences.keepScreenOn = value
                            "block_back" -> AppPreferences.blockBackKey = value
                            else -> AppPreferences.disableSwipeBack = value
                        }
                    },
                    icon = icon,
                    secondaryLabel = when (key) {
                        "block_back" -> context.getString(R.string.display_block_back_desc)
                        "swipe_back" -> context.getString(R.string.display_disable_swipe_back_desc)
                        else -> null
                    },
                )
            }
        }
    }
}

private fun uiScaleText(scale: Float): String = String.format(Locale.ROOT, "%.2fx", scale)
