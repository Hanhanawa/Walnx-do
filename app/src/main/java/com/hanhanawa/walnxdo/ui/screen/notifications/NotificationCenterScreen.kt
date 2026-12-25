package com.hanhanawa.walnxdo.ui.screen.notifications

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.ForumNotification
import com.hanhanawa.walnxdo.model.NotificationType
import com.hanhanawa.walnxdo.model.topicDetailFor
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.FeedChip
import com.hanhanawa.walnxdo.ui.component.ProfileMenuCard
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.UserFeedChip
import com.hanhanawa.walnxdo.ui.component.postMetadataStyle
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

private const val NotificationPageSize = 6

private enum class NotificationCategory(@StringRes val labelRes: Int, val icon: ImageVector) {
    ALL(R.string.notif_cat_all, Icons.Rounded.Notifications),
    COMMENT(R.string.notif_cat_comment, Icons.AutoMirrored.Rounded.Chat),
    LIKE(R.string.notif_cat_like, Icons.Rounded.Favorite),
    BOOKMARK(R.string.notif_cat_bookmark, Icons.Rounded.Bookmark),
    FOLLOW(R.string.notif_cat_follow, Icons.Rounded.PersonAdd),
    SYSTEM(R.string.notif_cat_system, Icons.Rounded.Gavel),
}

@Composable
private fun NotificationCategory.label(): String = stringResource(labelRes)

@get:StringRes
private val NotificationType.labelRes: Int
    get() = when (this) {
        NotificationType.Reply -> R.string.notif_type_reply
        NotificationType.Mention -> R.string.notif_type_mention
        NotificationType.Like -> R.string.notif_type_like
        NotificationType.Follow -> R.string.notif_cat_follow
        NotificationType.Reaction -> R.string.notif_type_reaction
        NotificationType.Boost -> R.string.profile_tab_boosts
        NotificationType.Edit -> R.string.notif_type_edit
        NotificationType.Link -> R.string.notif_type_link
        NotificationType.System -> R.string.notif_cat_system
        NotificationType.BookmarkReminder -> R.string.notif_type_bookmark_reminder
        NotificationType.Quote -> R.string.notif_type_quote
        NotificationType.Moderator -> R.string.notif_type_moderator
        NotificationType.Review -> R.string.notif_type_review
        NotificationType.ChatMention -> R.string.notif_type_chat_mention
        NotificationType.GroupMention -> R.string.notif_type_group_mention
    }

private fun NotificationCategory.matches(type: NotificationType): Boolean = when (this) {
    NotificationCategory.ALL -> true
    NotificationCategory.COMMENT -> type in setOf(
        NotificationType.Reply,
        NotificationType.Quote,
        NotificationType.Mention,
        NotificationType.ChatMention,
        NotificationType.GroupMention,
    )
    NotificationCategory.LIKE -> type == NotificationType.Like ||
        type == NotificationType.Reaction || type == NotificationType.Boost
    NotificationCategory.BOOKMARK -> type == NotificationType.BookmarkReminder
    NotificationCategory.FOLLOW -> type == NotificationType.Follow
    NotificationCategory.SYSTEM -> type in setOf(
        NotificationType.System,
        NotificationType.Edit,
        NotificationType.Link,
        NotificationType.Moderator,
        NotificationType.Review,
    )
}

private val notificationCategories = NotificationCategory.entries.filter { it != NotificationCategory.ALL }

@Composable
fun NotificationCenterScreen(
    onBack: (() -> Unit)? = null,
    onOpenCategory: (String) -> Unit = {},
) {
    val notifications = LocalForumStore.notifications
    ScreenList(
        pageTitle = stringResource(R.string.notif_center_title),
        onBack = onBack,
    ) { spec ->
        lazySegmentedColumn(notificationCategories, { it.name }) { entry ->
            val categoryItems = notifications.filter { entry.matches(it.type) }
            val unreadCount = categoryItems.count { it.unread }
            val label = entry.label()
            ProfileMenuCard(
                transformationSpec = spec,
                title = if (unreadCount > 0) stringResource(R.string.notif_center_unread, label, unreadCount) else label,
                icon = entry.icon,
                onClick = { onOpenCategory(entry.name) },
            )
        }
    }
}

@Composable
fun NotificationCategoryScreen(
    categoryKey: String,
    onOpenTopic: (Long, Long?) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenChannel: (Long?) -> Unit,
    onOpenReview: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val category = NotificationCategory.entries.firstOrNull { it.name == categoryKey } ?: NotificationCategory.ALL
    val notifications = LocalForumStore.notifications
    val users = LocalForumStore.users.associateBy { it.username }
    var page by rememberSaveable(category) { mutableIntStateOf(1) }
    val matching = notifications.filter { category.matches(it.type) }
    val paged = matching.take(page * NotificationPageSize)
    val listState = rememberTransformingLazyColumnState()

    ScreenList(
        listState = listState,
        pageTitle = category.label(),
        onBack = onBack,
    ) { spec ->
        if (matching.isEmpty()) {
            item {
                EmptyState(
                    spec, Icons.Rounded.Notifications,
                    if (category == NotificationCategory.ALL) stringResource(R.string.notif_center_empty)
                    else stringResource(R.string.notif_center_empty_category, category.label()),
                )
            }
        }
        items(paged, key = { it.id }) { notification ->
            val scheme = MaterialTheme.colorScheme
            val open = {
                val index = notifications.indexOfFirst { it.id == notification.id }
                if (index >= 0) notifications[index] = notification.copy(unread = false)
                when (notification.type) {
                    NotificationType.Follow -> onOpenUser(notification.actor)
                    NotificationType.ChatMention -> onOpenChat(notification.actor)
                    NotificationType.GroupMention -> onOpenChannel(notification.channelId)
                    NotificationType.Review -> onOpenReview()
                    else -> onOpenTopic(notification.topicId, notification.postId())
                }
            }
            if (notification.type == NotificationType.Follow) {
                UserFeedChip(
                    transformationSpec = spec,
                    username = notification.actor,
                    displayName = users[notification.actor]?.displayName ?: notification.actor,
                    description = "${notification.excerpt} · ${notification.time}",
                    unread = notification.unread,
                    onClick = open,
                )
                return@items
            }
            FeedChip(
                label = notification.title,
                unread = notification.unread,
                author = notification.actor,
                transformationSpec = spec,
                modifier = Modifier.animateItem(),
                openLabel = stringResource(
                    when (notification.type) {
                        NotificationType.ChatMention, NotificationType.GroupMention -> R.string.msg_open_conversation
                        NotificationType.Review -> R.string.profile_pending_title
                        else -> R.string.feed_open_topic
                    },
                ),
                onClick = open,
                onOpenAuthor = users[notification.actor]?.let { user -> { onOpenUser(user.username) } },
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AutoMarqueeText(
                        text = "${notification.actor} · ${stringResource(notification.type.labelRes)} · ${notification.time}",
                        style = MaterialTheme.typography.postMetadataStyle,
                        color = scheme.onSurfaceVariant,
                    )
                    AutoMarqueeText(
                        text = notification.excerpt,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurface,
                        maxLines = 2,
                    )
                }
            }
        }
        if (paged.size < matching.size) {
            item(key = "notification-next") {
                LaunchedEffect(page) { page++ }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

private fun ForumNotification.postId(): Long? {
    if (targetPostId != null) return targetPostId
    val posts = topicDetailFor(topicId)?.posts ?: return null
    return when (type) {
        NotificationType.Reply, NotificationType.Mention, NotificationType.Quote,
        NotificationType.Like, NotificationType.Reaction, NotificationType.Link ->
            posts.firstOrNull { it.floor > 1 } ?: posts.firstOrNull()
        else -> posts.firstOrNull()
    }?.id
}