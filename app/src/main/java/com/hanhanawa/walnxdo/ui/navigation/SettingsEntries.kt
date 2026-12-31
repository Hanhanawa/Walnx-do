package com.hanhanawa.walnxdo.ui.navigation

import androidx.compose.runtime.State
import androidx.navigation3.runtime.NavKey
import com.hanhanawa.walnxdo.data.update.AppUpdate
import com.hanhanawa.walnxdo.ui.component.Background
import com.hanhanawa.walnxdo.ui.screen.about.AboutScreen
import com.hanhanawa.walnxdo.ui.screen.about.LicenseDetailPage
import com.hanhanawa.walnxdo.ui.screen.about.LicensePage
import com.hanhanawa.walnxdo.ui.screen.notifications.NotificationsScreen
import com.hanhanawa.walnxdo.ui.screen.profile.ProfilePreferenceScreen
import com.hanhanawa.walnxdo.ui.screen.settings.AccountSecurityScreen
import com.hanhanawa.walnxdo.ui.screen.settings.ContentFilterScreen
import com.hanhanawa.walnxdo.ui.screen.settings.CrashReportScreen
import com.hanhanawa.walnxdo.ui.screen.settings.DataStorageScreen
import com.hanhanawa.walnxdo.ui.screen.settings.DisplayTouchScreen
import com.hanhanawa.walnxdo.ui.screen.settings.GeneralSettingsScreen
import com.hanhanawa.walnxdo.ui.screen.settings.SettingsScreen
import com.hanhanawa.walnxdo.ui.screen.settings.ThemeColorSpecScreen
import com.hanhanawa.walnxdo.ui.screen.settings.ThemeCustomColorScreen
import com.hanhanawa.walnxdo.ui.screen.settings.ThemePaletteScreen
import com.hanhanawa.walnxdo.ui.screen.settings.ThemeSettingsScreen
import com.hanhanawa.walnxdo.ui.theme.ThemeSettings
import androidx.navigation3.runtime.EntryProviderScope

internal fun EntryProviderScope<NavKey>.settingsEntries(
    navigator: Navigator,
    themeSettings: State<ThemeSettings>,
    onThemeSettingsChanged: (ThemeSettings) -> Unit,
) {
    val pop = navigator::back
    entry<AppRoute.Notifications> {
        Background {
            NotificationsScreen(
                onBack = pop,
            )
        }
    }
    entry<AppRoute.Settings> {
        Background {
            SettingsScreen(
                onOpenGeneralSettings = { navigator.open(AppRoute.GeneralSettings) },
                onOpenContentFilter = { navigator.open(AppRoute.ContentFilter) },
                onOpenThemeSettings = { navigator.open(AppRoute.ThemeSettings) },
                onOpenDisplayTouch = { navigator.open(AppRoute.DisplayTouch) },
                onOpenNotifications = { navigator.open(AppRoute.Notifications) },
                onOpenDataStorage = { navigator.open(AppRoute.DataStorage) },
                onOpenCrashReport = { navigator.open(AppRoute.CrashReport) },
                onOpenAbout = { navigator.open(AppRoute.About) },
                onBack = pop,
            )
        }
    }
    entry<AppRoute.ContentFilter> {
        Background { ContentFilterScreen(onBack = pop) }
    }
    entry<AppRoute.ProfilePreference> { route ->
        Background {
            ProfilePreferenceScreen(
                sectionKey = route.key,
                onBack = pop,
            )
        }
    }
    entry<AppRoute.ThemeSettings> {
        Background {
            ThemeSettingsScreen(
                settings = themeSettings.value,
                onSettingsChanged = onThemeSettingsChanged,
                onOpenPalette = { navigator.open(AppRoute.ThemePalette) },
                onOpenColorSpec = { navigator.open(AppRoute.ThemeColorSpec) },
                onOpenCustomColor = { navigator.open(AppRoute.ThemeCustomColor) },
                onBack = pop,
            )
        }
    }
    entry<AppRoute.ThemePalette> {
        Background {
            ThemePaletteScreen(
                settings = themeSettings.value,
                onSettingsChanged = onThemeSettingsChanged,
                onBack = pop,
            )
        }
    }
    entry<AppRoute.ThemeColorSpec> {
        Background {
            ThemeColorSpecScreen(
                settings = themeSettings.value,
                onSettingsChanged = onThemeSettingsChanged,
                onBack = pop,
            )
        }
    }
    entry<AppRoute.ThemeCustomColor> {
        Background {
            ThemeCustomColorScreen(
                settings = themeSettings.value,
                onSettingsChanged = onThemeSettingsChanged,
                onBack = pop,
            )
        }
    }
    entry<AppRoute.DisplayTouch> {
        Background {
            DisplayTouchScreen(onBack = pop)
        }
    }
    entry<AppRoute.GeneralSettings> {
        Background {
            GeneralSettingsScreen(onBack = pop)
        }
    }
    entry<AppRoute.DataStorage> {
        Background {
            DataStorageScreen(onBack = pop)
        }
    }
    entry<AppRoute.CrashReport> {
        Background {
            CrashReportScreen(onBack = pop)
        }
    }
    entry<AppRoute.AccountSecurity> {
        Background {
            AccountSecurityScreen(
                onBack = pop,
            )
        }
    }
    entry<AppRoute.About> {
        Background {
            AboutScreen(
                onOpenAppUpdate = { navigator.open(AppRoute.AppUpdate) },
                onBack = pop,
                onOpenLicenses = { navigator.open(AppRoute.AboutLicenses) },
            )
        }
    }
    entry<AppRoute.AboutLicenses> {
        Background {
            LicensePage(
                onBack = pop,
                onOpenLibrary = { index -> navigator.open(AppRoute.AboutLicenseDetail(index)) },
            )
        }
    }
    entry<AppRoute.AboutLicenseDetail> { route ->
        Background {
            LicenseDetailPage(index = route.index, onBack = pop)
        }
    }
}
