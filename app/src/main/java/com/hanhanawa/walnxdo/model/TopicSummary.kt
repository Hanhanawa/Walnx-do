package com.hanhanawa.walnxdo.model

data class TopicSummary(
    val id: Long,
    val title: String,
    val author: String,
    val category: String,
    val replies: Int,
    val excerpt: String,
    val unread: Boolean,
    val views: Int = 0,
    val likes: Int = 0,
    val actionLabel: String = "",
    val pinned: Boolean = false,
    val tags: List<String> = emptyList(),
)
