package com.hanhanawa.walnxdo.ui.screen.login

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.LocalReduceMotion
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.browser.WebFailure
import com.hanhanawa.walnxdo.data.login.LoginBrowser
import com.hanhanawa.walnxdo.ui.component.LoadFailureScreen
import com.hanhanawa.walnxdo.ui.screen.browser.BrowserContent
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

// Adapted from BakaSU Manager's BrowserPage (wear/screen/webui/BrowserPage.kt).
// Author: Hanhan_awa
@Composable
internal fun LoginWebPage(onBack: () -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    key(attempt) {
        LoginWebAttempt(onBack, retry = { attempt++ })
    }
}

@Composable
private fun LoginWebAttempt(onBack: () -> Unit, retry: () -> Unit) {
    var verification by remember { mutableStateOf(false) }
    val browser = remember { LoginBrowser { verification = it } }
    val state by browser.state.collectAsStateWithLifecycle()
    var purposeShown by remember(verification) { mutableStateOf(false) }
    LaunchedEffect(verification) {
        delay(if (verification) 400.milliseconds else 550.milliseconds)
        purposeShown = true
    }
    val error = state.failure
    if (error != null && purposeShown) {
        val reason = when (error) {
            WebFailure.Unavailable -> R.string.login_web_unavailable
            WebFailure.Security -> R.string.login_web_security
            WebFailure.Network -> R.string.login_web_network
            WebFailure.Renderer -> R.string.login_web_renderer
            WebFailure.Timeout -> R.string.login_web_timeout
        }
        LoadFailureScreen(stringResource(reason), onBack, retry)
        return
    }

    val ready = state.opened && purposeShown && error == null
    Box(Modifier.fillMaxSize()) {
        if (error == null) {
            val window = LocalActivity.current?.window
            if (ready && window != null) {
                DisposableEffect(window) {
                    val flag = WindowManager.LayoutParams.FLAG_SECURE
                    val owned = window.attributes.flags and flag == 0
                    if (owned) window.addFlags(flag)
                    onDispose { if (owned) window.clearFlags(flag) }
                }
            }
            BrowserContent(browser, state, ready, onBack)
        }
        AnimatedVisibility(
            visible = !ready,
            enter = EnterTransition.None,
            exit = fadeOut(tween(if (LocalReduceMotion.current) 0 else 140)),
        ) {
            LoginLoadingPage(
                if (verification) R.string.login_opening_challenge else R.string.login_opening_site,
                if (verification) R.string.login_challenge_hint else R.string.login_web_manual,
            )
        }
    }
}
