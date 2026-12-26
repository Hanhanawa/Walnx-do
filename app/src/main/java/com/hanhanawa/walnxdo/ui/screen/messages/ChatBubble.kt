package com.hanhanawa.walnxdo.ui.screen.messages

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.ChatMessage
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.ReactionChip
import com.hanhanawa.walnxdo.ui.component.ReactionPillDefaults
import com.hanhanawa.walnxdo.ui.component.UserAvatar
import com.hanhanawa.walnxdo.ui.component.postMetadataStyle
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChatBubble(
    message: ChatMessage,
    sender: String?,
    isGroupChat: Boolean,
    showAvatar: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onReactionClick: (String) -> Unit,
    onReactionLongClick: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val mine = message.fromMe
    val avatarSlot = isGroupChat && !mine && AppPreferences.showAvatars
    val senderName = when {
        mine -> stringResource(R.string.msg_me)
        sender == null -> null
        else -> LocalForumStore.profileOverrides[sender]?.displayName?.takeIf { it.isNotBlank() }
            ?: LocalForumStore.users.firstOrNull { it.username == sender }?.displayName ?: sender
    }
    val reduced = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (selectionMode && !selected) 0.95f else 1f,
        animationSpec = if (reduced) snap() else tween(180),
        label = "message-scale",
    )
    val outline by animateColorAsState(
        targetValue = if (selected) scheme.primary else scheme.primary.copy(alpha = 0f),
        animationSpec = if (reduced) snap() else tween(150),
        label = "message-selection",
    )
    val marker: @Composable () -> Unit = {
        AnimatedContent(
            targetState = selected.takeIf { selectionMode },
            contentAlignment = if (mine) Alignment.BottomEnd else Alignment.BottomStart,
            transitionSpec = {
                if (reduced) return@AnimatedContent (EnterTransition.None togetherWith ExitTransition.None).using(null)
                (fadeIn(tween(140)) + scaleIn(tween(180), initialScale = 0.65f)) togetherWith
                    (fadeOut(tween(90)) + scaleOut(tween(130), targetScale = 0.65f))
            },
            label = "message-marker",
        ) { checked ->
            if (checked != null || avatarSlot) {
                Box(
                    modifier = Modifier.width(36.dp),
                    contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    if (checked != null) {
                        Icon(
                            imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (checked) scheme.primary else scheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp).padding(3.dp),
                        )
                        return@Box
                    }
                    if (showAvatar && sender != null) {
                        UserAvatar(sender, modifier = Modifier.clearAndSetSemantics {}, size = 30.dp)
                    }
                }
            }
        }
    }

    val selection = stringResource(if (selected) R.string.msg_selected else R.string.msg_not_selected)
    val shape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (mine) 16.dp else 4.dp,
        bottomEnd = if (mine) 4.dp else 16.dp,
    )
    val (container, foreground) = when {
        message.recalled -> scheme.surfaceContainerLow to scheme.onSurfaceVariant
        message.failed -> scheme.errorContainer to scheme.onErrorContainer
        mine -> scheme.primaryContainer to scheme.onPrimaryContainer
        else -> scheme.surfaceContainer to scheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.5.dp)
            .semantics {
                if (senderName != null) text = AnnotatedString(senderName)
                if (selectionMode) {
                    toggleableState = if (selected) ToggleableState.On else ToggleableState.Off
                    stateDescription = selection
                }
            }
            .combinedClickable(
                role = if (selectionMode) Role.Checkbox else Role.Button,
                onClickLabel = stringResource(if (selectionMode) R.string.msg_select_message else R.string.msg_message_actions),
                onLongClickLabel = stringResource(R.string.msg_long_click_message),
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!mine) marker()
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(min = 44.dp, max = 210.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(if (mine) 1f else 0f, 0.5f)
                }
                .clip(shape)
                .background(container)
                .border(1.5.dp, outline, shape)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) bubble@{
            val compactFailure = message.failed && LocalConfiguration.current.isScreenRound
            BubbleContent(message, foreground, compactFailure)
            if (message.recalled) return@bubble
            if (message.reactions.isNotEmpty()) {
                FlowRow(
                    modifier = if (selectionMode) Modifier.clearAndSetSemantics {} else Modifier,
                    horizontalArrangement = Arrangement.spacedBy(ReactionPillDefaults.RowHorizontalSpacing),
                    verticalArrangement = Arrangement.spacedBy(ReactionPillDefaults.RowVerticalSpacing),
                ) {
                    message.reactions.forEach { group ->
                        if (group.users.isEmpty()) return@forEach
                        ReactionChip(
                            emoji = group.emoji,
                            count = group.count,
                            mine = group.containsUser(LocalForumStore.currentUsername),
                            visualHeight = ReactionPillDefaults.ChatVisualHeight,
                            touchHeight = ReactionPillDefaults.TouchHeight,
                            horizontalPadding = ReactionPillDefaults.ChatHorizontalPadding,
                            containerColor = if (mine) scheme.surfaceContainerLow else null,
                            borderColor = if (mine) scheme.primary.copy(alpha = 0.55f) else null,
                            onClick = if (selectionMode) onClick else ({ onReactionClick(group.emoji) }),
                            onLongClick = if (selectionMode) onLongClick else ({ onReactionLongClick(group.emoji) }),
                        )
                    }
                }
            }
            if (message.failed) {
                Text(
                    text = stringResource(if (compactFailure) R.string.msg_send_failed_hint else R.string.msg_resend_hint),
                    modifier = Modifier.padding(top = 3.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = foreground,
                )
            }
        }
        if (mine) marker()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.BubbleContent(message: ChatMessage, foreground: Color, compactFailure: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val mine = message.fromMe
    val hasQuote = !message.recalled && (message.quotedContent.isNotBlank() || message.quotedSender.isNotBlank())
    if (hasQuote) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                .background(scheme.surfaceContainerLow, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(1.5.dp),
        ) {
            if (message.quotedSender.isNotBlank()) {
                AutoMarqueeText(
                    text = message.quotedSender,
                    style = typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                )
            }
            if (message.quotedContent.isNotBlank()) {
                AutoMarqueeText(
                    text = message.quotedContent,
                    maxLines = 3,
                    style = typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
    if (!message.recalled && message.attachmentLabel != null) {
        Row(
            modifier = Modifier.padding(bottom = 3.dp)
                .background(scheme.surfaceContainerHigh, MaterialTheme.shapes.small)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = when (message.attachmentKind) {
                    "photo" -> Icons.Rounded.PhotoCamera
                    "datetime" -> Icons.Rounded.Schedule
                    else -> Icons.Rounded.AttachFile
                },
                contentDescription = null,
                tint = scheme.onSurface,
                modifier = Modifier.size(14.dp),
            )
            AutoMarqueeText(message.attachmentLabel, style = typography.labelSmall, color = scheme.onSurface, maxLines = 2)
        }
    }

    val stamp = buildString {
        append(message.time)
        if (message.edited) append(stringResource(R.string.msg_edited_suffix))
        if (message.failed && !compactFailure) append(stringResource(R.string.msg_failed_suffix))
    }
    val body = when {
        !message.recalled -> message.text
        mine -> stringResource(R.string.msg_persist_recalled_me)
        else -> stringResource(R.string.msg_persist_recalled_other)
    }
    val inlineTime = !hasQuote && body.length in 1..4 && '\n' !in body && '\r' !in body
    val bodyStyle = typography.bodyMedium
    val metadata: @Composable (Modifier) -> Unit = { modifier ->
        if (message.pinned || stamp.isNotBlank()) {
            Row(
                modifier = modifier,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.pinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = stringResource(R.string.msg_pin_content_desc),
                        tint = foreground,
                        modifier = Modifier.size(11.dp),
                    )
                }
                AutoMarqueeText(
                    text = stamp,
                    style = typography.postMetadataStyle,
                    color = if (mine || message.failed) foreground else scheme.onSurfaceVariant,
                )
            }
        }
    }
    if (inlineTime) {
        // Wrap the timestamp below short messages when space is tight.
        FlowRow(
            modifier = Modifier.widthIn(min = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            itemVerticalAlignment = Alignment.Bottom,
        ) {
            Text(body, style = bodyStyle, color = foreground)
            metadata(Modifier.padding(bottom = 1.dp))
        }
        return
    }
    if (body.isNotBlank()) Text(body, style = bodyStyle, color = foreground)
    metadata(Modifier.align(Alignment.End).padding(top = 2.dp))
}
