package com.hanhanawa.walnxdo.data

import java.io.File
import java.io.IOException
import okhttp3.Cache

internal data class CacheUsage(val bytes: Long?, val clearFailed: Boolean = false, val memoryBytes: Long = 0)

// Read and evict through the active HTTP cache, not its journal files.
internal fun Cache.usage(clear: Boolean, expectedBytes: Long?): CacheUsage = try {
    val bytes = size()
    when {
        !clear -> CacheUsage(bytes)
        bytes != expectedBytes -> CacheUsage(bytes, clearFailed = true)
        else -> {
            evictAll()
            val remaining = size()
            CacheUsage(remaining, clearFailed = remaining != 0L)
        }
    }
} catch (_: IOException) {
    CacheUsage(null, clearFailed = clear)
}

// Never follow links or descend into subdirectories.
private fun File.cacheEntries(include: (String) -> Boolean): List<File>? {
    val parent = parentFile ?: return null
    if (!exists()) return if (parent.list()?.contains(name) == false) emptyList() else null
    val expected = File(parent.canonicalFile, name)
    if (canonicalFile != expected) return null
    val files = listFiles()?.filter { include(it.name) } ?: return null
    if (files.any { !it.isFile || it.canonicalFile != File(expected, it.name) }) return null
    return files
}

private fun List<File>.sizeBytes(): Long = sumOf { file ->
    // File.length() also returns zero on I/O errors.
    file.inputStream().use { it.channel.size() }
}

internal fun File.cacheUsage(clearBytes: Long?, include: (String) -> Boolean = { true }): CacheUsage {
    val unavailable = CacheUsage(null, clearFailed = clearBytes != null)
    return try {
        val entries = cacheEntries(include) ?: return unavailable
        val bytes = entries.sizeBytes()
        if (clearBytes == null) return CacheUsage(bytes)
        if (bytes <= 0L || bytes != clearBytes) return CacheUsage(bytes, clearFailed = true)
        val cleared = entries.all { it.delete() }
        val remaining = cacheEntries(include)?.sizeBytes()
        CacheUsage(remaining, clearFailed = !cleared || remaining != 0L)
    } catch (_: IOException) {
        unavailable
    } catch (_: SecurityException) {
        unavailable
    }
}
