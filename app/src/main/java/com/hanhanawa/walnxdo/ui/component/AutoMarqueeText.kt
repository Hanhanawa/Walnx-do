package com.hanhanawa.walnxdo.ui.component

import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.compose.foundation.basicMarquee
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.Text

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
    val allowWrap = maxLines > 1 && !reduced && maxLines != Int.MAX_VALUE
    val overflowWidth = if (allowWrap) {
        remember(text, style, maxLines, fontWeight, LocalDensity.current, LocalConfiguration.current) {
            mutableIntStateOf(0)
        }
    } else null
    val scroll = !reduced && (maxLines == 1 || (overflowWidth?.intValue ?: 0) > 0)
    val label = when {
        !scroll -> modifier
        overflowWidth == null -> modifier.autoMarquee()
        else -> modifier.onSizeChanged {
            if (it.width > overflowWidth.intValue) overflowWidth.intValue = 0
        }.autoMarquee()
    }
    Text(
        text = if (scroll) text.replace('\n', ' ').replace('\r', ' ') else text,
        modifier = label,
        maxLines = when {
            reduced && expandWhenReduced -> Int.MAX_VALUE
            scroll -> 1
            else -> maxLines
        },
        softWrap = !scroll,
        overflow = if (reduced && !expandWhenReduced) TextOverflow.Ellipsis else TextOverflow.Clip,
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
internal fun Modifier.autoMarquee(): Modifier {
    var contentWidth by remember { mutableIntStateOf(0) }
    var viewportWidth by remember { mutableIntStateOf(0) }
    return onSizeChanged { viewportWidth = it.width }
        .marqueeMask { contentWidth > viewportWidth }
        .basicMarquee(iterations = if (LocalScreenIsActive.current) Int.MAX_VALUE else 0)
        .onSizeChanged { contentWidth = it.width }
}

// Only overflowing text needs an offscreen mask.
private fun Modifier.marqueeMask(fade: () -> Boolean): Modifier = graphicsLayer {
    clip = true
    compositingStrategy = if (fade()) CompositingStrategy.Offscreen else CompositingStrategy.Auto
}.drawWithCache {
    val mask = if (fade() && size.width > 0f) {
        val edge = (4.dp.toPx() / size.width).coerceAtMost(0.5f)
        Brush.horizontalGradient(
            0f to Color.Transparent, edge to Color.Black,
            1f - edge to Color.Black, 1f to Color.Transparent,
        )
    } else null
    onDrawWithContent {
        drawContent()
        if (mask != null) drawRect(brush = mask, blendMode = BlendMode.DstIn)
    }
}
