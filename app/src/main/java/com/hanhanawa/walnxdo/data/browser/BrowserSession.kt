package com.hanhanawa.walnxdo.data.browser

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.http.SslError
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.view.doOnLayout
import com.hanhanawa.walnxdo.data.login.LoginSite
import com.hanhanawa.walnxdo.model.DocumentPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal fun clearBrowserSession() {
    CloudflareCookieStore.clear()
    try {
        CookieManager.getInstance().apply {
            removeAllCookies(null)
            flush()
        }
    } catch (_: RuntimeException) {
    }
    try {
        WebStorage.getInstance().deleteAllData()
    } catch (_: RuntimeException) {
    }
}

internal fun Context.clearBrowserCache(): Boolean {
    return try {
        val view = WebView(this)
        try {
            view.clearCache(true)
        } finally {
            view.destroy()
        }
        true
    } catch (_: RuntimeException) {
        false
    }
}

internal enum class WebFailure { Unavailable, Network, Security, Renderer, Timeout }

internal data class BrowserState(
    val opened: Boolean = false,
    val reloading: Boolean = false,
    val progress: Int = 0,
    val hasHistory: Boolean = false,
    val innerAtTop: Boolean = false,
    val failure: WebFailure? = null,
)

internal open class BrowserSession(
    val entry: String,
    private val permits: (String) -> Boolean = { DocumentPolicy.httpsUri(it) != null },
    private val onExternal: ((String) -> Unit)? = null,
) : WebViewClient() {
    private val status = MutableStateFlow(BrowserState())
    val state = status.asStateFlow()
    private var current: WebView? = null
    private var scrollObserver: WebViewScrollObserver? = null
    private var rendererGone = false

    fun create(context: Context, background: Int): WebView? {
        val allowed = permits(entry)
        if (!allowed) {
            fail(WebFailure.Security)
            return null
        }
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_WEBVIEW)) {
            fail(WebFailure.Unavailable)
            return null
        }
        return try {
            ViewportWebView(context).apply {
                current = this
                setBackgroundColor(background)
                overScrollMode = View.OVER_SCROLL_NEVER
                pivotX = 0f
                pivotY = 0f
                isSaveEnabled = false
                settings.apply {
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    javaScriptCanOpenWindowsAutomatically = false
                    javaScriptEnabled = allowed
                    domStorageEnabled = true
                    useWideViewPort = true
                    loadWithOverviewMode = false
                    setSupportZoom(false)
                    builtInZoomControls = false
                    displayZoomControls = false
                    textZoom = 100
                }
                CloudflareCookieStore.rememberUserAgent(settings.userAgentString)
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView, newProgress: Int) {
                        if (active(view)) status.value = status.value.copy(progress = newProgress)
                    }
                }
                webViewClient = this@BrowserSession
                doOnLayout { if (active(this) && width > 0 && height > 0) loadUrl(entry) }
            }
        } catch (_: RuntimeException) {
            fail(WebFailure.Unavailable)
            null
        }
    }

    protected fun active(view: WebView) = current === view && status.value.failure == null

    fun fail(reason: WebFailure) {
        if (status.value.failure != null) return
        status.value = status.value.copy(failure = reason, reloading = false, hasHistory = current?.canGoBack() == true)
    }

    fun back(): Boolean {
        val view = current ?: return false
        if (!view.canGoBack()) return false
        status.value = status.value.copy(failure = null, reloading = false)
        view.goBack()
        return true
    }

    fun reload() {
        val view = current ?: return
        if (status.value.reloading) return
        status.value = status.value.copy(failure = null, reloading = true)
        view.reload()
    }

    fun resume(visible: Boolean) {
        val view = current ?: return
        if (rendererGone) return
        if (visible) view.onResume() else view.onPause()
    }

    fun captureCookies() {
        if (current != null) CloudflareCookieStore.capture()
    }

    fun close() {
        val view = current ?: return
        captureCookies()
        current = null
        scrollObserver?.close(rendererGone)
        scrollObserver = null
        (view.parent as? ViewGroup)?.removeView(view)
        if (!rendererGone) view.stopLoading()
        view.destroy()
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        if (!active(view)) return true
        if (!request.isForMainFrame) return request.url.scheme != "https"
        val url = request.url.toString()
        if (permits(url)) return false
        if (onExternal != null && request.hasGesture() && request.url.scheme in setOf("http", "mailto", "tel")) {
            onExternal(url)
            return true
        }
        fail(WebFailure.Security)
        return true
    }

    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
        if (!active(view)) return
        if (!permits(url)) {
            view.stopLoading()
            fail(WebFailure.Security)
            return
        }
        scrollObserver?.close()
        scrollObserver = null
        status.value = status.value.copy(innerAtTop = false)
    }

    override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
        if (active(view)) status.value = status.value.copy(hasHistory = view.canGoBack())
    }

    override fun onPageCommitVisible(view: WebView, url: String) {
        if (!active(view)) return
        if (!permits(url)) {
            fail(WebFailure.Security)
            return
        }
        if (!LoginSite.isChallengePage(url) && LoginSite.permits(url)) CloudflareCookieStore.capture()
        status.value = status.value.copy(opened = true, reloading = false, hasHistory = view.canGoBack())
        scrollObserver?.close()
        scrollObserver = WebViewScrollObserver(view, url) { top ->
            status.value = status.value.copy(innerAtTop = top)
        }
    }

    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        if (!active(view) || !request.isForMainFrame) return
        fail(if (error.errorCode == ERROR_TIMEOUT) WebFailure.Timeout else WebFailure.Network)
    }

    override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
        if (!active(view) || !request.isForMainFrame) return
        val url = request.url.toString()
        if (LoginSite.isChallengePage(url) || LoginSite.permits(url) && LoginSite.hasChallengeHeader(response.responseHeaders)) return
        fail(WebFailure.Network)
    }

    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
        handler.cancel()
        if (active(view)) fail(WebFailure.Security)
    }

    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        if (current !== view) return true
        rendererGone = true
        scrollObserver?.close(rendererGone = true)
        scrollObserver = null
        status.value = status.value.copy(failure = WebFailure.Renderer, reloading = false, hasHistory = false)
        return true
    }
}

// Adapted from BakaSU Manager's ViewportWebView (wear/component/PageWebView.kt).
// Map input and selection handles to the scaled web viewport.
private class ViewportWebView(context: Context) : WebView(context) {
    private val heightOverflow: Int get() = (parent as? View)?.let { height - it.height } ?: 0

    override fun getLocationInWindow(outLocation: IntArray) {
        super.getLocationInWindow(outLocation)
        outLocation[1] -= heightOverflow
    }

    override fun getLocationOnScreen(outLocation: IntArray) {
        super.getLocationOnScreen(outLocation)
        outLocation[1] += heightOverflow
    }
}
