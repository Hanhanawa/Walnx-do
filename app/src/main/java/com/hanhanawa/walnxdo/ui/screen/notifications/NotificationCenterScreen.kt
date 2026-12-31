package com.hanhanawa.walnxdo.ui.screen.notifications

import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import androidx.compose.material.icons.rounded.Settings
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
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
import com.hanhanawa.walnxdo.model.NotificationType
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.ChipText
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.FeedChip
import com.hanhanawa.walnxdo.ui.component.PostExcerpt
import com.hanhanawa.walnxdo.ui.component.ProfileMenuCard
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.UserFeedChip
import com.hanhanawa.walnxdo.ui.component.pageRetry
import com.hanhanawa.walnxdo.ui.component.postMetadataStyle
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.ForumRequest

private const val NotificationPageSize = 6

private enum class NotificationCategory(@StringRes val labelRes: Int, val icon: ImageVector) {
    ALL(R.string.notif_cat_all, Icons.Rounded.Notifications),
    COMMENT(R.string.notif_cat_comment, Icons.AutoMirrored.Rounded.Chat),
    LIKE(R.string.notif_cat_like, Icons.Rounded.Favorite),
    BOOKMARK(R.string.notif_cat_bookmark, Icons.Rounded.Bookmark),
    FOLLOW(R.string.notif_cat_follow, Icons.Rounded.PersonAdd),
    SYSTEM(R.string.notif_cat_system, Icons.Rounded.Settings),
}

@Composable
private fun NotificationCategory.label(): String = stringResource(labelRes)

@get:StringRes
private val NotificationType.labelRes: Int
    get() = when (this) {
        NotificationType.Reply -> R.string.notif_type_reply
        NotificationType.Mention -> R.string.notif_type_mention
        NotificationType.PrivateMessage -> R.string.msg_dm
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

private val NotificationType.category: NotificationCategory
    get() = when (this) {
        NotificationType.Reply, NotificationType.Quote, NotificationType.Mention,
        NotificationType.ChatMention, NotificationType.GroupMention -> NotificationCategory.COMMENT
        NotificationType.Like, NotificationType.Reaction, NotificationType.Boost -> NotificationCategory.LIKE
        NotificationType.BookmarkReminder -> NotificationCategory.BOOKMARK
        NotificationType.Follow -> NotificationCategory.FOLLOW
        NotificationType.System, NotificationType.PrivateMessage, NotificationType.Edit,
        NotificationType.Link, NotificationType.Moderator, NotificationType.Review -> NotificationCategory.SYSTEM
    }

private val notificationCategories = NotificationCategory.entries.filter { it != NotificationCategory.ALL }

@Composable
internal fun NotificationCenterScreen(
    request: ForumRequest?,
    onBack: (() -> Unit)? = null,
    onOpenCategory: (String) -> Unit = {},
) {
    val writer = LocalForumActions.current
    val notifications = LocalForumStore.notifications
    if (request.showLoadFailure(onBack, notifications.isNotEmpty())) return
    val unread by remember {
        derivedStateOf { notifications.asSequence().filter { it.unread }.groupingBy { it.type.category }.eachCount() }
    }
    val hasUnread = unread.isNotEmpty() || (LocalForumStore.currentUser?.unreadNotifications ?: 0) > 0
    ScreenList(
        pageTitle = stringResource(R.string.notif_center_title),
        onConfirm = { writer.markRead(null) }.takeIf { writer.writable && hasUnread },
        confirmLabel = stringResource(R.string.forum_read_all),
        isLoading = request?.pageLoading(notifications.isNotEmpty()) == true,
        onEndReached = request?.onNextPage,
        isRefreshing = request?.refreshing == true,
        onBack = onBack,
    ) { spec ->
        lazySegmentedColumn(notificationCategories, { it.name }) { entry ->
            val unreadCount = unread[entry] ?: 0
            val label = entry.label()
            ProfileMenuCard(
                transformationSpec = spec,
                title = if (unreadCount > 0) stringResource(R.string.notif_center_unread, label, unreadCount) else label,
                icon = entry.icon,
                onClick = { onOpenCategory(entry.name) },
            )
        }
        pageRetry(spec, request)
    }
}

@Composable
internal fun NotificationCategoryScreen(
    request: ForumRequest?,
    categoryKey: String,
    onOpenTopic: (Long, Long?, Int?) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenChannel: (Long?) -> Unit,
    onOpenReview: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val category = NotificationCategory.entries.firstOrNull { it.name == categoryKey } ?: NotificationCategory.ALL
    val writer = LocalForumActions.current
    val notifications = LocalForumStore.notifications
    var page by rememberSaveable(category) { mutableIntStateOf(1) }
    val matching by remember(category) {
        derivedStateOf {
            if (category == NotificationCategory.ALL) notifications.toList() else notifications.filter { it.type.category == category }
        }
    }
    val currentPage = page
    val limit = currentPage * NotificationPageSize
    val paged = if (matching.size > limit) matching.subList(0, limit) else matching
    val fetch = request?.onNextPage
    val next: (() -> Unit)? = when {
        paged.size < matching.size -> ({ if (page == currentPage) page++ })
        fetch != null -> ({
            // Reserve room for the response when the last local segment is exactly full.
            if (paged.size == limit && page == currentPage) page++
            fetch()
        })
        else -> null
    }
    val listState = rememberTransformingLazyColumnState()

    if (request.showLoadFailure(onBack, matching.isNotEmpty())) return
    ScreenList(
        listState = listState,
        pageTitle = category.label(),
        isLoading = request?.pageLoading(matching.isNotEmpty()) == true,
        onEndReached = next,
        isRefreshing = request?.refreshing == true,
        onBack = onBack,
    ) { spec ->
        if (matching.isEmpty() && request?.showEmpty != false) {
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
                if (notification.unread) writer.markRead(notification.id)
                when {
                    notification.type == NotificationType.Review -> onOpenReview()
                    notification.type == NotificationType.ChatMention || notification.type == NotificationType.GroupMention ->
                        onOpenChannel(notification.channelId)
                    notification.topicId != null -> onOpenTopic(notification.topicId, notification.targetPostId, notification.floor)
                    notification.actor.isNotBlank() -> onOpenUser(notification.actor)
                }
            }
            if (notification.type == NotificationType.Follow && notification.actor.isNotBlank()) {
                UserFeedChip(
                    transformationSpec = spec,
                    username = notification.actor,
                    displayName = LocalForumStore.user(notification.actor)?.displayName ?: notification.actor,
                    description = notification.time,
                    unread = notification.unread,
                    onClick = open,
                )
                return@items
            }
            val postEvent = notification.topicId != null && notification.floor != null && notification.actor.isNotBlank() &&
                notification.type in setOf(NotificationType.Reply, NotificationType.Quote, NotificationType.Mention)
            FeedChip(
                label = if (postEvent) notification.actor else notification.title.ifBlank { stringResource(notification.type.labelRes) },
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
                onOpenAuthor = notification.actor.takeIf { it.isNotBlank() }?.let { name -> { onOpenUser(name) } },
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (postEvent) {
                        PostExcerpt(
                            notification.topicId, notification.floor, notification.excerpt,
                            notification.title.ifBlank { stringResource(notification.type.labelRes) },
                        )
                    }
                    AutoMarqueeText(
                        text = listOfNotNull(
                            notification.actor.takeIf { !postEvent && it.isNotBlank() },
                            stringResource(notification.type.labelRes).takeIf { notification.title.isNotBlank() },
                            notification.time,
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.postMetadataStyle,
                        color = scheme.onSurfaceVariant,
                    )
                    if (!postEvent && notification.excerpt.isNotBlank()) AutoMarqueeText(
                        text = notification.excerpt,
                        style = ChipText.subtitle,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
        }
        pageRetry(spec, request)
    }
}
