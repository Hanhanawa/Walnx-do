package com.hanhanawa.walnxdo.data.forum

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import com.hanhanawa.walnxdo.data.CacheUsage
import com.hanhanawa.walnxdo.data.decodeStaticImage
import com.hanhanawa.walnxdo.data.imageBounds
import com.hanhanawa.walnxdo.data.usage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.HttpUrl.Companion.toHttpUrl

private val avatarSizes = intArrayOf(24, 48, 72, 96, 144, 288)
private val avatarCache = object : LruCache<Pair<String, Int>, Bitmap>(2 * 1024 * 1024) {
    override fun sizeOf(key: Pair<String, Int>, value: Bitmap) = value.allocationByteCount
}

private class AvatarLoader(context: Context) {
    val disk = Cache(context.cacheDir.resolve("avatars"), 8L * 1024 * 1024)
    val client = imageClient.newBuilder().cache(disk).build()
}

private var loader: AvatarLoader? = null

@Synchronized
private fun avatarLoader(context: Context): AvatarLoader =
    loader ?: AvatarLoader(context.applicationContext).also { loader = it }

internal fun avatarCacheUsage(context: Context, clear: Boolean, expectedBytes: Long?): CacheUsage {
    val usage = avatarLoader(context).disk.usage(clear, expectedBytes)
    if (clear && !usage.clearFailed) avatarCache.evictAll()
    return usage.copy(memoryBytes = avatarCache.size().toLong())
}

// Keep identical requests together without retaining a lock for every avatar.
private val avatarLocks = List(8) { Mutex() }
private val avatarDownloads = Semaphore(2)

internal class AvatarRequest(template: String, pixels: Int) {
    private val size = avatarSizes.firstOrNull { it >= pixels } ?: avatarSizes.last()
    private val path = template.replace("{size}", size.toString())
    private val key = path to size

    val cached: Bitmap? get() = avatarCache.get(key)

    suspend fun load(context: Context, decodeSvg: (ByteArray, Int) -> Bitmap?): Bitmap? = withContext(Dispatchers.IO) {
        val url = "https://linux.do/".toHttpUrl().resolve(path) ?: return@withContext null
        avatarLocks[(key.hashCode() and Int.MAX_VALUE) % avatarLocks.size].withLock {
            cached?.let { return@withLock it }
            val bitmap = avatarDownloads.withPermit {
                val payload = loadPostImage(url, avatarLoader(context).client) ?: return@withPermit null
                if (payload.mimeType == "image/svg+xml") return@withPermit decodeSvg(payload.bytes, size)
                val bounds = payload.bytes.imageBounds()
                if (maxOf(bounds.outWidth, bounds.outHeight) !in 1..4096) return@withPermit null
                context.decodeStaticImage(payload.bytes, size)
            } ?: return@withLock null
            bitmap.prepareToDraw()
            avatarCache.put(key, bitmap)
            bitmap
        }
    }
}
