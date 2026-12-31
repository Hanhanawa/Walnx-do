package com.hanhanawa.walnxdo.ui.screen.profile

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.hanhanawa.walnxdo.data.forum.ForumResult
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.navigation.LocalWebLinks
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import com.hanhanawa.walnxdo.ui.state.message
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R
import androidx.annotation.StringRes
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget

private data class DiscoursePreferenceSection(
    val key: String,
    @StringRes val titleRes: Int,
    val icon: ImageVector,
)

private val discoursePreferenceSections = listOf(
    DiscoursePreferenceSection("notifications", R.string.pref_section_notifications, Icons.Rounded.Notifications),
    DiscoursePreferenceSection("emails", R.string.pref_section_emails, Icons.Rounded.Email),
    DiscoursePreferenceSection("tracking", R.string.pref_section_tracking, Icons.Rounded.Bookmark),
    DiscoursePreferenceSection("users", R.string.pref_section_users, Icons.Rounded.Group),
    DiscoursePreferenceSection("chat", R.string.pref_section_chat, Icons.Rounded.ChatBubble),
    DiscoursePreferenceSection("calendar", R.string.pref_section_calendar, Icons.Rounded.CalendarMonth),
)

// Forum preferences
@Composable
fun ProfilePreferenceScreen(
    sectionKey: String,
    onBack: (() -> Unit)? = null,
) {
    val section = discoursePreferenceSections.firstOrNull { it.key == sectionKey } ?: discoursePreferenceSections.first()
    val links = LocalWebLinks.current
    val actions = LocalForumActions.current
    val native = actions.writable && section.key != "calendar"
    var attempt by remember(actions, section.key) { mutableIntStateOf(0) }
    var result by remember(actions, attempt) { mutableStateOf<ForumResult<Map<String, String>>?>(null) }
    LaunchedEffect(actions, attempt) {
        if (native) result = actions.preferences()
    }
    val options = when (val response = result) {
        is ForumResult.Failure -> {
            LoadFailurePage(response.reason.message, onBack) { attempt++ }
            return
        }
        is ForumResult.Success -> response.value
        null -> emptyMap()
    }
    val fields = when (section.key) {
        "notifications" -> listOf("like_notification_frequency" to R.string.pref_like_notice_freq)
        "emails" -> listOf("email_level" to R.string.pref_email_level, "email_digests" to R.string.pref_email_digest)
        "tracking" -> listOf("auto_track_topics_after_msecs" to R.string.pref_auto_track)
        "users" -> listOf("allow_private_messages" to R.string.pref_allow_pm)
        "chat" -> listOf("chat_enabled" to R.string.pref_enable_chat, "ignore_channel_wide_mention" to R.string.pref_ignore_chat_mentions)
        else -> emptyList()
    }.filter { it.first in options }
    val choices = when (section.key) {
        "notifications" -> listOf(
            "0" to stringResource(R.string.pref_choice_always),
            "1" to stringResource(R.string.pref_once_daily),
            "2" to stringResource(R.string.pref_first),
            "3" to stringResource(R.string.pref_choice_never),
        )
        "emails" -> listOf(
            "0" to stringResource(R.string.pref_choice_always),
            "1" to stringResource(R.string.pref_away),
            "2" to stringResource(R.string.pref_choice_never),
        )
        "tracking" -> listOf(
            "-1" to stringResource(R.string.pref_choice_never),
            "0" to stringResource(R.string.pref_immediate),
            "30000" to stringResource(R.string.pref_thirty_seconds),
        ) + listOf(1, 2, 3, 4, 5, 10).map { (it * 60000).toString() to stringResource(R.string.pref_minutes, it) }
        else -> emptyList()
    }
    fun save(field: String, value: String, done: () -> Unit = {}) {
        val changes = mapOf(field to value)
        actions.profile(changes, null) {
            result = ForumResult.Success(options + changes)
            done()
        }
    }
    SubNavigation { page, open, back ->
        val selected = fields.firstOrNull { it.first == page }
        if (selected != null) {
            ChoicePage(stringResource(selected.second), choices, options.getValue(page), back) { save(page, it, back) }
            return@SubNavigation
        }
        ScreenList(
            pageTitle = stringResource(section.titleRes),
            onBack = onBack,
            isLoading = native && result == null,
        ) { spec ->
            lazySegmentedColumn(fields, { it.first }) { (field, title) ->
                val value = options.getValue(field)
                val toggle = value.toBooleanStrictOrNull()
                if (toggle != null) {
                    SettingsSwitchWidget(spec, stringResource(title), toggle, { save(field, it.toString()) }, icon = section.icon)
                    return@lazySegmentedColumn
                }
                SettingsJumpPageWidget(
                    spec, stringResource(title),
                    description = choices.firstOrNull { it.first == value }?.second,
                    icon = section.icon,
                    onClick = { open(field) },
                )
            }
            item {
                val path = if (section.key == "calendar") "calendar-subscriptions" else section.key
                SettingsJumpPageWidget(
                    spec, stringResource(R.string.forum_open_site),
                    icon = section.icon,
                    onClick = { links.openUri("https://linux.do/my/preferences/$path") },
                )
            }
        }
    }
}
