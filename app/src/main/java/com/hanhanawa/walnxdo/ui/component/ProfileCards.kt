package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

@Composable
internal fun TransformingLazyColumnItemScope.UserFeedChip(
    transformationSpec: TransformationSpec,
    username: String,
    displayName: String,
    description: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    unread: Boolean = false,
) {
    FeedChip(
        label = LocalForumStore.profileOverrides[username]?.displayName?.ifBlank { displayName } ?: displayName,
        author = username,
        transformationSpec = transformationSpec,
        onClick = onClick,
        onLongClick = onLongClick,
        openLabel = stringResource(R.string.notification_view_profile),
        actionsLabel = stringResource(R.string.user_actions),
        unread = unread,
    ) {
        AutoMarqueeText(
            text = description,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// Account entry
@Composable
fun TransformingLazyColumnItemScope.ProfileAccountCard(
    transformationSpec: TransformationSpec,
    username: String,
    userId: String,
    onClick: () -> Unit,
    avatarText: String = username,
    paletteKey: String = avatarText,
    imageKey: String? = null,
    onClickLabel: String = stringResource(R.string.profile_open_account),
) {
    val scheme = MaterialTheme.colorScheme
    val shape = ButtonDefaults.shape
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(
                role = Role.Button,
                onClickLabel = onClickLabel,
                onClick = onClick,
            ),
    ) {
        InfoCard(
            transformationSpec = transformationSpec,
            modifier = Modifier.heightIn(min = ButtonDefaults.Height),
            shape = shape,
            contentPadding = ButtonDefaults.ContentPadding,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ButtonDefaults.IconSpacing),
            ) {
                WearAvatar(
                    name = avatarText,
                    size = 36.dp,
                    paletteKey = paletteKey,
                    imageKey = imageKey,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    AutoMarqueeText(
                        text = username,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = scheme.primary,
                    )
                    AutoMarqueeText(
                        text = userId,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = onClickLabel,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
            }
        }
    }
}

@Composable
fun TransformingLazyColumnItemScope.ProfileMenuCard(
    transformationSpec: TransformationSpec,
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    SettingsJumpPageWidget(
        spec = transformationSpec,
        title = title,
        onClick = onClick,
        icon = icon,
    )
}
@Composable
fun TransformingLazyColumnItemScope.ProfileBadgeCard(
    transformationSpec: TransformationSpec,
    title: String,
    description: String,
    icon: ImageVector = Icons.Rounded.MilitaryTech,
) {
    val scheme = MaterialTheme.colorScheme
    InfoCard(
        transformationSpec = transformationSpec,
        modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Badge(
                    text = title,
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}
