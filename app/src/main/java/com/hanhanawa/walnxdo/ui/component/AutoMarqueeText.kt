package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.MarqueeDefaults
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

@Composable
fun AutoMarqueeText(
    text: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    fontWeight: FontWeight? = null,
    expandWhenReduced: Boolean = true,
) {
    val reduced = LocalReduceMotion.current
    val marquee = AppPreferences.marqueeEnabled && !reduced
    // Only wrapping labels need a bounded text layout to detect overflow.
    val overflowWidth = if (marquee && maxLines in 2 until Int.MAX_VALUE) {
        remember(text, style, maxLines, fontWeight, LocalDensity.current, LocalConfiguration.current) {
            mutableIntStateOf(0)
        }
    } else null
    val scroll = marquee && (maxLines == 1 || (overflowWidth?.intValue ?: 0) > 0)
    val label = if (scroll && overflowWidth != null) {
        modifier.onSizeChanged {
            if (it.width > overflowWidth.intValue) overflowWidth.intValue = 0
        }
    } else modifier
    Text(
        text = if (scroll) text.replace('\n', ' ').replace('\r', ' ') else text,
        modifier = if (scroll) label.marqueeViewport() else label,
        maxLines = when {
            reduced && expandWhenReduced -> Int.MAX_VALUE
            scroll -> 1
            else -> maxLines
        },
        softWrap = !scroll,
        overflow = if (scroll) TextOverflow.Clip else TextOverflow.Ellipsis,
        onTextLayout = { layout ->
            if (!scroll && overflowWidth != null && layout.hasVisualOverflow) {
                overflowWidth.intValue = layout.layoutInput.constraints.maxWidth
            }
        },
        color = color,
        style = style,
        textDecoration = textDecoration,
        textAlign = textAlign,
        fontWeight = fontWeight,
    )
}

@Composable
internal fun Modifier.marqueeViewport(automatic: Boolean = true): Modifier {
    val active = LocalScreenIsActive.current
    if (automatic) {
        val ready = remember { mutableStateOf(false) }
        if (!ready.value) {
            val wide = remember { mutableStateOf(false) }
            // Skip timers for passing rows without restarting a running marquee.
            if (active && LocalScreenListState.current?.isScrollInProgress != true && wide.value) {
                LaunchedEffect(Unit) {
                    delay(MarqueeDefaults.RepeatDelayMillis.milliseconds)
                    ready.value = true
                }
            }
            return drawWithContent {
                clipRect { this@drawWithContent.drawContent() }
            }.layout { measurable, constraints ->
                val item = measurable.measure(constraints.copy(maxWidth = Constraints.Infinity))
                wide.value = item.width > constraints.maxWidth
                layout(minOf(item.width, constraints.maxWidth), item.height) { item.placeRelative(0, 0) }
            }
        }
    }
    val scroll = if (automatic) {
        Modifier.basicMarquee(iterations = if (active) 2 else 0, initialDelayMillis = 0)
    } else Modifier.horizontalScroll(rememberScrollState())
    val contentWidth = remember { mutableIntStateOf(0) }
    return drawWithCache {
        if (contentWidth.intValue <= size.width) return@drawWithCache onDrawWithContent { drawContent() }
        val edge = minOf(4.dp.toPx() / size.width, 0.5f)
        val mask = Brush.horizontalGradient(
            0f to Color.Transparent,
            edge to Color.Black,
            1f - edge to Color.Black,
            1f to Color.Transparent,
        )
        val bounds = size.toRect()
        val paint = Paint()
        onDrawWithContent {
            drawContext.canvas.withSaveLayer(bounds, paint) {
                drawContent()
                drawRect(mask, blendMode = BlendMode.DstIn)
            }
        }
    }.then(scroll).onSizeChanged { contentWidth.intValue = it.width }
}
