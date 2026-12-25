package com.hanhanawa.walnxdo.model

import java.io.Serializable
import java.net.URI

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
