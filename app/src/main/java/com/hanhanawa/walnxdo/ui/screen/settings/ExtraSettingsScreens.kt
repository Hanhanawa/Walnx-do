package com.hanhanawa.walnxdo.ui.screen.settings

import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.ModuleSwipeActions
import com.hanhanawa.walnxdo.ui.component.OperationList
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SearchPage
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.UserAvatar
import com.hanhanawa.walnxdo.ui.component.groupGap
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsTextFieldWidget
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.navigation.PageBackHandler
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.PrefValues

@Composable
fun ReadingSettingsScreen(onBack: () -> Unit) = SubNavigation { page, open, back ->
    val context = rememberAppContext()
    var reset by rememberSaveable { mutableStateOf(false) }
    ConfirmDialog(
        visible = reset,
        title = context.getString(R.string.settings_reset_reading),
        message = context.getString(R.string.settings_reset_read_confirm),
        onDismiss = { reset = false },
        onConfirm = { AppPreferences.resetReading(); reset = false },
    )
    if (page == "density") {
        ChoicePage(
            title = context.getString(R.string.settings_content_density),
            choices = listOf(
                PrefValues.DensityCompact to context.getString(R.string.pref_compact),
                PrefValues.DensityComfort to context.getString(R.string.pref_comfort),
                PrefValues.DensityLoose to context.getString(R.string.pref_loose),
            ),
            selected = AppPreferences.contentDensity,
            onBack = back,
            onChoose = { AppPreferences.contentDensity = it; back() },
        )
        return@SubNavigation
    }
    if (page == "quote") {
        ChoicePage(
            title = context.getString(R.string.settings_quote_style),
            choices = listOf(
                PrefValues.QuoteLine to context.getString(R.string.pref_quote_line),
                PrefValues.QuoteCard to context.getString(R.string.pref_quote_card),
            ),
            selected = AppPreferences.quoteStyle,
            onBack = back,
            onChoose = { AppPreferences.quoteStyle = it; back() },
        )
        return@SubNavigation
    }
    when (page) {
        "fontSize" -> ChoicePage(
            title = context.getString(R.string.settings_font_size),
            choices = listOf(
                PrefValues.FontSmall to context.getString(R.string.pref_small),
                PrefValues.FontStandard to context.getString(R.string.pref_standard),
                PrefValues.FontLarge to context.getString(R.string.pref_large),
                PrefValues.FontExtraLarge to context.getString(R.string.pref_xlarge),
            ),
            selected = AppPreferences.fontSize,
            onBack = back,
            onChoose = { AppPreferences.fontSize = it; back() },
        )
        "lineHeight" -> ChoicePage(
            title = context.getString(R.string.settings_line_height),
            choices = listOf(
                PrefValues.LineCompact to context.getString(R.string.pref_compact),
                PrefValues.LineComfort to context.getString(R.string.pref_comfort),
                PrefValues.LineLoose to context.getString(R.string.pref_loose),
            ),
            selected = AppPreferences.lineHeight,
            onBack = back,
            onChoose = { AppPreferences.lineHeight = it; back() },
        )
        "contentWidth" -> ChoicePage(
            title = context.getString(R.string.settings_content_width),
            choices = listOf(
                PrefValues.WidthAdaptive to context.getString(R.string.pref_width_adaptive_screen),
                PrefValues.WidthNarrow to context.getString(R.string.pref_width_narrow_long),
                PrefValues.WidthFull to context.getString(R.string.pref_width_full),
            ),
            selected = AppPreferences.contentWidth,
            onBack = back,
            onChoose = { AppPreferences.contentWidth = it; back() },
        )
        "codeStyle" -> ChoicePage(
            title = context.getString(R.string.settings_code_style),
            choices = listOf(
                PrefValues.CodeWrap to context.getString(R.string.pref_code_wrap),
                PrefValues.CodeScroll to context.getString(R.string.pref_code_scroll),
                PrefValues.CodeFold to context.getString(R.string.pref_code_fold),
            ),
            selected = AppPreferences.codeStyle,
            onBack = back,
            onChoose = { AppPreferences.codeStyle = it; back() },
        )
        "longPostLines" -> ChoicePage(
            title = context.getString(R.string.settings_long_post_lines),
            choices = listOf(
                "5" to context.getString(R.string.settings_lines_5),
                "8" to context.getString(R.string.settings_lines_8),
                "12" to context.getString(R.string.settings_lines_12),
                "16" to context.getString(R.string.settings_lines_16),
            ),
            selected = AppPreferences.longPostLines.toString(),
            onBack = back,
            onChoose = { AppPreferences.longPostLines = it.toIntOrNull() ?: 5; back() },
        )
        "codeFoldLines" -> ChoicePage(
            title = context.getString(R.string.settings_code_fold_lines),
            choices = listOf(
                "8" to context.getString(R.string.settings_lines_8),
                "12" to context.getString(R.string.settings_lines_12),
                "20" to context.getString(R.string.settings_lines_20),
            ),
            selected = AppPreferences.codeFoldLines.toString(),
            onBack = back,
            onChoose = { AppPreferences.codeFoldLines = it.toIntOrNull() ?: 12; back() },
        )
        else -> ScreenList(pageTitle = context.getString(R.string.settings_reading_title), onBack = onBack) { spec ->
            item(key = "typography") { SectionHeader(spec, context.getString(R.string.settings_read_typography)) }
            lazySegmentedColumn(
                listOf(
                    Triple(context.getString(R.string.settings_summary_font, context.fontSizeLabel(AppPreferences.fontSize)), Icons.Rounded.FormatSize) { open("fontSize") },
                    Triple(context.getString(R.string.settings_summary_line_spacing, context.lineHeightLabel(AppPreferences.lineHeight)), Icons.AutoMirrored.Rounded.Article) { open("lineHeight") },
                    Triple(context.getString(R.string.settings_summary_content_width, context.contentWidthLabel(AppPreferences.contentWidth)), Icons.Rounded.Visibility) { open("contentWidth") },
                    Triple(context.getString(R.string.settings_summary_density, context.densityLabel(AppPreferences.contentDensity)), Icons.Rounded.ViewAgenda) { open("density") },
                    Triple(context.getString(R.string.settings_summary_quote_style, context.quoteStyleLabel(AppPreferences.quoteStyle)), Icons.AutoMirrored.Rounded.Article) { open("quote") },
                ),
                { it.first },
            ) { (label, icon, onClick) ->
                SettingsJumpPageWidget(spec = spec, title = label, onClick = onClick, icon = icon)
            }
            item(key = "content") { SectionHeader(spec, context.getString(R.string.settings_read_content)) }
            item(key = "showAvatars") {
                SettingsSwitchWidget(
                    spec, stringResource(R.string.settings_show_avatars),
                    checked = AppPreferences.showAvatars,
                    onCheckedChange = { AppPreferences.showAvatars = it },
                    icon = Icons.Rounded.Person,
                )
            }
            item(key = "showUserTitle") {
                SettingsSwitchWidget(
                    spec, stringResource(R.string.settings_show_user_title),
                    checked = AppPreferences.showUserTitle,
                    onCheckedChange = { AppPreferences.showUserTitle = it },
                    icon = Icons.Rounded.Badge,
                )
            }
            item(key = "showBadges") {
                SettingsSwitchWidget(
                    spec, stringResource(R.string.settings_show_badges),
                    checked = AppPreferences.showBadges,
                    onCheckedChange = { AppPreferences.showBadges = it },
                    icon = Icons.Rounded.Verified,
                )
            }
            item(key = "statusPrompt") {
                SettingsSwitchWidget(
                    spec, stringResource(R.string.settings_filter_status_prompt),
                    checked = AppPreferences.statusPrompt,
                    onCheckedChange = { AppPreferences.statusPrompt = it },
                    icon = Icons.Rounded.Notifications,
                    secondaryLabel = stringResource(R.string.settings_local_only),
                )
            }
            item(key = "showImages") {
                SettingsSwitchWidget(
                    spec, stringResource(R.string.settings_show_images),
                    checked = AppPreferences.showImages,
                    onCheckedChange = { AppPreferences.showImages = it },
                    icon = Icons.Rounded.Image,
                )
            }
            item(key = "showSignature") {
                SettingsSwitchWidget(
                    spec, stringResource(R.string.settings_show_signature),
                    checked = AppPreferences.showSignature,
                    onCheckedChange = { AppPreferences.showSignature = it },
                    icon = Icons.Rounded.Edit,
                )
            }
            item(key = "showPostActions") {
                SettingsSwitchWidget(
                    spec, stringResource(R.string.settings_show_post_actions),
                    checked = AppPreferences.showPostActions,
                    onCheckedChange = { AppPreferences.showPostActions = it },
                    icon = Icons.Rounded.TouchApp,
                )
            }
            item(key = "fold") { SectionHeader(spec, context.getString(R.string.settings_read_fold)) }
            item(key = "collapseLongPosts") {
                SettingsSwitchWidget(
                    spec, stringResource(R.string.settings_collapse_long),
                    checked = AppPreferences.collapseLongPosts,
                    onCheckedChange = { AppPreferences.collapseLongPosts = it },
                    icon = Icons.AutoMirrored.Rounded.Article,
                )
            }
            if (AppPreferences.collapseLongPosts) {
                item(key = "post-lines") {
                    SettingsJumpPageWidget(
                        spec, context.getString(R.string.settings_summary_long_post_lines, AppPreferences.longPostLines),
                        onClick = { open("longPostLines") }, icon = Icons.Rounded.FormatSize,
                    )
                }
            }
            item(key = "code-style") {
                SettingsJumpPageWidget(
                    spec, context.getString(R.string.settings_summary_code_style, context.codeStyleLabel(AppPreferences.codeStyle)),
                    onClick = { open("codeStyle") }, icon = Icons.Rounded.Code,
                )
            }
            item(key = "foldCode") {
                SettingsSwitchWidget(
                    spec, stringResource(R.string.settings_fold_code),
                    checked = AppPreferences.foldCode,
                    onCheckedChange = { AppPreferences.foldCode = it },
                    icon = Icons.Rounded.Code,
                )
            }
            if (AppPreferences.foldCode) {
                item(key = "code-lines") {
                    SettingsJumpPageWidget(
                        spec, context.getString(R.string.settings_summary_code_fold_lines, AppPreferences.codeFoldLines),
                        onClick = { open("codeFoldLines") }, icon = Icons.Rounded.FormatSize,
                    )
                }
            }
            groupGap("reset-gap")
            item(key = "reset-reading") {
                SettingsJumpPageWidget(
                    spec, context.getString(R.string.settings_reset_reading),
                    onClick = { reset = true }, icon = Icons.Rounded.Refresh,
                )
            }
        }
    }
}

@Composable
fun ContentFilterScreen(onBack: () -> Unit) = SubNavigation { page, open, back ->
    when (page) {
        "keywords", "users" -> FilterRules(users = page == "users", onBack = back)
        else -> ScreenList(pageTitle = stringResource(R.string.settings_filter_title), onBack = onBack) { spec ->
            item {
                SettingsJumpPageWidget(
                    spec, stringResource(R.string.settings_filter_keywords_summary, AppPreferences.keywords.size),
                    onClick = { open("keywords") }, icon = Icons.Rounded.FilterList,
                )
            }
            item {
                SettingsJumpPageWidget(
                    spec, stringResource(R.string.settings_filter_blocked_summary, AppPreferences.blockedUsers.size),
                    onClick = { open("users") }, icon = Icons.Rounded.Person,
                )
            }
            item(key = "filterReplies") {
                SettingsSwitchWidget(
                    spec, stringResource(R.string.settings_filter_replies),
                    checked = AppPreferences.filterReplies,
                    onCheckedChange = { AppPreferences.filterReplies = it },
                    icon = Icons.AutoMirrored.Rounded.Article,
                )
            }
            item(key = "showFilterPrompt") {
                SettingsSwitchWidget(
                    spec, stringResource(R.string.settings_filter_prompt),
                    checked = AppPreferences.showFilterPrompt,
                    onCheckedChange = { AppPreferences.showFilterPrompt = it },
                    icon = Icons.Rounded.Visibility,
                )
            }
        }
    }
}

@Composable
private fun FilterRules(users: Boolean, onBack: () -> Unit) {
    val context = rememberAppContext()
    val rules = if (users) AppPreferences.blockedUsers else AppPreferences.keywords
    val title = stringResource(if (users) R.string.settings_blocked_users_title else R.string.settings_keywords_title)
    val fieldName = stringResource(if (users) R.string.rule_user else R.string.rule_word)
    val addTitle = stringResource(if (users) R.string.settings_filter_add_user_title else R.string.settings_filter_add_keyword_title)
    val editTitle = stringResource(if (users) R.string.rule_edit_user else R.string.rule_edit_keyword)
    val searchTitle = stringResource(R.string.rule_search, fieldName)
    val icon = if (users) Icons.Rounded.Person else Icons.Rounded.FilterList
    var query by rememberSaveable(users) { mutableStateOf("") }
    var original by rememberSaveable(users) { mutableStateOf<String?>(null) }
    var pendingDelete by rememberSaveable(users) { mutableStateOf<String?>(null) }
    var clearAll by rememberSaveable(users) { mutableStateOf(false) }
    val listState = rememberTransformingLazyColumnState()
    val visibleRules = rules.filter { it.contains(query, ignoreCase = true) }
    fun normalize(value: String) = if (users) value.trim().trimStart('@').trim() else value.trim()
    SubNavigation { page, open, back ->
        if (page == "search") {
            SearchPage(
                title = searchTitle, history = emptyList(), initialQuery = query,
                onBack = back, onSearch = { query = normalize(it); back() }, onRemoveHistory = {},
            )
            return@SubNavigation
        }
        if (page == "edit") {
            val old = original
            var draft by rememberSaveable(old) { mutableStateOf(old.orEmpty()) }
            var touched by rememberSaveable(old) { mutableStateOf(false) }
            var discard by remember { mutableStateOf(false) }
            val value = normalize(draft)
            val dirty = draft != old.orEmpty()
            val error = when {
                value.isEmpty() -> if (users) R.string.settings_filter_user_empty else R.string.settings_filter_keyword_empty
                users && value.any { it.isWhitespace() || it == '@' } -> R.string.rule_invalid_name
                rules.any { it != old && it.equals(value, ignoreCase = true) } -> R.string.rule_duplicate
                else -> null
            }
            val valid = error == null && value != old && (old == null || old in rules)
            fun leave() { if (dirty) discard = true else back() }
            PageBackHandler(dirty && !discard, ::leave)
            ConfirmDialog(
                visible = discard, title = stringResource(R.string.editor_discard_title),
                message = stringResource(R.string.rule_discard), destructive = true,
                onDismiss = { discard = false }, onConfirm = { discard = false; back() },
            )
            ScreenList(
                pageTitle = if (old == null) addTitle else editTitle,
                onBack = ::leave, confirmEnabled = valid,
                confirmIcon = Icons.Rounded.Save, confirmLabel = stringResource(R.string.tools_save),
                onConfirm = {
                    if (valid) {
                        if (old == null) {
                            if (users) AppPreferences.addBlockedUser(value) else AppPreferences.addKeyword(value)
                        } else {
                            val index = rules.indexOf(old)
                            if (index >= 0) rules[index] = value
                        }
                        if (!value.contains(query, ignoreCase = true)) query = ""
                        back()
                    }
                },
            ) { spec ->
                item(key = "rule-value") {
                    SettingsTextFieldWidget(
                        spec, fieldName, draft, { touched = true; draft = it }, icon = icon,
                        placeholder = stringResource(if (users) R.string.settings_filter_user_placeholder else R.string.settings_filter_keyword_placeholder),
                        errorHint = if (touched && error != null) stringResource(error) else null,
                    )
                }
            }
            return@SubNavigation
        }
        val actions = buildList {
            add(IconAction(Icons.Rounded.Add, addTitle) { original = null; open("edit") })
            add(IconAction(Icons.Rounded.Search, searchTitle) { open("search") })
            if (query.isNotEmpty()) add(IconAction(Icons.Rounded.ClearAll, context.getString(R.string.clear_list_search)) { query = "" })
            add(IconAction(
                Icons.Rounded.Delete, context.getString(R.string.rule_clear_all, title),
                onClick = { clearAll = true }, enabled = rules.isNotEmpty(), destructive = true,
            ))
        }
        OperationList(
            menuKey = if (users) "blocked-users" else "blocked-keywords",
            pageTitle = if (query.isBlank()) title else "$title · $query",
            listState = listState, onBack = onBack, actions = actions,
        ) { spec ->
            item(key = "enabled") {
                SettingsSwitchWidget(
                    spec, stringResource(if (users) R.string.rule_enabled_user else R.string.rule_enabled_keyword),
                    checked = if (users) AppPreferences.blockUsersEnabled else AppPreferences.keywordFilterEnabled,
                    onCheckedChange = { enabled ->
                        if (users) AppPreferences.blockUsersEnabled = enabled else AppPreferences.keywordFilterEnabled = enabled
                    },
                    icon = icon,
                )
            }
            if (!users) {
                item(key = "whole-word") {
                    SettingsSwitchWidget(
                        spec, stringResource(R.string.settings_filter_whole_word),
                        checked = AppPreferences.wholeWordMatch, onCheckedChange = { AppPreferences.wholeWordMatch = it },
                        enabled = AppPreferences.keywordFilterEnabled, icon = Icons.Rounded.TextFields,
                    )
                }
            }
            if (visibleRules.isEmpty()) {
                item(key = "rule-empty") {
                    val message = when {
                        query.isNotBlank() -> R.string.rule_no_match
                        users -> R.string.rule_empty_users
                        else -> R.string.rule_empty_keywords
                    }
                    EmptyState(spec, icon, stringResource(message), stringResource(
                        if (query.isBlank()) R.string.rule_hint else R.string.list_filter_empty_hint,
                    ))
                }
            } else {
                groupGap("rules-gap")
                lazySegmentedColumn(visibleRules, { "rule-$it" }) { entry ->
                    ModuleSwipeActions(
                        spec, scrolling = listState.isScrollInProgress,
                        primary = IconAction(
                            Icons.Rounded.Delete, stringResource(R.string.delete),
                            onClick = { pendingDelete = entry }, destructive = true,
                        ),
                    ) {
                        SettingsJumpPageWidget(
                            spec, if (users) "@$entry" else entry, transformed = false,
                            iconContent = if (users && AppPreferences.showAvatars) ({ UserAvatar(entry) }) else null,
                            onClick = { original = entry; open("edit") },
                        )
                    }
                }
            }
        }
    }
    pendingDelete?.let { entry ->
        ConfirmDialog(
            visible = true, title = stringResource(R.string.rule_delete_title), destructive = true,
            message = stringResource(R.string.rule_delete_message, title, entry),
            onDismiss = { pendingDelete = null }, onConfirm = { rules.remove(entry); pendingDelete = null },
        )
    }
    ConfirmDialog(
        visible = clearAll, title = stringResource(R.string.rule_clear_title, title), destructive = true,
        message = stringResource(R.string.rule_clear_message, rules.size), onDismiss = { clearAll = false },
        onConfirm = { rules.clear(); query = ""; clearAll = false },
    )
}
