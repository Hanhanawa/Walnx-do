package com.hanhanawa.walnxdo.data.reactions

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.jsoup.Jsoup

private val site = "https://linux.do/".toHttpUrl()
internal data class ReactionSource(val id: String, val url: HttpUrl, val siteFallback: HttpUrl?)

// Discourse embeds site data in a script or an escaped attribute. Fields may contain nested JSON.
internal fun parseReactionSources(html: String): List<ReactionSource> {
    val doc = Jsoup.parse(html)
    val payload = doc.selectFirst("script#data-preloaded")?.data()
        ?: doc.selectFirst("[data-preloaded]")?.attr("data-preloaded")
        ?: return emptyList()
    val preloaded = Json.parseToJsonElement(payload).jsonObject
    fun field(name: String) = when (val value = preloaded[name]) {
        is JsonPrimitive -> value.contentOrNull?.let { Json.parseToJsonElement(it) }
        else -> value
    }
    val settings = field("siteSettings")?.jsonObject ?: return emptyList()
    val enabled = settings["discourse_reactions_enabled_reactions"]?.jsonPrimitive?.contentOrNull
        ?: return emptyList()
    val custom = field("customEmoji")?.jsonArray.orEmpty().mapNotNull { item ->
        val emoji = item.jsonObject
        val name = emoji["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        val url = emoji["url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        name to url
    }.toMap()
    val setup = doc.getElementById("data-discourse-setup")
    fun base(attribute: String) = setup?.attr("data-$attribute")?.trimEnd('/')?.takeIf { it.isNotEmpty() }
    val cdn = base("cdn")?.let { site.resolve("$it/") } ?: site
    val s3 = base("s3-base-url")
    val s3Cdn = base("s3-cdn")
    val siteSet = settings["emoji_set"]?.jsonPrimitive?.contentOrNull ?: "twitter"
    val tone = Regex(""":t([1-6])$""")
    return enabled.split('|').map { it.trim() }.filter { it.isNotEmpty() }.distinct().mapNotNull { id ->
        val path = id.replace(tone, "/$1")
        val customUrl = custom[id]
        val url = when {
            customUrl == null -> cdn.resolve("images/emoji/noto/$path.png?v=16")
            s3 != null && s3Cdn != null && customUrl.startsWith("$s3/") ->
                site.resolve(s3Cdn + customUrl.removePrefix(s3))
            else -> cdn.resolve(customUrl)
        } ?: return@mapNotNull null
        if (!url.isHttps || url.username.isNotEmpty() || url.password.isNotEmpty()) return@mapNotNull null
        val fallback = siteSet.takeIf { customUrl == null && it != "noto" }
            ?.let { cdn.resolve("images/emoji/$it/$path.png?v=16") }
        ReactionSource(id, url, fallback)
    }
}

private fun <T> OkHttpClient.fetch(request: Request, read: (Response) -> T?): T? = try {
    newCall(request).execute().use(read)
} catch (_: IOException) {
    null
}

private fun OkHttpClient.loadIcon(url: HttpUrl, fallback: HttpUrl? = null): Bitmap? =
    fetch(Request.Builder().url(url).build()) { response ->
        if (response.code == 404 && fallback != null) return@fetch loadIcon(fallback)
        if (!response.isSuccessful) return@fetch null
        val source = response.body.source()
        if (source.request(1024L * 1024 + 1)) return@fetch null
        val bytes = source.readByteArray()
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        val edge = maxOf(options.outWidth, options.outHeight)
        if (edge <= 0) return@fetch null
        options.inJustDecodeBounds = false
        options.inSampleSize = 1
        while (edge / options.inSampleSize > 192) options.inSampleSize *= 2
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

// Preserve server order and load reactions independently of startup.
internal suspend fun loadReactionImages(cacheDir: File): Map<String, Bitmap?> = withContext(Dispatchers.IO) {
    Cache(File(cacheDir, "reaction-images"), 4L * 1024 * 1024).use { cache ->
        val client = OkHttpClient.Builder()
            .cache(cache)
            .callTimeout(10, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
        val request = Request.Builder().url(site).cacheControl(CacheControl.Builder().noStore().build()).build()
        val icons = client.fetch(request) { response ->
            if (!response.isSuccessful) return@fetch null
            try {
                parseReactionSources(response.body.string())
            } catch (_: IllegalArgumentException) {
                null
            }
        }.orEmpty()
        val downloads = Dispatchers.IO.limitedParallelism(3)
        icons.map { icon ->
            async(downloads) { icon.id to client.loadIcon(icon.url, icon.siteFallback) }
        }.awaitAll().toMap()
    }
}
