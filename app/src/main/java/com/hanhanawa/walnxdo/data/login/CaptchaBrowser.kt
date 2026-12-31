package com.hanhanawa.walnxdo.data.login

import android.webkit.WebMessage
import android.webkit.WebMessagePort
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.core.net.toUri
import com.hanhanawa.walnxdo.data.browser.BrowserSession
import com.hanhanawa.walnxdo.data.browser.WebFailure
import kotlinx.coroutines.CompletableDeferred

private const val origin = "https://appassets.androidplatform.net"
private const val captchaPage = "$origin/login/hcaptcha.html"

// Only the local page receives the port. The widget never receives login fields or native cookies.
internal class CaptchaBrowser : BrowserSession(captchaPage, permits = { it == captchaPage }) {
    val answer = CompletableDeferred<String>()
    private var receiver: WebMessagePort? = null

    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        val url = request.url
        if (request.isForMainFrame && url.toString() == entry) {
            return WebResourceResponse("text/html", "UTF-8", captchaHtml.byteInputStream())
        }
        val host = url.host.orEmpty()
        if (!request.isForMainFrame && url.scheme == "https" && (host == "hcaptcha.com" || host.endsWith(".hcaptcha.com"))) {
            return null
        }
        return WebResourceResponse("text/plain", "UTF-8", 403, "Forbidden", emptyMap(), null)
    }

    // The local document is empty until the widget script loads.
    override fun onPageCommitVisible(view: WebView, url: String) = Unit

    override fun onPageFinished(view: WebView, url: String) {
        if (!active(view) || url != entry) return
        disconnect()
        val (local, page) = view.createWebMessageChannel()
        receiver = local
        local.setWebMessageCallback(object : WebMessagePort.WebMessageCallback() {
            override fun onMessage(port: WebMessagePort, message: WebMessage) {
                if (receiver !== local || !active(view)) return
                val token = message.data.orEmpty()
                if (token == "ready") return super@CaptchaBrowser.onPageCommitVisible(view, entry)
                disconnect()
                if (token.isBlank()) return fail(WebFailure.Network)
                answer.complete(token)
            }
        })
        view.postWebMessage(WebMessage("hcaptcha", arrayOf(page)), origin.toUri())
    }

    fun disconnect() {
        receiver?.close()
        receiver = null
    }
}

private const val captchaHtml = """
<!doctype html>
<meta name="viewport" content="width=device-width, initial-scale=1">
<style>
    body { margin:0; background:black; display:grid; min-height:100vh; place-items:center }
</style>
<div id="challenge"></div>
<script>
window.addEventListener("message", event => {
    if (event.data !== "hcaptcha" || !event.ports.length) return;
    const port = event.ports[0];
    const fail = () => port.postMessage("");
    window.showChallenge = () => {
        hcaptcha.render("challenge", {
            sitekey: "a776b4ac-8c4c-441e-986a-c6ee9ed8cf08",
            theme: "dark", size: "compact",
            callback: token => port.postMessage(token),
            "error-callback": fail, "expired-callback": fail, "chalexpired-callback": fail
        });
        port.postMessage("ready");
    };
    const script = document.createElement("script");
    script.src = "https://js.hcaptcha.com/1/api.js?onload=showChallenge&render=explicit";
    script.onerror = fail;
    document.head.appendChild(script);
}, {once:true});
</script>
"""
