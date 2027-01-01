package com.hanhanawa.walnxdo.ui.navigation

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.wear.compose.foundation.LocalScreenIsActive
import com.hanhanawa.walnxdo.ui.state.AppPreferences

// On API 35 and earlier, the innermost Wear scene owns the swipe.
internal val LocalBack = compositionLocalOf<LegacyBack?> { null }

internal class LegacyBack {
    val owners = mutableStateListOf<Pair<Any, (() -> Unit)?>>()
    val intercepted get() = owners.isNotEmpty()
    val allowSwipe get() = !AppPreferences.disableSwipeBack && !intercepted
}

internal fun Modifier.legacyBackGesture(owner: LegacyBack): Modifier {
    val full = fillMaxSize()
    val action = owner.owners.lastOrNull()?.second ?: return full
    if (AppPreferences.disableSwipeBack) return full
    return full.pointerInput(action) {
        var distance = 0f
        detectHorizontalDragGestures(
            onDragStart = { distance = 0f },
            onDragEnd = {
                if (distance >= size.width * 0.35f) action()
            },
            onHorizontalDrag = { change, dx ->
                change.consume()
                distance += dx
            },
        )
    }
}

@Composable
internal fun LegacyBackOwner(enabled: Boolean, action: (() -> Unit)? = null) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA || !enabled || !LocalScreenIsActive.current) return
    val owner = LocalBack.current ?: return
    val current by rememberUpdatedState(action)
    DisposableEffect(owner, action != null) {
        val key = Any()
        owner.owners.add(key to action?.let { { current?.invoke() } })
        onDispose { owner.owners.removeAll { it.first === key } }
    }
}

@Composable
internal fun PageBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled && LocalScreenIsActive.current, onBack)
    LegacyBackOwner(enabled, onBack)
}
