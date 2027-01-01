package com.hanhanawa.walnxdo.data

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.hanhanawa.walnxdo.R
import java.net.URI

internal data class TopicLink(val topicId: Long, val floor: Int? = null) {
    // Rebuild from identifiers, never forward a pasted URL, referrer or tracking query.
    val url: String get() = "https://linux.do/t/$topicId" + floor?.let { "/$it" }.orEmpty()

    fun shareText(title: String, anonymous: Boolean): String =
        if (anonymous) url else listOf(title, url).filter(String::isNotBlank).joinToString("\n")
}

private val topicPath = Regex("""/t/(?:(?![0-9]+/)[a-zA-Z0-9_\u4e00-\u9fff-]+/)?([1-9][0-9]*)(?:/([1-9][0-9]*))?/?""")
private val userPath = Regex("""/u/([a-zA-Z0-9._-]+)/?""")

private fun URI.isLinuxDo(): Boolean {
    if (!scheme.equals("https", ignoreCase = true)) return false
    return rawAuthority?.lowercase() in setOf("linux.do", "linux.do:443", "www.linux.do", "www.linux.do:443")
}

internal fun parseTopicUrl(url: String): TopicLink? {
    val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
    if (!uri.isLinuxDo()) return null
    if (uri.rawPath.orEmpty().contains("%2f", ignoreCase = true)) return null
    val match = topicPath.matchEntire(uri.path.orEmpty()) ?: return null
    val id = match.groupValues[1].toLongOrNull() ?: return null
    val floor = match.groupValues[2].ifEmpty { "1" }.toIntOrNull() ?: return null
    return TopicLink(id, floor)
}

internal fun parseUserProfileUrl(url: String): String? {
    val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
    if (!uri.isLinuxDo()) return null
    if (uri.rawPath.orEmpty().contains("%2f", ignoreCase = true)) return null
    return userPath.matchEntire(uri.path.orEmpty())
        ?.groupValues?.get(1)
        ?.takeIf { it.isNotBlank() && it != "." && it != ".." }
}

internal fun parseClipboardTopic(text: CharSequence): TopicLink? {
    if (text.length !in 1..2048) return null
    return parseTopicUrl(text.toString())
}

internal fun Context.readClipboardTopic(): TopicLink? = runCatching {
    val clip = getSystemService(ClipboardManager::class.java)?.primaryClip ?: return@runCatching null
    if (clip.itemCount != 1 || clip.description.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true) return@runCatching null
    // Do not resolve content URIs or intents supplied by another app.
    clip.getItemAt(0).text?.let(::parseClipboardTopic)
}.getOrNull()

internal fun Context.sharePlainText(text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        startActivity(Intent.createChooser(send, getString(R.string.topic_share)))
    } catch (_: RuntimeException) {
        Toast.makeText(this, R.string.share_unavailable, Toast.LENGTH_SHORT).show()
    }
}
