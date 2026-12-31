package com.hanhanawa.walnxdo.ui.screen.topic

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.forum.ForumFailure
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.ui.state.rememberTopicPostView
import com.hanhanawa.walnxdo.model.replyChronology
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.CenteredLoading
import com.hanhanawa.walnxdo.ui.component.EdgeTimelineScrubber
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.TimeText
import com.hanhanawa.walnxdo.ui.component.screenContentWidthFraction
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.message
import kotlin.math.roundToInt

@Composable
internal fun TopicTimelineScreen(
    topicId: Long,
    currentPostId: Long?,
    filterMode: String,
    search: String,
    stream: List<Long>,
    pending: List<Long>,
    onLoadPost: suspend (Long) -> ForumFailure?,
    onBack: () -> Unit,
    onSelectPost: (Long) -> Unit,
) {
    val view = rememberTopicPostView(topicId)
        ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    val visible = remember(view, filterMode, search) {
        val main = view.detail.posts.firstOrNull { it.floor == 1 }
        val replies = view.filteredReplies(filterMode, search).sortedWith(replyChronology)
        (listOfNotNull(main) + replies).associateBy { it.id }
    }
    var requestedId by remember(topicId) { mutableStateOf<Long?>(null) }
    val target = requestedId
    if (target != null) {
        if (!LocalScreenIsActive.current) return CenteredLoading()
        // A successful window may omit the ID or reveal a blocked post. Never substitute a neighbour.
        if (target in visible) {
            LaunchedEffect(target) { onSelectPost(target) }
        } else if (target !in pending) {
            return LoadFailurePage(R.string.failure_post_not_found, onBack)
        } else {
            var failure by remember(target) { mutableStateOf<ForumFailure?>(null) }
            val reason = failure
            if (reason != null) return LoadFailurePage(reason.message, onBack) {
                failure = null
            }
            LaunchedEffect(target) { failure = onLoadPost(target) }
        }
        return ScreenList(isLoading = true, onBack = onBack) {}
    }
    // A stream position is not a floor number. Search and explicit reply filters only match known posts.
    val ids = remember(visible, stream, pending, filterMode, search) {
        if (pending.isEmpty() || filterMode != "all" || search.isNotBlank()) {
            visible.keys.toList()
        } else {
            val unknown = pending.toHashSet()
            val selectable = stream.filterTo(linkedSetOf()) { id ->
                id in visible || id in unknown && id !in LocalForumStore.deletedPosts
            }
            selectable.addAll(visible.keys) // Include local replies not in the server stream.
            selectable.toList()
        }
    }
    if (ids.isEmpty()) {
        ScreenList(pageTitle = stringResource(R.string.topic_timeline), onBack = onBack) { spec ->
            item { EmptyState(spec, Icons.Rounded.Timeline, stringResource(R.string.topic_timeline_empty)) }
        }
        return
    }
    val steps = ids.lastIndex.coerceAtLeast(1)
    // Track drag progress continuously but update the label only when the floor changes.
    var progress by remember(ids, currentPostId) {
        val start = ids.indexOfFirst { it == currentPostId }.coerceAtLeast(0)
        mutableFloatStateOf(start.toFloat() / steps)
    }
    val index by remember(ids, currentPostId) { derivedStateOf { (progress * steps).roundToInt() } }
    val post = visible[ids[index]]
    val canJump = ids.size > 1 || post == null
    val haptics = LocalHapticFeedback.current
    val stride = with(LocalDensity.current) { 48.dp.toPx() }
    fun select(value: Float) {
        if (ids.size == 1) return
        if ((value * steps).roundToInt() != index) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
        progress = value
    }
    val jumpToSelection = {
        // Read the final drag position here, even when release precedes the next composition.
        val id = ids[index]
        if (id in visible) onSelectPost(id) else requestedId = id
    }

    Box(Modifier.fillMaxSize()) {
        ScreenScaffold(
            contentPadding = PaddingValues(0.dp),
            timeText = { TimeText(forceTime = true) },
            overscrollEffect = null,
        ) {
            TimelineContent(view.detail.title, post, index, ids.size)
        }
        val description = if (post == null) {
            stringResource(R.string.topic_timeline_pending_description, index + 1, ids.size)
        } else {
            stringResource(R.string.topic_timeline_description, index + 1, ids.size, post.floor, post.author)
        }
        val jump = stringResource(R.string.topic_timeline_jump)
        EdgeTimelineScrubber(
            progress = { progress },
            enabled = canJump,
            onProgressChange = ::select,
            onCancel = { progress = it },
            onRelease = jumpToSelection,
            modifier = Modifier
                .requestFocusOnHierarchyActive()
                .onRotaryScrollEvent {
                    val delta = it.verticalScrollPixels / stride / steps
                    select((progress + delta).coerceIn(0f, 1f))
                    true
                }
                .focusable(ids.size > 1)
                .semantics {
                    contentDescription = description
                    progressBarRangeInfo = ProgressBarRangeInfo(index.toFloat() / steps, 0f..1f, steps - 1)
                    if (ids.size > 1) {
                        setProgress { value ->
                            // With two posts, even a small accessibility step must change the selection.
                            val next = when {
                                steps == 1 && value > index -> 1
                                steps == 1 && value < index -> 0
                                else -> (value.coerceIn(0f, 1f) * steps).roundToInt()
                            }
                            if (next == index) return@setProgress false
                            select(next.toFloat() / steps)
                            true
                        }
                    }
                    if (canJump) {
                        onClick(label = jump) {
                            jumpToSelection()
                            true
                        }
                    }
                },
        )
    }
}

@Composable
private fun TimelineContent(title: String, post: TopicPost?, index: Int, count: Int) {
    val typography = MaterialTheme.typography
    val hint = when {
        count > 1 -> R.string.topic_timeline_drag
        post == null -> R.string.topic_timeline_jump
        else -> R.string.topic_timeline_current
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.fillMaxWidth(screenContentWidthFraction()).fillMaxHeight(0.78f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            // Reserve the position before measuring the title and icon.
            Column(
                modifier = Modifier.weight(1f, fill = false),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BoxWithConstraints(Modifier.weight(1f, fill = false)) {
                    val size = minOf(maxWidth * 0.4f, maxHeight)
                    Box(
                        Modifier.size(size).background(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            RoundedCornerShape(size * 18f / 52f),
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Timeline, null, Modifier.size(size * 0.55f), tint = MaterialTheme.colorScheme.primary)
                    }
                }
                AutoMarqueeText(
                    title,
                    modifier = Modifier.fillMaxWidth(),
                    style = typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    expandWhenReduced = false,
                )
            }
            AutoMarqueeText(
                stringResource(hint),
                modifier = Modifier.fillMaxWidth(),
                style = typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                expandWhenReduced = false,
            )
            AutoMarqueeText(
                text = stringResource(R.string.topic_timeline_position, index + 1, count),
                style = typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary,
                expandWhenReduced = false,
            )
        }
    }
}
