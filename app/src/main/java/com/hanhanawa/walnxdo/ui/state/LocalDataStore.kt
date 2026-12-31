package com.hanhanawa.walnxdo.ui.state

import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.pm.PackageInfoCompat
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.CacheUsage
import com.hanhanawa.walnxdo.data.browser.clearBrowserCache
import com.hanhanawa.walnxdo.data.forum.avatarCacheUsage
import com.hanhanawa.walnxdo.data.reactions.reactionCacheUsage
import com.hanhanawa.walnxdo.data.update.AppUpdateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class CacheItem(@StringRes val label: Int) {
    Reactions(R.string.cache_images_name),
    Updates(R.string.cache_updates),
    Web(R.string.cache_web),
    Avatars(R.string.cache_avatars),
}

internal class LocalDataStore(private val context: Context) {
    private val hasBrowser = context.packageManager.hasSystemFeature(PackageManager.FEATURE_WEBVIEW)
    private val installed = PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))

    var usage by mutableStateOf<Map<CacheItem, CacheUsage>?>(null)
        private set
    var busy by mutableStateOf(false)
        private set

    suspend fun refresh(clear: Set<CacheItem> = emptySet()) {
        if (busy) return
        busy = true
        try {
            val images = usage?.get(CacheItem.Reactions)?.bytes?.takeIf { CacheItem.Reactions in clear }
            val packages = usage?.get(CacheItem.Updates)?.bytes?.takeIf { CacheItem.Updates in clear }
            // WebView owns its resource cache and exposes no byte count. It must run on the UI thread.
            val webFailed = CacheItem.Web in clear && !context.clearBrowserCache()
            usage = withContext(Dispatchers.IO) {
                buildMap {
                    put(CacheItem.Reactions, reactionCacheUsage(context.cacheDir, images))
                    put(CacheItem.Updates, AppUpdateRepository.oldPackages(context.cacheDir, installed, packages))
                    if (hasBrowser) put(CacheItem.Web, CacheUsage(null, clearFailed = webFailed))
                    put(CacheItem.Avatars, avatarCacheUsage(context, CacheItem.Avatars in clear, usage?.get(CacheItem.Avatars)?.bytes))
                }
            }
        } finally {
            busy = false
        }
    }
}
