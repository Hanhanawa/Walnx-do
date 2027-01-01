package com.hanhanawa.walnxdo.data.browser

import android.webkit.WebMessage
import android.webkit.WebMessagePort
import android.webkit.WebView
import androidx.core.net.toUri

// Adapted from BakaSU Manager's wear/component/WebViewScrollObserver.kt.
// Native scroll offsets do not include scrollable regions inside the page.
internal class WebViewScrollObserver(
    webView: WebView,
    url: String,
    private val onTopChanged: (Boolean) -> Unit,
) : WebMessagePort.WebMessageCallback() {
    private var port: WebMessagePort? = null
    private var closed = false

    init {
        val origin = url.toUri().buildUpon().path(null).clearQuery().fragment(null).build()
        webView.evaluateJavascript(
            """
            (() => {
                function connect(event) {
                    if (event.data !== 'wear-scroll' || !event.ports.length) return;
                    window.removeEventListener('message', connect);
                    const port = event.ports[0];
                    const scrolled = new Set();
                    let previous;
                    let frame;
                    function visible(element) {
                        const rect = element.getBoundingClientRect();
                        const x = (Math.max(0, rect.left) + Math.min(innerWidth, rect.right)) / 2;
                        const y = (Math.max(0, rect.top) + Math.min(innerHeight, rect.bottom)) / 2;
                        return element.contains(document.elementFromPoint(x, y));
                    }
                    function publish() {
                        frame = 0;
                        // Restored pages can already be scrolled before their first scroll event.
                        const center = document.elementFromPoint(innerWidth / 2, innerHeight / 2);
                        for (let node = center; node; node = node.parentElement) {
                            if (node.scrollTop > 0) scrolled.add(node);
                        }
                        for (const element of scrolled) {
                            if (!element.isConnected || element.scrollTop <= 0) scrolled.delete(element);
                        }
                        const top = scrollY <= 0 && !Array.from(scrolled).some(visible);
                        if (top === previous) return;
                        previous = top;
                        port.postMessage(String(top));
                    }
                    function schedule() {
                        if (!frame) frame = requestAnimationFrame(publish);
                    }
                    function scroll(event) {
                        if (event.target instanceof Element) scrolled.add(event.target);
                        schedule();
                    }
                    const changes = new MutationObserver(schedule);
                    changes.observe(document, {
                        subtree: true, childList: true, attributes: true,
                        attributeFilter: ['hidden', 'inert', 'aria-hidden', 'data-active', 'class', 'style']
                    });
                    document.addEventListener('scroll', scroll, { capture: true });
                    window.addEventListener('resize', schedule);
                    window.addEventListener('transitionend', schedule);
                    port.onmessage = () => {
                        changes.disconnect();
                        document.removeEventListener('scroll', scroll, { capture: true });
                        window.removeEventListener('resize', schedule);
                        window.removeEventListener('transitionend', schedule);
                        cancelAnimationFrame(frame);
                        port.close();
                    };
                    publish();
                }
                window.addEventListener('message', connect);
            })();
            """.trimIndent(),
        ) {
            if (closed) return@evaluateJavascript
            try {
                val channel = webView.createWebMessageChannel()
                port = channel[0]
                channel[0].setWebMessageCallback(this)
                webView.postWebMessage(WebMessage("wear-scroll", arrayOf(channel[1])), origin)
            } catch (_: RuntimeException) {
                close(rendererGone = true)
            }
        }
    }

    override fun onMessage(port: WebMessagePort, message: WebMessage) {
        if (!closed) onTopChanged(message.data == "true")
    }

    fun close(rendererGone: Boolean = false) {
        closed = true
        val activePort = port ?: return
        port = null
        try {
            if (!rendererGone) activePort.postMessage(WebMessage("stop"))
        } catch (_: RuntimeException) {
        }
        try {
            activePort.close()
        } catch (_: RuntimeException) {
        }
    }
}
