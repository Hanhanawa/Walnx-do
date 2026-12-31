package com.hanhanawa.walnxdo.ui.component

import com.hanhanawa.walnxdo.ui.state.message
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick as describeClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.AlertDialogContent
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import com.hanhanawa.walnxdo.model.ReactionGroup
import com.hanhanawa.walnxdo.model.emojiGlyph
import com.hanhanawa.walnxdo.model.reactionGlyphs
import com.hanhanawa.walnxdo.model.reactionId
import com.hanhanawa.walnxdo.model.reactionUserCount

internal val LocalReactionImages = compositionLocalOf<Map<String, Bitmap?>> { emptyMap() }
internal val LocalReactionSources = compositionLocalOf<Set<String>?> { emptySet() }

private val bundledReactions = mapOf(
    "heart" to R.drawable.emoji_u2764,
    "+1" to R.drawable.emoji_u1f44d,
    "laughing" to R.drawable.emoji_u1f606,
    "open_mouth" to R.drawable.emoji_u1f62e,
    "clap" to R.drawable.emoji_u1f44f,
    "confetti_ball" to R.drawable.emoji_u1f38a,
    "hugs" to R.drawable.emoji_u1f917,
    "distorted_face" to R.drawable.emoji_u1faea,
    "sob" to R.drawable.emoji_u1f62d,
    "dog" to R.drawable.emoji_u1f436,
)

@Composable
private fun reactionPalette(): List<String> {
    val sources = LocalReactionSources.current.orEmpty()
    return remember(sources) {
        sources.ifEmpty { bundledReactions.keys }.map { reactionGlyphs[it] ?: it }
    }
}

@Composable
internal fun reactionLabel(emoji: String): String = when (emoji) {
    "🫪" -> stringResource(R.string.reaction_distorted_face)
    else -> emojiGlyph(emoji.removeSurrounding(":")) ?: emoji
}

@Composable
internal fun ReactionEmoji(emoji: String, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    val id = reactionId(emoji)
    val images = LocalReactionImages.current
    val bitmap = images[id]
    val bundled = bundledReactions[id]
    val label = reactionLabel(emoji)
    if (bundled == null && id !in images) {
        val sources = LocalReactionSources.current
        AwaitPageResource(sources?.contains(id) ?: (emojiGlyph(id) == null))
    }
    when {
        bitmap != null -> Image(bitmap.asImageBitmap(), label, modifier.size(size))
        bundled != null -> Image(painterResource(bundled), label, modifier.size(size))
        id in images && label == emoji && id !in reactionGlyphs -> Icon(Icons.Rounded.AddReaction, label, modifier.size(size))
        else -> Text(label, modifier, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
    }
}

private val EmojiGap = 4.dp

@Composable
internal fun ReactionChip(
    group: ReactionGroup,
    outgoing: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    val mine = group.containsUser(LocalForumStore.currentUsername)
    val label = reactionLabel(group.emoji)
    val content = if (mine) scheme.onPrimaryContainer else scheme.onSurfaceVariant
    val outline = when {
        mine -> scheme.primary
        outgoing -> scheme.primary.copy(alpha = 0.55f)
        else -> scheme.outlineVariant.copy(alpha = 0.55f)
    }
    CompactPillButton(
        onClick = onClick,
        onClickLabel = stringResource(if (mine) R.string.reaction_remove else R.string.reaction_add, label),
        onLongClick = onLongClick,
        onLongClickLabel = stringResource(R.string.reaction_view_users, label),
        containerColor = when {
            mine -> scheme.primaryContainer
            outgoing -> scheme.surfaceContainerLow
            else -> scheme.surfaceContainerHigh
        },
        contentColor = content,
        border = BorderStroke(1.dp, outline),
        visualHeight = PostCardDefaults.ActionDiameter,
        touchHeight = PostCardDefaults.ActionDiameter + PostCardDefaults.spacing,
        horizontalPadding = 6.dp,
    ) {
        ReactionEmoji(group.emoji)
        Spacer(Modifier.width(EmojiGap))
        AutoMarqueeText(
            text = group.count.toString(),
            color = content,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

// Reserve a full touch target for More.
@Composable
internal fun ChatQuickReactions(
    recent: List<String>,
    groups: List<ReactionGroup>,
    onSelect: (String) -> Unit,
    onMore: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = reactionPalette()
    val quick = (recent.filter { it in palette } + palette).distinct()
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val visible = (maxWidth / 48.dp).toInt().minus(1).coerceIn(1, 7)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            quick.take(visible).forEach { emoji ->
                val mine = groups.any { it.emoji == emoji && it.containsUser(LocalForumStore.currentUsername) }
                val label = stringResource(if (mine) R.string.reaction_remove else R.string.reaction_add, reactionLabel(emoji))
                val interactions = remember { MutableInteractionSource() }
                Box(
                    Modifier.size(48.dp)
                        .clickable(interactions, indication = null, role = Role.Button, onClickLabel = label) { onSelect(emoji) }
                        .semantics { selected = mine },
                    contentAlignment = Alignment.Center,
                ) {
                    ReactionEmoji(
                        emoji,
                        modifier = Modifier.clip(CircleShape)
                            .background(if (mine) scheme.primaryContainer else scheme.surfaceContainer)
                            .indication(interactions, LocalIndication.current)
                            .padding(7.dp),
                        size = 22.dp,
                    )
                }
            }
            Box(
                Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onMore),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.AddReaction, stringResource(R.string.reaction_add_action), tint = scheme.primary)
            }
        }
    }
}

// A new window would cancel the drag that opened the picker.
@Composable
internal fun EmojiReactionPicker(
    highlightedEmojis: Set<String>,
    onEmojiSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    drag: ReactionDrag? = null,
) {
    // Keep emoji positions fixed for the duration of the gesture.
    val palette = reactionPalette()
    val pages = remember { palette.chunked(10) }
    val exit = rememberDialogExit(onDismissRequest = {}, onConfirm = onDismiss)
    val finish by rememberUpdatedState<(String?) -> Unit> { emoji ->
        if (emoji == null) exit.confirm() else exit.afterClose { onEmojiSelected(emoji) }
    }
    val content: @Composable () -> Unit = {
        BackHandler(onBack = exit.confirm)
        val round = LocalConfiguration.current.isScreenRound
        val density = LocalDensity.current
        val window = LocalWindowInfo.current.containerSize
        val minSide = if (round) 216f else 256f
        val maxDensity = minOf(window.width, window.height).coerceAtLeast(1) / minSide
        val pickerDensity = Density(minOf(density.density, maxDensity), density.fontScale)
        CompositionLocalProvider(LocalDensity provides pickerDensity) {
            if (pages.size == 1) {
                ReactionPickerGrid(pages.single(), highlightedEmojis, drag, finish, exit.confirm)
                return@CompositionLocalProvider
            }
            val pager = rememberPagerState(pageCount = { pages.size })
            WearHorizontalPager(pager, pages) { page ->
                ReactionPickerGrid(page, highlightedEmojis, drag, finish, exit.confirm)
            }
        }
    }
    if (drag == null) {
        FullScreenDialog(onDismissRequest = exit.confirm, modifier = exit.modifier) { content() }
        return
    }
    DisposableEffect(drag) {
        drag.onRelease = { finish(it) }
        onDispose { drag.onRelease = null }
    }
    val reduced = LocalReduceMotion.current
    val entrance = remember { MutableTransitionState(reduced).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = entrance,
        modifier = exit.modifier,
        enter = fadeIn(tween(130)) + scaleIn(tween(160), initialScale = 0.82f),
    ) { content() }
}

@Composable
private fun ReactionPickerGrid(
    emojis: List<String>,
    highlightedEmojis: Set<String>,
    drag: ReactionDrag?,
    onEmojiSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val backgroundInteraction = remember { MutableInteractionSource() }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .clickable(
                interactionSource = backgroundInteraction,
                indication = null,
                onClickLabel = stringResource(R.string.reaction_picker_cancel),
                onClick = onDismiss,
            ),
    ) {
        val side = minOf(maxWidth, maxHeight)
        val round = LocalConfiguration.current.isScreenRound
        val buttonSize = (side * if (round) .222f else .1875f).coerceIn(48.dp, 60.dp)
        val stepX = side * if (round) .255f else .196f
        val stepY = side * if (round) .232f else .24f
        val slots = remember(round, emojis.size) { pickerSlots(emojis.size, round) }
        emojis.forEachIndexed { index, emoji ->
            val (column, row) = slots[index]
            val isSelected = emoji in highlightedEmojis
            val hovering = drag?.highlight == emoji
            val actionLabel = stringResource(
                if (isSelected) R.string.reaction_remove else R.string.reaction_add,
                reactionLabel(emoji),
            )
            Box(
                modifier = Modifier
                    .offset(
                        x = (maxWidth - buttonSize) / 2 + stepX * column,
                        y = (maxHeight - buttonSize) / 2 + stepY * row,
                    )
                    .size(buttonSize)
                    .onGloballyPositioned { drag?.targets?.set(emoji, it) }
                    .clip(CircleShape)
                    .background(if (hovering) scheme.primary else if (isSelected) scheme.primaryContainer else scheme.surfaceContainerHigh)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) scheme.primary else scheme.outlineVariant,
                        shape = CircleShape,
                    )
                    // TalkBack exposes a selected tab as selected rather than checked.
                    .clickable(role = Role.Tab, onClickLabel = actionLabel) { onEmojiSelected(emoji) }
                    .semantics {
                        selected = isSelected
                        // Selected tabs need a separate action to remove the reaction.
                        if (isSelected) {
                            customActions = listOf(CustomAccessibilityAction(actionLabel) {
                                onEmojiSelected(emoji)
                                true
                            })
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                ReactionEmoji(emoji, size = buttonSize * .54f)
            }
        }
    }
}

internal fun pickerSlots(count: Int, round: Boolean): List<Pair<Float, Float>> {
    val columns = if (round) 3 else 5
    val rows = when {
        count <= columns -> listOf(count)
        count <= columns * 2 -> listOf((count + 1) / 2, count / 2)
        count <= 9 -> listOf((count - 2) / 2, 3, (count - 3) / 2)
        else -> listOf(2, 3, 3, 2)
    }
    return rows.flatMapIndexed { y, width ->
        List(width) { x -> x - (width - 1) / 2f to y - rows.lastIndex / 2f }
    }
}

@Composable
internal fun ReactionUsersDialog(
    groups: List<ReactionGroup>,
    request: ForumRequest? = null,
    initialEmoji: String? = null,
    onDismiss: () -> Unit,
    onOpenUser: (String) -> Unit,
) {
    LaunchedEffect(request) { request?.open() }
    request?.load?.failure?.let { error ->
        ErrorDialog(
            title = stringResource(R.string.load_failed),
            message = stringResource(error.message),
            onDismiss = onDismiss,
            confirmLabel = stringResource(R.string.network_retry),
            onConfirm = request::next,
        )
        return
    }
    val exit = key(groups, initialEmoji) {
        rememberDialogExit(onDismissRequest = onDismiss, onConfirm = onDismiss)
    }
    FullScreenDialog(onDismissRequest = exit.confirm, modifier = exit.modifier) {
        if (request?.pageLoading(groups.any { it.users.isNotEmpty() }) == true) {
            ScreenList(isLoading = true) {}
            return@FullScreenDialog
        }
        ReactionUsersContent(groups, request, initialEmoji, exit, onOpenUser)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReactionUsersContent(
    groups: List<ReactionGroup>,
    request: ForumRequest?,
    initialEmoji: String?,
    exit: DialogExit,
    onOpenUser: (String) -> Unit,
) {
    val usableGroups = remember(groups) {
        groups.filter { it.users.isNotEmpty() }
    }
    var selectedEmoji by remember(usableGroups, initialEmoji) {
        mutableStateOf(
            initialEmoji?.takeIf { emoji -> usableGroups.any { it.emoji == emoji } },
        )
    }
    val totalUsers = reactionUserCount(usableGroups)
    // Keep the first reaction for each user.
    val allEntries = remember(usableGroups) {
        val seen = mutableSetOf<String>()
        buildList {
            usableGroups.forEach { group ->
                group.users.forEach { username ->
                    if (seen.add(username.lowercase())) {
                        add(ReactionUserEntry(username, group.emoji))
                    }
                }
            }
        }
    }
    val selectedGroup = selectedEmoji
    val displayEntries = if (selectedGroup == null) {
        allEntries
    } else {
        usableGroups.firstOrNull { it.emoji == selectedGroup }
            ?.users
            ?.distinctBy { it.lowercase() }
            ?.map { ReactionUserEntry(it, selectedGroup) }
            .orEmpty()
    }
    val spec = rememberListTransformationSpec()
    AlertDialogContent(
        transformationSpec = spec,
        verticalArrangement = DialogVerticalArrangement,
        contentPadding = { dialogStackPadding(it) },
        icon = { DialogIcon(Icons.Rounded.AddReaction) },
        title = { AutoMarqueeText(stringResource(R.string.reaction_users_title), maxLines = 2) },
    ) {
        item(key = "reaction-user-tabs") {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                ReactionGroupTab(
                    label = stringResource(R.string.reaction_users_all, totalUsers),
                    selected = selectedEmoji == null,
                    onClick = { selectedEmoji = null },
                )
                usableGroups.forEach { group ->
                    ReactionGroupTab(
                        label = group.count.toString(),
                        emoji = group.emoji,
                        selected = selectedEmoji == group.emoji,
                        onClick = { selectedEmoji = group.emoji },
                    )
                }
            }
        }
        if (displayEntries.isEmpty() && request?.settled != false) {
            item(key = "reaction-users-empty") {
                EmptyState(spec, Icons.Rounded.Favorite, stringResource(R.string.reaction_users_empty))
            }
        } else {
            items(displayEntries, key = { "reaction-user-${it.username.lowercase()}" }) { entry ->
                ReactionUserRow(
                    transformationSpec = spec,
                    username = entry.username,
                    trailingEmoji = if (selectedEmoji == null) entry.emoji else null,
                    onClick = { exit.afterClose { onOpenUser(entry.username) } },
                )
            }
        }
    }
}

private data class ReactionUserEntry(
    val username: String,
    val emoji: String,
)

@Composable
private fun ReactionGroupTab(
    label: String,
    emoji: String? = null,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val resolvedContent = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant
    CompactPillButton(
        onClick = onClick,
        onClickLabel = if (emoji == null) label else "${reactionLabel(emoji)} $label",
        modifier = Modifier.semantics { this.selected = selected },
        shape = ButtonDefaults.shape,
        containerColor = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
        contentColor = resolvedContent,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.55f),
        ),
        visualHeight = 30.dp,
        horizontalPadding = 8.dp,
    ) {
        if (emoji != null) {
            ReactionEmoji(emoji, size = 16.dp)
            Spacer(Modifier.width(EmojiGap))
        }
        AutoMarqueeText(
            text = label,
            color = resolvedContent,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
internal fun TransformingLazyColumnItemScope.ReactionUserRow(
    transformationSpec: TransformationSpec,
    username: String,
    trailingEmoji: String?,
    onClickLabel: String? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val user = LocalForumStore.user(username)
    val displayName = user?.displayName?.takeIf { it.isNotBlank() } ?: username
    val showUsername = !displayName.equals(username, ignoreCase = true)
    val round = LocalConfiguration.current.isScreenRound
    val action = onClickLabel ?: stringResource(R.string.reaction_view_profile, displayName)
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics { describeClick(label = action, action = null) }.then(
            if (round) Modifier.transformedHeight(this, transformationSpec) else Modifier,
        ),
        transformation = if (round) SurfaceTransformation(transformationSpec) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = scheme.surfaceContainer,
            contentColor = scheme.onSurface,
        ),
        icon = { UserAvatar(username, size = 28.dp, userId = user?.id) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                AutoMarqueeText(displayName, style = MaterialTheme.typography.labelMedium)
                if (showUsername) {
                    AutoMarqueeText("@$username", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }
            }
            if (trailingEmoji != null) {
                ReactionEmoji(trailingEmoji)
            }
        }
    }
}
