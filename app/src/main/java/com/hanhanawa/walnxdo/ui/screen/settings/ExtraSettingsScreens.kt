package com.hanhanawa.walnxdo.ui.screen.settings

import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.PersonOff
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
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
import com.hanhanawa.walnxdo.ui.component.UserAvatar
import com.hanhanawa.walnxdo.ui.component.groupGap
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsTextFieldWidget
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.navigation.PageBackHandler
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences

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
                    spec, stringResource(R.string.settings_filter_blocked_summary, AppPreferences.blockedUsers.size + AppPreferences.ignoredUsers.size),
                    onClick = { open("users") }, icon = Icons.Rounded.Block,
                )
            }
            item(key = "filterReplies") {
                SettingsSwitchWidget(
                    spec, stringResource(R.string.settings_filter_replies),
                    checked = AppPreferences.filterReplies,
                    onCheckedChange = { AppPreferences.filterReplies = it },
                    icon = Icons.AutoMirrored.Rounded.Reply,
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
    val writer = LocalForumActions.current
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
    var deleteForumRule by rememberSaveable(users) { mutableStateOf(false) }
    var clearAll by rememberSaveable(users) { mutableStateOf(false) }
    val listState = rememberTransformingLazyColumnState()
    val ignored = AppPreferences.ignoredUsers.filter { users && it.contains(query, ignoreCase = true) }
    val visibleRules = rules.filter { it.contains(query, ignoreCase = true) }
    fun normalize(value: String) = if (users) value.trim().trimStart('@').trim() else value.trim()
    SubNavigation { page, open, back ->
        if (page == "search") {
            SearchPage(
                title = searchTitle, initialQuery = query,
                onBack = back, onSearch = { query = normalize(it); back() },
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
                users && AppPreferences.ignoredUsers.any { it.equals(value, true) } -> R.string.rule_duplicate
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
                            AppPreferences.editRules(users) { this[indexOf(old)] = value }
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
            if (ignored.isNotEmpty()) {
                groupGap("forum-ignored")
                lazySegmentedColumn(ignored, { "ignored-$it" }) { name ->
                    SettingsJumpPageWidget(
                        spec, "@$name", onClick = { deleteForumRule = true; pendingDelete = name },
                        icon = Icons.Rounded.PersonOff,
                        enabled = writer.writable, description = stringResource(R.string.forum_ignored),
                    )
                }
            }
            if (visibleRules.isEmpty() && ignored.isEmpty()) {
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
            }
            if (visibleRules.isNotEmpty()) {
                groupGap("rules-gap")
                lazySegmentedColumn(visibleRules, { "rule-$it" }) { entry ->
                    ModuleSwipeActions(
                        spec, scrolling = listState.isScrollInProgress,
                        primary = IconAction(
                            Icons.Rounded.Delete, stringResource(R.string.delete),
                            onClick = { deleteForumRule = false; pendingDelete = entry }, destructive = true,
                        ),
                    ) {
                        SettingsJumpPageWidget(
                            spec, if (users) "@$entry" else entry, transformed = false,
                            icon = if (users) null else Icons.Rounded.TextFields,
                            iconContent = if (users) ({ UserAvatar(entry) }) else null,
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
            onDismiss = { pendingDelete = null },
            onConfirm = {
                pendingDelete = null
                if (deleteForumRule) return@ConfirmDialog writer.setForumIgnored(entry, ignored = false)
                AppPreferences.editRules(users) { remove(entry) }
            },
        )
    }
    ConfirmDialog(
        visible = clearAll, title = stringResource(R.string.rule_clear_title, title), destructive = true,
        message = stringResource(R.string.rule_clear_message, rules.size), onDismiss = { clearAll = false },
        onConfirm = { AppPreferences.editRules(users) { clear() }; query = ""; clearAll = false },
    )
}
