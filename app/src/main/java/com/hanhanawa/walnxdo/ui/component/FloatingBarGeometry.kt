package com.hanhanawa.walnxdo.ui.component

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt

// Compute the arc and insets in pixels; convert to dp only at layout.
internal data class FloatingBarGeometry(
    val density: Float,
    val touchPx: Int,
    val buttonPx: Int,
    val gapPx: Int,
    val bottomPx: Int,
    val pillWidthPx: Int,
) {
    val occupiedPx: Int get() = bottomPx + touchPx
}

internal fun floatingBarGeometry(
    widthPx: Int,
    heightPx: Int,
    appDensity: Float,
    systemDensity: Float,
    round: Boolean,
    bottomInsetPx: Int,
): FloatingBarGeometry {
    val side = minOf(widthPx, heightPx).coerceAtLeast(1)
    // Limit scaling to fit three touch targets without changing text size.
    val density = appDensity.coerceIn(systemDensity, maxOf(systemDensity, side / 160f))
        .coerceAtMost(side / 144f)
    val shortDp = side / density
    val touch = (48f * density).roundToInt().coerceIn(1, maxOf(1, side / 3))
    val visual = (shortDp * 0.20f).coerceIn(32f, 44f) * density
    // Round both sides equally at fractional densities.
    val button = (touch - 2 * ((touch - visual) / 2f).roundToInt()).coerceIn(1, touch)
    val gap = (((shortDp - 200f) / 10f).coerceIn(0f, 4f) * density).roundToInt()
    val safety = 4f * density
    val preferred = if (round) minOf(18f * density, side * 0.075f) else side * 0.05f
    var bottom = maxOf(preferred, bottomInsetPx + safety)
    var pillWidth = widthPx * 0.86f
    if (round) {
        val radius = side / 2f
        // Keep the outer button centers inside the safe radius.
        val safeRadius = (radius - maxOf(touch / 2f, button / 2f + safety)).coerceAtLeast(0f)
        val x = touch + gap + ((widthPx - touch) and 1) * 0.5f
        val y = sqrt((safeRadius * safeRadius - x * x).coerceAtLeast(0f))
        bottom = maxOf(bottom, heightPx / 2f - y - touch / 2f)
        // Account for the rounded ends of the pill at the same height.
        val endRadius = 20f * density
        val endLimit = (radius - endRadius - safety).coerceAtLeast(0f)
        val endY = heightPx / 2f - ceil(bottom) - touch / 2f
        val halfSpan = sqrt((endLimit * endLimit - endY * endY).coerceAtLeast(0f))
        pillWidth = minOf(side * 0.76f, 2f * (halfSpan + endRadius) - 1f)
    }
    return FloatingBarGeometry(
        density, touch, button, gap, ceil(bottom).toInt(), floor(pillWidth).toInt().coerceAtLeast(touch),
    )
}
