package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.TopicPoll
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.ui.component.markdown.rememberNativeDocument
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

@Composable
internal fun TransformingLazyColumnItemScope.FeedChip(
    label: String,
    author: String,
    transformationSpec: TransformationSpec,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onOpenAuthor: (() -> Unit)? = null,
    transformed: Boolean = true,
    openLabel: String = stringResource(R.string.feed_open_topic),
    actionsLabel: String = stringResource(R.string.feed_topic_actions),
    state: String? = null,
    unread: Boolean = false,
    subtitle: @Composable RowScope.() -> Unit,
) {
    val description = if (unread) stringResource(R.string.notif_unread) else state
    val interaction = onClick?.let {
        Modifier.combinedClickable(
            role = Role.Button,
            onClickLabel = openLabel,
            onLongClickLabel = actionsLabel.takeIf { onLongClick != null },
            onClick = it,
            onLongClick = onLongClick,
        )
    } ?: Modifier
    val padding = if (transformed) {
        Modifier.minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
    } else Modifier
    Chip(
        transformationSpec = transformationSpec,
        transformed = transformed,
        label = label,
        marqueeHeadline = true,
        leadingContent = if (!AppPreferences.showAvatars) null else ({
            UserAvatar(
                username = author,
                modifier = onOpenAuthor?.let { open ->
                    Modifier.clip(CircleShape).clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.action_view_profile, author),
                        onClick = open,
                    )
                } ?: Modifier,
            )
        }),
        secondaryLabelContent = if (!unread) subtitle else ({
            Row(Modifier.weight(1f), content = subtitle)
            Spacer(
                Modifier.align(Alignment.Bottom).padding(start = 4.dp, bottom = 3.dp)
                    .size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
            )
        }),
        modifier = modifier
            .fillMaxWidth()
            .then(padding)
            .then(if (description == null) Modifier else Modifier.semantics { stateDescription = description })
            .then(interaction),
    )
}

internal fun TransformingLazyColumnScope.topicFeedItems(
    topics: List<TopicSummary>,
    transformationSpec: TransformationSpec,
    onOpenTopic: (Long) -> Unit,
    onLongClick: (TopicSummary) -> Unit,
    key: (TopicSummary) -> Any = { it.id },
    describeState: (TopicSummary) -> String? = { null },
) {
    items(topics, key = key) { topic ->
        TopicSummaryBar(
            topic = topic,
            transformationSpec = transformationSpec,
            state = describeState(topic),
            onClick = { onOpenTopic(topic.id) },
            onLongClick = { onLongClick(topic) },
        )
    }
}

@Composable
internal fun TransformingLazyColumnItemScope.ProfilePostChip(
    topic: TopicSummary,
    post: TopicPost,
    transformationSpec: TransformationSpec,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    likedBy: String? = null,
    reactions: List<String> = emptyList(),
    boost: String? = null,
    likeCount: Int = 0,
) {
    val scheme = MaterialTheme.colorScheme
    val isTopic = post.floor == 1
    val summary = if (isTopic && post.id !in LocalForumStore.editedBodies) topic.excerpt.trim() else ""
    val preview = if (summary.isNotBlank()) {
        summary
    } else {
        val document = rememberNativeDocument(post.markdown, isMarkdown = true)
        remember(document, post) {
            document?.replyExcerpt()
                ?.ifBlank { post.attachments.firstOrNull()?.name.orEmpty() }
                ?.ifBlank { post.oneboxes.firstOrNull()?.title.orEmpty() }
        }
    }
    val excerpt = preview?.ifBlank { stringResource(R.string.post_no_excerpt) }.orEmpty()
    val openLabel = stringResource(if (isTopic) R.string.profile_open_topic else R.string.profile_open_reply)
    FeedChip(
        label = LocalForumStore.editedTitles[topic.id] ?: topic.title,
        author = post.author,
        transformationSpec = transformationSpec,
        openLabel = openLabel,
        onClick = onClick,
        onLongClick = onLongClick,
        subtitle = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (boost != null) {
                    AutoMarqueeText(excerpt, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Rounded.RocketLaunch, null, Modifier.size(14.dp), tint = scheme.primary)
                        AutoMarqueeText(
                            text = stringResource(R.string.profile_tab_boosts),
                            style = MaterialTheme.typography.postMetadataStyle,
                            color = scheme.primary,
                        )
                        AutoMarqueeText(
                            text = boost,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurface,
                        )
                    }
                    return@Column
                }
                val meta = listOfNotNull(
                    post.time,
                    likeCount.takeIf { it > 0 }?.let { stringResource(R.string.profile_summary_likes, it) },
                ).filter { it.isNotBlank() }.joinToString(" · ")
                if (topic.category.isNotBlank() || meta.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        TopicCategoryTag(topic.category, inFeed = true)
                        if (meta.isNotBlank()) {
                            AutoMarqueeText(meta, style = MaterialTheme.typography.postMetadataStyle, color = scheme.onSurfaceVariant)
                        }
                    }
                }
                if (likedBy != null) LikeMarker(likedBy)
                if (reactions.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        reactions.forEach { ReactionEmoji(it) }
                    }
                }
                AutoMarqueeText(
                    text = excerpt,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurface,
                    maxLines = 2,
                )
            }
        },
    )
}

@Composable
private fun LikeMarker(actor: String) {
    val description = stringResource(R.string.profile_like_actor, actor)
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.tertiary,
        )
        if (AppPreferences.showAvatars) {
            WearAvatar(
                name = LocalForumStore.profileOverrides[actor]?.displayName?.ifBlank { actor } ?: actor,
                paletteKey = actor,
                imageKey = LocalForumStore.profileAvatarImages[actor],
                size = PostCardDefaults.PreviewAvatarSize,
            )
        }
    }
}

// Show the vote count only when the poll allows results.
@Composable
internal fun TransformingLazyColumnItemScope.ProfilePollChip(
    topic: TopicSummary,
    poll: TopicPoll,
    transformationSpec: TransformationSpec,
    expanded: Boolean,
    onToggle: () -> Unit,
    onLongClick: () -> Unit,
) {
    val snapshot = poll.snapshot(topic.id)
    val status = stringResource(
        when {
            poll.closed -> R.string.topic_poll_closed
            snapshot.hasVoted -> R.string.topic_poll_voted
            poll.rating -> R.string.topic_poll_rating
            else -> R.string.profile_poll_label
        },
    )
    val caption = snapshot.visibleTotal?.let { stringResource(R.string.profile_poll_count, status, it) } ?: status
    val action = stringResource(if (expanded) R.string.profile_poll_collapse else R.string.profile_poll_expand)
    FeedChip(
        label = topic.title,
        author = topic.author,
        transformationSpec = transformationSpec,
        openLabel = action,
        onClick = onToggle,
        onLongClick = onLongClick,
        subtitle = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (AppPreferences.showBadges) TopicCategoryTag(topic.category, inFeed = true)
                Box(Modifier.weight(1f)) {
                    if (AppPreferences.showBadges) {
                        val tags = topic.tags.filter { it.isNotBlank() && it != topic.category }.distinct()
                        ChipSecondaryBadges(listOf(caption) + tags)
                    } else {
                        AutoMarqueeText(
                            text = caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.postMetadataStyle,
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = action,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}
