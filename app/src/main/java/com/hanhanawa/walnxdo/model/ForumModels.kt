package com.hanhanawa.walnxdo.model

data class ForumNotification(
    val id: Long,
    val type: NotificationType,
    val actor: String,
    val title: String,
    val excerpt: String,
    val topicId: Long,
    val time: String,
    val unread: Boolean = true,
    // Post ID, not the floor number.
    val targetPostId: Long? = null,
    val channelId: Long? = null,
)

enum class NotificationType {
    Reply,
    Mention,
    Like,
    Follow,
    Reaction,
    Boost,
    Edit,
    Link,
    System,
    BookmarkReminder,
    Quote,
    Moderator,
    Review,
    ChatMention,
    GroupMention,
}

data class ForumUser(
    val username: String,
    val displayName: String = username,
    val title: String,
    val bio: String,
    val trustLevel: Int = 0,
    val topicsCount: Int = 0,
    val likesCount: Int = 0,
    val daysVisited: Int = 0,
    val followers: Int = 0,
    val following: Int = 0,
    val isCurrentUser: Boolean = false,
)

data class ForumCategory(
    val name: String,
    val topicCount: Int,
    val topicTemplate: String = "",
    val minimumRequiredTags: Int = 0,
    val maximumTags: Int = 3,
    val defaultTopicType: String = ComposerDefaults.TopicTypeDiscussion,
)

data class ChatMessage(
    val id: Long,
    val fromMe: Boolean,
    val text: String,
    val time: String,
    val edited: Boolean = false,
    val recalled: Boolean = false,
    val failed: Boolean = false,
    val pinned: Boolean = false,
    val reactions: List<ReactionGroup> = emptyList(),
    val attachmentLabel: String? = null,
    val attachmentKind: String? = null,
    val senderUsername: String? = null,
    val timestampMillis: Long? = null,
    val quotedContent: String = "",
    val quotedSender: String = "",
)

data class Conversation(
    val id: Long,
    val title: String,
    val avatar: String,
    val lastMessage: String,
    val time: String,
    val unread: Int = 0,
    val isGroup: Boolean = false,
    val messages: List<ChatMessage>,
    val peerTyping: Boolean = false,
    val peerUsername: String? = null,
)

fun List<Conversation>.directThread(username: String) =
    firstOrNull { !it.isGroup && it.peerUsername.equals(username, ignoreCase = true) }
