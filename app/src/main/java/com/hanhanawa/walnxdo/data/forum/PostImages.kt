package com.hanhanawa.walnxdo.data.forum

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import okhttp3.Call
import okhttp3.Callback
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

internal const val MAX_IMAGE_BYTES = 5L * 1024 * 1024
internal class ImagePayload(val bytes: ByteArray, val mimeType: String)

private val imageHosts = setOf("linux.do", "cdn3.ldstatic.com", "cdn.ldstatic.com", "emoji.discourse-cdn.com")

internal fun HttpUrl.isForumImage(): Boolean =
    isHttps && port == 443 && host in imageHosts && username.isEmpty() && password.isEmpty()

// An image request must never inherit the forum session or follow a redirect.
internal val imageClient = OkHttpClient.Builder()
    .cookieJar(CookieJar.NO_COOKIES)
    .followRedirects(false)
    .retryOnConnectionFailure(false)
    .callTimeout(12, TimeUnit.SECONDS)
    .build()

private data class ImageFlightKey(val url: HttpUrl, val client: OkHttpClient)

private val imageFlights = mutableMapOf<ImageFlightKey, ImageFlight>()

private class ImageFlight(url: HttpUrl, client: OkHttpClient) : Callback {
    val result = CompletableDeferred<ImagePayload?>()
    val call = client.newCall(Request.Builder().url(url).header("Accept", "image/*").build())
    var readers = 0

    init {
        call.enqueue(this)
    }

    override fun onFailure(call: Call, e: IOException) {
        result.complete(null)
    }

    override fun onResponse(call: Call, response: Response) {
        var payload: ImagePayload? = null
        try {
            payload = response.use { it.imagePayload() }
        } catch (_: IOException) {
        } finally {
            result.complete(payload)
        }
    }
}

internal suspend fun loadPostImage(url: HttpUrl, client: OkHttpClient = imageClient): ImagePayload? {
    if (!url.isForumImage()) return null
    val key = ImageFlightKey(url, client)
    val flight = synchronized(imageFlights) {
        imageFlights.getOrPut(key) { ImageFlight(url, client) }.also { it.readers++ }
    }
    try {
        return flight.result.await()
    } finally {
        // A disappearing row must not cancel an image still needed by another row.
        synchronized(imageFlights) {
            flight.readers--
            if (flight.readers == 0) {
                imageFlights.remove(key)
                if (!flight.result.isCompleted) flight.call.cancel()
            }
        }
    }
}

private fun Response.imagePayload(): ImagePayload? {
    val type = body.contentType() ?: return null
    if (!isSuccessful || type.type != "image" || body.contentLength() > MAX_IMAGE_BYTES) return null
    val source = body.source()
    if (source.request(MAX_IMAGE_BYTES + 1)) return null
    return ImagePayload(source.readByteArray(), "image/${type.subtype}")
}
