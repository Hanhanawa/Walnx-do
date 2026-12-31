package com.hanhanawa.walnxdo.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class SearchHistoryState {
    var entries by mutableStateOf(emptyList<String>())
        private set

    fun record(query: String) {
        if (query.isEmpty()) return
        entries = (listOf(query) + entries).distinct().take(8)
    }

    fun remove(query: String) {
        entries = entries - query
    }
}
