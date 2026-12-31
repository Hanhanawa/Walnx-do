package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.wear.compose.material3.MaterialTheme
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first

internal val LocalPageLoad = compositionLocalOf<PageLoad?> { null }

// Only a full-page loading state opens a gate. Later scrolling and refreshes never reopen it.
internal class PageLoad(initiallyWaiting: Boolean = false) {
    var waiting by mutableStateOf(initiallyWaiting)
    var pending by mutableIntStateOf(0)

    suspend fun awaitContent() {
        do {
            snapshotFlow { pending }.first { it == 0 }
            // A completed request can reveal a new lazy item or an inline image on layout.
            withFrameNanos { }
            withFrameNanos { }
        } while (pending != 0)
        waiting = false
    }
}

@Composable
internal fun AwaitPageResource(loading: Boolean, page: Boolean = false) {
    if (!loading) return
    val load = LocalPageLoad.current ?: return
    if (!page && !load.waiting) return
    DisposableEffect(load) {
        load.waiting = true
        load.pending++
        onDispose { load.pending-- }
    }
}

internal fun Modifier.loadingSurface() = pointerInput(Unit) { awaitCancellation() }

@Composable
internal fun PageLoadingOverlay() {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).loadingSurface()) {
        CenteredLoading()
    }
}

@Composable
fun Background(content: @Composable BoxScope.() -> Unit) {
    val page = remember { PageLoad() }
    val load = LocalPageLoad.current?.takeIf { it.waiting } ?: page
    val covering = load === page && page.waiting
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        CompositionLocalProvider(LocalPageLoad provides load) {
            val screen = Modifier.fillMaxSize()
            Box(if (covering) screen.clearAndSetSemantics { } else screen, content = content)
        }
        if (covering) {
            LaunchedEffect(load) { load.awaitContent() }
            PageLoadingOverlay()
        }
    }
}
