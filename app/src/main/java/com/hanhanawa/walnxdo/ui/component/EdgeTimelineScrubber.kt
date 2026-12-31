package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import com.hanhanawa.walnxdo.R
import kotlin.math.abs
import kotlin.math.roundToInt

private val ThumbRadius = 6.dp
private val ThumbOutline = 1.5.dp

@Composable
internal fun EdgeTimelineScrubber(
    progress: () -> Float,
    enabled: Boolean,
    onProgressChange: (Float) -> Unit,
    onCancel: (Float) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val radius = ThumbRadius + ThumbOutline
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.background
    val release = rememberUpdatedState(onRelease)
    val update = rememberUpdatedState(onProgressChange)
    val cancel = rememberUpdatedState(onCancel)
    val normalizedProgress by remember(progress) {
        derivedStateOf { progress().coerceIn(0f, 1f) }
    }
    val scrubberDescription = stringResource(R.string.edge_timeline_scrubber_description)
    val scrubberState = stringResource(R.string.edge_timeline_scrubber_state, (normalizedProgress * 100).roundToInt())

    EdgeProgressIndicator(progress, modifier, inset = radius) { track ->
        Spacer(
            Modifier.align(AbsoluteAlignment.TopLeft)
                .absoluteOffset {
                    val center = track.point(normalizedProgress)
                    IntOffset((center.x - radius.toPx()).roundToInt(), (center.y - radius.toPx()).roundToInt())
                }
                .size(radius * 2)
                .background(primary, CircleShape)
                .border(ThumbOutline, outline, CircleShape),
        )
        Spacer(
            Modifier.fillMaxSize()
                .semantics(mergeDescendants = true) {
                    contentDescription = scrubberDescription
                    stateDescription = scrubberState
                    progressBarRangeInfo = ProgressBarRangeInfo(normalizedProgress, 0f..1f)
                }
                .pointerInput(track, enabled, progress) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(pass = PointerEventPass.Initial)
                        val start = progress()
                        val edge = track.distanceToEdge(down.position) <= 24.dp.toPx()
                        var dragging = false
                        var horizontal = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.singleOrNull() ?: break
                                if (change.id != down.id || change.isConsumed) break
                                val delta = change.position - down.position
                                if (!dragging) {
                                    if (!change.pressed) {
                                        if (delta.getDistance() < viewConfiguration.touchSlop) {
                                            change.consume()
                                            release.value()
                                        }
                                        break
                                    }
                                    if (delta.getDistance() < viewConfiguration.touchSlop) continue
                                    horizontal = abs(delta.x) > abs(delta.y)
                                    // Leave rightward swipes from the left edge to system Back.
                                    if (down.position.x < 20.dp.toPx() && horizontal && delta.x > 0f) break
                                    dragging = true
                                }
                                change.consume()
                                val fraction = when {
                                    edge -> track.fractionAt(change.position)
                                    horizontal -> start + delta.x / (size.width * 0.45f)
                                    else -> start + delta.y / (size.height * 0.45f)
                                }
                                update.value(fraction.coerceIn(0f, 1f))
                                if (!change.pressed) {
                                    dragging = false
                                    release.value()
                                    break
                                }
                            }
                        } finally {
                            if (dragging) cancel.value(start)
                        }
                    }
                },
        )
    }
}
