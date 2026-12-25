package com.hanhanawa.walnxdo.ui.screen.notifications

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences

private val notificationLevels = listOf(
    "all" to R.string.notif_level_all,
    "mentions" to R.string.notif_level_mentions,
    "direct" to R.string.notif_level_direct,
    "silent" to R.string.notif_level_silent,
)

// System notifications
@Composable
fun NotificationsScreen(
    onBack: (() -> Unit)? = null,
) = SubNavigation { page, open, back ->
    val fcmEnabled = AppPreferences.fcmEnabled
    val level = AppPreferences.systemNotificationLevel
    val sound = AppPreferences.notificationSound
    val vibration = AppPreferences.notificationVibration
    val preview = AppPreferences.notificationPreview
    val badge = AppPreferences.notificationBadge

    val levelChoices = notificationLevels.map { it.first to stringResource(it.second) }
    val levelSummary = levelChoices.firstOrNull { it.first == level }?.second ?: stringResource(R.string.notif_level_all)
    if (page == "level") {
        ChoicePage(
            title = stringResource(R.string.notif_level_title),
            choices = levelChoices,
            selected = level,
            onBack = back,
            enabled = fcmEnabled,
            icon = { Icons.Rounded.Tune },
        ) { AppPreferences.systemNotificationLevel = it }
        return@SubNavigation
    }

    ScreenList(
        pageTitle = stringResource(R.string.settings_system_notifications),
        onBack = onBack,
    ) { spec ->
        item {
            SettingsSwitchWidget(
                transformationSpec = spec,
                label = stringResource(R.string.notif_fcm),
                secondaryLabel = if (fcmEnabled) stringResource(R.string.notif_fcm_on) else stringResource(R.string.notif_fcm_off),
                checked = fcmEnabled,
                onCheckedChange = { AppPreferences.fcmEnabled = it },
                icon = Icons.Rounded.Notifications,
            )
        }
        item {
            SettingsJumpPageWidget(
                spec = spec,
                title = stringResource(R.string.notif_level_title),
                description = levelSummary,
                icon = Icons.Rounded.Tune,
                enabled = fcmEnabled,
                titleBadge = if (fcmEnabled) null else stringResource(R.string.notif_off),
                onClick = { open("level") },
            )
        }
        item {
            SettingsSwitchWidget(
                transformationSpec = spec,
                label = stringResource(R.string.notif_sound),
                checked = sound && fcmEnabled && level != "silent",
                onCheckedChange = { AppPreferences.notificationSound = it },
                enabled = fcmEnabled && level != "silent",
                icon = Icons.Rounded.GraphicEq,
            )
        }
        item {
            SettingsSwitchWidget(
                transformationSpec = spec,
                label = stringResource(R.string.notif_vibrate),
                checked = vibration && fcmEnabled && level != "silent",
                onCheckedChange = { AppPreferences.notificationVibration = it },
                enabled = fcmEnabled && level != "silent",
                icon = Icons.Rounded.Vibration,
            )
        }
        item {
            SettingsSwitchWidget(
                transformationSpec = spec,
                label = stringResource(R.string.notif_preview),
                checked = preview && fcmEnabled && level != "silent",
                onCheckedChange = { AppPreferences.notificationPreview = it },
                enabled = fcmEnabled && level != "silent",
                icon = Icons.Rounded.Visibility,
            )
        }
        item {
            SettingsSwitchWidget(
                transformationSpec = spec,
                label = stringResource(R.string.notif_badge),
                checked = badge && fcmEnabled,
                onCheckedChange = { AppPreferences.notificationBadge = it },
                enabled = fcmEnabled,
                icon = Icons.Rounded.Bolt,
            )
        }
    }
}