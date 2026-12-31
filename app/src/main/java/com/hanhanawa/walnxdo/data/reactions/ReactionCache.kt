package com.hanhanawa.walnxdo.data.reactions

import com.hanhanawa.walnxdo.data.usage
import java.io.File
import okhttp3.Cache

private var cache: Cache? = null

@Synchronized
internal fun reactionCache(cacheDir: File): Cache =
    cache ?: Cache(File(cacheDir, "reaction-images"), 4L * 1024 * 1024).also { cache = it }

internal fun reactionCacheUsage(cacheDir: File, clearBytes: Long? = null) =
    reactionCache(cacheDir).usage(clearBytes != null, clearBytes)
