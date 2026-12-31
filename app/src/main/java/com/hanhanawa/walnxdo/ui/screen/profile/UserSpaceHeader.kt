package com.hanhanawa.walnxdo.ui.screen.profile

import android.text.format.DateUtils
import com.hanhanawa.walnxdo.data.forum.SummaryDto
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.DocumentFormat
import com.hanhanawa.walnxdo.model.ForumUser
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.CompactChipButton
import com.hanhanawa.walnxdo.ui.component.UserStatusLabel
import com.hanhanawa.walnxdo.ui.component.WearAvatar
import com.hanhanawa.walnxdo.ui.component.WearHtmlContent
import com.hanhanawa.walnxdo.ui.component.rememberAppContext

private val ProfileAvatarSize = 76.dp

// Both scroll distance and fade range are in pixels.
private const val ProfileFadeDistancePx = 200f

@Composable
internal fun UserSpaceBackground(
    listState: TransformingLazyColumnState,
    displayName: String,
    avatarPaletteKey: String,
    avatarImageKey: String?,
) {
    val background = MaterialTheme.colorScheme.background
    val gradient = remember(background) {
        Brush.verticalGradient(listOf(Color.Transparent, background))
    }
    Box(Modifier.fillMaxSize().clearAndSetSemantics {}) {
        WearAvatar(
            name = displayName,
            paletteKey = avatarPaletteKey,
            size = ProfileAvatarSize,
            imageKey = avatarImageKey,
            shape = RectangleShape,
            showFlair = false,
            modifier = Modifier.fillMaxSize().blur(48.dp).graphicsLayer { alpha = 0.6f },
        )
        Spacer(Modifier.fillMaxSize().background(gradient))
        Spacer(
            Modifier.fillMaxSize()
                .graphicsLayer {
                    val header = listState.layoutInfo.visibleItems.firstOrNull { it.key == "user-space-header" }
                    alpha = if (header == null) 1f else {
                        (-header.offset.toFloat() / ProfileFadeDistancePx).coerceIn(0f, 1f)
                    }
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }
                .background(background),
        )
    }
}

@Composable
internal fun UserSpaceHeader(
    user: ForumUser,
    displayName: String,
    avatarImageKey: String?,
    stats: SummaryDto?,
    bio: String,
    bioCooked: String?,
    location: String,
    website: String,
    isSelf: Boolean,
    isFollowing: Boolean,
    onOpenFollowers: () -> Unit,
    onOpenFollowing: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenMessages: () -> Unit,
) {
    val context = rememberAppContext()
    var bioExpanded by rememberSaveable(user.username) { mutableStateOf(false) }
    val hasMeta = location.isNotBlank() || website.isNotBlank()
    val hasStats = user.likesCount != null || user.daysVisited != null || user.topicsCount != null ||
        stats?.postCount != null || stats?.likesGiven != null || stats?.topicsEntered != null ||
        stats?.postsRead != null || stats?.timeRead != null || stats?.recentTimeRead != null ||
        stats?.bookmarkCount != null
    val avatarSize = when {
        bio.isNotBlank() && hasMeta && hasStats -> 64.dp
        bio.isNotBlank() || hasMeta || hasStats -> 68.dp
        else -> ProfileAvatarSize
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WearAvatar(
            name = displayName,
            size = avatarSize,
            userId = user.id,
            paletteKey = user.username,
            imageKey = avatarImageKey,
            description = context.getString(R.string.profile_avatar_of, displayName),
        )
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            AutoMarqueeText(
                text = displayName,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false),
            )
            user.trustLevel?.let { level ->
                Spacer(Modifier.width(4.dp))
                Badge(
                    text = context.getString(R.string.user_trust_level, level),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        UserStatusLabel(user.status)
        if (bio.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.Button,
                        onClickLabel = context.getString(if (bioExpanded) R.string.profile_collapse_bio else R.string.profile_expand_bio),
                    ) { bioExpanded = !bioExpanded }
                    .padding(horizontal = 4.dp),
            ) {
                if (bioExpanded && bioCooked != null) {
                    WearHtmlContent(bioCooked, insetByCard = true, format = DocumentFormat.HTML)
                    return@Box
                }
                AutoMarqueeText(
                    text = bio,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = if (bioExpanded) Int.MAX_VALUE else 1,
                )
            }
            Spacer(Modifier.height(2.dp))
        } else {
            Spacer(Modifier.height(4.dp))
        }
        val metaLine = listOf(location, website).filter { it.isNotBlank() }.joinToString(" · ")
        if (metaLine.isNotBlank()) {
            AutoMarqueeText(
                text = metaLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val counts = listOf(
                Triple(R.string.profile_followers, user.followers, onOpenFollowers),
                Triple(R.string.profile_following, user.following, onOpenFollowing),
            )
            counts.forEach { (label, value, open) ->
                Box(
                    modifier = Modifier.weight(1f).clip(MaterialTheme.shapes.small)
                        .clickable(
                            role = Role.Button, onClick = open,
                            onClickLabel = context.getString(
                                if (label == R.string.profile_followers) R.string.profile_view_followers else R.string.profile_view_following,
                            ),
                        ).heightIn(min = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AutoMarqueeText(
                        text = context.getString(label, value?.let(::formatStatValue) ?: "–"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        val counters = listOfNotNull(
            user.likesCount?.let { context.getString(R.string.profile_stats_likes, formatStatValue(it)) },
            user.daysVisited?.let { context.getString(R.string.profile_stats_visits, it) },
            user.topicsCount?.let { context.getString(R.string.profile_stats_topics, formatStatValue(it)) },
            stats?.postCount?.let { context.getString(R.string.profile_stats_replies, formatStatValue(it)) },
            stats?.likesGiven?.let { context.getString(R.string.profile_stats_given, formatStatValue(it)) },
            stats?.topicsEntered?.let { context.getString(R.string.profile_stats_opened, formatStatValue(it)) },
            stats?.postsRead?.let { context.getString(R.string.profile_stats_read, formatStatValue(it)) },
            stats?.timeRead?.let { context.getString(R.string.profile_stats_time, DateUtils.formatElapsedTime(it.toLong())) },
            stats?.recentTimeRead?.let { context.getString(R.string.profile_stats_recent, DateUtils.formatElapsedTime(it.toLong())) },
            stats?.bookmarkCount?.let { context.getString(R.string.profile_stats_bookmarks, formatStatValue(it)) },
        )
        BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
            val style = MaterialTheme.typography.bodySmall.copy(textAlign = TextAlign.Center)
            val measurer = rememberTextMeasurer()
            val rows = remember(counters, constraints.maxWidth, style, measurer) {
                buildList<String> {
                    for (stat in counters) {
                        val line = lastOrNull()?.let { "$it · $stat" }
                        if (line != null && measurer.measure(line, style, softWrap = false).size.width <= constraints.maxWidth) {
                            this[lastIndex] = line
                            continue
                        }
                        add(stat)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                rows.forEach { line ->
                    AutoMarqueeText(
                        text = line,
                        modifier = Modifier.fillMaxWidth(),
                        style = style,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        if (!isSelf && LocalForumActions.current.writable) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CompactChipButton(
                    label = context.getString(if (isFollowing) R.string.profile_following_state else R.string.profile_follow),
                    onClick = onToggleFollow, modifier = Modifier.weight(1f), height = 32.dp,
                )
                CompactChipButton(
                    label = context.getString(R.string.profile_send_pm),
                    onClick = onOpenMessages, modifier = Modifier.weight(1f), height = 32.dp,
                )
            }
        }
    }
}

private fun formatStatValue(value: Int): String = when {
    value >= 1000 -> "${value / 1000}.${(value % 1000) / 100}k"
    else -> value.toString()
}
