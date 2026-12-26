package com.hanhanawa.walnxdo.ui.screen.settings

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CheckboxButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.transformedHeight
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.SystemLanguage
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.LoadingIndicator
import com.hanhanawa.walnxdo.ui.component.DialogIcon
import com.hanhanawa.walnxdo.ui.component.NoticeDialog
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalDataStore
import com.hanhanawa.walnxdo.ui.state.PrefValues

@Composable
fun GeneralSettingsScreen(
    onBack: (() -> Unit)? = null,
) = SubNavigation { page, open, back ->
    val languages = listOf(
        SystemLanguage to stringResource(R.string.follow_system),
        "en" to stringResource(R.string.language_english),
        "zh_CN" to stringResource(R.string.language_simplified_chinese),
        "zh_TW" to stringResource(R.string.language_traditional_chinese),
    )
    val categoryNames = LocalForumStore.categories.map { it.name }
    if (page == "language") {
        val context = LocalContext.current
        ChoicePage(
            title = stringResource(R.string.app_language),
            choices = languages,
            selected = AppPreferences.languageTag,
            onBack = back,
            icon = { Icons.Rounded.Translate },
        ) {
            back()
            AppPreferences.changeLanguage(context, it)
        }
        return@SubNavigation
    }

    if (page == "defaultCategory") {
        ChoicePage(
            title = stringResource(R.string.settings_default_category),
            choices = listOf(PrefValues.DefaultCategoryAll to stringResource(R.string.nav_all_categories)) +
                categoryNames.map { it to it },
            selected = AppPreferences.defaultCategory,
            onBack = back,
            onChoose = { AppPreferences.defaultCategory = it; back() },
        )
        return@SubNavigation
    }

    ScreenList(
        pageTitle = stringResource(R.string.settings_basic),
        onBack = onBack,
    ) { spec ->
        item(key = "language") {
            SettingsJumpPageWidget(
                spec, stringResource(R.string.app_language), onClick = { open("language") },
                icon = Icons.Rounded.Translate,
                description = languages.first { it.first == AppPreferences.languageTag }.second,
            )
        }
        item {
            SettingsJumpPageWidget(
                spec = spec,
                title = stringResource(R.string.settings_default_category),
                description = stringResource(
                    R.string.settings_current_value,
                    if (AppPreferences.defaultCategory == PrefValues.DefaultCategoryAll) {
                        stringResource(R.string.nav_all_categories)
                    } else {
                        AppPreferences.defaultCategory
                    },
                ),
                icon = Icons.Rounded.AutoAwesome,
                onClick = { open("defaultCategory") },
            )
        }
        item(key = "restoreLastPage") {
            SettingsSwitchWidget(
                spec, stringResource(R.string.settings_restore_last_page),
                checked = AppPreferences.restoreLastPage,
                onCheckedChange = { AppPreferences.restoreLastPage = it },
                icon = Icons.Rounded.RestartAlt,
                secondaryLabel = stringResource(R.string.settings_local_only),
            )
        }
        item(key = "tapStatusToTop") {
            SettingsSwitchWidget(
                spec, stringResource(R.string.settings_tap_status_top),
                checked = AppPreferences.tapStatusToTop,
                onCheckedChange = { AppPreferences.tapStatusToTop = it },
                icon = Icons.Rounded.TouchApp,
            )
        }
        item(key = "longPressPreview") {
            SettingsSwitchWidget(
                spec, stringResource(R.string.settings_long_press_preview),
                checked = AppPreferences.longPressPreview,
                onCheckedChange = { AppPreferences.longPressPreview = it },
                icon = Icons.Rounded.ViewAgenda,
                secondaryLabel = stringResource(R.string.settings_local_only),
            )
        }
        item(key = "clipboardLink") {
            SettingsSwitchWidget(
                spec, stringResource(R.string.settings_clipboard_link),
                checked = AppPreferences.clipboardLink,
                onCheckedChange = { AppPreferences.clipboardLink = it },
                icon = Icons.Rounded.ContentPaste,
                secondaryLabel = stringResource(R.string.settings_local_only),
            )
        }
    }
}

@Composable
fun DataStorageScreen(onBack: (() -> Unit)? = null) {
    val caches = LocalDataStore.caches
    var selected by rememberSaveable {
        mutableStateOf(caches.filter { it.sizeMb > 0 && it.id != "cookies" && it.id != "ocr" }.map { it.id })
    }
    val selectedCaches = caches.filter { it.id in selected && it.sizeMb > 0 }
    val selectedMb = selectedCaches.sumOf { it.sizeMb }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var totalMb by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(caches.toList()) { totalMb = LocalDataStore.totalMb() }

    ScreenList(
        pageTitle = stringResource(R.string.settings_storage_title),
        onBack = onBack,
    ) { spec ->
        item(key = "storage-usage") {
            InfoCard(
                transformationSpec = spec,
                modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
            ) {
                Crossfade(
                    targetState = totalMb,
                    animationSpec = if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "storage-usage",
                ) { total ->
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        if (total == null) {
                            LoadingIndicator(Modifier.size(ButtonDefaults.IconSize))
                            Text(stringResource(R.string.settings_storage_calculating), style = MaterialTheme.typography.bodyMedium)
                            return@Column
                        }
                        Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                        Text(stringResource(R.string.cache_size, total), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.settings_current_usage, stringResource(R.string.app_name)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        items(caches, key = { it.id }) { cache ->
            CheckboxButton(
                checked = cache.id in selected,
                onCheckedChange = { checked ->
                    selected = if (checked) selected + cache.id else selected - cache.id
                },
                enabled = cache.sizeMb > 0,
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec)
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                transformation = SurfaceTransformation(spec),
                icon = {
                    val icon = when (cache.id) {
                        "images" -> Icons.Rounded.Image
                        "topics" -> Icons.AutoMirrored.Rounded.Article
                        "ocr" -> Icons.Rounded.TextFields
                        else -> Icons.Rounded.Cookie
                    }
                    Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                },
                label = { AutoMarqueeText(stringResource(cache.nameRes)) },
                secondaryLabel = { AutoMarqueeText(stringResource(R.string.cache_size, cache.sizeMb)) },
            )
        }
        item(key = "clear-selected") {
            ActionButton(
                transformationSpec = spec,
                icon = Icons.Rounded.CleaningServices,
                label = stringResource(R.string.settings_clear_selected, selectedMb),
                enabled = selectedMb > 0,
                colors = ButtonDefaults.buttonColors(),
                onClick = { confirmClear = true },
            )
        }
        item { SectionHeader(spec, stringResource(R.string.settings_privacy_group)) }
        item(key = "anonymousShare") {
            SettingsSwitchWidget(
                spec, stringResource(R.string.settings_anonymous_share),
                checked = AppPreferences.anonymousShare,
                onCheckedChange = { AppPreferences.anonymousShare = it },
                icon = Icons.Rounded.Share,
                secondaryLabel = stringResource(R.string.settings_local_only),
            )
        }
        item(key = "autoFillLogin") {
            SettingsSwitchWidget(
                spec, stringResource(R.string.settings_auto_fill_login),
                checked = AppPreferences.autoFillLogin,
                onCheckedChange = { AppPreferences.autoFillLogin = it },
                icon = Icons.Rounded.Lock,
                secondaryLabel = stringResource(R.string.settings_local_only),
            )
        }
        item(key = "crashReport") {
            SettingsSwitchWidget(
                spec, stringResource(R.string.settings_crash_report),
                checked = AppPreferences.crashReport,
                onCheckedChange = { AppPreferences.crashReport = it },
                icon = Icons.Rounded.BugReport,
                secondaryLabel = stringResource(R.string.settings_local_only),
            )
        }
    }

    if (confirmClear) {
        val names = selectedCaches.map { stringResource(it.nameRes) }.joinToString("、")
        val detail = selectedCaches.singleOrNull()?.let { stringResource(it.descriptionRes) }
        ConfirmDialog(
            visible = true,
            title = stringResource(R.string.settings_clear_cache_title, selectedMb),
            message = listOfNotNull(
                stringResource(R.string.settings_clear_cache_message, names),
                detail,
            ).joinToString("\n"),
            destructive = true,
            icon = Icons.Rounded.CleaningServices,
            onDismiss = { confirmClear = false },
            onConfirm = {
                selectedCaches.forEach { LocalDataStore.clear(it.id) }
                selected = emptyList()
                confirmClear = false
            },
        )
    }
}

@Composable
fun AccountSecurityScreen(
    onBack: (() -> Unit)? = null,
) {
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }

    ScreenList(
        pageTitle = stringResource(R.string.settings_security_title),
        onBack = onBack,
    ) { spec ->
        item {
            ActionButton(
                transformationSpec = spec,
                icon = Icons.Rounded.Lock,
                label = stringResource(R.string.settings_change_password),
                secondaryText = stringResource(R.string.settings_change_password_desc),
                onClick = { dialog = "password" },
            )
        }
        item {
            ActionButton(
                transformationSpec = spec,
                icon = Icons.Rounded.Fingerprint,
                label = stringResource(R.string.settings_two_factor),
                secondaryText = stringResource(R.string.settings_two_factor_desc),
                onClick = { dialog = "2fa" },
            )
        }
        item {
            ActionButton(
                transformationSpec = spec,
                icon = Icons.Rounded.Lock,
                label = stringResource(R.string.settings_devices),
                secondaryText = stringResource(R.string.settings_devices_desc),
                onClick = { dialog = "devices" },
            )
        }
    }

    if (dialog != null) {
        NoticeDialog(
            visible = true,
            onDismissRequest = { dialog = null },
            icon = { DialogIcon(Icons.Rounded.Lock) },
            title = {
                Text(
                    when (dialog) {
                        "password" -> stringResource(R.string.settings_change_password)
                        "2fa" -> stringResource(R.string.settings_two_factor)
                        else -> stringResource(R.string.settings_devices)
                    },
                )
            },
            text = {
                Text(
                    when (dialog) {
                        "password" -> stringResource(R.string.settings_password_placeholder)
                        "2fa" -> stringResource(R.string.settings_two_factor_placeholder)
                        else -> stringResource(R.string.settings_devices_placeholder)
                    },
                )
            },
            confirmLabel = stringResource(R.string.common_got_it),
            onConfirm = { dialog = null },
        )
    }
}
