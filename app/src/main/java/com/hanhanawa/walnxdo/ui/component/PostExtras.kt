package com.hanhanawa.walnxdo.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.PostBoost
import com.hanhanawa.walnxdo.model.PostBoostGroup
import com.hanhanawa.walnxdo.model.PostRelatedLink
import com.hanhanawa.walnxdo.model.groupBoostsByContent
import com.hanhanawa.walnxdo.ui.navigation.LocalWebLinks
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

private const val RelatedLinksMaxCollapsed = 5

private const val BoostCollapsedMaxLines = 2

private val BoostChipSpacing = 3.dp
private val BoostTouchHeight = PostCardDefaults.TouchSize
private val BoostVisualHeight = 40.dp
private val BoostAvatarSize = 20.dp
private val BoostAvatarStep = 10.dp
private val BoostChipStartPadding = 4.dp
private val BoostChipNoAvatarStartPadding = 8.dp
private val BoostChipEndPadding = 5.dp
private val BoostChipVerticalPadding = 3.dp
private val BoostChipItemSpacing = 3.dp
private val BoostCountHorizontalPadding = 4.dp
private val BoostArrowSize = 12.dp

private fun formatClicks(count: Int): String =
    if (count >= 1000) "${(count / 1000f * 10).toInt() / 10f}k" else count.toString()

// Related links
@Composable
fun PostLinksCard(
    links: List<PostRelatedLink>,
    onOpenForumLink: (PostRelatedLink) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val visibleLinks = remember(links) {
        links.filter { it.reflection && it.title.isNotBlank() && it.url.isNotBlank() }
            .distinctBy { it.url }
    }
    if (visibleLinks.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val uriHandler = LocalWebLinks.current
    var expanded by rememberSaveable(visibleLinks) { mutableStateOf(false) }
    var showAll by rememberSaveable(visibleLinks) { mutableStateOf(false) }
    val displayed = if (showAll || visibleLinks.size <= RelatedLinksMaxCollapsed) {
        visibleLinks
    } else {
        visibleLinks.take(RelatedLinksMaxCollapsed)
    }
    val reduced = LocalReduceMotion.current
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reduced) snap() else tween(180),
        label = "related-links-arrow",
    )
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.3f), shape)
            .clip(shape)
            .background(scheme.surfaceContainerLow.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = PostCardDefaults.TouchSize)
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(if (expanded) R.string.post_related_links_collapse else R.string.post_related_links_expand),
                ) { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PostCardDefaults.ActionSpacing),
        ) {
            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = scheme.primary,
            )
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PostCardDefaults.ActionSpacing),
            ) {
                AutoMarqueeText(
                    text = stringResource(R.string.post_related_links),
                    modifier = Modifier.weight(1f, fill = false),
                    color = scheme.primary,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                )
                Badge(
                    text = visibleLinks.size.toString(),
                    containerColor = scheme.primaryContainer.copy(alpha = 0.5f),
                    contentColor = scheme.primary,
                    style = MaterialTheme.typography.postMetadataStyle.copy(fontWeight = FontWeight.SemiBold),
                    horizontalPadding = 6.dp,
                    verticalPadding = 1.dp,
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(arrowRotation),
                tint = scheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = if (reduced) EnterTransition.None else expandVertically(tween(180), expandFrom = Alignment.Top),
            exit = if (reduced) ExitTransition.None else shrinkVertically(tween(180), shrinkTowards = Alignment.Top),
        ) {
            Column(Modifier.fillMaxWidth().animatePostExpansion(enabled = expanded)) {
                displayed.forEach { link ->
                    PostRelatedLinkRow(
                        link = link,
                        enabled = expanded,
                        onClick = {
                            if (link.internal) {
                                if (!onOpenForumLink(link)) {
                                    Toast.makeText(context, R.string.related_topic_unavailable, Toast.LENGTH_SHORT).show()
                                }
                            } else if (link.uri?.scheme in listOf("https", "http") && link.uri?.host != null) {
                                try {
                                    uriHandler.openUri(link.url)
                                } catch (_: Exception) {
                                    Toast.makeText(context, R.string.failure_link_open, Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, R.string.failure_link_open, Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                }
                if (!showAll && visibleLinks.size > RelatedLinksMaxCollapsed) {
                    val remaining = visibleLinks.size - RelatedLinksMaxCollapsed
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = PostCardDefaults.TouchSize)
                            .clickable(
                                enabled = expanded,
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.post_show_all_related_links_label),
                            ) { showAll = true }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(PostCardDefaults.ActionIconSize),
                            tint = scheme.primary,
                        )
                        Spacer(Modifier.width(4.dp))
                        AutoMarqueeText(
                            text = stringResource(R.string.post_show_all_related_links, remaining),
                            color = scheme.primary,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PostRelatedLinkRow(
    link: PostRelatedLink,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val secondary = link.summary?.takeIf { it.isNotBlank() } ?: link.domain
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = PostCardDefaults.TouchSize)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = stringResource(R.string.post_open_related_link, link.title),
                onClick = onClick,
            )
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Link,
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = scheme.onSurfaceVariant.copy(alpha = 0.65f),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            AutoMarqueeText(
                text = link.title,
                color = scheme.primary,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                maxLines = 2,
            )
            AutoMarqueeText(
                text = secondary,
                color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.postMetadataStyle,
            )
        }
        if (link.clicks > 0) {
            Box(
                modifier = Modifier
                    .clip(ButtonDefaults.shape)
                    .background(scheme.surfaceContainerHigh)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                AutoMarqueeText(
                    text = formatClicks(link.clicks),
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.postMetadataStyle,
                )
            }
        }
        Icon(
            imageVector = if (link.internal) Icons.AutoMirrored.Rounded.KeyboardArrowRight else Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = scheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
    }
}

@Composable
fun PostBoostList(
    boosts: List<PostBoost>,
    modifier: Modifier = Modifier,
    postId: Long = 0L,
    onOpenUser: (String) -> Unit = {},
    onReplyBoost: ((String, String) -> Unit)? = null,
    onFeedback: ((String) -> Unit)? = null,
    onAddBoost: (() -> Unit)? = null,
) {
    val groups = remember(boosts) { groupBoostsByContent(boosts) }
    if (groups.isEmpty()) return
    var showAllRows by rememberSaveable(boosts) { mutableStateOf(false) }
    var selectedContent by rememberSaveable(boosts) { mutableStateOf<String?>(null) }
    val showAvatars = AppPreferences.showAvatars
    AnimatedPostRows(showAllRows) { expanded, interactive ->
        BoostRows(
            groups = groups,
            modifier = modifier,
            expanded = expanded,
            chip = { group ->
                BoostChip(group, showAvatars, interactive) { selectedContent = group.content }
            },
            control = { BoostControlChip(expanded, interactive) { showAllRows = !expanded } },
            onAddBoost = onAddBoost,
            interactive = interactive,
        )
    }

    val selectedGroup = selectedContent?.let { content -> groups.firstOrNull { it.content == content } }
    if (selectedGroup != null) {
        BoostUsersDialog(
            group = selectedGroup,
            postId = postId,
            onDismiss = { selectedContent = null },
            onOpenUser = { username ->
                selectedContent = null
                onOpenUser(username)
            },
            onReplyBoost = onReplyBoost,
            onFeedback = { message ->
                selectedContent = null
                onFeedback?.invoke(message)
            },
        )
    }
}

// Keep the previous rows until the collapse ends.
@Composable
internal fun AnimatedPostRows(
    expanded: Boolean,
    content: @Composable (expanded: Boolean, interactive: Boolean) -> Unit,
) {
    if (LocalReduceMotion.current) {
        content(expanded, true)
        return
    }
    val expansion = updateTransition(expanded, label = "post rows")
    expansion.AnimatedContent(
        transitionSpec = {
            val duration = 180
            val change = if (targetState) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                fadeIn(snap(delayMillis = duration)) togetherWith ExitTransition.KeepUntilTransitionsFinished
            }
            change.using(SizeTransform { _, _ -> tween(duration) })
        },
    ) { showing ->
        content(showing, showing == expanded && showing == expansion.currentState)
    }
}

// Reserve room for both Expand and Post on the last line.
@Composable
private fun BoostRows(
    groups: List<PostBoostGroup>,
    modifier: Modifier,
    expanded: Boolean,
    chip: @Composable (PostBoostGroup) -> Unit,
    control: @Composable () -> Unit,
    onAddBoost: (() -> Unit)?,
    interactive: Boolean,
) {
    SubcomposeLayout(modifier.fillMaxWidth()) { bounds ->
        val loose = bounds.copy(minWidth = 0, minHeight = 0)
        val gap = BoostChipSpacing.roundToPx()
        val rows = mutableListOf(mutableListOf<Placeable>())
        var used = 0
        fun fits(item: Placeable) = used == 0 || used + gap + item.width <= bounds.maxWidth
        fun append(item: Placeable) {
            if (!fits(item)) {
                rows.add(mutableListOf())
                used = 0
            }
            if (used > 0) used += gap
            rows.last().add(item)
            used += item.width
        }
        var overflow = false
        for (group in groups) {
            val item = subcompose(group.content) { chip(group) }.single().measure(loose)
            if (rows.size == BoostCollapsedMaxLines && !fits(item)) {
                overflow = true
                if (!expanded) break
            }
            append(item)
        }
        val controlBounds = when {
            onAddBoost == null -> loose
            else -> loose.copy(maxWidth = (bounds.maxWidth - gap).coerceAtLeast(0) / 2)
        }
        val add = onAddBoost?.let { onClick ->
            subcompose(R.string.topic_boost_publish) {
                PostActionButton(
                    icon = Icons.Rounded.RocketLaunch,
                    label = stringResource(R.string.topic_boost_publish),
                    enabled = interactive,
                    onClick = onClick,
                )
            }.single().measure(controlBounds)
        }
        if (add != null && rows.size == BoostCollapsedMaxLines && !fits(add)) overflow = true
        if (overflow) {
            val button = subcompose(Unit, control).single().measure(controlBounds)
            val controlsWidth = button.width + (add?.let { gap + it.width } ?: 0)
            while (!expanded && used > 0 && used + gap + controlsWidth > bounds.maxWidth) {
                val row = rows.last()
                val last = row.removeAt(row.lastIndex)
                used -= last.width + if (row.isEmpty()) 0 else gap
            }
            append(button)
        }
        if (add != null) append(add)
        val heights = rows.map { row -> row.maxOf { it.height } }
        layout(bounds.maxWidth, heights.sum()) {
            var y = 0
            rows.forEachIndexed { i, row ->
                var x = 0
                row.forEach { item ->
                    item.placeRelative(x, y + (heights[i] - item.height) / 2)
                    x += item.width + gap
                }
                y += heights[i]
            }
        }
    }
}

@Composable
private fun BoostChip(
    group: PostBoostGroup,
    showAvatars: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val multi = group.count > 1
    val firstUser = group.users.first()
    CompactPillButton(
        onClick = onClick,
        enabled = enabled,
        onClickLabel = if (multi) stringResource(R.string.post_boost_view_multi, firstUser, group.count) else stringResource(R.string.post_boost_view_single, firstUser),
        shape = ButtonDefaults.shape,
        containerColor = scheme.surfaceContainerLow,
        contentColor = scheme.onSurface,
        onLongClick = onClick,
        visualHeight = BoostVisualHeight,
        touchHeight = BoostTouchHeight,
        horizontalPadding = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (showAvatars) BoostChipStartPadding else BoostChipNoAvatarStartPadding,
                end = BoostChipEndPadding,
                top = BoostChipVerticalPadding,
                bottom = BoostChipVerticalPadding,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BoostChipItemSpacing),
        ) {
            if (showAvatars) {
                if (multi) {
                    BoostAvatarStack(users = group.users)
                } else {
                    WearAvatar(
                        name = firstUser,
                        size = BoostAvatarSize,
                        description = stringResource(R.string.avatar_named, firstUser),
                    )
                }
            }
            AutoMarqueeText(
                text = group.content,
                modifier = Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurface,
            )
            if (multi) {
                Box(
                    modifier = Modifier
                        .background(scheme.surfaceContainerHigh, CircleShape)
                        .padding(horizontal = BoostCountHorizontalPadding, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AutoMarqueeText(
                        text = group.count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = scheme.onSurface,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(BoostArrowSize),
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BoostAvatarStack(users: List<String>) {
    val scheme = MaterialTheme.colorScheme
    val visible = users.take(3)
    val count = visible.size.coerceAtLeast(1)
    val totalWidth = BoostAvatarSize + BoostAvatarStep * (count - 1)
    Box(
        modifier = Modifier
            .width(totalWidth)
            .height(BoostAvatarSize),
    ) {
        visible.forEachIndexed { index, user ->
            WearAvatar(
                name = user,
                size = BoostAvatarSize,
                description = stringResource(R.string.avatar_named, user),
                modifier = Modifier.offset(x = BoostAvatarStep * index)
                    .border(1.5.dp, scheme.surfaceContainer, CircleShape),
            )
        }
    }
}

@Composable
private fun BoostControlChip(
    expanded: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val action = stringResource(if (expanded) R.string.post_boost_collapse else R.string.post_boost_expand)
    CompactPillButton(
        onClick = onClick,
        enabled = enabled,
        onClickLabel = action,
        shape = ButtonDefaults.shape,
        containerColor = scheme.surfaceContainerLow,
        contentColor = scheme.onSurfaceVariant,
        visualHeight = BoostVisualHeight,
        touchHeight = BoostTouchHeight,
        horizontalPadding = 0.dp,
    ) {
        Box(Modifier.size(BoostVisualHeight), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (expanded) Icons.AutoMirrored.Rounded.KeyboardArrowLeft else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = action,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

// Boost authors
@Composable
private fun BoostUsersDialog(
    group: PostBoostGroup,
    postId: Long,
    onDismiss: () -> Unit,
    onOpenUser: (String) -> Unit,
    onReplyBoost: ((String, String) -> Unit)?,
    onFeedback: (String) -> Unit,
) {
    val exit = key(group.content) {
        rememberDialogExit(onDismissRequest = onDismiss, onConfirm = onDismiss)
    }
    var selectedUser by remember(group.content) { mutableStateOf<String?>(null) }
    LongPressMenuPage(
        title = stringResource(R.string.post_boost_title, group.count),
        message = group.content,
        onDismissRequest = exit.cancel,
        modifier = exit.modifier,
    ) { spec ->
        val target = group.users.singleOrNull()
        if (target != null && onReplyBoost != null) {
            item(key = "boost-reply-action") {
                LongPressMenuButton(
                    transformationSpec = spec,
                    icon = Icons.AutoMirrored.Rounded.Reply,
                    label = stringResource(R.string.boost_reply_user, target),
                    onClick = {
                        onDismiss()
                        onReplyBoost(target, group.content)
                    },
                )
            }
        }
        items(group.users, key = { "boost-user-${it.lowercase()}" }) { username ->
            ReactionUserRow(
                transformationSpec = spec,
                username = username,
                trailingEmoji = if (username.equals(LocalForumStore.currentUsername, ignoreCase = true)) stringResource(R.string.post_boost_mine) else null,
                onClickLabel = stringResource(R.string.boost_user_actions, username),
                onClick = { selectedUser = username },
            )
        }
    }
    selectedUser?.let { username ->
        val isMine = username.equals(LocalForumStore.currentUsername, ignoreCase = true)
        val reported = LocalForumStore.isBoostReported(postId, username)
        val replyLabel = stringResource(R.string.post_reply)
        val boostDialogTitle = stringResource(R.string.post_boost_dialog_title, username)
        val quoteReplySecondary = stringResource(R.string.post_boost_quote_reply)
        val viewProfileLabel = stringResource(R.string.post_view_profile)
        val openProfileLabel = stringResource(R.string.post_open_profile, username)
        val recallLabel = stringResource(R.string.post_boost_recall)
        val recallSecondary = stringResource(R.string.post_boost_recall_secondary)
        val recallDone = stringResource(R.string.post_boost_recall_done)
        val reportAgainLabel = stringResource(R.string.post_boost_report_again)
        val reportLabel = stringResource(R.string.post_boost_report)
        val reportSecondary = stringResource(R.string.post_boost_report_secondary)
        val reportDone = stringResource(R.string.post_boost_report_done)
        ActionMenu(
            visible = true,
            title = boostDialogTitle,
            onDismiss = { selectedUser = null },
            actions = buildList {
                if (onReplyBoost != null) {
                    add(
                        DialogAction(
                            Icons.AutoMirrored.Rounded.Reply,
                            replyLabel,
                            quoteReplySecondary,
                        ) {
                            selectedUser = null
                            onDismiss()
                            onReplyBoost(username, group.content)
                        },
                    )
                }
                add(
                    DialogAction(Icons.Rounded.Person, viewProfileLabel, openProfileLabel) {
                        selectedUser = null
                        onDismiss()
                        onOpenUser(username)
                    },
                )
                if (isMine) {
                    add(
                        DialogAction(
                            Icons.AutoMirrored.Rounded.Undo,
                            recallLabel,
                            recallSecondary,
                            destructive = true,
                        ) {
                            LocalForumStore.recallBoostUser(postId, group.content, username)
                            selectedUser = null
                            onFeedback(recallDone)
                        },
                    )
                } else {
                    add(
                        DialogAction(
                            Icons.Rounded.Gavel,
                            if (reported) reportAgainLabel else reportLabel,
                            reportSecondary,
                        ) {
                            LocalForumStore.reportBoostUser(postId, username)
                            selectedUser = null
                            onFeedback(reportDone)
                        },
                    )
                }
            },
        )
    }
}
