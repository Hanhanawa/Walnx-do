package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.compose.material.icons.rounded.BookmarkRemove
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.wear.compose.material3.LocalContentColor
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

private val solidFont = FontFamily(Font(R.font.fa_solid))

@Composable
internal fun SiteGlyph(glyph: String, style: TextStyle, color: Color) {
    Text(
        text = glyph,
        modifier = Modifier.clearAndSetSemantics {},
        style = style.copy(fontFamily = solidFont, fontWeight = FontWeight.Normal),
        color = color,
        maxLines = 1,
    )
}

@Composable
internal fun CategoryIcon(
    categoryId: Long?,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    color: Color = LocalContentColor.current,
) {
    if (categoryId == null) return
    val glyph = LocalForumStore.categoryIcons[categoryId] ?: return
    SiteGlyph(glyph, style, color)
}

@Composable
internal fun CategoryChoiceIcon(value: String) {
    CategoryIcon(value.toLongOrNull())
}

@Composable
internal fun TopicCategoryTag(category: String, categoryId: Long?, badgeStyle: TextStyle? = null) {
    if (category.isBlank()) return
    val scheme = MaterialTheme.colorScheme
    val style = badgeStyle ?: ChipText.subtitle
    val tagHeight = badgeStyle?.let { with(LocalDensity.current) { it.lineHeight.toDp() + 2.dp } }
    BarLabel(
        modifier = tagHeight?.let { Modifier.height(it) } ?: Modifier,
        containerColor = scheme.primary,
        shape = MaterialTheme.shapes.small,
        horizontalPadding = if (badgeStyle == null) 4.5.dp else 3.dp,
        verticalPadding = if (badgeStyle == null) 1.5.dp else 0.dp,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (badgeStyle == null) 3.dp else 2.dp),
        ) {
            CategoryIcon(categoryId, style, scheme.onPrimary)
            if (badgeStyle == null) {
                AutoMarqueeText(category, style = style, color = scheme.onPrimary)
                return@Row
            }
            Text(
                text = category,
                style = style,
                color = scheme.onPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TransformingLazyColumnItemScope.TopicInfoCard(
    spec: TransformationSpec,
    title: String,
    category: String,
    categoryId: Long?,
    tags: List<String>,
    qaMode: Boolean = false,
    pinned: Boolean = false,
    solvedCount: Int = 0,
    onLongClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val longPressActionLabel = stringResource(R.string.topic_info_actions)
    val longPressModifier = if (onLongClick != null) {
        Modifier
            .pointerInput(onLongClick) {
                detectTapGestures(onLongPress = { onLongClick() })
            }
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(longPressActionLabel) {
                        onLongClick()
                        true
                    },
                )
            }
    } else {
        Modifier
    }
    PostContentCard(transformationSpec = spec, modifier = longPressModifier) {
        if (category.isNotBlank() || qaMode || pinned) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TopicCategoryTag(category, categoryId)
                    if (qaMode) {
                        Badge(
                            text = stringResource(R.string.topic_badge_qa),
                            containerColor = scheme.tertiaryContainer,
                            contentColor = scheme.onTertiaryContainer,
                        )
                    }
                }
                if (pinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = stringResource(R.string.topic_badge_pinned),
                        modifier = Modifier.size(18.dp),
                        tint = scheme.primary,
                    )
                }
            }
        }
        AutoMarqueeText(
            text = title,
            modifier = Modifier.fillMaxWidth(),
            color = scheme.onSurface,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = Int.MAX_VALUE,
        )
        if (tags.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Marquee reports zero minimum width.
                val tagModifier = Modifier.width(IntrinsicSize.Max).fillMaxRowHeight()
                tags.forEach { tag ->
                    Badge(
                        text = "#$tag",
                        modifier = tagModifier,
                        style = ChipText.subtitle,
                        containerColor = scheme.secondaryContainer,
                        contentColor = scheme.onSecondaryContainer,
                        horizontalPadding = 4.5.dp,
                        verticalPadding = 1.5.dp,
                        shape = MaterialTheme.shapes.small,
                    )
                }
            }
        }
        if (solvedCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ButtonDefaults.shape)
                    .background(scheme.primaryContainer)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = scheme.onPrimaryContainer,
                )
                AutoMarqueeText(
                    text = stringResource(R.string.topic_solved_count, solvedCount),
                    modifier = Modifier.weight(1f),
                    color = scheme.onPrimaryContainer,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}

internal data class TopicHeading(
    val title: String,
    val category: String,
    val categoryId: Long?,
    val tags: List<String>,
    val author: String,
    val authorId: Long?,
)

@Composable
fun TransformingLazyColumnItemScope.TopicSummaryBar(
    topic: TopicSummary,
    transformationSpec: TransformationSpec,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    note: String? = null,
    state: String? = null,
    transformed: Boolean = true,
    highlightPinned: Boolean = false,
    showCategory: Boolean = true,
) {
    TopicSummaryBar(
        heading = TopicHeading(topic.title, topic.category, topic.categoryId, topic.tags, topic.author, topic.authorId),
        transformationSpec = transformationSpec,
        onClick = onClick,
        onLongClick = onLongClick,
        transformed = transformed,
        showCategory = showCategory,
        note = note,
        state = state,
        highlightPinned = highlightPinned,
    )
}

@Composable
internal fun TransformingLazyColumnItemScope.TopicSummaryBar(
    heading: TopicHeading,
    transformationSpec: TransformationSpec,
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
    transformed: Boolean,
    showCategory: Boolean,
    source: String? = null,
    note: String? = null,
    state: String? = null,
    highlightPinned: Boolean = false,
    openLabel: String = stringResource(R.string.feed_open_topic),
    actionsLabel: String = stringResource(R.string.feed_topic_actions),
) {
    FeedChip(
        label = heading.title,
        author = heading.author,
        authorId = heading.authorId,
        transformationSpec = transformationSpec,
        openLabel = openLabel,
        actionsLabel = actionsLabel,
        onClick = onClick,
        onLongClick = onLongClick,
        transformed = transformed,
        state = if (highlightPinned) stringResource(R.string.topic_badge_pinned) else state,
        pinned = highlightPinned,
    ) {
        val category = heading.category.takeIf { showCategory }.orEmpty()
        val badges = if (source == null) heading.tags else listOf(source) + heading.tags
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (badges.isNotEmpty() || category.isNotBlank()) {
                ChipSecondaryBadges(badges) { style -> TopicCategoryTag(category, heading.categoryId, style) }
            } else if (heading.author.isNotBlank()) {
                AutoMarqueeText(
                    heading.author, Modifier.fillMaxWidth(),
                    style = ChipText.subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!note.isNullOrBlank()) {
                Text(note, style = ChipText.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun TopicLongPressDialog(
    topic: TopicSummary,
    onDismiss: () -> Unit,
) {
    val writer = LocalForumActions.current
    val bookmarked = LocalForumStore.bookmarkedTopics.containsKey(topic.id)
    val readLaterNote = stringResource(R.string.topic_read_later)
    val readLater = LocalForumStore.readLaterTopics.containsKey(topic.id)
    ActionMenu(
        visible = true,
        title = stringResource(R.string.feed_topic_actions),
        onDismiss = onDismiss,
        actions = listOfNotNull(
            DialogAction(
                icon = if (bookmarked) Icons.Rounded.BookmarkRemove else Icons.Rounded.BookmarkAdd,
                label = stringResource(if (bookmarked) R.string.topic_bookmark_remove else R.string.topic_bookmark_add),
                secondaryText = stringResource(R.string.topic_bookmark_update),
            ) {
                writer.topicBookmark(topic.id)
            }.takeIf { writer.writable },
            if (bookmarked) {
                val archived = LocalForumStore.isTopicBookmarkArchived(topic.id)
                DialogAction(
                    icon = if (archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    label = stringResource(if (archived) R.string.bookmark_restore else R.string.bookmark_archive),
                ) { LocalForumStore.setTopicBookmarkArchived(topic.id, !archived) }
            } else null,
            DialogAction(
                icon = Icons.Rounded.Schedule,
                label = stringResource(when {
                    !readLater -> R.string.topic_read_later
                    writer.writable -> R.string.forum_mark_topic_read
                    else -> R.string.topic_read_later_remove
                }),
                secondaryText = stringResource(R.string.topic_read_later_sync),
            ) {
                writer.readLater(topic.id, readLaterNote.takeUnless { readLater })
            },
        ),
    )
}
