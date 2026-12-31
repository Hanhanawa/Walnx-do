package com.hanhanawa.walnxdo.data.login

import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import com.hanhanawa.walnxdo.data.browser.BrowserSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import com.hanhanawa.walnxdo.data.browser.WebFailure

internal class LoginBrowser(
    private val authorization: BrowserAuthorization,
    private val scope: CoroutineScope,
    private val onVerification: (Boolean) -> Unit,
) : BrowserSession(authorization.entry) {
    private var gatewayRecovery = false
    private var gatewayRecoveryAttempted = false

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val uri = request.url
        if (request.isForMainFrame && uri.scheme == "discourse" && LoginSite.permits(view.url.orEmpty())) {
            scope.launch {
                if (!authorization.accept(uri)) fail(WebFailure.Security)
            }
            return true
        }
        return super.shouldOverrideUrlLoading(view, request)
    }

    override fun onPageCommitVisible(view: WebView, url: String) {
        super.onPageCommitVisible(view, url)
        val page = url.substringBefore('?').trimEnd('/')
        if (!active(view) || !gatewayRecovery || page != LoginSite.ENTRY.trimEnd('/') || LoginSite.isChallengePage(url)) return
        gatewayRecovery = false
        onVerification(false)
        view.post { if (active(view)) view.loadUrl(authorization.entry) }
    }

    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (!state.value.opened) onVerification(LoginSite.isChallengePage(url))
    }

    override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
        // Providers and verification pages can be interactive even on HTTP errors.
        if (request.isForMainFrame && !LoginSite.permits(request.url.toString())) return
        if (request.isForMainFrame && LoginSite.hasChallengeHeader(response.responseHeaders)) {
            if (!state.value.opened) onVerification(true)
            return
        }
        if (request.isForMainFrame && request.url.toString() == authorization.entry &&
            response.statusCode in 500..599 && !gatewayRecoveryAttempted
        ) {
            gatewayRecoveryAttempted = true
            gatewayRecovery = true
            onVerification(true)
            view.post { if (active(view)) view.loadUrl(LoginSite.ENTRY) }
            return
        }
        super.onReceivedHttpError(view, request, response)
    }
}
