package com.hanhanawa.walnxdo.model

import com.hanhanawa.walnxdo.ui.state.LocalForumStore

data class ReactionGroup(
    val emoji: String,
    val users: List<String> = emptyList(),
) {
    val count: Int get() = users.size

    fun containsUser(username: String?): Boolean =
        users.any { it.equals(username, ignoreCase = true) }
}

fun mergeReactionGroups(
    groups: List<ReactionGroup>,
    myEmoji: String?,
    currentUser: String? = LocalForumStore.currentUsername,
): List<ReactionGroup> {
    if (currentUser == null) return groups
    val merged = LinkedHashMap<String, MutableList<String>>()
    groups.forEach { group ->
        val users = group.users
            .filterNot { it.equals(currentUser, ignoreCase = true) }
            .distinctBy { it.lowercase() }
            .toMutableList()
        if (users.isNotEmpty()) {
            merged[group.emoji] = (merged[group.emoji] ?: mutableListOf()).apply {
                users.forEach { user -> if (none { it.equals(user, true) }) add(user) }
            }
        }
    }
    val newGroup = myEmoji != null && myEmoji !in merged
    if (myEmoji != null && !newGroup) merged.getValue(myEmoji).add(currentUser)
    val result = merged.mapTo(mutableListOf()) { (emoji, users) -> ReactionGroup(emoji, users.toList()) }
    if (myEmoji != null && newGroup) {
        // Replace the current user's reaction without counting it twice.
        val id = reactionId(myEmoji)
        val rank = result.count { it.count > 1 || reactionId(it.emoji) < id }
        result.add(rank, ReactionGroup(myEmoji, listOf(currentUser)))
    }
    return result
}

// Insert the new group without reordering existing groups.
internal val reactionGlyphs = mapOf(
    "heart" to "❤️", "+1" to "👍", "laughing" to "😆", "open_mouth" to "😮",
    "clap" to "👏", "confetti_ball" to "🎊", "hugs" to "🤗", "distorted_face" to "🫪",
    "sob" to "😭", "dog" to "🐶", "eyes" to "👀", "joy" to "😂", "seedling" to "🌱",
    "sparkling_heart" to "💖", "tada" to "🎉",
)
private val reactionIds = reactionGlyphs.entries.associate { (id, glyph) -> glyph to id } + ("❤" to "heart")

internal fun reactionId(emoji: String): String = reactionIds[emoji] ?: emoji

// Local messages use Unicode. Custom reactions keep their site IDs.
fun toggleReactionInGroups(
    groups: List<ReactionGroup>,
    emoji: String,
    currentUser: String? = LocalForumStore.currentUsername,
): List<ReactionGroup> {
    if (currentUser == null) return groups
    val target = groups.firstOrNull { it.emoji == emoji }
    val alreadyMine = target?.users?.any { it.equals(currentUser, ignoreCase = true) } == true
    return if (alreadyMine) {
        groups.mapNotNull { group ->
            if (group.emoji != emoji) {
                group
            } else {
                val remaining = group.users.filterNot { it.equals(currentUser, ignoreCase = true) }
                if (remaining.isEmpty()) null else group.copy(users = remaining)
            }
        }
    } else if (target != null) {
        groups.map { group ->
            if (group.emoji == emoji) {
                group.copy(users = group.users + currentUser)
            } else {
                group
            }
        }
    } else {
        groups + ReactionGroup(emoji, listOf(currentUser))
    }
}

fun reactionUserCount(groups: List<ReactionGroup>): Int =
    groups.flatMap { it.users }.map { it.lowercase() }.distinct().size

data class PostOnebox(
    val title: String,
    val source: String,
    val url: String,
    val summary: String? = null,
    val meta: String? = null,
)

data class PostAttachment(
    val name: String,
    val meta: String,
    val kind: String = "file",
    val url: String? = null,
)

// Reflection links point back to this post.
data class PostRelatedLink(
    val title: String,
    val url: String,
    val reflection: Boolean = true,
    val clicks: Int = 0,
    val summary: String? = null,
) {
    val uri = runCatching { java.net.URI(url) }.getOrNull()
    val internal: Boolean = uri?.host.equals("linux.do", ignoreCase = true) ||
        uri?.host.equals("www.linux.do", ignoreCase = true) ||
        (url.startsWith("/t/") && uri?.isAbsolute == false)

    val domain: String
        get() = uri?.host?.removePrefix("www.") ?: if (internal) "linux.do" else url
}

data class PostBoost(
    val id: Long,
    val users: List<String>,
    val content: String,
)

data class PostBoostGroup(
    val content: String,
    val users: List<String>,
) {
    val count: Int get() = users.size
}

private val boostWhitespace = Regex("\\s+")

internal fun boostContentKey(content: String): String = content.trim().replace(boostWhitespace, " ")

// Group identical boosts in order of first appearance.
fun groupBoostsByContent(boosts: List<PostBoost>): List<PostBoostGroup> {
    val grouped = LinkedHashMap<String, MutableList<String>>()
    boosts.associateBy { it.id }.values.forEach { boost ->
        val key = boostContentKey(boost.content)
        if (key.isEmpty()) return@forEach
        val users = grouped.getOrPut(key) { mutableListOf() }
        boost.users.forEach { user ->
            val clean = user.trim()
            if (clean.isNotEmpty() && users.none { it.equals(clean, ignoreCase = true) }) {
                users.add(clean)
            }
        }
    }
    return grouped.mapNotNull { (content, users) ->
        if (users.isEmpty()) null else PostBoostGroup(content, users.toList())
    }
}

data class TopicPost(
    val id: Long,
    val author: String,
    val floor: Int,
    val time: String,
    val isOp: Boolean = false,
    val replyTo: String? = null,
    val likeCount: Int = 0,
    val markdown: String,
    val signature: String? = null,
    val parentId: Long? = null,
    val reactions: List<ReactionGroup> = emptyList(),
    val acceptedAnswer: Boolean = false,
    val editCount: Int = 0,
    val userRole: String? = null,
    val userTitle: String? = null,
    val badges: List<String> = emptyList(),
    val oneboxes: List<PostOnebox> = emptyList(),
    val attachments: List<PostAttachment> = emptyList(),
    val relatedLinks: List<PostRelatedLink> = emptyList(),
    val boosts: List<PostBoost> = emptyList(),
    // Base score before the local vote.
    val answerScore: Int = 0,
)

// Use the local reaction for the signed-in user.
internal fun TopicPost.isLikedBy(username: String, myReaction: String?): Boolean {
    if (author.equals(username, ignoreCase = true)) return false
    if (username.equals(LocalForumStore.currentUsername, ignoreCase = true)) {
        return myReaction?.let(::reactionId) == "heart"
    }
    return reactions.any { reactionId(it.emoji) == "heart" && it.containsUser(username) }
}

internal fun TopicPost.reactionsBy(username: String, myReaction: String?): List<String> {
    if (username.equals(LocalForumStore.currentUsername, ignoreCase = true)) {
        return listOfNotNull(myReaction?.takeUnless { reactionId(it) == "heart" })
    }
    return reactions.filter { it.containsUser(username) && reactionId(it.emoji) != "heart" }
        .map { it.emoji }
}

data class TopicPollOption(
    val id: Long,
    val label: String,
    val votes: Int,
)

data class TopicPoll(
    val question: String,
    val options: List<TopicPollOption>,
    val commentCount: Int = 0,
    val multiple: Boolean = false,
    val maxChoices: Int = 1,
    val rating: Boolean = false,
    val resultVisibility: String = PollResultVisibility.Always,
    val deadline: String? = null,
    val closed: Boolean = false,
)

data class PendingPost(
    val id: Long,
    val author: String,
    val time: String,
    val markdown: String,
    val floorHint: String = "",
)

data class TopicDetail(
    val id: Long,
    val title: String,
    val author: String,
    val category: String,
    val views: Int,
    val likes: Int,
    val replyCount: Int,
    val unread: Boolean = false,
    val pinned: Boolean = false,
    val tags: List<String> = emptyList(),
    val posts: List<TopicPost>,
    val poll: TopicPoll? = null,
    val qaMode: Boolean = false,
    val closed: Boolean = false,
    val slowModeSeconds: Int? = null,
    val closeAt: String? = null,
    val pendingPosts: List<PendingPost> = emptyList(),
)

// Search text only. Render the original Markdown.
fun TopicPost.plainText(): String = markdown
    .replace(Regex("```[\\s\\S]*?```"), " ")
    .replace(Regex("!\\[[^]]*]\\([^)]*\\)"), " ")
    .replace(Regex("\\[([^]]*)]\\([^)]*\\)"), "$1")
    .replace(Regex("[#>*`_~|\\-]"), " ")
    .replace(Regex("\\s+"), " ")
    .trim()