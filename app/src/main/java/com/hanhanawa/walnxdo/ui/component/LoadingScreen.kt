package com.hanhanawa.walnxdo.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.ArcProgressIndicator
import androidx.wear.compose.material3.ArcProgressIndicatorDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.LinearProgressIndicatorDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ProgressIndicatorDefaults
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val LoadingFillMs = 224
private const val LoadingCollapseMs = 320
private const val LoadingFadeMs = 380
private const val HomeDelayMs = 220
private const val HomeFadeMs = 320
private const val WelcomeButtonMs = 256

// Square progress bar
private const val LoadingBarWidthFraction = 0.3417f
private const val LoadingBarCenterOffsetFraction = 0.3792f
private val BrandBelowGap = 10.dp

// Match the round indicator's sweep on square screens.
private const val SweepCycleMs = 2000
private const val SweepTravelMs = 600f
private const val SweepTailDelayMs = 300f
private val SweepEasing = CubicBezierEasing(0.3f, 0f, 0.7f, 1f)

class WelcomeEntrance internal constructor(val finish: () -> Unit) {
    internal val fillProgress = Animatable(0f)
    internal val collapseProgress = Animatable(0f)
    internal val loadingAlpha = Animatable(1f)
    internal val homeAlpha = Animatable(0f)
    internal val buttonProgress = Animatable(0f)
}

@Composable
fun StartupHost(
    onboarding: Boolean,
    content: @Composable (WelcomeEntrance?) -> Unit,
) {
    val reduced = LocalReduceMotion.current
    var dismissed by rememberSaveable { mutableStateOf(reduced) }
    val entrance = if (dismissed || reduced) null else remember { WelcomeEntrance { dismissed = true } }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val home = if (onboarding || entrance == null) Modifier else Modifier.graphicsLayer {
            alpha = entrance.homeAlpha.value
        }
        Box(Modifier.fillMaxSize().then(home)) {
            content(entrance.takeIf { onboarding })
        }
        if (entrance != null) LoadingScreen(entrance, finishing = onboarding)
    }

    if (dismissed) return
    LaunchedEffect(entrance) {
        if (entrance == null) {
            dismissed = true
            return@LaunchedEffect
        }
        // Lay out the destination before fading out the loading screen.
        withFrameNanos { }
        if (onboarding) {
            entrance.fillProgress.animateTo(1f, tween(LoadingFillMs, easing = EaseInOutSine))
            entrance.collapseProgress.animateTo(1f, tween(LoadingCollapseMs, easing = LinearEasing))
        }
        coroutineScope {
            launch { entrance.loadingAlpha.animateTo(0f, tween(LoadingFadeMs, easing = EaseInOutSine)) }
            if (onboarding) {
                entrance.buttonProgress.animateTo(1f, tween(WelcomeButtonMs, easing = LinearOutSlowInEasing))
                return@coroutineScope
            }
            entrance.homeAlpha.animateTo(1f, tween(HomeFadeMs, delayMillis = HomeDelayMs, easing = LinearOutSlowInEasing))
        }
        dismissed = true
    }
}

// Shared by the loading and welcome screens to keep the logo in place.
@Composable
internal fun StartupBrand(iconDescription: String? = null) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val iconSize = (minOf(maxWidth, maxHeight) * 0.27f).coerceIn(48.dp, 72.dp)
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(BrandBelowGap, Alignment.CenterVertically),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher),
                contentDescription = iconDescription,
                modifier = Modifier.size(iconSize),
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun LoadingScreen(entrance: WelcomeEntrance, finishing: Boolean) {
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = entrance.loadingAlpha.value }
            .background(MaterialTheme.colorScheme.background),
    ) {
        TimeText()
        StartupBrand()
        val round = LocalConfiguration.current.isScreenRound
        val side = minOf(maxWidth, maxHeight)
        StartupLoadingBar(
            modifier = Modifier.align(Alignment.Center),
            side = side,
            round = round,
            completion = entrance.takeIf { finishing },
        )
    }
}

@Composable
private fun StartupLoadingBar(
    modifier: Modifier,
    side: Dp,
    round: Boolean,
    completion: WelcomeEntrance?,
) {
    val loading = stringResource(R.string.wear_loading)
    val fill = completion?.fillProgress?.value ?: 0f
    val span = fill * (1f - (completion?.collapseProgress?.value ?: 0f))
    val container = modifier.clearAndSetSemantics {
        contentDescription = loading
        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
    }
    if (round) {
        val start = ArcProgressIndicatorDefaults.IndeterminateStartAngle
        val end = ArcProgressIndicatorDefaults.IndeterminateEndAngle
        Box(container.size(ArcProgressIndicatorDefaults.recommendedIndeterminateDiameter)) {
            if (fill < 1f) {
                ArcProgressIndicator(Modifier.matchParentSize().alpha(1f - fill))
            }
            val inset = (end - start) * (1f - span) / 2f
            if (start + inset < end - inset) {
                CircularProgressIndicator(
                    progress = { 1f },
                    startAngle = start + inset,
                    endAngle = end - inset,
                    strokeWidth = ArcProgressIndicatorDefaults.IndeterminateStrokeWidth,
                    gapSize = 0.dp,
                )
            }
        }
        return
    }

    val elapsed = if (fill == 1f) null else rememberInfiniteTransition(label = "startup").animateFloat(
        initialValue = 0f,
        targetValue = SweepCycleMs.toFloat(),
        animationSpec = infiniteRepeatable(tween(SweepCycleMs, easing = LinearEasing)),
        label = "startup sweep",
    )
    val colors = ProgressIndicatorDefaults.colors()
    Canvas(
        container.offset(y = side * LoadingBarCenterOffsetFraction)
            .width(side * LoadingBarWidthFraction)
            .padding(horizontal = 2.dp)
            .height(LinearProgressIndicatorDefaults.StrokeWidthSmall)
            .clip(CircleShape),
    ) {
        fun segment(from: Float, to: Float, alpha: Float) {
            if (from >= to) return
            val length = (to - from) * size.width
            val stroke = minOf(length, size.height)
            drawLine(
                brush = colors.indicatorBrush,
                start = Offset(size.width * from + stroke / 2f, center.y),
                end = Offset(size.width * to - stroke / 2f, center.y),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
                alpha = alpha,
            )
        }
        if (fill < 1f) drawRect(colors.trackBrush, alpha = 1f - fill)
        if (elapsed != null) {
            val time = elapsed.value
            val head = SweepEasing.transform((time / SweepTravelMs).coerceAtMost(1f))
            val tail = SweepEasing.transform(((time - SweepTailDelayMs) / SweepTravelMs).coerceIn(0f, 1f))
            segment(tail, head, 1f - fill)
        }
        if (span > 0f) segment((1f - span) / 2f, (1f + span) / 2f, 1f)
    }
}
