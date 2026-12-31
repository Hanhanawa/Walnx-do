package com.hanhanawa.walnxdo.model

data class ProfileGroup(
    val name: String,
    val owner: Boolean,
    val description: String,
    val memberCount: Int,
    val members: List<ForumUser> = emptyList(),
    val canSeeMembers: Boolean = false,
)

data class ProfileBadge(val id: Long, val name: String, val description: String, val icon: String?, val slug: String?)
