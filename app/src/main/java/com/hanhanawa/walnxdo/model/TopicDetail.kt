package com.hanhanawa.walnxdo.model

import java.util.Properties

data class ReactionGroup(
    val emoji: String,
    val users: List<String> = emptyList(),
    val unlisted: Int = 0,
) {
    val count: Int get() = users.size + unlisted

    fun containsUser(username: String?): Boolean =
        users.any { it.equals(username, ignoreCase = true) }
}

fun mergeReactionGroups(
    groups: List<ReactionGroup>,
    myEmoji: String?,
    currentUser: String?,
    serverEmoji: String? = null,
): List<ReactionGroup> {
    if (currentUser == null) return groups
    val merged = linkedMapOf<String, MutableMap<String, String>>()
    val unlisted = mutableMapOf<String, Int>()
    groups.forEach { group ->
        val users = merged[group.emoji] ?: linkedMapOf()
        var listed = false
        for (user in group.users) {
            if (user.equals(currentUser, true)) {
                listed = true
                continue
            }
            users.putIfAbsent(user.lowercase(), user)
        }
        // Counts arrive with the post. Usernames are loaded only when the list opens.
        val includesMe = group.emoji == serverEmoji && !listed && group.unlisted > 0
        val remaining = group.unlisted - if (includesMe) 1 else 0
        if (remaining > 0) unlisted[group.emoji] = remaining
        if (users.isNotEmpty() || remaining > 0) merged[group.emoji] = users
    }
    val newGroup = myEmoji != null && myEmoji !in merged
    if (myEmoji != null && !newGroup) merged.getValue(myEmoji)[currentUser.lowercase()] = currentUser
    val result = merged.mapTo(mutableListOf()) { (emoji, users) -> ReactionGroup(emoji, users.values.toList(), unlisted[emoji] ?: 0) }
    if (myEmoji != null && newGroup) {
        // Replace the current user's reaction without counting it twice.
        val id = reactionId(myEmoji)
        val rank = result.count { it.count > 1 || reactionId(it.emoji) < id }
        result.add(rank, ReactionGroup(myEmoji, listOf(currentUser)))
    }
    return result
}

internal val reactionGlyphs = mapOf(
    "heart" to "❤️", "+1" to "👍", "laughing" to "😆", "open_mouth" to "😮",
    "clap" to "👏", "confetti_ball" to "🎊", "hugs" to "🤗", "distorted_face" to "🫪",
    "sob" to "😭", "dog" to "🐶", "eyes" to "👀", "joy" to "😂", "seedling" to "🌱",
    "sparkling_heart" to "💖", "tada" to "🎉",
)
private val reactionIds = reactionGlyphs.entries.associate { (id, glyph) -> glyph to id } + ("❤" to "heart")

private val emojiShortcodes by lazy {
    Properties().apply {
        TopicPost::class.java.getResourceAsStream("/emoji-shortcodes.properties")?.bufferedReader()?.use { load(it) }
    }
}

internal val emojiGlyphs: Sequence<String>
    get() = reactionIds.keys.asSequence() + emojiShortcodes.values.asSequence().map { it.toString() }

internal fun emojiGlyph(id: String): String? {
    reactionGlyphs[id]?.let { return it }
    if (id in reactionIds) return id
    return emojiShortcodes.getProperty(id.lowercase())
}

internal const val EMOJI_SHORTCODE = """(?<![A-Za-z0-9/]):([\p{L}\d_+.#*-]{1,64}(?::t[1-6])?):"""
private val shortcode = Regex(EMOJI_SHORTCODE, RegexOption.IGNORE_CASE)

internal fun String.withEmojiGlyphs(): String {
    if (':' !in this) return this
    return shortcode.replace(this) { match -> emojiGlyph(match.groupValues[1]) ?: match.value }
}

internal fun reactionId(emoji: String): String = reactionIds[emoji] ?: emoji

// Local messages use Unicode. Custom reactions keep their site IDs.
fun toggleReactionInGroups(
    groups: List<ReactionGroup>,
    emoji: String,
    currentUser: String?,
): List<ReactionGroup> {
    if (currentUser == null) return groups
    if (groups.none { it.emoji == emoji }) return groups + ReactionGroup(emoji, listOf(currentUser))
    return groups.mapNotNull { group ->
        if (group.emoji != emoji) return@mapNotNull group
        if (!group.containsUser(currentUser)) return@mapNotNull group.copy(users = group.users + currentUser)
        val others = group.users.filterNot { it.equals(currentUser, ignoreCase = true) }
        group.copy(users = others).takeIf { it.count > 0 }
    }
}

fun reactionUserCount(groups: List<ReactionGroup>): Int {
    val names = hashSetOf<String>()
    for (group in groups) group.users.mapTo(names) { it.lowercase() }
    return names.size + groups.sumOf { it.unlisted }
}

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

data class PostBadge(
    val name: String,
    val glyph: String? = null,
    val badgeTypeId: Int = 0,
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
    val sender: ForumUser? = null,
)

data class PostBoostGroup(
    val content: String,
    val users: List<String>,
) {
    val count: Int get() = users.size
}

private val boostWhitespace = Regex("\\s+")

internal fun boostContentKey(content: String): String {
    val text = content.trim()
    if (text.none { it.isWhitespace() }) return text
    return text.replace(boostWhitespace, " ")
}

// Group identical boosts in order of first appearance.
fun groupBoostsByContent(boosts: List<PostBoost>): List<PostBoostGroup> {
    val grouped = linkedMapOf<String, MutableMap<String, String>>()
    boosts.associateBy { it.id }.values.forEach { boost ->
        val key = boostContentKey(boost.content)
        if (key.isEmpty()) return@forEach
        val users = grouped.getOrPut(key) { linkedMapOf() }
        boost.users.forEach { user ->
            val clean = user.trim()
            if (clean.isNotEmpty()) users.putIfAbsent(clean.lowercase(), clean)
        }
    }
    return grouped.mapNotNull { (content, users) ->
        if (users.isEmpty()) null else PostBoostGroup(content, users.values.toList())
    }
}

data class TopicPost(
    val id: Long,
    val author: String,
    val floor: Int,
    val time: String,
    val replyTo: String? = null,
    val likeCount: Int = 0,
    val markdown: String,
    val signature: String? = null,
    val parentId: Long? = null,
    val reactions: List<ReactionGroup> = emptyList(),
    val acceptedAnswer: Boolean = false,
    val editCount: Int = 0,
    val canViewHistory: Boolean = false,
    val flagTypes: Set<Int> = emptySet(),
    val yours: Boolean? = null,
    val admin: Boolean = false,
    val moderator: Boolean = false,
    val staff: Boolean = false,
    val userTitle: String? = null,
    val badges: List<PostBadge> = emptyList(),
    val oneboxes: List<PostOnebox> = emptyList(),
    val attachments: List<PostAttachment> = emptyList(),
    val relatedLinks: List<PostRelatedLink> = emptyList(),
    val boosts: List<PostBoost> = emptyList(),
    val answerScore: Int? = null,
    val postType: Int? = null,
    val replyToFloor: Int? = null,
    val cooked: String? = null,
    val myReaction: String? = null,
    val canEdit: Boolean = false,
    val canDelete: Boolean = false,
    val myAnswerVote: Int = 0,
    val userId: Long? = null,
    val avatarTemplate: String? = null,
    val displayName: String? = null,
    val flair: AvatarFlair? = null,
    val userStatus: UserStatus? = null,
    val polls: List<TopicPoll> = emptyList(),
) {
    val content get() = cooked ?: markdown
    val format get() = when (cooked) {
        null -> DocumentFormat.MARKDOWN
        else -> DocumentFormat.HTML
    }
}

// Display times can be relative. Sort by floor instead.
internal val replyChronology = compareBy<TopicPost> { it.floor }

// Match by author only when the reply has no parent ID.
fun resolveParentPost(post: TopicPost, allPosts: List<TopicPost>): TopicPost? {
    post.parentId?.let { parentId ->
        return allPosts.firstOrNull { it.id == parentId }
    }
    val replyTo = post.replyTo ?: return null
    val candidates = allPosts.filter { it.id != post.id && it.author.equals(replyTo, ignoreCase = true) }
    return candidates.lastOrNull { it.floor < post.floor }
}

// Use the local reaction for the signed-in user.
internal fun TopicPost.isLikedBy(username: String, myReaction: String?, currentUser: String?): Boolean {
    if (author.equals(username, ignoreCase = true)) return false
    if (username.equals(currentUser, ignoreCase = true)) {
        return myReaction?.let(::reactionId) == "heart"
    }
    return reactions.any { reactionId(it.emoji) == "heart" && it.containsUser(username) }
}

internal fun TopicPost.reactionsBy(username: String, myReaction: String?, currentUser: String?): List<String> {
    if (username.equals(currentUser, ignoreCase = true)) {
        return listOfNotNull(myReaction?.takeUnless { reactionId(it) == "heart" })
    }
    return reactions.filter { it.containsUser(username) && reactionId(it.emoji) != "heart" }
        .map { it.emoji }
}

data class TopicPollOption(
    val id: String,
    val label: String,
    val votes: Int?,
)

data class TopicPoll(
    val topicId: Long,
    val postId: Long,
    val name: String,
    val selected: List<String>,
    val question: String,
    val options: List<TopicPollOption>,
    val multiple: Boolean,
    val minChoices: Int,
    val maxChoices: Int,
    val rating: Boolean,
    val ranked: Boolean,
    val resultVisibility: String,
    val deadline: String?,
    val closed: Boolean,
) {
    val key get() = "$postId:$name"
    val total: Int?
        get() {
            if (ranked) return null
            return options.sumOf { it.votes ?: return null }
        }
}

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
    val qaMode: Boolean = false,
    val closed: Boolean = false,
    val archived: Boolean = false,
    val slowModeSeconds: Int? = null,
    val closeAt: String? = null,
    val lastReadFloor: Int? = null,
    val pendingPosts: List<PendingPost> = emptyList(),
    val categoryId: Long? = null,
    val highestPostNumber: Int = 0,
    val authorId: Long? = null,
    val suggestedTopics: List<TopicSummary> = emptyList(),
    val notificationLevel: NotificationLevel? = null,
    val canReply: Boolean = false,
    val canEdit: Boolean = false,
    val canDelete: Boolean = false,
    val flagTypes: Set<Int>? = null,
    val isPrivateMessage: Boolean = false,
) {
    val repliesLocked get() = closed || archived
}

// Cooked posts already have a plain-text copy for search and local editing.
fun TopicPost.plainText(): String {
    if (cooked != null) return markdown
    return markdown
        .replace(Regex("```[\\s\\S]*?```"), " ")
        .replace(Regex("!\\[[^]]*]\\([^)]*\\)"), " ")
        .replace(Regex("\\[([^]]*)]\\([^)]*\\)"), "$1")
        .replace(Regex("[#>*`_~|\\-]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}
