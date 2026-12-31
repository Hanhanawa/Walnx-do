package com.hanhanawa.walnxdo.model

import java.io.Serializable
import java.net.URI
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode
import org.jsoup.select.Selector

enum class DocumentNavigation { BLOCK, ANCHOR, EXTERNAL }

sealed class DocumentPolicy : Serializable {
    data class PublicHttps(val privateOrigin: String? = null) : DocumentPolicy() {
        init {
            require(privateOrigin == null || httpsUri(privateOrigin) != null)
        }
    }

    data class SameOrigin(val origin: String) : DocumentPolicy() {
        init {
            require(httpsUri(origin) != null)
        }
    }

    val escapeEmbeddedHtml: Boolean get() = this is SameOrigin

    companion object {
        internal fun httpsUri(value: String): URI? = runCatching { URI(value) }.getOrNull()?.takeIf {
            it.scheme.equals("https", true) && !it.isOpaque && !it.host.isNullOrBlank() && it.rawUserInfo == null &&
                (it.port == -1 || it.port in 1..65535)
        }
    }
}

enum class DocumentFormat { MARKDOWN, HTML }

// These selectors contain only tag and class tests, with no document-specific state.
private val excludedElements = Selector.evaluatorOf(
    "script,style,iframe,object,embed,form,textarea,select,button,audio,video,canvas,template,applet,noscript,dialog",
)
private val previewElements = Selector.evaluatorOf("img, .spoiler, .spoiled")
private val literalElements = Selector.evaluatorOf("code, pre, kbd, samp, a")

internal fun documentBody(html: String, mediaLinks: Boolean = false): Element {
    val body = Jsoup.parseBodyFragment(html).body()
    for (formula in body.getElementsByTag("math")) {
        val source = formula.selectFirst("annotation[encoding=application/x-tex]")?.text()
            ?: formula.attr("aria-label").ifBlank { formula.text() }
        formula.replaceWith(Element("code").text(source))
    }
    // Preserve a text link, never the player or its embedded content.
    if (mediaLinks) for (media in body.select("video, audio")) {
        val url = media.attr("src").ifBlank { media.selectFirst("source[src]")?.attr("src").orEmpty() }.trim()
        val uri = runCatching { URI("https://linux.do/").resolve(url) }.getOrNull() ?: continue
        if (url.isEmpty() || DocumentPolicy.httpsUri(uri.toString()) == null) continue
        val label = media.attr("title").ifBlank { uri.path.substringAfterLast('/').ifBlank { uri.host } }
        media.replaceWith(Element("a").attr("href", url).text(label))
    }
    body.select(excludedElements).remove()
    return body
}

internal fun Element.imageLabel(): String = attr("alt").ifBlank { attr("title") }.ifBlank { attr("aria-label") }

// Plain-text previews must retain emoji/alt text without exposing hidden spoiler content.
internal fun Element.previewText(): String {
    if (hasClass("spoiler") || hasClass("spoiled")) return "…"
    if (normalName() == "img") return imageLabel().withEmojiGlyphs()
    if (selectFirst(previewElements) == null) {
        val plain = text()
        if (':' !in plain || selectFirst(literalElements) == null) return plain.withEmojiGlyphs()
    }
    val copy = clone()
    for (spoiler in copy.select(".spoiler, .spoiled")) spoiler.replaceWith(TextNode("…"))
    for (image in copy.select("img")) image.replaceWith(TextNode(image.imageLabel()))
    for (element in copy.getAllElements()) {
        for (node in element.textNodes()) {
            if (':' !in node.wholeText || element.closest(literalElements) != null) continue
            node.text(node.wholeText.withEmojiGlyphs())
        }
    }
    return copy.text()
}

data class ModuleReadme(
    val content: String,
    val baseUrl: String,
    val format: DocumentFormat = DocumentFormat.MARKDOWN,
    val policy: DocumentPolicy = DocumentPolicy.PublicHttps(),
) : Serializable

fun ModuleReadme.navigation(url: String, hasGesture: Boolean, mainFrame: Boolean): DocumentNavigation {
    if (!mainFrame || !hasGesture) return DocumentNavigation.BLOCK
    val uri = runCatching { URI(url) }.getOrNull() ?: return DocumentNavigation.BLOCK
    if (uri.rawUserInfo != null) return DocumentNavigation.BLOCK
    if (uri.rawFragment != null && url.substringBefore('#') == baseUrl.substringBefore('#')) return DocumentNavigation.ANCHOR
    return when (uri.scheme?.lowercase()) {
        "https", "http" -> if (!uri.host.isNullOrBlank()) DocumentNavigation.EXTERNAL else DocumentNavigation.BLOCK
        "mailto" -> DocumentNavigation.EXTERNAL
        else -> DocumentNavigation.BLOCK
    }
}
