package com.hanhanawa.walnxdo.ui.screen.settings

import android.os.Build
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.material.icons.rounded.Category
import com.hanhanawa.walnxdo.ui.navigation.LocalWebLinks
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.LocaleManagerCompat
import com.hanhanawa.walnxdo.data.appLanguages
import com.hanhanawa.walnxdo.data.supportedLanguage
import com.hanhanawa.walnxdo.ui.component.settings.choiceRows
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CheckboxButton
import androidx.wear.compose.material3.CheckboxButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.transformedHeight
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.CategoryChoiceIcon
import com.hanhanawa.walnxdo.data.SystemLanguage
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.CacheItem
import com.hanhanawa.walnxdo.ui.state.LocalDataStore
import com.hanhanawa.walnxdo.ui.state.PrefValues
import kotlinx.coroutines.launch

@Composable
private fun LanguagePage(onBack: () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val systemLabel = stringResource(R.string.follow_system)
    val groups = remember(configuration, systemLabel) {
        val system = LocaleManagerCompat.getSystemLocales(context.applicationContext)
        val recommended = (0 until system.size()).mapNotNull { system[it]?.let(::supportedLanguage) }.distinct()
        val labels = appLanguages.mapValues { (_, locale) -> locale.getDisplayName(locale) }
        listOf(
            R.string.recommended_languages to (listOf(SystemLanguage to systemLabel) + recommended.map { it to labels.getValue(it) }),
            R.string.other_languages to (labels - recommended.toSet()).toList().sortedBy { it.second },
        )
    }
    ScreenList(pageTitle = stringResource(R.string.app_language), onBack = onBack) { spec ->
        groups.forEach { (heading, choices) ->
            if (choices.isEmpty()) return@forEach
            item(key = heading) { SectionHeader(spec, stringResource(heading)) }
            choiceRows(
                spec, "language", choices, AppPreferences.languageTag,
                icon = { Icons.Rounded.Translate },
                onChoose = { AppPreferences.changeLanguage(context, it) },
            )
        }
    }
}

@Composable
fun GeneralSettingsScreen(
    onBack: (() -> Unit)? = null,
) = SubNavigation { page, open, back ->
    val categories = LocalForumStore.categories
    val defaultId = AppPreferences.defaultCategory.toLongOrNull()
    val category = categories.firstOrNull { it.id == defaultId }
    if (page == "language") {
        LanguagePage(back)
        return@SubNavigation
    }

    if (page == "defaultCategory") {
        ChoicePage(
            title = stringResource(R.string.settings_default_category),
            choices = listOf(PrefValues.DefaultCategoryAll to stringResource(R.string.nav_all_categories)) +
                categories.map { it.id.toString() to it.name },
            selected = category?.id?.toString() ?: PrefValues.DefaultCategoryAll,
            iconContent = { CategoryChoiceIcon(it) },
            onBack = back,
            onChoose = { AppPreferences.changeDefaultCategory(it); back() },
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
                description = appLanguages[AppPreferences.languageTag]?.let { it.getDisplayName(it) }
                    ?: stringResource(R.string.follow_system),
            )
        }
        item {
            SettingsJumpPageWidget(
                spec = spec,
                title = stringResource(R.string.settings_default_category),
                description = stringResource(
                    R.string.settings_current_value,
                    category?.name ?: stringResource(R.string.nav_all_categories),
                ),
                icon = Icons.Rounded.Category.takeIf { category == null },
                iconContent = if (category == null) null else ({
                    CategoryChoiceIcon(AppPreferences.defaultCategory)
                }),
                onClick = { open("defaultCategory") },
            )
        }
        item(key = "restoreLastPage") {
            SettingsSwitchWidget(
                spec, stringResource(R.string.settings_restore_last_page),
                checked = AppPreferences.restoreLastPage,
                onCheckedChange = AppPreferences::changeRestoreLastPage,
                icon = Icons.Rounded.RestartAlt,
                secondaryLabel = stringResource(R.string.settings_restore_last_page_hint),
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
        item(key = "clipboardLink") {
            SettingsSwitchWidget(
                spec, stringResource(R.string.settings_clipboard_link),
                checked = AppPreferences.clipboardLink,
                onCheckedChange = AppPreferences::changeClipboardLink,
                icon = Icons.Rounded.ContentPaste,
                secondaryLabel = stringResource(R.string.settings_clipboard_link_hint),
            )
        }
    }
}

@Composable
private fun cacheSize(bytes: Long?): String = when {
    bytes == null -> stringResource(R.string.cache_unavailable)
    bytes == 0L -> stringResource(R.string.cache_empty)
    bytes < 1024 -> stringResource(R.string.cache_bytes, bytes)
    else -> Formatter.formatFileSize(LocalContext.current, bytes)
}

@Composable
fun DataStorageScreen(onBack: (() -> Unit)? = null) {
    val context = LocalContext.current.applicationContext
    val store = remember(context) { LocalDataStore(context) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(store) { store.refresh() }
    val usage = store.usage ?: return ScreenList(isLoading = true, onBack = onBack) {}
    val images = usage.getValue(CacheItem.Reactions).bytes
    val packages = usage.getValue(CacheItem.Updates).bytes
    val avatars = usage.getValue(CacheItem.Avatars).bytes
    val diskBytes = if (images != null && packages != null && avatars != null) images + packages + avatars else null
    val size = cacheSize(diskBytes)
    val failed = usage.values.any { it.clearFailed }
    var selected by remember(usage) { mutableStateOf(emptySet<CacheItem>()) }
    var confirming by remember { mutableStateOf(false) }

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
                    targetState = size,
                    animationSpec = if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "storage-usage",
                ) { total ->
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                        Text(total, style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(if (failed) R.string.cache_clear_failed else R.string.settings_current_usage),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        usage.forEach { (type, entry) ->
            item(key = type) {
                val icon = when (type) {
                    CacheItem.Reactions -> Icons.Rounded.Image
                    CacheItem.Updates -> Icons.Rounded.Android
                    CacheItem.Web -> Icons.Rounded.Language
                    CacheItem.Avatars -> Icons.Rounded.Person
                }
                val detail = when (type) {
                    CacheItem.Web -> stringResource(R.string.cache_web_hint)
                    CacheItem.Avatars -> stringResource(R.string.cache_avatars_usage, cacheSize(entry.bytes), cacheSize(entry.memoryBytes))
                    else -> cacheSize(entry.bytes)
                }
                CheckboxButton(
                    checked = type in selected,
                    colors = CheckboxButtonDefaults.checkboxButtonColors(
                        checkedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        checkedContentColor = MaterialTheme.colorScheme.onSurface,
                        checkedSecondaryContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        checkedIconColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    onCheckedChange = { checked -> selected = if (checked) selected + type else selected - type },
                    enabled = !store.busy && (type == CacheItem.Web || (entry.bytes ?: 0L) > 0L || entry.memoryBytes > 0L),
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(spec),
                    icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize)) },
                    label = { AutoMarqueeText(stringResource(type.label)) },
                    secondaryLabel = { AutoMarqueeText(detail, maxLines = 2) },
                )
            }
        }
        if (diskBytes == null || failed) {
            item(key = "retry-usage") {
                ActionButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.Refresh,
                    label = stringResource(R.string.network_retry),
                    enabled = !store.busy,
                    isLoading = store.busy,
                    onClick = { scope.launch { store.refresh() } },
                )
            }
        }
        item(key = "clear-selected") {
            ActionButton(
                transformationSpec = spec,
                icon = Icons.Rounded.CleaningServices,
                label = stringResource(R.string.settings_clear_selected),
                enabled = selected.isNotEmpty() && !store.busy,
                isLoading = store.busy && !failed,
                onClick = { confirming = true },
            )
        }
        item { SectionHeader(spec, stringResource(R.string.settings_privacy_group)) }
        item(key = "anonymousShare") {
            SettingsSwitchWidget(
                spec, stringResource(R.string.settings_anonymous_share),
                checked = AppPreferences.anonymousShare,
                onCheckedChange = AppPreferences::changeAnonymousShare,
                icon = Icons.Rounded.Share,
                secondaryLabel = stringResource(R.string.settings_anonymous_share_hint),
            )
        }
        item(key = "autoFillLogin") {
            SettingsSwitchWidget(
                spec, stringResource(R.string.settings_auto_fill_login),
                checked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && AppPreferences.autoFillLogin,
                enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O,
                onCheckedChange = AppPreferences::changeAutoFillLogin,
                icon = Icons.Rounded.Lock,
                secondaryLabel = stringResource(R.string.settings_auto_fill_login_hint),
            )
        }
    }

    if (!confirming) return
    val names = selected.map { stringResource(it.label) }
    val done = stringResource(R.string.cache_cleared)
    val incomplete = stringResource(R.string.cache_clear_failed)
    ConfirmDialog(
        visible = true,
        title = stringResource(R.string.settings_clear_cache_title),
        message = names.joinToString("\n"),
        destructive = true,
        icon = Icons.Rounded.CleaningServices,
        onDismiss = { confirming = false },
        onConfirm = {
            confirming = false
            val items = selected
            selected = emptySet()
            scope.launch {
                store.refresh(clear = items)
                val message = if (store.usage.orEmpty().values.any { it.clearFailed }) incomplete else done
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        },
    )
}

@Composable
fun AccountSecurityScreen(
    onBack: (() -> Unit)? = null,
) {
    val links = LocalWebLinks.current
    val entries = listOf(
        Triple(R.string.settings_change_password, Icons.Rounded.Lock, "security"),
        Triple(R.string.settings_two_factor, Icons.Rounded.Fingerprint, "second-factor"),
        Triple(R.string.settings_devices, Icons.Rounded.Lock, "security"),
    )
    ScreenList(pageTitle = stringResource(R.string.settings_security_title), onBack = onBack) { spec ->
        lazySegmentedColumn(entries, { it.first }) { (title, icon, path) ->
            SettingsJumpPageWidget(
                spec, stringResource(title),
                description = stringResource(R.string.forum_open_site),
                icon = icon,
                onClick = { links.openUri("https://linux.do/my/preferences/$path") },
            )
        }
    }
}
