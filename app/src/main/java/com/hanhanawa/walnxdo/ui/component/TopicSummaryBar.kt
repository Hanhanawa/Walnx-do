package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

@Composable
internal fun TopicCategoryTag(category: String, inFeed: Boolean = false) {
    if (category.isBlank()) return
    val scheme = MaterialTheme.colorScheme
    val style = if (inFeed) MaterialTheme.typography.postMetadataStyle else MaterialTheme.typography.labelSmall
    if (inFeed && !AppPreferences.showBadges) {
        AutoMarqueeText(category, modifier = Modifier.widthIn(max = 64.dp), style = style, color = scheme.onSurfaceVariant)
        return
    }
    BarLabel(
        containerColor = scheme.primary,
        shape = MaterialTheme.shapes.small,
        horizontalPadding = 4.5.dp,
        verticalPadding = 1.5.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (inFeed) {
                Icon(Icons.Rounded.Category, null, Modifier.size(12.dp), tint = scheme.onPrimary)
            }
            AutoMarqueeText(
                text = category,
                modifier = if (inFeed) Modifier.widthIn(max = 64.dp) else Modifier,
                style = style,
                color = scheme.onPrimary,
            )
        }
    }
}

@Composable
fun TransformingLazyColumnItemScope.TopicSummaryBar(
    topic: TopicSummary,
    transformationSpec: TransformationSpec,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    note: String? = null,
    state: String? = null,
    transformed: Boolean = true,
) {
    FeedChip(
        label = LocalForumStore.editedTitles[topic.id] ?: topic.title,
        author = topic.author,
        transformationSpec = transformationSpec,
        onClick = onClick,
        onLongClick = onLongClick,
        transformed = transformed,
        state = state,
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                TopicCategoryTag(topic.category, inFeed = true)
                if (AppPreferences.showBadges && topic.tags.isNotEmpty()) {
                    Box(Modifier.weight(1f)) { ChipSecondaryBadges(topic.tags) }
                }
            }
            if (!note.isNullOrBlank()) {
                Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun TopicLongPressDialog(
    topic: TopicSummary,
    onDismiss: () -> Unit,
) {
    val bookmarked = LocalForumStore.bookmarkedTopics.containsKey(topic.id)
    val readLaterNote = stringResource(R.string.topic_read_later)
    val readLater = LocalForumStore.readLaterTopics.containsKey(topic.id)
    ActionMenu(
        visible = true,
        title = stringResource(R.string.feed_topic_actions),
        onDismiss = onDismiss,
        actions = listOfNotNull(
            DialogAction(
                icon = if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                label = stringResource(if (bookmarked) R.string.topic_bookmark_remove else R.string.topic_bookmark_add),
                secondaryText = stringResource(R.string.topic_bookmark_update),
            ) {
                if (bookmarked) LocalForumStore.removeTopicBookmark(topic.id)
                else LocalForumStore.saveTopicBookmark(topic.id)
            },
            if (bookmarked) {
                val archived = LocalForumStore.isTopicBookmarkArchived(topic.id)
                DialogAction(
                    icon = if (archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    label = stringResource(if (archived) R.string.bookmark_restore else R.string.bookmark_archive),
                ) { LocalForumStore.setTopicBookmarkArchived(topic.id, !archived) }
            } else null,
            DialogAction(
                icon = Icons.Rounded.Schedule,
                label = stringResource(if (readLater) R.string.topic_read_later_remove else R.string.topic_read_later),
                secondaryText = stringResource(R.string.topic_read_later_sync),
            ) {
                if (readLater) {
                    LocalForumStore.readLaterTopics.remove(topic.id)
                    LocalForumStore.unreadTopics.remove(topic.id)
                } else {
                    LocalForumStore.readLaterTopics[topic.id] = readLaterNote
                    LocalForumStore.unreadTopics[topic.id] = true
                }
            },
        ),
    )
}