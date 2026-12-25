package com.hanhanawa.walnxdo.data.login

import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import com.hanhanawa.walnxdo.data.browser.BrowserSession

internal class LoginBrowser(
    private val onVerification: (Boolean) -> Unit,
) : BrowserSession(LoginSite.ENTRY, LoginSite::permits) {
    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (!state.value.opened) onVerification(LoginSite.isChallengePage(url))
    }

    override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
        // Keep the site's verification page visible even on a non-2xx response.
        if (request.isForMainFrame && LoginSite.hasChallengeHeader(response.responseHeaders)) {
            if (!state.value.opened) onVerification(true)
            return
        }
        super.onReceivedHttpError(view, request, response)
    }
}
