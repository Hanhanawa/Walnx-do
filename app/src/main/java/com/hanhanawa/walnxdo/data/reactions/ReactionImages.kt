package com.hanhanawa.walnxdo.data.reactions

import android.content.Context
import android.graphics.Bitmap
import com.hanhanawa.walnxdo.data.decodeStaticImage
import com.hanhanawa.walnxdo.data.forum.imageClient
import com.hanhanawa.walnxdo.data.forum.isForumImage
import com.hanhanawa.walnxdo.model.ComposerLimits
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.jsoup.Jsoup

private val site = "https://linux.do/".toHttpUrl()
internal data class ReactionSource(val id: String, val url: HttpUrl, val siteFallback: HttpUrl?)

// Discourse embeds site data in a script or an escaped attribute. Fields may contain nested JSON.
internal fun parseReactionSources(html: String, onSettings: (ComposerLimits) -> Unit): List<ReactionSource> {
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
    onSettings(
        ComposerLimits(
            maxTags = settings["max_tags_per_topic"]?.jsonPrimitive?.intOrNull,
            maxPollOptions = settings["poll_maximum_options"]?.jsonPrimitive?.intOrNull,
            pollEnabled = settings["poll_enabled"]?.jsonPrimitive?.booleanOrNull,
            postVotingEnabled = settings["post_voting_enabled"]?.jsonPrimitive?.booleanOrNull,
        ),
    )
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
        if (!url.isForumImage()) return@mapNotNull null
        val fallback = siteSet.takeIf { customUrl == null && it != "noto" }
            ?.let { cdn.resolve("images/emoji/$it/$path.png?v=16") }
        ReactionSource(id, url, fallback?.takeIf { it.isForumImage() })
    }
}

private fun <T> OkHttpClient.fetch(request: Request, read: (Response) -> T?): T? = try {
    newCall(request).execute().use(read)
} catch (_: IOException) {
    null
}

private fun OkHttpClient.loadIcon(url: HttpUrl, fallback: HttpUrl? = null): ByteArray? =
    fetch(Request.Builder().url(url).build()) { response ->
        if (response.code == 404 && fallback != null) return@fetch loadIcon(fallback)
        if (!response.isSuccessful) return@fetch null
        val source = response.body.source()
        if (source.request(1024L * 1024 + 1)) return@fetch null
        source.readByteArray()
    }

// Publish server order first; a visible reaction doesn't depend on the rest of the palette.
internal suspend fun loadReactionImages(
    context: Context,
    onSettings: (ComposerLimits) -> Unit,
    onSources: (Set<String>) -> Unit,
    onImage: (String, Bitmap?) -> Unit,
) = withContext(Dispatchers.IO) {
    val transport = imageClient.newBuilder()
        .callTimeout(10, TimeUnit.SECONDS)
        .build()
    var limits: ComposerLimits? = null
    val icons = transport.fetch(Request.Builder().url(site).build()) { response ->
        if (!response.isSuccessful) return@fetch null
        try {
            parseReactionSources(response.body.string()) { limits = it }
        } catch (_: IllegalArgumentException) {
            null
        }
    }.orEmpty()
    withContext(Dispatchers.Main.immediate) {
        limits?.let(onSettings)
        onSources(icons.mapTo(linkedSetOf()) { it.id })
    }
    if (icons.isEmpty()) return@withContext
    val client = transport.newBuilder().cache(reactionCache(context.cacheDir)).build()
    // Keep the slot while Coil suspends so downloaded icons cannot queue up in memory.
    val downloads = Semaphore(3)
    coroutineScope {
        icons.forEach { icon ->
            launch {
                val bitmap = downloads.withPermit {
                    client.loadIcon(icon.url, icon.siteFallback)?.let { context.decodeStaticImage(it, 192) }
                }
                withContext(Dispatchers.Main.immediate) { onImage(icon.id, bitmap) }
            }
        }
    }
}
