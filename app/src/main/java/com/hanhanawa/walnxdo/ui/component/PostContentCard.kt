package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.hanhanawa.walnxdo.model.UserStatus
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.PostBadge
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

internal object PostCardDefaults {
    val TouchSize = 48.dp
    val ActionDiameter = 36.dp
    val ActionSpacing = 6.dp
    val ActionIconSize = 14.dp
    val PreviewAvatarSize = 20.dp

    val horizontalPadding = 12.dp
    val spacing = 4.dp
    val controlPadding get() = spacing / 2
}

@Composable
internal fun TransformingLazyColumnItemScope.PostContentCard(
    transformationSpec: TransformationSpec,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = CardDefaults.shape
    val cardModifier = modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding)
    InfoCard(
        transformationSpec = transformationSpec,
        modifier = if (onClick == null) cardModifier else {
            cardModifier.clip(shape).clickable(role = Role.Button, onClickLabel = stringResource(R.string.feed_open_topic), onClick = onClick)
        },
        shape = shape,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        verticalArrangement = Arrangement.spacedBy(PostCardDefaults.spacing),
        content = content,
    )
}

@Composable
internal fun UserStatusLabel(
    status: UserStatus?,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodySmall,
) {
    val label = status?.label?.trim()?.takeIf(String::isNotBlank) ?: return
    val markerEnd = label.indexOfFirst(Char::isLetterOrDigit).let { if (it < 0) label.length else it }
    val marker = label.substring(0, markerEnd).trim().takeIf { value ->
        value.isNotBlank() && value.any { it.isSurrogate() || it.category == CharCategory.OTHER_SYMBOL }
    } ?: return
    val endsAt = status.endsAtMillis
    if (endsAt != null) {
        var expired by remember(endsAt) { mutableStateOf(endsAt <= System.currentTimeMillis()) }
        if (expired) return
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        LaunchedEffect(lifecycle, endsAt) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                delay((endsAt - System.currentTimeMillis()).milliseconds)
                expired = true
            }
        }
    }
    AutoMarqueeText(marker, modifier = modifier, style = style, color = MaterialTheme.colorScheme.primary)
}

@Composable
internal fun PostAuthorRow(post: TopicPost, modifier: Modifier = Modifier) {
    val profile = LocalForumStore.user(post.author)?.takeIf { it.id != null && it.id == post.userId }
    val displayName = post.displayName?.takeIf { it.isNotBlank() } ?: post.author
    val roleIcon = when {
        post.admin || post.moderator -> Icons.Rounded.Shield
        post.staff -> Icons.Rounded.Verified
        else -> null
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(PostCardDefaults.spacing),
            verticalAlignment = Alignment.Top,
        ) {
            PostAuthorRow(
                author = post.author,
                displayName = displayName,
                userId = post.userId,
                status = post.userStatus ?: profile?.status,
                userTitle = post.userTitle,
                badges = post.badges,
                roleIcon = roleIcon,
                isTopic = post.floor == 1,
                floor = post.floor,
                editCount = post.editCount,
                metadataOutside = true,
                modifier = Modifier.weight(1f).then(modifier),
            )
            PostMetadata(floor = post.floor, time = "", editCount = post.editCount)
        }
    }
}

@Composable
internal fun PostAuthorRow(
    author: String,
    modifier: Modifier = Modifier,
    displayName: String? = null,
    userId: Long? = null,
    isTopic: Boolean = false,
    floor: Int = 0,
    time: String = "",
    editCount: Int = 0,
    metadataOutside: Boolean = false,
    floorHint: String = "",
    status: UserStatus? = null,
    userTitle: String? = null,
    badges: List<PostBadge> = emptyList(),
    roleIcon: ImageVector? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val shownName = displayName?.takeIf { it.isNotBlank() } ?: author
    val hasHandle = author.isNotBlank()
    val secondaryDetails = userTitle?.takeIf { it.isNotBlank() }.orEmpty()
    val secondaryLine = listOfNotNull(
        "@${author.removePrefix("@")}".takeIf { hasHandle },
        secondaryDetails.takeIf(String::isNotBlank),
    ).joinToString(" · ")
    val hasSecondaryLine = secondaryLine.isNotBlank() || badges.isNotEmpty() || floorHint.isNotBlank()
    val avatarSize = when {
        isTopic && !hasSecondaryLine -> 40.dp
        isTopic -> 36.dp
        else -> 32.dp
    }
    val authorStyle = when {
        isTopic -> typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)
        else -> typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, lineHeight = 18.sp)
    }
    val detailStyle = typography.postMetadataStyle.copy(fontWeight = FontWeight.Normal, lineHeight = 12.sp)
    Row(
        modifier = modifier.fillMaxWidth()
            .defaultMinSize(minHeight = PostCardDefaults.TouchSize)
            .padding(vertical = PostCardDefaults.controlPadding),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        WearAvatar(
            name = author,
            userId = userId,
            size = avatarSize,
            description = stringResource(R.string.avatar_named, author),
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f).heightIn(min = avatarSize),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    AutoMarqueeText(
                        text = shownName,
                        modifier = Modifier.weight(1f, fill = false),
                        color = scheme.onSurface,
                        style = authorStyle,
                    )
                    roleIcon?.let { icon ->
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = scheme.primary,
                        )
                    }
                    UserStatusLabel(status = status, style = detailStyle)
                }
                if (secondaryLine.isNotBlank()) {
                    AutoMarqueeText(
                        text = secondaryLine,
                        modifier = Modifier.fillMaxWidth(),
                        color = scheme.onSurfaceVariant,
                        style = detailStyle,
                    )
                }
                if (badges.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        badges.mapNotNull { badge ->
                            badge.glyph?.let { glyph -> badge to glyph }
                        }.forEach { (badge, glyph) ->
                            val color = when (badge.badgeTypeId) {
                                1 -> Color(0xFFE5A100)
                                2 -> Color(0xFF9A9A9A)
                                3 -> Color(0xFFCD7F32)
                                else -> scheme.onSurfaceVariant
                            }
                            SiteGlyph(
                                glyph = glyph,
                                style = detailStyle.copy(fontSize = 12.sp, lineHeight = 12.sp),
                                color = color,
                            )
                        }
                    }
                }
                if (floorHint.isNotBlank()) {
                    AutoMarqueeText(
                        text = floorHint,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.postMetadataStyle,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            if (!metadataOutside) PostMetadata(floor = floor, time = time, editCount = editCount)
        }
    }
}

@Composable
private fun PostMetadata(floor: Int, time: String, editCount: Int) {
    if (floor <= 0 && time.isBlank() && editCount <= 0) return
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val metadataStyle = typography.postMetadataStyle.copy(fontWeight = FontWeight.Normal)
    Column(
        modifier = Modifier
            .width(56.dp)
            .padding(top = PostCardDefaults.controlPadding),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(PostCardDefaults.controlPadding),
    ) {
        if (time.isNotBlank()) {
            Text(
                text = time,
                modifier = Modifier.width(56.dp),
                style = metadataStyle,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
            )
        }
        if (floor > 0) {
            Text(
                text = "#$floor",
                modifier = Modifier.width(56.dp),
                style = metadataStyle,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                textAlign = TextAlign.End,
            )
        }
        if (editCount > 0) {
            Text(
                text = if (editCount == 1) stringResource(R.string.post_edited)
                else stringResource(R.string.post_edited_count, editCount),
                modifier = Modifier.width(56.dp),
                style = metadataStyle,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
internal fun PostTime(time: String) {
    if (time.isBlank()) return
    Text(
        text = time,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.labelSmall,
        fontSize = 10.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
    )
}
