package com.hanhanawa.walnxdo.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Constraints
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.ReactionGroup
import com.hanhanawa.walnxdo.model.reactionId
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import kotlinx.coroutines.launch

internal const val HeartReaction = "❤️"

private typealias PickerLayer = @Composable () -> Unit
private val LocalPickerLayer = staticCompositionLocalOf<MutableState<PickerLayer?>> {
    error("Missing PostReactionHost")
}

// Keep the picker in the reader window to preserve the original touch.
@Composable
internal fun PostReactionHost(content: @Composable BoxScope.() -> Unit) {
    val layer = remember { mutableStateOf<PickerLayer?>(null) }
    CompositionLocalProvider(LocalPickerLayer provides layer) {
        Box(Modifier.fillMaxSize()) {
            content()
            layer.value?.invoke()
        }
    }
}

internal class ReactionDrag {
    var source: LayoutCoordinates? = null
    val targets = mutableMapOf<String, LayoutCoordinates>()
    var highlight by mutableStateOf<String?>(null)
    var onRelease: ((String?) -> Unit)? = null

    fun track(position: Offset) {
        val point = source?.takeIf { it.isAttached }?.localToScreen(position) ?: return
        highlight = targets.entries.firstOrNull { (_, target) ->
            if (!target.isAttached) return@firstOrNull false
            val radius = target.size.width / 2f
            (target.screenToLocal(point) - Offset(radius, radius)).getDistance() <= radius
        }?.key
    }
}

private val ReplyIcon = ImageVector.Builder("Reply", 18.dp, 18.dp, 24f, 24f, autoMirror = true).apply {
    path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ) {
        moveTo(9f, 6f)
        lineTo(4f, 11f)
        lineTo(9f, 16f)
        moveTo(4f, 11f)
        horizontalLineTo(15f)
        curveTo(18f, 11f, 20f, 13f, 20f, 16f)
        verticalLineTo(18f)
    }
}.build()

private val ActionSlot = 44.dp
private val Dp.actionHeight get() = coerceAtLeast(PostCardDefaults.ActionDiameter)

private fun Modifier.actionInset(slot: Dp): Modifier {
    val diameter = PostCardDefaults.ActionDiameter * (slot / ActionSlot)
    return padding(horizontal = (slot - diameter) / 2, vertical = (slot.actionHeight - diameter) / 2)
}

@Composable
private fun PostActionButton(
    icon: ImageVector,
    label: String,
    slot: Dp,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(slot, slot.actionHeight).actionInset(slot),
        shapes = IconButtonDefaults.shapes(CircleShape),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = scheme.onSurface.copy(alpha = 0.08f),
            contentColor = scheme.onSurfaceVariant,
        ),
    ) {
        Icon(icon, label, Modifier.size(minOf(18.dp, slot / 2)))
    }
}

@Composable
internal fun PostReactionBar(
    groups: List<ReactionGroup>,
    likeCount: Int,
    reactionRequest: () -> ForumRequest?,
    mine: String?,
    otherAuthor: Boolean,
    onToggle: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onReply: (() -> Unit)?,
    onBoost: (() -> Unit)?,
    onMore: () -> Unit,
    boosts: @Composable (scale: Float) -> Unit,
) {
    val canReact = LocalForumActions.current.writable && otherAuthor
    val statusSlots = listOf(canReact, groups.isNotEmpty()).count { it }
    val slots = statusSlots + 1 + listOfNotNull(onBoost, onReply).size
    val extraStackWidth = when {
        groups.isEmpty() -> 0.dp
        else -> 8.dp + 11.dp * (groups.size.coerceAtMost(3) - 1)
    }
    // Scale FluxDO's button and gap together on small screens.
    val inset = (PostCardDefaults.horizontalPadding - 4.dp) / 2
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = inset), contentAlignment = Alignment.Center) {
        val slot = minOf(ActionSlot, (maxWidth - extraStackWidth) / slots)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    when {
                        statusSlots > 0 -> ReactionPill(groups, mine, canReact, slot, onToggle, onOpenUser, reactionRequest)
                        likeCount > 0 -> AutoMarqueeText(
                            text = stringResource(R.string.profile_summary_likes, likeCount),
                            modifier = Modifier.padding(end = PostCardDefaults.ActionSpacing),
                            style = MaterialTheme.typography.postMetadataStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBoost != null) {
                        PostActionButton(Icons.Rounded.RocketLaunch, stringResource(R.string.topic_boost_publish), slot, onClick = onBoost)
                    }
                    if (onReply != null) {
                        PostActionButton(ReplyIcon, stringResource(R.string.post_reply), slot, onClick = onReply)
                    }
                    PostActionButton(Icons.Rounded.MoreHoriz, stringResource(R.string.topic_post_actions), slot, onClick = onMore)
                }
            }
            boosts(slot / ActionSlot)
        }
    }
}

@Composable
private fun ReactionPill(
    groups: List<ReactionGroup>,
    mine: String?,
    canReact: Boolean,
    slot: Dp,
    onToggle: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    reactionRequest: () -> ForumRequest?,
) {
    var showUsers by remember { mutableStateOf(false) }
    var picker by remember(canReact) { mutableStateOf(false) }
    val drag = remember { ReactionDrag() }
    val scheme = MaterialTheme.colorScheme
    val reduced = LocalReduceMotion.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val pressure by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.96f else 1f,
        animationSpec = if (reduced) snap() else tween(if (pressed) 100 else 160),
        label = "reaction press",
    )
    val bounce = remember { Animatable(1f) }
    val toggle by rememberUpdatedState<(String) -> Unit> { emoji ->
        onToggle(emoji)
        if (!reduced && emoji != mine) {
            scope.launch {
                bounce.animateTo(1.1f, tween(90))
                bounce.animateTo(1f, tween(170))
            }
        }
    }
    val pick: (() -> Unit)? = if (canReact) ({ picker = true }) else null
    val longPressLabel = stringResource(R.string.reaction_add_action)
    val touch = slot.actionHeight
    val scale = slot / ActionSlot
    // Both halves of the pill use the same drag origin.
    Box(
        Modifier.onGloballyPositioned { drag.source = it }
            .pointerInput(drag, canReact) {
                if (!canReact) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var moved = false
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Final).changes
                            .firstOrNull { it.id == down.id } ?: break
                        if (picker && (moved || (change.position - down.position).getDistance() > viewConfiguration.touchSlop)) {
                            moved = true
                            drag.track(change.position)
                            if (!change.pressed) drag.highlight?.let { drag.onRelease?.invoke(it) }
                        }
                        if (!change.pressed) break
                    }
                }
            }
            .graphicsLayer {
                scaleX = pressure * bounce.value
                scaleY = scaleX
                alpha = 1f - (1f - pressure) * 4.5f
            },
    ) {
        val shape = ButtonDefaults.shape
        val background = if (mine == null) scheme.onSurface.copy(alpha = 0.08f) else scheme.primaryContainer.copy(alpha = 0.3f)
        Box(
            Modifier.matchParentSize().actionInset(slot).background(background, shape)
                .then(if (mine == null) Modifier else Modifier.border(1.dp, scheme.primary.copy(alpha = 0.2f), shape)),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (groups.isNotEmpty()) {
                val total = groups.sumOf { it.count }
                ReactionSummary(
                    groups = groups,
                    total = total,
                    showLoneHeart = !canReact,
                    scale = scale,
                    countColor = if (mine == null) scheme.onSurfaceVariant else scheme.primary,
                    modifier = Modifier.weight(1f, fill = false).defaultMinSize(minWidth = slot, minHeight = touch)
                        .combinedClickable(
                            interactionSource = press,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.topic_view_reactions, total),
                            onLongClickLabel = longPressLabel.takeIf { canReact },
                            onLongClick = pick,
                            onClick = { showUsers = true },
                        ).padding(start = 16.dp * scale, end = (if (canReact) 6.dp else 16.dp) * scale),
                )
            }
            if (!canReact) return@Row
            val likeLabel = when {
                mine == null -> stringResource(R.string.post_like)
                reactionId(mine) == "heart" -> stringResource(R.string.post_unlike)
                else -> stringResource(R.string.reaction_remove, reactionLabel(mine))
            }
            val action = Modifier.combinedClickable(
                interactionSource = press,
                indication = null,
                role = Role.Button,
                onClickLabel = likeLabel,
                onLongClickLabel = longPressLabel,
                onLongClick = pick,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    toggle(mine ?: HeartReaction)
                },
            ).semantics { contentDescription = likeLabel }
            val likeWidth = if (groups.isEmpty()) slot else 36.dp * scale
            Box(
                modifier = Modifier.size(likeWidth, touch).then(action)
                    .padding(end = if (groups.isEmpty()) 0.dp else 16.dp * scale),
                contentAlignment = Alignment.Center,
            ) {
                if (mine == null) {
                    Icon(Icons.Rounded.FavoriteBorder, null, Modifier.size(20.dp), tint = scheme.onSurfaceVariant)
                } else {
                    ReactionEmoji(mine, size = 20.dp)
                }
            }
        }
    }
    if (picker && canReact) {
        val layer = LocalPickerLayer.current
        DisposableEffect(layer, drag, mine) {
            val content: PickerLayer = {
                EmojiReactionPicker(
                    highlightedEmojis = setOfNotNull(mine),
                    drag = drag,
                    onEmojiSelected = { picker = false; toggle(it) },
                    onDismiss = { picker = false },
                )
            }
            layer.value = content
            onDispose {
                if (layer.value === content) layer.value = null
                drag.highlight = null
                drag.targets.clear()
            }
        }
    }
    if (showUsers) {
        ReactionUsersDialog(
            groups = groups,
            request = reactionRequest(),
            onDismiss = { showUsers = false },
            onOpenUser = { showUsers = false; onOpenUser(it) },
        )
    }
}

// Reserve the full count before laying out up to three reactions.
@Composable
private fun ReactionSummary(
    groups: List<ReactionGroup>,
    total: Int,
    showLoneHeart: Boolean,
    scale: Float,
    countColor: Color,
    modifier: Modifier,
) {
    val iconSize = 16.dp * scale
    Layout(
        modifier = modifier,
        content = {
            AutoMarqueeText(
                total.toString(),
                color = countColor,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            )
            if (showLoneHeart || groups.any { reactionId(it.emoji) != "heart" }) {
                groups.take(3).forEach { group -> ReactionEmoji(group.emoji, size = iconSize) }
            }
        },
    ) { children, bounds ->
        val count = children.first().measure(bounds.copy(minWidth = 0, minHeight = 0))
        val gap = (4.dp * scale).roundToPx()
        val icons = children.drop(1).map { it.measure(Constraints()) }
        val iconWidth = iconSize.roundToPx()
        val room = bounds.maxWidth - count.width - gap - iconWidth
        val step = (room / (icons.size - 1).coerceAtLeast(1))
            .coerceIn((6.dp * scale).roundToPx(), (11.dp * scale).roundToPx())
        val visible = icons.indices.takeWhile { it * step <= room }
        val stackWidth = visible.lastOrNull()?.let { it * step + iconWidth + gap } ?: 0
        val width = maxOf(bounds.minWidth, stackWidth + count.width)
        val height = maxOf(bounds.minHeight, count.height)
        layout(width, height) {
            val left = (width - stackWidth - count.width) / 2
            visible.asReversed().forEach { i ->
                val icon = icons[i]
                // Use the same bounds for system emoji and downloaded images.
                val x = left + step * i + (iconWidth - icon.width) / 2
                icon.placeRelativeWithLayer(x, (height - icon.height) / 2) {
                    scaleX = iconWidth.toFloat() / icon.width
                    scaleY = scaleX
                }
            }
            count.placeRelative(left + stackWidth, (height - count.height) / 2)
        }
    }
}
