package com.hanhanawa.walnxdo.ui.screen.settings

import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.appVersionLabel
import com.hanhanawa.walnxdo.ui.component.groupGap
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn

private data class SettingsCategoryEntry(
    val title: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

// App settings
@Composable
fun SettingsScreen(
    onOpenGeneralSettings: () -> Unit,
    onOpenReadingSettings: () -> Unit,
    onOpenContentFilter: () -> Unit,
    onOpenThemeSettings: () -> Unit,
    onOpenDisplayTouch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenDataStorage: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
) {
    val groups = listOf(
        listOf(
            SettingsCategoryEntry(stringResource(R.string.settings_basic), Icons.Rounded.Tune, onOpenGeneralSettings),
            SettingsCategoryEntry(stringResource(R.string.settings_reading_title), Icons.AutoMirrored.Rounded.Article, onOpenReadingSettings),
            SettingsCategoryEntry(stringResource(R.string.settings_filter_title), Icons.Rounded.FilterList, onOpenContentFilter),
        ),
        listOf(
            SettingsCategoryEntry(stringResource(R.string.settings_theme_color_title), Icons.Rounded.Palette, onOpenThemeSettings),
            SettingsCategoryEntry(stringResource(R.string.display_touch_title), Icons.Rounded.Watch, onOpenDisplayTouch),
        ),
        listOf(
            SettingsCategoryEntry(stringResource(R.string.settings_system_notifications), Icons.Rounded.Notifications, onOpenNotifications),
            SettingsCategoryEntry(stringResource(R.string.settings_data_title), Icons.Rounded.Storage, onOpenDataStorage),
        ),
    )
    val version = appVersionLabel()
    ScreenList(pageTitle = stringResource(R.string.settings_app_title), onBack = onBack) { spec ->
        groups.forEachIndexed { index, entries ->
            if (index > 0) groupGap("category-gap-$index")
            lazySegmentedColumn(entries, { it.title }) { entry ->
                SettingsJumpPageWidget(spec, entry.title, entry.onClick, icon = entry.icon)
            }
        }
        groupGap("about-gap")
        item(key = "about") {
            SettingsJumpPageWidget(
                spec, stringResource(R.string.settings_about), onOpenAbout,
                icon = Icons.Rounded.Info, description = version,
            )
        }
    }
}
