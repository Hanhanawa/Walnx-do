package com.hanhanawa.walnxdo.ui.navigation

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.foundation.LocalScreenIsActive

// Move the existing Home entry by content key. Wear still handles predictive back.
internal data class FeedTopicScene(
    val topic: Scene<NavKey>,
    val home: NavEntry<NavKey>,
) : Scene<NavKey> by topic {
    override val entries = listOf(home) + topic.entries
    override val metadata = topic.metadata + NavDisplay.transitionSpec {
        EnterTransition.None togetherWith ExitTransition.None
    }

    override val content: @Composable () -> Unit = {
        val transition = LocalNavAnimatedContentScope.current.transition
        val progress by transition.animateFloat(
            transitionSpec = { tween(easing = LinearEasing) },
            label = "feed-to-topic",
        ) { if (it == EnterExitState.PreEnter) 0f else 1f }
        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalScreenIsActive provides false) {
                Box(
                    Modifier.fillMaxSize().clearAndSetSemantics {}.layout { measurable, constraints ->
                        val feed = measurable.measure(constraints)
                        layout(feed.width, feed.height) {
                            val amount = progress
                            // Do not place Home while the topic covers it.
                            if (amount < 1f) feed.placeWithLayer(0, 0) {
                                translationX = -size.width * amount / 4f
                                scaleX = 1f - 0.1f * amount
                                scaleY = scaleX
                                alpha = 1f - 0.5f * amount
                            }
                        }
                    },
                ) { home.Content() }
            }
            Box(Modifier.fillMaxSize().graphicsLayer {
                translationX = size.width * (1f - progress)
                scaleX = 0.9f + 0.1f * progress
                scaleY = scaleX
            }) { topic.content() }
        }
    }
}

private val pageTransitions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
    val pop = (
        scaleIn(tween(easing = LinearEasing), initialScale = 0.9f) +
            slideInHorizontally(tween(easing = LinearEasing)) { -it / 4 } +
            fadeIn(tween(easing = LinearEasing), initialAlpha = 0.5f)
        ) togetherWith (
        slideOutHorizontally(tween(easing = LinearEasing)) { it } +
            scaleOut(tween(easing = LinearEasing), targetScale = 0.9f)
        )
    NavDisplay.transitionSpec {
        (
            slideInHorizontally(tween(easing = LinearEasing)) { it } +
                scaleIn(tween(easing = LinearEasing), initialScale = 0.9f)
            ) togetherWith (
            scaleOut(tween(easing = LinearEasing), targetScale = 0.9f) +
                slideOutHorizontally(tween(easing = LinearEasing)) { -it / 4 } +
                fadeOut(tween(easing = LinearEasing), targetAlpha = 0.5f)
            )
    } + NavDisplay.popTransitionSpec { pop } + NavDisplay.predictivePopTransitionSpec { pop }
} else {
    NavDisplay.transitionSpec {
        (
            slideInHorizontally(spring(0.8f, 300f)) { it / 2 } +
                scaleIn(spring(1f, 500f), initialScale = 0.8f) +
                fadeIn(spring(1f, 1500f))
            ) togetherWith (
            scaleOut(spring(1f, 150f), targetScale = 0.85f) +
                slideOutHorizontally(spring(0.8f, 200f)) { -it / 2 } +
                fadeOut(spring(1f, 1400f))
            )
    }
}

// Omitting the specs would restore NavDisplay's default motion.
private val staticTransitions = (EnterTransition.None togetherWith ExitTransition.None).let { none ->
    NavDisplay.transitionSpec { none } + NavDisplay.popTransitionSpec { none } + NavDisplay.predictivePopTransitionSpec { none }
}

internal fun withPageTransitions(
    reduceMotion: Boolean,
    provider: (NavKey) -> NavEntry<NavKey>,
): (NavKey) -> NavEntry<NavKey> {
    val transitions = if (reduceMotion) staticTransitions else pageTransitions
    return { key ->
        val entry = provider(key)
        NavEntry(key, entry.contentKey, transitions + entry.metadata) { entry.Content() }
    }
}
