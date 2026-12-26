package com.hanhanawa.walnxdo.ui.component

import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.border
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.PostAttachment
import com.hanhanawa.walnxdo.model.PostOnebox
import com.hanhanawa.walnxdo.model.PostRelatedLink
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.ui.navigation.LocalWebLinks
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

@Composable
internal fun Modifier.animatePostExpansion(enabled: Boolean = true): Modifier =
    if (enabled && !LocalReduceMotion.current) animateContentSize(tween(180)) else this

@Composable
private fun CollapsibleMarkdown(
    markdown: String,
    onOpenMermaid: ((String) -> Unit)?,
    startExpanded: Boolean,
    headingAnchor: HeadingAnchor?,
    itemKey: String,
) {
    val collapseEnabled = AppPreferences.collapseLongPosts
    val resize = LocalPostResize.current
    DisposableEffect(resize, itemKey) {
        onDispose { resize?.release(itemKey) }
    }
    var expanded by rememberSaveable(markdown.hashCode(), startExpanded) { mutableStateOf(startExpanded) }
    val overflowState = remember(markdown) { mutableStateOf(false) }
    val lineHeight = markdownBodyStyle(compact = false, insetByCard = true).lineHeight
    val collapsedHeight = with(androidx.compose.ui.platform.LocalDensity.current) {
        lineHeight.toDp() * AppPreferences.longPostLines
    }
    val collapsedHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { collapsedHeight.roundToPx() }
    val overflowing = overflowState.value
    LaunchedEffect(headingAnchor, overflowing) {
        if (headingAnchor != null && overflowing) expanded = true
    }
    val animate = collapseEnabled && overflowing && headingAnchor == null && !LocalReduceMotion.current
    var keepBody by remember(markdown, animate) { mutableStateOf(false) }
    val collapsed = collapseEnabled && !expanded && headingAnchor == null
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val sizeModifier = if (animate) {
            Modifier.animateContentSize(tween(180)) { _, end ->
                if (end.height <= collapsedHeightPx) {
                    keepBody = false
                    resize?.release(itemKey)
                }
            }
        } else Modifier.clipToBounds()
        WearHtmlContent(
            markdown = markdown,
            itemKey = itemKey,
            insetByCard = true,
            headingAnchor = headingAnchor,
            onOpenMermaid = onOpenMermaid,
            // Keep the old content visible until the collapse ends.
            previewHeightPx = collapsedHeightPx.takeIf { collapsed && !keepBody },
            modifier = Modifier.fillMaxWidth().then(sizeModifier).layout { measurable, constraints ->
                val body = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                val overflows = collapseEnabled && body.height > collapsedHeightPx
                overflowState.value = overflows
                val height = if (collapsed && overflows) collapsedHeightPx else body.height
                layout(body.width, height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
                    body.placeRelative(0, 0)
                }
            },
        )
        if (collapseEnabled && (overflowing || expanded)) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(ButtonDefaults.shape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(
                            if (expanded) R.string.post_collapse_content else R.string.post_expand_content,
                        ),
                    ) {
                        if (expanded) resize?.start(itemKey, animate) else resize?.release(itemKey)
                        keepBody = expanded && animate
                        expanded = !expanded
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(if (expanded) R.string.post_collapse else R.string.post_expand),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }
    }
}

// Link preview
@Composable
private fun PostOneboxList(oneboxes: List<PostOnebox>) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val uriHandler = LocalWebLinks.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        oneboxes.forEach { box ->
            val openExternalLabel = stringResource(R.string.post_open_external_link, box.source)
            val linkOpenFailed = stringResource(R.string.post_link_open_failed, box.url)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ButtonDefaults.shape)
                    .background(scheme.surfaceContainerHigh)
                    .clickable(role = Role.Button, onClickLabel = openExternalLabel) {
                        try {
                            uriHandler.openUri(box.url)
                        } catch (_: Exception) {
                            Toast.makeText(context, linkOpenFailed, Toast.LENGTH_SHORT).show()
                        }
                    }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = scheme.primary,
                        )
                        AutoMarqueeText(
                            text = box.source,
                            modifier = Modifier.weight(1f),
                            color = scheme.primary,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                    AutoMarqueeText(
                        text = box.title,
                        color = scheme.onSurface,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                    )
                    if (!box.summary.isNullOrBlank()) {
                        AutoMarqueeText(
                            text = box.summary,
                            color = scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 3,
                        )
                    }
                    if (!box.meta.isNullOrBlank()) {
                        AutoMarqueeText(
                            text = box.meta,
                            color = scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(scheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(PostCardDefaults.ActionIconSize),
                        tint = scheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

// Attachments
@Composable
private fun PostAttachmentList(attachments: List<PostAttachment>) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        attachments.forEach { attachment ->
            val openAttachmentLabel = stringResource(R.string.post_open_attachment, attachment.name)
            val openFailed = stringResource(R.string.post_attachment_open_failed, attachment.name)
            val url = attachment.url
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = PostCardDefaults.TouchSize)
                    .clip(ButtonDefaults.shape)
                    .background(scheme.surfaceContainerHigh)
                    .clickable(enabled = !url.isNullOrBlank(), role = Role.Button, onClickLabel = openAttachmentLabel) {
                        try {
                            uriHandler.openUri(url.orEmpty())
                        } catch (_: IllegalArgumentException) {
                            Toast.makeText(context, openFailed, Toast.LENGTH_SHORT).show()
                        }
                    }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (attachment.kind == "image") Icons.Rounded.Image else Icons.Rounded.AttachFile,
                    contentDescription = null,
                    modifier = Modifier.size(PostCardDefaults.ActionIconSize),
                    tint = scheme.primary,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    AutoMarqueeText(
                        text = attachment.name,
                        color = scheme.onSurface,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    AutoMarqueeText(
                        text = attachment.meta,
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                AutoMarqueeText(
                    text = stringResource(R.string.post_attachment),
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
internal fun TransformingLazyColumnItemScope.PostCard(
    post: TopicPost,
    transformationSpec: TransformationSpec,
    onLongClick: () -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenParentPreview: () -> Unit,
    onOpenForumLink: (PostRelatedLink) -> Boolean,
    onBoostFeedback: (String) -> Unit,
    onReply: (() -> Unit)?,
    onReplyBoost: ((String, String) -> Unit)?,
    editingBoost: Boolean,
    onBoostTarget: ((Long?) -> Unit)?,
    onOpenMermaid: ((String) -> Unit)? = null,
    highlighted: Boolean = false,
    headingAnchor: HeadingAnchor? = null,
    answerScore: Int? = null,
    myAnswerVote: Int = 0,
    onAnswerVoteClick: (() -> Unit)? = null,
    startExpanded: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = CardDefaults.shape
    val spacing = PostCardDefaults.spacing
    val resolvedUserTitle = post.userTitle
        ?: LocalForumStore.users.firstOrNull { it.username.equals(post.author, ignoreCase = true) }?.title
    val headerModifier = Modifier.combinedClickable(
        role = Role.Button,
        onClickLabel = stringResource(R.string.action_view_profile, post.author),
        onLongClickLabel = stringResource(R.string.topic_post_actions),
        onClick = { onOpenUser(post.author) },
        onLongClick = onLongClick,
    )
    // Highlight the destination with a border to preserve text contrast.
    val jumpBorder by animateColorAsState(
        targetValue = if (highlighted) scheme.primary else Color.Transparent,
        animationSpec = tween(durationMillis = if (LocalReduceMotion.current) 0 else 280),
        label = "postCardHighlight",
    )

    val headerAndBody: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth()) {
            if (post.acceptedAnswer) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = scheme.primary,
                    )
                    AutoMarqueeText(
                        text = stringResource(R.string.post_solution),
                        color = scheme.primary,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }

            PostAuthorRow(post = post, modifier = headerModifier)
            val title = resolvedUserTitle?.takeIf { AppPreferences.showUserTitle && it.isNotBlank() }
            val role = post.userRole?.takeIf { AppPreferences.showBadges && it != title }
            if (role != null || title != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = spacing),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (role != null) {
                        Badge(
                            text = role,
                            containerColor = scheme.tertiaryContainer,
                            contentColor = scheme.onTertiaryContainer,
                        )
                    }
                    if (title != null) {
                        AutoMarqueeText(
                            text = title,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Answer score
            if (answerScore != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = spacing),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Badge(
                        text = stringResource(R.string.post_answer_badge),
                        containerColor = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer,
                    )
                    CompactChipButton(
                        label = when (myAnswerVote) {
                            1 -> stringResource(R.string.post_answer_votes_up, answerScore)
                            -1 -> stringResource(R.string.post_answer_votes_down, answerScore)
                            else -> stringResource(R.string.post_answer_votes, answerScore)
                        },
                        onClick = { onAnswerVoteClick?.invoke() },
                        modifier = Modifier.weight(1f),
                        emphasis = when (myAnswerVote) {
                            1 -> ChipEmphasis.HIGH
                            -1 -> ChipEmphasis.ERROR
                            else -> ChipEmphasis.MEDIUM
                        },
                        enabled = onAnswerVoteClick != null,
                        height = 36.dp,
                        reserveTouchTarget = true,
                    )
                }
            }

            if (post.replyTo != null) {
                Row(
                    modifier = Modifier
                        .clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.post_open_parent_floor),
                            onClick = onOpenParentPreview,
                        )
                        .defaultMinSize(minWidth = PostCardDefaults.TouchSize, minHeight = PostCardDefaults.TouchSize)
                        .wrapContentSize()
                        .clip(ButtonDefaults.shape)
                        .background(scheme.surfaceContainerHigh)
                        .padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (AppPreferences.showAvatars) {
                        WearAvatar(
                            name = post.replyTo,
                            size = PostCardDefaults.PreviewAvatarSize,
                            description = stringResource(R.string.avatar_named, post.replyTo),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = null,
                            modifier = Modifier.size(PostCardDefaults.ActionIconSize),
                            tint = scheme.primary,
                        )
                    }
                    AutoMarqueeText(
                        text = stringResource(R.string.post_reply_to, post.replyTo),
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurface,
                    )
                }
            }

            CollapsibleMarkdown(
                markdown = post.markdown,
                itemKey = "post-${post.id}",
                headingAnchor = headingAnchor?.takeIf { it.postId == post.id },
                onOpenMermaid = onOpenMermaid,
                startExpanded = startExpanded,
            )
        }
    }

    ScaledItem(
        transformationSpec = transformationSpec,
        modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(scheme.surfaceContainer, shape)
                .then(if (jumpBorder.alpha > 0f) Modifier.border(2.dp, jumpBorder, shape) else Modifier)
                .padding(vertical = PostCardDefaults.verticalPadding),
        ) {
            val inset = Modifier.padding(horizontal = PostCardDefaults.horizontalPadding)
            Column(modifier = inset, verticalArrangement = Arrangement.spacedBy(spacing)) {
                headerAndBody()
                if (post.oneboxes.isNotEmpty()) {
                    PostOneboxList(post.oneboxes)
                }
                if (post.attachments.isNotEmpty()) {
                    PostAttachmentList(attachments = post.attachments)
                }

                if (AppPreferences.showSignature && post.signature != null) {
                    AutoMarqueeText(
                        text = "— ${post.signature}",
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2,
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }

                if (post.relatedLinks.isNotEmpty()) {
                    PostLinksCard(links = post.relatedLinks, onOpenForumLink = onOpenForumLink)
                }
            }
            val boosts = LocalForumStore.boostsFor(post)
            val ownPost = post.author.equals(LocalForumStore.currentUsername, ignoreCase = true)
            val boostTarget = onBoostTarget?.takeIf {
                AppPreferences.loggedIn && !ownPost && boosts.none { boost ->
                    boost.users.any { it.equals(LocalForumStore.currentUsername, ignoreCase = true) }
                }
            }
            val addBoost = boostTarget?.takeUnless { editingBoost }?.let { open -> { open(post.id) } }
            if (AppPreferences.showPostActions && !(editingBoost && boosts.isEmpty())) {
                PostReactionBar(
                    groups = LocalForumStore.postReactionGroups(post),
                    mine = LocalForumStore.postReactions[post.id],
                    ownPost = ownPost,
                    onToggle = { LocalForumStore.togglePostReaction(post.id, it) },
                    onOpenUser = onOpenUser,
                    onReply = onReply,
                    onBoost = addBoost.takeIf { boosts.isEmpty() },
                    onMore = onLongClick,
                )
            }
            if (boosts.isNotEmpty()) {
                PostBoostList(
                    boosts = boosts,
                    modifier = inset,
                    postId = post.id,
                    onOpenUser = onOpenUser,
                    onReplyBoost = onReplyBoost,
                    onFeedback = onBoostFeedback,
                    onAddBoost = addBoost,
                )
            }
            if (editingBoost && boostTarget != null) {
                val published = stringResource(R.string.topic_boost_published)
                BoostInput(onClose = { boostTarget(null) }) { text ->
                    if (LocalForumStore.addBoost(post.id, text)) {
                        boostTarget(null)
                        onBoostFeedback(published)
                    }
                }
            }
        }
    }
}

@Composable
private fun BoostInput(onClose: () -> Unit, onSend: (String) -> Unit) {
    val input = rememberSaveable(saver = TextFieldState.Saver) { TextFieldState() }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val listFocus = LocalListFocus.current
    val scheme = MaterialTheme.colorScheme
    fun finish() {
        keyboard?.hide()
        listFocus?.requestFocus()
    }
    fun cancel() {
        finish()
        onClose()
    }
    fun submit() {
        if (input.text.isBlank()) return
        finish()
        onSend(input.text.toString())
    }
    BackHandler(onBack = ::cancel)
    LaunchedEffect(Unit) {
        focus.requestFocus()
        keyboard?.show()
    }
    Row(
        modifier = Modifier.fillMaxWidth().clip(ButtonDefaults.shape).background(scheme.surfaceContainerLow),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = ::cancel) {
            Icon(Icons.Rounded.Close, stringResource(R.string.action_cancel), Modifier.size(18.dp))
        }
        BasicTextField(
            state = input,
            modifier = Modifier.weight(1f).focusRequester(focus),
            inputTransformation = InputTransformation.maxLengthTrim(80),
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = MaterialTheme.typography.bodySmall.copy(color = scheme.onSurface),
            cursorBrush = SolidColor(scheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            onKeyboardAction = { submit() },
            decorator = { field ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    if (input.text.isEmpty()) {
                        AutoMarqueeText(
                            stringResource(R.string.topic_boost_placeholder),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    field()
                }
            },
        )
        IconButton(onClick = ::submit, enabled = input.text.isNotBlank()) {
            Icon(Icons.AutoMirrored.Rounded.Send, stringResource(R.string.topic_boost_publish_action), Modifier.size(18.dp))
        }
    }
}