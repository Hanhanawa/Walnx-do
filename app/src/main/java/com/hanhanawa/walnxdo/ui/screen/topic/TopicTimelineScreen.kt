package com.hanhanawa.walnxdo.ui.screen.topic

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.rememberTopicPostView
import com.hanhanawa.walnxdo.model.replyChronology
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.EdgeTimelineScrubber
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.TimeText
import com.hanhanawa.walnxdo.ui.component.screenContentWidthFraction
import kotlin.math.roundToInt

@Composable
internal fun TopicTimelineScreen(
    topicId: Long,
    extraReplies: List<TopicPost>,
    currentPostId: Long?,
    filterMode: String,
    search: String,
    onBack: () -> Unit,
    onSelectPost: (Long) -> Unit,
) {
    val view = rememberTopicPostView(topicId, extraReplies)
        ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    val posts = remember(view, filterMode, search) {
        val main = view.detail.posts.firstOrNull { it.floor == 1 }
        listOfNotNull(main) + view.filteredReplies(filterMode, search).sortedWith(replyChronology)
    }
    if (posts.isEmpty()) {
        ScreenList(pageTitle = stringResource(R.string.topic_timeline), onBack = onBack) { spec ->
            item { EmptyState(spec, Icons.Rounded.Timeline, stringResource(R.string.topic_timeline_empty)) }
        }
        return
    }
    val steps = posts.lastIndex.coerceAtLeast(1)
    // Track drag progress continuously but update the label only when the floor changes.
    var progress by remember(posts, currentPostId) {
        val start = posts.indexOfFirst { it.id == currentPostId }.coerceAtLeast(0)
        mutableFloatStateOf(start.toFloat() / steps)
    }
    val index by remember(posts, currentPostId) { derivedStateOf { (progress * steps).roundToInt() } }
    val post = posts[index.coerceIn(posts.indices)]
    val haptics = LocalHapticFeedback.current
    val stride = with(LocalDensity.current) { 48.dp.toPx() }
    fun select(value: Float) {
        if ((value * steps).roundToInt() != index) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
        progress = value
    }
    val jumpToSelection = { onSelectPost(posts[index].id) }

    Box(Modifier.fillMaxSize()) {
        ScreenScaffold(
            contentPadding = PaddingValues(0.dp),
            timeText = { TimeText(forceTime = true) },
            overscrollEffect = null,
        ) {
            TimelineContent(view.detail.title, post, index, posts.size)
        }
        val description = stringResource(R.string.topic_timeline_description, index + 1, posts.size, post.floor, post.author)
        val jump = stringResource(R.string.topic_timeline_jump)
        EdgeTimelineScrubber(
            progress = { progress },
            enabled = posts.size > 1,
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
                .focusable(posts.size > 1)
                .semantics {
                    contentDescription = description
                    progressBarRangeInfo = ProgressBarRangeInfo(index.toFloat() / steps, 0f..1f, steps - 1)
                    if (posts.size > 1) {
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
private fun TimelineContent(title: String, post: TopicPost, index: Int, count: Int) {
    val titleStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
    val statusStyle = MaterialTheme.typography.bodyMedium
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.fillMaxWidth(screenContentWidthFraction()).fillMaxHeight(0.78f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            // Reserve the floor and author before measuring the title and icon.
            Column(
                modifier = Modifier.weight(1f, fill = false),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BoxWithConstraints(Modifier.weight(1f, fill = false)) {
                    val size = minOf(maxWidth * 0.4f, maxHeight)
                    Box(
                        Modifier.size(size).background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.small),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Timeline, null, Modifier.size(size * 0.55f), tint = MaterialTheme.colorScheme.primary)
                    }
                }
                AutoMarqueeText(
                    title,
                    modifier = Modifier.fillMaxWidth(),
                    style = titleStyle,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    expandWhenReduced = false,
                )
            }
            AutoMarqueeText(
                stringResource(if (count == 1) R.string.topic_timeline_current else R.string.topic_timeline_drag),
                modifier = Modifier.fillMaxWidth(),
                style = statusStyle,
                textAlign = TextAlign.Center,
                expandWhenReduced = false,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val floor = if (post.floor == 1) stringResource(R.string.topic_timeline_main) else "#${post.floor}"
                val position = stringResource(R.string.topic_timeline_position, index + 1, count)
                AutoMarqueeText(
                    "$floor · $position",
                    modifier = Modifier.weight(2f, fill = false),
                    style = titleStyle,
                    color = MaterialTheme.colorScheme.primary,
                    expandWhenReduced = false,
                )
                AutoMarqueeText(
                    text = stringResource(R.string.topic_timeline_author, post.author),
                    modifier = Modifier.weight(1f, fill = false),
                    style = titleStyle,
                    color = MaterialTheme.colorScheme.primary,
                    expandWhenReduced = false,
                )
            }
        }
    }
}
