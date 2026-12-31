package com.hanhanawa.walnxdo.ui.screen.browser

import android.webkit.WebView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.browser.BrowserSession
import com.hanhanawa.walnxdo.data.browser.BrowserState
import com.hanhanawa.walnxdo.data.browser.WebFailure
import com.hanhanawa.walnxdo.ui.component.Background
import com.hanhanawa.walnxdo.ui.component.LoadFailureScreen
import com.hanhanawa.walnxdo.ui.component.LoadingIndicator
import com.hanhanawa.walnxdo.ui.component.TimeText
import com.hanhanawa.walnxdo.ui.component.screenContentWidthFraction
import com.hanhanawa.walnxdo.ui.component.PageWebView
import com.hanhanawa.walnxdo.ui.navigation.PageBackHandler

// Adapted from BakaSU Manager's BrowserPage (wear/screen/webui/BrowserPage.kt).
// Author: Hanhan_awa
@Composable
internal fun BrowserPage(url: String, verification: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val system = LocalUriHandler.current
    var attempt by remember(url) { mutableIntStateOf(0) }
    key(url, attempt) {
        val browser = remember {
            BrowserSession(url, onExternal = { target ->
                try {
                    system.openUri(target)
                } catch (_: IllegalArgumentException) {
                    Toast.makeText(context, R.string.failure_link_open, Toast.LENGTH_SHORT).show()
                }
            })
        }
        val state by browser.state.collectAsStateWithLifecycle()
        val error = state.failure
        val canReload = state.opened && (error == WebFailure.Network || error == WebFailure.Timeout)
        val ready = state.opened && !state.reloading
        val leave = {
            browser.captureCookies()
            onBack()
        }
        if (error == null || canReload) {
            BrowserContent(browser, state, enabled = ready && error == null, onBack = leave)
        }
        PageBackHandler((canReload || state.reloading) && state.hasHistory) { if (!browser.back()) leave() }
        if (error != null) {
            if (error == WebFailure.Unavailable && attempt == 0) {
                LaunchedEffect(browser) {
                    try {
                        system.openUri(url)
                        leave()
                    } catch (_: IllegalArgumentException) {
                        // Keep Retry available if there is no external browser.
                    }
                }
            }
            val reason = when (error) {
                WebFailure.Unavailable -> R.string.login_web_unavailable
                WebFailure.Security -> R.string.browser_security
                WebFailure.Network -> R.string.browser_load_failed
                WebFailure.Renderer -> R.string.login_web_renderer
                WebFailure.Timeout -> R.string.login_web_timeout
            }
            Background {
                LoadFailureScreen(stringResource(reason), leave, onRetry = {
                    if (canReload) browser.reload() else attempt++
                })
            }
        }
        if (error == null && !ready) {
            BrowserLoadingPage(
                title = if (verification) R.string.login_opening_challenge else R.string.browser_opening,
                hint = if (verification) R.string.login_challenge_hint else null,
            )
        }
    }
}

@Composable
internal fun BrowserLoadingPage(@StringRes title: Int, @StringRes hint: Int? = null) {
    Background {
        ScreenScaffold(contentPadding = PaddingValues(0.dp), timeText = {}, overscrollEffect = null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            ) {
                if (LocalScreenIsActive.current && !LocalReduceMotion.current) LoadingIndicator()
                val width = Modifier.fillMaxWidth(screenContentWidthFraction())
                Text(
                    stringResource(title),
                    modifier = width,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (hint != null) Text(
                    stringResource(hint),
                    modifier = width,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TimeText()
    }
}

@Composable
internal fun BrowserContent(browser: BrowserSession, state: BrowserState, enabled: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val active = LocalScreenIsActive.current
    val background = MaterialTheme.colorScheme.background.toArgb()
    var page by remember(browser) { mutableStateOf<WebView?>(null) }
    DisposableEffect(browser) { onDispose { browser.close() } }
    LaunchedEffect(browser, active) {
        if (!active || page != null) return@LaunchedEffect
        // Show the loading page before creating the WebView.
        withFrameNanos { }
        withFrameNanos { }
        page = browser.create(context, background)
    }
    val view = page ?: return
    if (active) LifecycleResumeEffect(view) {
        browser.resume(true)
        onPauseOrDispose { browser.resume(false) }
    }
    PageWebView(
        webView = view,
        enabled = enabled,
        loadProgress = state.progress,
        hasHistory = state.hasHistory,
        innerAtTop = state.innerAtTop,
        onBack = { if (!browser.back()) onBack() },
    )
}
