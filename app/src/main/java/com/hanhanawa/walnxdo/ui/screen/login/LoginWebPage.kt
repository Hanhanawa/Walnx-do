package com.hanhanawa.walnxdo.ui.screen.login

import com.hanhanawa.walnxdo.data.login.AuthorizationRequest
import com.hanhanawa.walnxdo.data.login.BrowserAuthorization
import androidx.compose.runtime.retain.retain
import android.content.ActivityNotFoundException
import android.content.ComponentName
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.browser.BrowserSession
import com.hanhanawa.walnxdo.data.browser.WebFailure
import com.hanhanawa.walnxdo.data.forum.ForumFailure
import com.hanhanawa.walnxdo.data.login.BrowserCallbackActivity
import com.hanhanawa.walnxdo.data.login.BrowserGrant
import com.hanhanawa.walnxdo.data.login.LoginBrowser
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.screen.browser.BrowserLoadingPage
import com.hanhanawa.walnxdo.ui.component.LoadFailureScreen
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.screen.browser.BrowserContent
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.message
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun LoginWebPage(
    webView: Boolean,
    browser: ComponentName?,
    onAuthorize: suspend (BrowserGrant) -> ForumFailure?,
    onSignedIn: () -> Unit,
    onBack: () -> Unit,
    fromPassword: Boolean,
) {
    val applicationName = stringResource(R.string.app_name)
    val purpose = if (fromPassword) R.string.login_verify_account else R.string.login_opening_site
    val activity = LocalActivity.current
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    var retryAccount by retain { mutableStateOf<BrowserGrant?>(null) }
    var external by rememberSaveable(attempt) { mutableStateOf(!webView) }
    var launched by rememberSaveable(attempt) { mutableStateOf(false) }
    var authorization by retain(attempt) { mutableStateOf<BrowserAuthorization?>(null) }
    var login by remember(attempt) { mutableStateOf<LoginBrowser?>(null) }
    var verification by remember(attempt) { mutableStateOf(false) }
    var checking by remember(attempt) { mutableStateOf(false) }
    var failure by rememberSaveable(attempt) { mutableIntStateOf(0) }
    if (failure != 0) {
        LoadFailureScreen(
            reason = stringResource(failure),
            onBack = onBack,
            onRetry = { attempt++ },
            title = stringResource(R.string.login_authorization_failed),
        )
        return
    }

    // Keep the same attempt across browser handoffs.
    LaunchedEffect(attempt, external) {
        suspend fun verify(grant: BrowserGrant) {
            checking = true
            val error = onAuthorize(grant)
            if (error == null) {
                onSignedIn()
                return
            }
            val retryable = error == ForumFailure.Network || error == ForumFailure.RateLimited ||
                error == ForumFailure.HttpError || error == ForumFailure.VerificationRequired
            retryAccount = grant.takeIf { it.canRetryAccount && retryable }
            failure = when (error) {
                ForumFailure.SignInRequired, ForumFailure.UnexpectedContent -> R.string.login_authorization_invalid
                ForumFailure.AuthorizationExpired -> R.string.login_authorization_expired
                ForumFailure.Forbidden, ForumFailure.WriteRejected -> R.string.login_request_rejected
                else -> error.message
            }
        }

        retryAccount?.let { return@LaunchedEffect verify(it) }
        if (launched && authorization == null) {
            failure = R.string.login_authorization_expired
            return@LaunchedEffect
        }
        val pending = authorization ?: BrowserAuthorization(
            AuthorizationRequest.create(applicationName, AppPreferences.deviceClientId),
        ).also { authorization = it }
        val grant = try {
            withTimeoutOrNull(pending.remaining) {
                if (!external) {
                    login = LoginBrowser(pending, this) { verification = it }
                    return@withTimeoutOrNull pending.awaitGrant()
                }
                if (browser == null || activity == null) throw ActivityNotFoundException()
                val launch = !launched
                launched = true
                BrowserCallbackActivity.authorize(activity, browser, pending, launch)
            }
        } catch (_: ActivityNotFoundException) {
            failure = R.string.login_browser_required
            return@LaunchedEffect
        } catch (_: SecurityException) {
            failure = R.string.login_web_security
            return@LaunchedEffect
        }
        if (grant == null) {
            failure = R.string.login_authorization_expired
            return@LaunchedEffect
        }
        verify(grant)
    }

    val embedded = login
    when {
        retryAccount != null || checking -> BrowserLoadingPage(R.string.login_checking_account)
        external && launched -> ScreenList(
            pageTitle = stringResource(if (fromPassword) purpose else R.string.login_web),
            onBack = onBack,
        ) { spec ->
            item { InfoCard(spec) { Text(stringResource(R.string.login_browser_waiting)) } }
        }
        embedded == null || external -> BrowserLoadingPage(purpose, R.string.login_web_manual)
        else -> LoginWebAttempt(embedded, verification, purpose, onBack) { error ->
            if (error == WebFailure.Unavailable && browser != null) {
                external = true
                return@LoginWebAttempt
            }
            failure = error.loginMessage
        }
    }
}

internal val WebFailure.loginMessage: Int
    get() = when (this) {
        WebFailure.Unavailable -> R.string.login_web_unavailable
        WebFailure.Security -> R.string.login_web_security
        WebFailure.Network -> R.string.login_web_network
        WebFailure.Renderer -> R.string.login_web_renderer
        WebFailure.Timeout -> R.string.login_web_timeout
    }

// Adapted from BakaSU Manager's BrowserPage (wear/screen/webui/BrowserPage.kt).
// Author: Hanhan_awa
@Composable
internal fun LoginWebAttempt(
    browser: BrowserSession,
    verification: Boolean,
    @androidx.annotation.StringRes purpose: Int,
    onBack: () -> Unit,
    @androidx.annotation.StringRes hint: Int? = R.string.login_web_manual,
    onError: (WebFailure) -> Unit,
) {
    val state by browser.state.collectAsStateWithLifecycle()
    var purposeShown by remember(verification) { mutableStateOf(false) }
    LaunchedEffect(verification) {
        delay(if (verification) 400.milliseconds else 550.milliseconds)
        purposeShown = true
    }
    val error = state.failure
    if (error != null && purposeShown) {
        LaunchedEffect(error) { onError(error) }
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
            BrowserLoadingPage(
                if (verification) R.string.login_opening_challenge else purpose,
                if (verification) R.string.login_challenge_hint else hint,
            )
        }
    }
}
