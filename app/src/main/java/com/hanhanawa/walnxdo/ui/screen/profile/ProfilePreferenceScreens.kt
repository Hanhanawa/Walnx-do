package com.hanhanawa.walnxdo.ui.screen.profile

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R
import androidx.annotation.StringRes
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.DialogIcon
import com.hanhanawa.walnxdo.ui.component.NoticeDialog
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
    var notice by rememberSaveable(section.key) { mutableStateOf<String?>(null) }
    var valueIndex by rememberSaveable(section.key) { mutableIntStateOf(0) }
    var switchEnabled by rememberSaveable(section.key) { mutableStateOf(true) }
    val sectionTitle = stringResource(section.titleRes)
    val noticeChoices = listOf(stringResource(R.string.pref_choice_always), stringResource(R.string.pref_choice_following), stringResource(R.string.pref_choice_never))
    val emailChoices = listOf(stringResource(R.string.pref_email_off), stringResource(R.string.pref_email_weekly), stringResource(R.string.pref_email_per_post))

    ScreenList(pageTitle = sectionTitle, onBack = onBack) { spec ->
        when (section.key) {
            "notifications" -> {
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Notifications,
                        label = stringResource(R.string.pref_like_notice_freq, noticeChoices[valueIndex]),
                        secondaryText = stringResource(R.string.pref_like_notice_freq_desc),
                        onClick = { valueIndex = (valueIndex + 1) % noticeChoices.size },
                    )
                }
                item {
                    SettingsSwitchWidget(
                        transformationSpec = spec,
                        label = stringResource(R.string.pref_quiet_hours),
                        secondaryLabel = stringResource(R.string.pref_quiet_hours_desc),
                        checked = switchEnabled,
                        onCheckedChange = { switchEnabled = it },
                        icon = Icons.Rounded.Notifications,
                    )
                }
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Notifications,
                        label = stringResource(R.string.pref_schedule),
                        secondaryText = stringResource(R.string.pref_schedule_desc),
                        onClick = { notice = "schedule" },
                    )
                }
            }
            "emails" -> {
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Email,
                        label = stringResource(R.string.pref_email_level, emailChoices[valueIndex]),
                        secondaryText = stringResource(R.string.pref_email_level_desc),
                        onClick = { valueIndex = (valueIndex + 1) % emailChoices.size },
                    )
                }
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Email,
                        label = stringResource(R.string.pref_email_digest),
                        secondaryText = stringResource(R.string.pref_email_digest_desc),
                        onClick = { notice = "digest" },
                    )
                }
            }
            "tracking" -> {
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Bookmark,
                        label = stringResource(R.string.pref_categories_tags),
                        secondaryText = stringResource(R.string.pref_categories_tags_desc),
                        onClick = { notice = "categories" },
                    )
                }
                item {
                    SettingsSwitchWidget(
                        transformationSpec = spec,
                        label = stringResource(R.string.pref_auto_track),
                        secondaryLabel = stringResource(R.string.pref_auto_track_desc),
                        checked = switchEnabled,
                        onCheckedChange = { switchEnabled = it },
                        icon = Icons.Rounded.Bookmark,
                    )
                }
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Bookmark,
                        label = stringResource(R.string.pref_bookmark_notice),
                        secondaryText = stringResource(R.string.pref_bookmark_notice_desc),
                        onClick = { notice = "bookmark_notice" },
                    )
                }
            }
            "users" -> {
                item {
                    SettingsSwitchWidget(
                        transformationSpec = spec,
                        label = stringResource(R.string.pref_allow_pm),
                        secondaryLabel = stringResource(R.string.pref_allow_pm_desc),
                        checked = switchEnabled,
                        onCheckedChange = { switchEnabled = it },
                        icon = Icons.Rounded.Group,
                    )
                }
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Group,
                        label = stringResource(R.string.pref_ignore_users),
                        secondaryText = stringResource(R.string.pref_ignore_users_desc),
                        onClick = { notice = "ignore_users" },
                    )
                }
            }
            "chat" -> {
                item {
                    SettingsSwitchWidget(
                        transformationSpec = spec,
                        label = stringResource(R.string.pref_enable_chat),
                        secondaryLabel = stringResource(R.string.pref_enable_chat_desc),
                        checked = switchEnabled,
                        onCheckedChange = { switchEnabled = it },
                        icon = Icons.Rounded.ChatBubble,
                    )
                }
                item {
                    SettingsSwitchWidget(
                        transformationSpec = spec,
                        label = stringResource(R.string.pref_ignore_chat_mentions),
                        secondaryLabel = stringResource(R.string.pref_ignore_chat_mentions_desc),
                        checked = false,
                        onCheckedChange = { notice = "chat_mentions" },
                        icon = Icons.Rounded.ChatBubble,
                    )
                }
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.ChatBubble,
                        label = stringResource(R.string.pref_allow_new_chat),
                        secondaryText = stringResource(R.string.pref_allow_new_chat_desc),
                        onClick = { notice = "new_chat" },
                    )
                }
            }
            else -> {
                item {
                    SettingsSwitchWidget(
                        transformationSpec = spec,
                        label = stringResource(R.string.pref_calendar_sync),
                        secondaryLabel = stringResource(R.string.pref_calendar_sync_desc),
                        checked = switchEnabled,
                        onCheckedChange = { switchEnabled = it },
                        icon = Icons.Rounded.CalendarMonth,
                    )
                }
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.CalendarMonth,
                        label = stringResource(R.string.pref_calendar_account),
                        secondaryText = stringResource(R.string.pref_calendar_account_desc),
                        onClick = { notice = "calendar" },
                    )
                }
            }
        }
    }

    notice?.let { key ->
        val messageRes = when (key) {
            "schedule" -> R.string.pref_schedule_notice
            "digest" -> R.string.pref_email_digest_notice
            "categories" -> R.string.pref_categories_tags_notice
            "bookmark_notice" -> R.string.pref_bookmark_notice_notice
            "ignore_users" -> R.string.pref_ignore_users_notice
            "chat_mentions" -> R.string.pref_ignore_chat_mentions_notice
            "new_chat" -> R.string.pref_allow_new_chat_notice
            else -> R.string.pref_calendar_notice
        }
        NoticeDialog(
            visible = true,
            onDismissRequest = { notice = null },
            icon = { DialogIcon(section.icon) },
            title = { Text(sectionTitle) },
            text = { Text(stringResource(messageRes)) },
            confirmLabel = stringResource(R.string.common_got_it),
            onConfirm = { notice = null },
        )
    }
}
