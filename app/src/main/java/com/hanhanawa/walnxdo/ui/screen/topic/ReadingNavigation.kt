package com.hanhanawa.walnxdo.ui.screen.topic

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.rememberUpdatedState
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.isActive
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.compose.runtime.key
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnVisibleItemInfo
import androidx.wear.compose.material3.ListHeaderDefaults
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.ui.component.HeadingAnchor
import com.hanhanawa.walnxdo.ui.component.timeTextSafeTop
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

// Grouping and measurement share this content type.
internal class ReadingSectionHeader {
    private var labelHeight = 0
    val labelModifier = Modifier.onSizeChanged { labelHeight = it.height }

    fun labelTopPx(item: TransformingLazyColumnVisibleItemInfo, paddingDifferencePx: Int): Int {
        val top = (item.measuredHeight - labelHeight + paddingDifferencePx) / 2
        return item.offset + top * item.transformedHeight / item.measuredHeight
    }
}

internal data class ReadingJumpInsets(
    val postTopPx: Int,
    val safeTopPx: Int,
    val headerPaddingDifferencePx: Int,
)

@Composable
internal fun readingJumpInsets(): ReadingJumpInsets {
    val safeTop = timeTextSafeTop()
    val padding = ListHeaderDefaults.SubHeaderContentPadding
    return with(LocalDensity.current) {
        ReadingJumpInsets(
            postTopPx = maxOf(42.dp, safeTop).roundToPx(),
            safeTopPx = safeTop.roundToPx(),
            headerPaddingDifferencePx = padding.calculateTopPadding().roundToPx() -
                padding.calculateBottomPadding().roundToPx(),
        )
    }
}

// The list initially centers oversized cards.
internal suspend fun TransformingLazyColumnState.scrollItemToTop(
    index: Int,
    insets: ReadingJumpInsets,
    heading: HeadingAnchor? = null,
): Boolean {
    if (index < 0) return false
    withFrameNanos { }
    if (index >= layoutInfo.totalItemsCount) return false
    scrollToItem(index)
    withFrameNanos { }
    withFrameNanos { }
    val item = layoutInfo.visibleItems.firstOrNull { it.index == index } ?: return false
    val delta = item.offset - insets.postTopPx
    if (kotlin.math.abs(delta) > 2) scrollBy(delta.toFloat())
    if (heading == null) {
        // Include the section gap only for the first post in a group.
        if (insets.safeTopPx == 0) return true
        repeat(3) {
            val previous = layoutInfo.visibleItems.firstOrNull { it.index == index - 1 } ?: return true
            val header = previous.contentType as? ReadingSectionHeader ?: return true
            val overlap = insets.safeTopPx - header.labelTopPx(previous, insets.headerPaddingDifferencePx)
            if (overlap <= 0 || scrollBy(-overlap.toFloat()) == 0f) return true
        }
        return true
    }

    // Async content can shift the transformed position.
    val coordinates = withTimeoutOrNull(2000) {
        snapshotFlow { heading.coordinates }.first { it?.isAttached == true }
    } ?: return false
    repeat(3) {
        withFrameNanos { }
        if (!coordinates.isAttached) return false
        val offset = coordinates.positionInRoot().y - insets.postTopPx
        if (kotlin.math.abs(offset) <= 2f) return true
        if (kotlin.math.abs(scrollBy(offset)) < 1f) {
            return coordinates.isAttached && coordinates.positionInRoot().y in 0f..layoutInfo.viewportSize.height.toFloat()
        }
    }
    return coordinates.isAttached && coordinates.positionInRoot().y in 0f..layoutInfo.viewportSize.height.toFloat()
}

// Resizing changes the center offset but not the target top.
internal data class ReadingJumpEntry(
    val key: String,
    val label: String,
    val scrollOffset: Int,
    val top: Int? = null,
)

internal val ReadingJumpHistorySaver = listSaver<List<ReadingJumpEntry>, Any>(
    save = { history -> history.map { listOf(it.key, it.label, it.scrollOffset, it.top) } },
    restore = { saved ->
        // Legacy anchors are flat triples.
        val rows = if (saved.firstOrNull() is String) saved.chunked(3) else saved.filterIsInstance<List<*>>()
        rows.mapNotNull { fields ->
            ReadingJumpEntry(
                fields.getOrNull(0) as? String ?: return@mapNotNull null,
                fields.getOrNull(1) as? String ?: return@mapNotNull null,
                fields.getOrNull(2) as? Int ?: return@mapNotNull null,
                fields.getOrNull(3) as? Int,
            )
        }
    },
)

internal suspend fun TransformingLazyColumnState.restoreReadingAnchor(index: Int, offset: Int, top: Int?) {
    scrollToItem(index, offset)
    if (top == null) return
    repeat(3) {
        withFrameNanos { }
        if (isScrollInProgress) return
        val item = layoutInfo.visibleItems.firstOrNull { it.index == index } ?: return
        val delta = item.offset - top
        if (kotlin.math.abs(delta) <= 1 || kotlin.math.abs(scrollBy(delta.toFloat())) < 1f) return
    }
}

internal const val ReadingReturnDurationMillis = 3200L

@Composable
internal fun ReadingProgress(topic: Long, visible: () -> TopicPost?) {
    val actions = LocalForumActions.current
    if (!actions.writable) return
    val current by rememberUpdatedState(visible)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(topic, lifecycle, actions) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val times = mutableMapOf<Int, Long>()
            try {
                while (isActive) {
                    val post = current()
                    delay(1.seconds)
                    if (post == null || current()?.id != post.id) continue
                    LocalForumStore.lastReadPost[topic] = post.id
                    times[post.floor] = (times[post.floor] ?: 0L) + 1000L
                    if (times.values.sum() >= 15_000L) {
                        actions.recordReading(topic, times)
                        times.clear()
                    }
                }
            } finally {
                if (times.isNotEmpty()) actions.recordReading(topic, times)
            }
        }
    }
}

// Only headers and footers need a separate index. Reply keys and labels come from
// the displayed (possibly sorted or filtered) list when a jump actually occurs.
internal class ReadingItems(
    private val headers: Map<String, String>,
    private val replies: List<TopicPost>,
    private val footers: Map<String, String>,
) {
    val endIndex = headers.size + replies.size - 1

    fun indexOf(key: String): Int {
        if (key in headers) return headers.keys.indexOf(key)
        if (key in footers) return endIndex + 1 + footers.keys.indexOf(key)
        val id = key.removePrefix("post-").toLongOrNull() ?: return -1
        val reply = replies.indexOfFirst { it.id == id }
        return if (reply < 0) -1 else headers.size + reply
    }

    fun replyAt(index: Int, key: Any): TopicPost? =
        replies.getOrNull(index - headers.size)?.takeIf { key == "post-${it.id}" }

    fun label(index: Int, key: String): String? =
        headers[key] ?: footers[key] ?: replyAt(index, key)?.let { "#${it.floor}" }
}

internal fun TransformingLazyColumnState.readingPosition(items: ReadingItems): ReadingJumpEntry? {
    val index = anchorItemIndex
    val item = layoutInfo.visibleItems.firstOrNull { it.index == index } ?: return null
    val key = item.key as? String ?: if (index == 0) "page-header" else "page-footer"
    val label = items.label(index, key) ?: return null
    return ReadingJumpEntry(key, label, anchorItemScrollOffset, item.offset)
}
