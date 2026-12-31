package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.rotary.onPreRotaryScrollEvent
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import com.hanhanawa.walnxdo.R
import kotlin.math.abs

// One page per gesture, including a fling or a burst of crown input.
// Rearm even when filters hide the whole page.
private class PageGesture(private val reverseLayout: Boolean) {
    private var armed = false
    private var lastRotary: Long? = null

    fun forward(dy: Float) = if (reverseLayout) dy > 0f else dy < 0f

    fun begin(rotaryTime: Long? = null) {
        val previous = lastRotary
        lastRotary = rotaryTime
        if (rotaryTime == null || previous == null || rotaryTime - previous > 180) armed = true
    }

    fun consume(nearEnd: Boolean): Boolean {
        if (!armed || !nearEnd) return false
        armed = false
        return true
    }
}

@Composable
internal fun Modifier.paginate(
    state: TransformingLazyColumnState,
    onEndReached: (() -> Unit)?,
    endIndex: Int? = null,
    squareFooter: Boolean = false,
    reverseLayout: Boolean = false,
): Modifier {
    val gesture = remember(state, reverseLayout) { PageGesture(reverseLayout) }
    if (onEndReached == null || !LocalScreenIsActive.current || LocalPanelHosted.current || LocalScrollCaptureInProgress.current) return this
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val nearEnd by remember(state, endIndex, squareFooter) {
        derivedStateOf {
            val layout = state.layoutInfo
            val last = endIndex ?: (layout.totalItemsCount - if (squareFooter) 2 else 1)
            val height = layout.viewportSize.height
            // Reverse chat still appends at higher indices. Ignore offscreen rows and footers.
            last in 0 until layout.totalItemsCount && height > 0 && layout.visibleItems.any {
                val bottom = it.offset + it.transformedHeight
                val nearby = it.index == last || it.index == last - 1 && bottom <= height * 2
                it.offset < height && bottom > 0 && (nearby || !state.canScrollForward)
            }
        }
    }
    val advance by rememberUpdatedState {
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && gesture.consume(nearEnd)) onEndReached()
    }
    val scroll = remember(gesture) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (state.isScrollInProgress && gesture.forward(consumed.y)) advance()
                return Offset.Zero
            }
        }
    }
    val accessibilityLabel = stringResource(R.string.forum_load_more)
    return nestedScroll(scroll).onPreRotaryScrollEvent { event ->
        if (gesture.forward(-event.verticalScrollPixels)) {
            gesture.begin(event.uptimeMillis)
            advance()
        }
        false
    }.pointerInput(gesture) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            gesture.begin()
            // A drag at the limit may consume no pixels.
            if (state.canScrollForward) return@awaitEachGesture
            val slop = viewConfiguration.touchSlop
            while (true) {
                val pointer = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                if (!pointer.pressed || pointer.id != down.id) break
                val delta = pointer.position - down.position
                if (abs(delta.x) <= slop && abs(delta.y) <= slop) continue
                if (abs(delta.y) > abs(delta.x) && gesture.forward(delta.y)) advance()
                break
            }
        }
    }.semantics {
        if (nearEnd) customActions = listOf(CustomAccessibilityAction(accessibilityLabel) {
            if (!nearEnd || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return@CustomAccessibilityAction false
            onEndReached()
            true
        })
    }
}
