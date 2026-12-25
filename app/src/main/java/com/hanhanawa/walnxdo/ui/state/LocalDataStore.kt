package com.hanhanawa.walnxdo.ui.state

import androidx.annotation.StringRes
import androidx.compose.runtime.mutableStateListOf
import com.hanhanawa.walnxdo.R

data class CacheCategory(
    val id: String,
    @StringRes val nameRes: Int,
    @StringRes val descriptionRes: Int,
    val sizeMb: Int,
)

object LocalDataStore {
    val caches = mutableStateListOf(
        CacheCategory("images", R.string.cache_images_name, R.string.cache_images_desc, 0),
        CacheCategory("topics", R.string.cache_topics_name, R.string.cache_topics_desc, 0),
        CacheCategory("ocr", R.string.cache_ocr_name, R.string.cache_ocr_desc, 0),
        CacheCategory("cookies", R.string.cache_cookies_name, R.string.cache_cookies_desc, 0),
    )
    fun totalMb(): Int = caches.sumOf { it.sizeMb }

    fun clear(id: String) {
        val index = caches.indexOfFirst { it.id == id }
        if (index >= 0) caches[index] = caches[index].copy(sizeMb = 0)
    }
}