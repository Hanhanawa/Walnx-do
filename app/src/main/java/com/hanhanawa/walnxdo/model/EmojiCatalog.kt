package com.hanhanawa.walnxdo.model

internal object EmojiCatalog {
    @Volatile
    private var urls: Map<String, String> = emptyMap()

    @Volatile
    var revision: Long = 0
        private set

    @Synchronized
    fun replace(entries: Map<String, String>) {
        if (entries.isEmpty() || entries == urls) return
        urls = entries
        revision++
    }

    fun url(id: String): String? = urls[id.removeSurrounding(":").lowercase()]
}
