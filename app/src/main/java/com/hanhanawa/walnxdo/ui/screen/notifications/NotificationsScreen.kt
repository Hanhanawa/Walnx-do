package com.hanhanawa.walnxdo.ui.screen.notifications

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.NotificationAccess
import com.hanhanawa.walnxdo.data.forumNotificationAccess
import com.hanhanawa.walnxdo.data.openForumNotificationSettings
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.SystemNotificationLevel

@Composable
fun NotificationsScreen(
    onBack: (() -> Unit)? = null,
) = SubNavigation { page, open, back ->
    val enabled = AppPreferences.systemNotificationsEnabled
    val level = AppPreferences.systemNotificationLevel
    val choices = SystemNotificationLevel.entries.map { option ->
        val label = when (option) {
            SystemNotificationLevel.All -> R.string.notif_level_all
            SystemNotificationLevel.Mentions -> R.string.notif_level_mentions
            SystemNotificationLevel.Direct -> R.string.notif_level_direct
            SystemNotificationLevel.Silent -> R.string.notif_level_silent
        }
        option.key to stringResource(label)
    }
    if (page == "level") {
        ChoicePage(
            title = stringResource(R.string.notif_level_title),
            choices = choices,
            selected = level.key,
            onBack = back,
            enabled = enabled,
            icon = { Icons.Rounded.Tune },
        ) { key ->
            AppPreferences.changeNotificationLevel(SystemNotificationLevel.entries.first { it.key == key })
            back()
        }
        return@SubNavigation
    }

    val context = rememberAppContext()
    val activity = LocalActivity.current
    var access by remember(context) { mutableStateOf<NotificationAccess?>(null) }
    LifecycleResumeEffect(context) {
        access = context.forumNotificationAccess()
        onPauseOrDispose { access = null }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        access = context.forumNotificationAccess()
        AppPreferences.changeSystemNotifications(granted && access == NotificationAccess.Allowed)
    }
    val blocked = access?.takeUnless { it == NotificationAccess.Allowed }
    fun openSettings(reason: NotificationAccess) {
        if (activity?.openForumNotificationSettings(reason) != true) {
            Toast.makeText(context, R.string.notif_settings_unavailable, Toast.LENGTH_SHORT).show()
        }
    }
    fun toggle(requested: Boolean) {
        when {
            !requested -> AppPreferences.changeSystemNotifications(false)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && blocked == NotificationAccess.NeedsPermission ->
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            blocked != null -> openSettings(blocked)
            access == NotificationAccess.Allowed -> AppPreferences.changeSystemNotifications(true)
        }
    }
    ScreenList(
        pageTitle = stringResource(R.string.settings_system_notifications),
        onBack = onBack,
    ) { spec ->
        item(key = "forum-notifications") {
            SettingsSwitchWidget(
                transformationSpec = spec,
                label = stringResource(R.string.notif_channel),
                secondaryLabel = stringResource(R.string.notif_scope),
                checked = enabled,
                onCheckedChange = ::toggle,
                enabled = access != null,
                icon = Icons.Rounded.Notifications,
            )
        }
        if (blocked != null) {
            item(key = "notification-access") {
                SettingsJumpPageWidget(
                    spec = spec,
                    title = stringResource(R.string.notif_open_settings),
                    description = stringResource(R.string.notif_blocked),
                    icon = Icons.Rounded.Settings,
                    onClick = { openSettings(blocked) },
                )
            }
        }
        item(key = "notification-level") {
            SettingsJumpPageWidget(
                spec = spec,
                title = stringResource(R.string.notif_level_title),
                description = choices.first { it.first == level.key }.second,
                icon = Icons.Rounded.Tune,
                enabled = enabled,
                onClick = { open("level") },
            )
        }
    }
}
