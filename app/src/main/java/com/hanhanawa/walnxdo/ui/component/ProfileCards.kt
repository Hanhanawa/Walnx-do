package com.hanhanawa.walnxdo.ui.component

import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewInAr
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
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.model.ProfileBadge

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
            style = ChipText.subtitle,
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
    val showUserId = userId.isNotBlank()
    val avatarSize = if (showUserId) 32.dp else 40.dp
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
                    size = avatarSize,
                    paletteKey = paletteKey,
                    imageKey = imageKey,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    AutoMarqueeText(
                        text = username,
                        style = ChipText.title,
                        color = scheme.onSurface,
                    )
                    if (showUserId) {
                        AutoMarqueeText(
                            text = userId,
                            style = ChipText.subtitle,
                            color = scheme.onSurfaceVariant,
                        )
                    }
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
internal fun ProfileBadge.badgeIcon(): ImageVector {
    val symbol = icon?.removePrefix("fa-")?.removePrefix("far-")?.removePrefix("fas-")
    return when (symbol) {
        "user", "user-check" -> Icons.Rounded.Person
        "users", "user-group" -> Icons.Rounded.Groups
        "user-plus" -> Icons.Rounded.PersonAdd
        "user-pen", "id-card" -> Icons.Rounded.Badge
        "book", "book-open", "book-open-reader" -> Icons.AutoMirrored.Rounded.MenuBook
        "file-lines", "file-signature" -> Icons.AutoMirrored.Rounded.Article
        "pen", "pen-to-square", "pencil" -> Icons.Rounded.Edit
        "heart", "thumbs-up" -> Icons.Rounded.Favorite
        "link" -> Icons.Rounded.Link
        "share", "share-nodes" -> Icons.Rounded.Share
        "reply" -> Icons.AutoMirrored.Rounded.Reply
        "quote-right", "quote-left" -> Icons.Rounded.FormatQuote
        "comment", "comments" -> Icons.Rounded.Forum
        "flag" -> Icons.Rounded.Flag
        "at" -> Icons.Rounded.AlternateEmail
        "face-smile", "smile" -> Icons.Rounded.EmojiEmotions
        "cube" -> Icons.Rounded.ViewInAr
        "envelope" -> Icons.Rounded.Email
        "cake-candles", "birthday-cake" -> Icons.Rounded.Cake
        "star" -> Icons.Rounded.Star
        "rocket" -> Icons.Rounded.RocketLaunch
        "lightbulb" -> Icons.Rounded.Lightbulb
        "check", "square-check", "circle-check" -> Icons.Rounded.CheckCircle
        "trophy", "crown" -> Icons.Rounded.EmojiEvents
        "certificate" -> Icons.Rounded.Verified
        else -> when (slug) {
            "first-like", "welcome" -> Icons.Rounded.Favorite
            "reader" -> Icons.AutoMirrored.Rounded.MenuBook
            "first-quote" -> Icons.Rounded.FormatQuote
            "first-mention" -> Icons.Rounded.AlternateEmail
            "first-link" -> Icons.Rounded.Link
            "first-share" -> Icons.Rounded.Share
            "anniversary" -> Icons.Rounded.Cake
            else -> Icons.Rounded.MilitaryTech
        }
    }
}
