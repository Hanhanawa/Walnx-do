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
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.DocumentFormat
import com.hanhanawa.walnxdo.model.TopicPoll
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.ui.component.markdown.rememberNativeDocument
import com.hanhanawa.walnxdo.ui.state.LocalForumSections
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
    pinned: Boolean = false,
    authorId: Long? = null,
    subtitle: @Composable RowScope.() -> Unit,
) {
    val showAvatar = author.isNotBlank()
    val avatarSize = when {
        !showAvatar -> 16.dp
        unread || pinned || !state.isNullOrBlank() -> 32.dp
        else -> 36.dp
    }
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
        headlineColor = ChipText.titleColor,
        leadingContent = if (!showAvatar && !pinned) null else ({
            Box {
                if (showAvatar) {
                    val enabled = LocalAvatarFetchEnabled.current
                    var loadAvatar by remember(authorId, author) { mutableStateOf(false) }
                    val avatar = when {
                        !enabled || loadAvatar || !LocalScreenIsActive.current -> Modifier
                        LocalScreenListState.current?.isScrollInProgress == true -> Modifier
                        else -> Modifier.onVisibilityChanged(minDurationMs = 180, minFractionVisible = 0.5f) { visible ->
                            if (visible) loadAvatar = true
                        }
                    }
                    CompositionLocalProvider(
                        LocalPageLoad provides null,
                        LocalAvatarFetchEnabled provides (enabled && loadAvatar),
                    ) {
                        UserAvatar(
                            username = author,
                            userId = authorId,
                            size = avatarSize,
                            modifier = onOpenAuthor?.let { open ->
                                avatar.clip(CircleShape).clickable(
                                    role = Role.Button,
                                    onClickLabel = stringResource(R.string.action_view_profile, author),
                                    onClick = open,
                                )
                            } ?: avatar,
                        )
                    }
                }
                if (unread && showAvatar) {
                    Spacer(Modifier.align(Alignment.TopEnd).size(8.dp).background(MaterialTheme.colorScheme.error, CircleShape))
                }
                if (pinned) {
                    val scheme = MaterialTheme.colorScheme
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.TopStart).size(16.dp)
                            .background(scheme.primary, CircleShape).padding(2.dp),
                        tint = scheme.onPrimary,
                    )
                }
            }
        }),
        secondaryLabelContent = if (!unread || showAvatar) subtitle else ({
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
    highlightPinned: Boolean = false,
    showCategory: Boolean = true,
    describeState: (TopicSummary) -> String? = { null },
) {
    items(topics, key = key, contentType = { "feed-topic" }) { topic ->
        TopicSummaryBar(
            topic = topic,
            transformationSpec = transformationSpec,
            state = describeState(topic),
            highlightPinned = highlightPinned && topic.pinned,
            showCategory = showCategory,
            onClick = { onOpenTopic(topic.id) },
            onLongClick = { onLongClick(topic) },
        )
    }
}

@Composable
internal fun PostExcerpt(
    topicId: Long,
    floor: Int,
    excerpt: String,
    fallback: String,
    modifier: Modifier = Modifier,
    source: TopicPost? = null,
) {
    val sections = LocalForumSections.current
    val loaded = LocalForumStore.topicDetails[topicId]?.posts?.firstOrNull { it.floor == floor }
    val post = loaded ?: source?.takeIf {
        it.content.isNotBlank() || it.attachments.isNotEmpty() || it.oneboxes.isNotEmpty()
    }
    val text = when {
        loaded == null && excerpt.isNotBlank() -> excerpt
        post != null -> {
            val document = rememberNativeDocument(post.content, isMarkdown = post.format == DocumentFormat.MARKDOWN)
            remember(document, post) {
                document?.replyExcerpt().orEmpty()
                    .ifBlank { post.attachments.firstOrNull()?.name.orEmpty() }
                    .ifBlank { post.oneboxes.firstOrNull()?.title.orEmpty() }
            }
        }
        else -> sections.excerpt(topicId, floor)
    }
    val load = when {
        text != null -> Modifier
        LocalPageLoad.current?.waiting == true -> {
            val request = sections.excerptRequest(topicId, floor)
            AwaitPageResource(request.pageLoading())
            LaunchedEffect(request) { request.open() }
            Modifier
        }
        else -> Modifier.onVisibilityChanged { visible ->
            if (visible) sections.excerptRequest(topicId, floor).open()
        }
    }
    AutoMarqueeText(
        text = text?.takeIf { it.isNotBlank() } ?: fallback,
        modifier = modifier.then(load),
        style = postPreviewStyle(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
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
    val summary = topic.excerpt.takeIf { isTopic }.orEmpty()
    val openLabel = stringResource(if (isTopic) R.string.profile_open_topic else R.string.profile_open_reply)
    FeedChip(
        label = post.author,
        author = post.author,
        authorId = post.userId,
        transformationSpec = transformationSpec,
        openLabel = openLabel,
        onClick = onClick,
        onLongClick = onLongClick,
        subtitle = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PostExcerpt(topic.id, post.floor, summary, topic.title, Modifier.fillMaxWidth(), source = post)
                if (!boost.isNullOrBlank()) {
                    AutoMarqueeText(boost, style = ChipText.subtitle, color = scheme.onSurface)
                    return@Column
                }
                if (likeCount > 0) {
                    AutoMarqueeText(
                        stringResource(R.string.profile_summary_likes, likeCount),
                        style = MaterialTheme.typography.postMetadataStyle,
                        color = scheme.onSurfaceVariant,
                    )
                }
                if (likedBy != null) LikeMarker(likedBy)
                if (reactions.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        reactions.forEach { ReactionEmoji(it) }
                    }
                }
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
        WearAvatar(
            name = LocalForumStore.profileOverrides[actor]?.displayName?.ifBlank { actor } ?: actor,
            paletteKey = actor,
            imageKey = LocalForumStore.profileAvatarImages[actor],
            size = PostCardDefaults.PreviewAvatarSize,
        )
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
    val status = stringResource(
        when {
            poll.closed -> R.string.topic_poll_closed
            poll.selected.isNotEmpty() -> R.string.topic_poll_voted
            poll.rating -> R.string.topic_poll_rating
            else -> R.string.profile_poll_label
        },
    )
    val caption = poll.total?.let { stringResource(R.string.profile_poll_count, status, it) } ?: status
    val action = stringResource(if (expanded) R.string.profile_poll_collapse else R.string.profile_poll_expand)
    FeedChip(
        label = poll.question.ifBlank { topic.title },
        author = topic.author,
        authorId = topic.authorId,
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
                Box(Modifier.weight(1f)) {
                    val tags = topic.tags.filter { it.isNotBlank() && it != topic.category }.distinct()
                    ChipSecondaryBadges(listOf(caption) + tags) { style ->
                        TopicCategoryTag(topic.category, topic.categoryId, style)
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
