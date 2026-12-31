package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.CircularProgressIndicatorDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ProgressIndicatorDefaults
import com.hanhanawa.walnxdo.R
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil

@Composable
internal fun CenteredLoading(description: String = stringResource(R.string.wear_loading)) {
    if (!LocalScreenIsActive.current) return
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        LoadingIndicator(Modifier.semantics { contentDescription = description })
    }
}

@Composable
fun LoadingIndicator(modifier: Modifier = Modifier) {
    CircularProgressIndicator(
        modifier = modifier,
        colors = ProgressIndicatorDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primary),
    )
}

@Composable
internal fun EdgeProgressIndicator(
    progress: () -> Float,
    modifier: Modifier,
    indicatorColor: Color = MaterialTheme.colorScheme.primary,
    inset: Dp = CircularProgressIndicatorDefaults.FullScreenPadding + CircularProgressIndicatorDefaults.smallStrokeWidth / 2,
    overlay: (@Composable BoxScope.(EdgeTrack) -> Unit)? = null,
) {
    val stroke = CircularProgressIndicatorDefaults.smallStrokeWidth
    val padding = inset - stroke / 2
    val round = LocalConfiguration.current.isScreenRound
    if (round && overlay == null) {
        CircularProgressIndicator(
            progress = { progress().coerceIn(0f, 1f) },
            modifier = modifier.fillMaxSize().padding(padding),
            colors = ProgressIndicatorDefaults.colors(indicatorColor = indicatorColor),
            strokeWidth = stroke,
            startAngle = 300f,
            endAngle = 240f,
        )
        return
    }

    val density = LocalDensity.current
    val topGap = if (round) 0.dp else {
        val pillPadding = with(density) { flatTimeTextStyle().lineHeight.toDp() }
        maxOf(32.dp, rememberTimeTextWidth() + pillPadding + 16.dp)
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    BoxWithConstraints(modifier.fillMaxSize()) {
        val track = remember(constraints, density, round, topGap, inset) {
            with(density) {
                EdgeTrack(
                    Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()),
                    round, topGap.toPx(), inset.toPx(), 1.dp.toPx(),
                )
            }
        }
        val shape = if (round) CircleShape else RoundedCornerShape(with(density) { track.radius.toDp() } + stroke / 2)
        val brush = track.brush(progress().coerceIn(0f, 1f), indicatorColor, trackColor)
        Spacer(Modifier.matchParentSize().padding(padding).border(stroke, brush, shape))
        overlay?.invoke(this, track)
    }
}

// Measure only: the thumb, touch targets and border all follow the same perimeter.
internal class EdgeTrack(size: Size, round: Boolean, gap: Float, inset: Float, sampleSpacing: Float) {
    private val bounds = Rect(Offset.Zero, size).deflate(inset)
    val radius = bounds.size.minDimension * 0.12f
    private val path = Path().apply {
        if (round) {
            arcTo(Rect(bounds.center, bounds.size.minDimension / 2f), 300f, 300f, true)
        } else {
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
    private val measure = PathMeasure().apply { setPath(path, false) }
    private val intervals = ceil(measure.length / sampleSpacing).toInt().coerceAtLeast(1)
    private val points by lazy(LazyThreadSafetyMode.NONE) {
        Array(intervals + 1) { measure.getPosition(measure.length * it / intervals) }
    }

    fun point(progress: Float): Offset = measure.getPosition(measure.length * progress)

    private fun turn(point: Offset): Float {
        val delta = point - bounds.center
        return (atan2(delta.y, delta.x) / (2 * PI) + 1).rem(1.0).toFloat()
    }

    private val start = turn(point(0f))
    private val end = turn(point(1f))

    // The clock gap crosses the top; sweep gradients wrap at the right edge.
    fun brush(progress: Float, active: Color, track: Color): Brush {
        val current = turn(point(progress))
        if (current >= start) {
            return Brush.sweepGradient(
                0f to track, end to track, end to Color.Transparent, start to Color.Transparent,
                start to active, current to active, current to track, 1f to track,
            )
        }
        return Brush.sweepGradient(
            0f to active, current to active, current to track, end to track,
            end to Color.Transparent, start to Color.Transparent, start to active, 1f to active,
        )
    }

    private fun nearest(position: Offset): Int =
        points.indices.minBy { (points[it] - position).getDistanceSquared() }

    fun distanceToEdge(position: Offset): Float = (points[nearest(position)] - position).getDistance()

    fun fractionAt(position: Offset): Float = nearest(position).toFloat() / intervals
}
