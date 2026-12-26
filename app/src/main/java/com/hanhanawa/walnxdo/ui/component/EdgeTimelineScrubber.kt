package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.CircularProgressIndicatorDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ProgressIndicatorDefaults
import com.hanhanawa.walnxdo.R
import kotlin.math.abs
import kotlin.math.ceil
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
    val round = LocalConfiguration.current.isScreenRound
    val density = LocalDensity.current
    val topGap = if (round) 0.dp else {
        val pillPadding = with(density) { flatTimeTextStyle().lineHeight.toDp() }
        maxOf(32.dp, rememberTimeTextWidth() + pillPadding + 16.dp)
    }
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.background
    val colors = ProgressIndicatorDefaults.colors(indicatorColor = primary)
    val strokeWidth = CircularProgressIndicatorDefaults.smallStrokeWidth
    val release = rememberUpdatedState(onRelease)
    val update = rememberUpdatedState(onProgressChange)
    val cancel = rememberUpdatedState(onCancel)
    val normalizedProgress by remember(progress) {
        derivedStateOf { progress().coerceIn(0f, 1f) }
    }
    val scrubberDescription = stringResource(R.string.edge_timeline_scrubber_description)
    val scrubberState = stringResource(R.string.edge_timeline_scrubber_state, (normalizedProgress * 100).roundToInt())

    BoxWithConstraints(modifier.fillMaxSize()) {
        val track = remember(constraints, density, round, topGap) {
            with(density) {
                TimelineTrack(
                    Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()),
                    round, topGap.toPx(), (ThumbRadius + ThumbOutline).toPx(), 1.dp.toPx(),
                )
            }
        }
        Spacer(
            Modifier
                .fillMaxSize()
                .semantics(mergeDescendants = true) {
                    contentDescription = scrubberDescription
                    stateDescription = scrubberState
                    progressBarRangeInfo = ProgressBarRangeInfo(normalizedProgress, 0f..1f)
                }
                .drawWithCache {
                val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val segment = Path()
                onDrawBehind {
                    val distance = track.measure.length * progress().coerceIn(0f, 1f)
                    drawPath(track.path, colors.trackBrush, style = stroke)
                    segment.reset()
                    if (track.measure.getSegment(0f, distance, segment, true)) {
                        drawPath(segment, colors.indicatorBrush, style = stroke)
                    }
                    val center = track.measure.getPosition(distance)
                    drawCircle(outline, (ThumbRadius + ThumbOutline).toPx(), center)
                    drawCircle(primary, ThumbRadius.toPx(), center)
                }
            }.pointerInput(track, enabled, progress) {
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

// Drawing and hit testing share the same path length, including rounded corners.
private class TimelineTrack(size: Size, round: Boolean, gap: Float, inset: Float, sampleSpacing: Float) {
    val path = Path().apply {
        val bounds = Rect(Offset.Zero, size).deflate(inset)
        if (round) {
            arcTo(Rect(bounds.center, bounds.size.minDimension / 2f), 300f, 300f, true)
        } else {
            val radius = bounds.size.minDimension * 0.12f
            val centers = bounds.deflate(radius)
            val halfGap = minOf(gap, centers.width) / 2f
            moveTo(bounds.center.x + halfGap, bounds.top)
            arcTo(Rect(centers.topRight, radius), 270f, 90f, false)
            arcTo(Rect(centers.bottomRight, radius), 0f, 90f, false)
            arcTo(Rect(centers.bottomLeft, radius), 90f, 90f, false)
            arcTo(Rect(centers.topLeft, radius), 180f, 90f, false)
            lineTo(bounds.center.x - halfGap, bounds.top)
        }
    }
    val measure = PathMeasure().apply { setPath(path, false) }
    private val intervals = ceil(measure.length / sampleSpacing).toInt().coerceAtLeast(1)
    private val points = Array(intervals + 1) { measure.getPosition(measure.length * it / intervals) }

    private fun nearest(position: Offset): Int =
        points.indices.minBy { (points[it] - position).getDistanceSquared() }

    fun distanceToEdge(position: Offset): Float = (points[nearest(position)] - position).getDistance()

    fun fractionAt(position: Offset): Float = nearest(position).toFloat() / intervals
}
