package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.PrefValues

internal object PostCardDefaults {
    val TouchSize = 48.dp
    val ActionSpacing = 6.dp
    val ActionIconSize = 14.dp
    val PreviewAvatarSize = 20.dp

    val horizontalPadding get() = if (AppPreferences.contentWidth == PrefValues.WidthFull) 8.dp else 12.dp
    val verticalPadding = 12.dp
    val contentPadding get() = PaddingValues(horizontalPadding, verticalPadding)

    val spacing
        get() = when (AppPreferences.contentDensity) {
            PrefValues.DensityCompact -> 4.dp
            PrefValues.DensityLoose -> 12.dp
            else -> 8.dp
        }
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
        contentPadding = PostCardDefaults.contentPadding,
        verticalArrangement = Arrangement.spacedBy(PostCardDefaults.spacing),
        content = content,
    )
}

@Composable
internal fun PostAuthorRow(post: TopicPost, modifier: Modifier = Modifier) {
    PostAuthorRow(
        author = post.author,
        floor = post.floor,
        time = post.time,
        isOp = post.isOp,
        editLabel = when {
            post.editCount > 1 -> stringResource(R.string.post_edited_count, post.editCount)
            post.editCount == 1 -> stringResource(R.string.post_edited)
            else -> null
        },
        modifier = modifier,
    )
}

@Composable
internal fun PostAuthorRow(
    author: String,
    modifier: Modifier = Modifier,
    floor: Int = 0,
    time: String = "",
    isOp: Boolean = false,
    editLabel: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val metadata = listOfNotNull(
        "#$floor".takeIf { floor > 0 },
        time.takeIf { it.isNotBlank() },
        editLabel,
    ).joinToString(" · ")
    Row(
        modifier = Modifier.fillMaxWidth().then(modifier)
            .defaultMinSize(minHeight = PostCardDefaults.TouchSize).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (AppPreferences.showAvatars) {
            WearAvatar(
                name = author,
                size = 32.dp,
                description = stringResource(R.string.avatar_named, author),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AutoMarqueeText(
                    text = author,
                    modifier = Modifier.weight(1f, fill = false),
                    color = scheme.onSurfaceVariant,
                    style = if (floor == 1) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                )
                if (AppPreferences.showBadges && isOp) {
                    Badge(
                        text = stringResource(R.string.post_op_badge),
                        horizontalPadding = 5.dp,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        containerColor = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer,
                    )
                }
            }
            if (metadata.isNotEmpty()) {
                AutoMarqueeText(
                    text = metadata,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.postMetadataStyle,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}