package com.hanhanawa.walnxdo.ui.screen.media

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion

private val MediaViewerBackground = Color.Black

@Composable
internal fun ZoomableMedia(
    mediaKey: Any,
    onTap: () -> Unit,
    content: @Composable () -> Unit,
    controls: @Composable BoxScope.(Float, () -> Unit) -> Unit,
) {
    var scale by remember(mediaKey) { mutableFloatStateOf(1f) }
    var translation by remember(mediaKey) { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    val animatedScale by animateFloatAsState(
        scale, animationSpec = if (LocalReduceMotion.current) snap() else tween(180), label = "image-scale",
    )
    val tap by rememberUpdatedState(onTap)
    val toggleZoom = {
        scale = if (scale > 1.05f) 1f else 2.5f
        translation = Offset.Zero
    }
    val transformableState = rememberTransformableState { centroid, zoomChange, panChange, _ ->
        val newScale = (scale * zoomChange).coerceIn(0.8f, 5f)
        val center = Offset(viewport.width / 2f, viewport.height / 2f)
        val focus = if (centroid == Offset.Unspecified) center else centroid
        val correction = (focus - center - translation) * (1f - newScale / scale)
        val raw = if (newScale <= 1f) Offset.Zero else translation + panChange + correction
        translation = clampViewerTranslation(raw, newScale, viewport)
        scale = newScale
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MediaViewerBackground)
            .onSizeChanged { viewport = it }
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                    translationX = translation.x
                    translationY = translation.y
                }
                .pointerInput(mediaKey) {
                    detectTapGestures(
                        onTap = { tap() },
                        onDoubleTap = { toggleZoom() },
                    )
                }
                .transformable(
                    state = transformableState,
                    canPan = { scale > 1.01f },
                ),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
        controls(scale, toggleZoom)
    }
}

private fun clampViewerTranslation(offset: Offset, scale: Float, viewport: IntSize): Offset {
    if (scale <= 1f || viewport.width <= 0 || viewport.height <= 0) return Offset.Zero
    val maxX = (scale - 1f) * viewport.width / 2f
    val maxY = (scale - 1f) * viewport.height / 2f
    return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
}