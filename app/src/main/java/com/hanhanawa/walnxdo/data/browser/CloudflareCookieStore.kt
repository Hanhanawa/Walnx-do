package com.hanhanawa.walnxdo.data.browser

import android.webkit.CookieManager

private const val ForumUrl = "https://linux.do/"
private val CloudflareCookieNames = setOf("cf_clearance", "__cf_bm", "_cfuvid")

internal object CloudflareCookieStore {
    @Volatile
    private var header: String? = null
    @Volatile
    private var userAgent: String? = null

    fun rememberUserAgent(value: String) {
        if (value.isNotBlank()) userAgent = value
    }

    fun capture() {
        val cookies = CookieManager.getInstance().getCookie(ForumUrl)
        header = cookies?.filterCloudflareCookies()
    }

    fun value(): String? = header

    fun userAgent(): String? = userAgent

    fun hasClearance(): Boolean = header.orEmpty().split(';').any {
        it.substringBefore('=').trim() == "cf_clearance"
    }
}

private fun String.filterCloudflareCookies(): String? = split(';')
    .map(String::trim)
    .filter { it.substringBefore('=').trim() in CloudflareCookieNames }
    .takeIf(List<String>::isNotEmpty)
    ?.joinToString("; ")
