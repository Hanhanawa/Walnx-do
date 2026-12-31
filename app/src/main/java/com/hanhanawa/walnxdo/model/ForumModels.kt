package com.hanhanawa.walnxdo.model

import kotlinx.serialization.json.JsonObject

data class ForumNotification(
    val id: Long,
    val type: NotificationType,
    val actor: String,
    val title: String,
    val excerpt: String,
    val topicId: Long?,
    val time: String,
    val unread: Boolean = true,
    // Post ID, not the floor number.
    val targetPostId: Long? = null,
    val channelId: Long? = null,
    val floor: Int? = null,
    val avatarTemplate: String? = null,
)

enum class NotificationType {
    Reply,
    PrivateMessage,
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

// Null on a user means no update; a returned flair without an image or glyph clears the overlay.
data class AvatarFlair(
    val name: String? = null,
    val imageUrl: String? = null,
    val glyph: String? = null,
    val color: Int? = null,
    val background: Int? = null,
)

data class UserStatus(val label: String = "", val endsAtMillis: Long? = null)

data class ForumUser(
    val username: String,
    val displayName: String = username,
    val title: String,
    val bio: String,
    val trustLevel: Int? = null,
    val topicsCount: Int? = null,
    val likesCount: Int? = null,
    val daysVisited: Int? = null,
    val followers: Int? = null,
    val following: Int? = null,
    val ignored: List<String> = emptyList(),
    val isCurrentUser: Boolean = false,
    val id: Long? = null,
    val bioCooked: String? = null,
    val location: String = "",
    val website: String = "",
    val isFollowed: Boolean? = null,
    val unreadNotifications: Int? = null,
    val bioRaw: String? = null,
    val featuredTopic: TopicSummary? = null,
    val avatarTemplate: String? = null,
    val flair: AvatarFlair? = null,
    val status: UserStatus? = null,
    val canCreateTopic: Boolean = false,
    val canCreatePoll: Boolean = false,
    val canUseTemplates: Boolean = false,
    val staff: Boolean = false,
)

internal data class ForumEntry(
    val topic: TopicSummary,
    val post: TopicPost,
    val reactions: List<String> = emptyList(),
    val boost: String? = null,
)

internal data class ForumBookmark(
    val topic: TopicSummary,
    val postId: Long?,
    val floor: Int?,
    val author: String,
    val note: String,
    val savedAt: Long,
    val id: Long? = null,
    val avatarTemplate: String? = null,
    val excerpt: String = "",
    val userId: Long? = null,
    val flair: AvatarFlair? = null,
)

data class ForumDraft(
    val key: String,
    val title: String,
    val body: String,
    val sequence: Int = 0,
    val topicId: Long? = null,
    val categoryId: Long? = null,
    val tags: List<String> = emptyList(),
    val floor: Int? = null,
    val action: String? = null,
    val payload: JsonObject = JsonObject(emptyMap()),
    val pendingAuthor: ForumUser? = null,
    val archetypeId: String? = null,
    val postVoting: Boolean? = null,
) {
    val isPrivateMessage get() = key.startsWith("new_private_message") || action == "privateMessage" || archetypeId == "private_message"
    val isRevision get() = action?.startsWith("edit") == true
}

@kotlinx.serialization.Serializable
data class TopicType(val id: String, val name: String)

@kotlinx.serialization.Serializable
internal data class TopicTemplate(val id: Long, val title: String, val content: String)

@kotlinx.serialization.Serializable
internal data class TagChoice(
    val id: Long,
    val name: String,
    val disabled: Boolean = false,
    val title: String? = null,
)

enum class PostVoting { Disabled, Optional, Default, Only }

data class ForumCategory(
    val name: String,
    val topicCount: Int,
    val topicTemplate: String = "",
    val minimumRequiredTags: Int = 0,
    val canCreate: Boolean = false,
    val restricted: Boolean = false,
    val titlePlaceholder: String? = null,
    val postVoting: PostVoting = PostVoting.Disabled,
    val id: Long? = null,
    val iconGlyph: String? = null,
)

@kotlinx.serialization.Serializable
data class ChatWindow(val channelId: Long, val threadId: Long? = null, val target: Long? = null) {
    val isChannel get() = threadId == null && target == null
}

data class ChatMessage(
    val id: Long,
    val fromMe: Boolean,
    val text: String,
    val time: String,
    val edited: Boolean = false,
    val recalled: Boolean = false,
    val pinned: Boolean = false,
    val reactions: List<ReactionGroup> = emptyList(),
    val attachmentLabel: String? = null,
    val attachmentKind: String? = null,
    val senderUsername: String? = null,
    val timestampMillis: Long? = null,
    val quotedContent: String = "",
    val quotedSender: String = "",
    val cooked: String? = null,
    val plainText: Boolean = cooked == null,
    val raw: String? = null,
    val sender: ForumUser? = null,
    val threadId: Long? = null,
    val availableFlags: List<String>? = null,
    val attachmentImages: List<String> = emptyList(),
) {
    val date = time.substringBefore(' ', "")
    val clock = time.substringAfterLast(' ')
}

data class ChatPermissions(
    val canJoin: Boolean = false,
    val canSend: Boolean = false,
    val canRename: Boolean = false,
    val canAddMembers: Boolean = false,
    val canRemoveMembers: Boolean = false,
    val canManagePins: Boolean = false,
    val canDeleteSelf: Boolean = false,
    val canDeleteOthers: Boolean = false,
    val threading: Boolean = false,
    val canFlag: Boolean = false,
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
    val channelId: Long? = null,
    val participants: List<ForumUser> = emptyList(),
    val description: String = "",
    val memberCount: Int? = null,
    val pinCount: Int? = null,
    val notificationLevel: String? = null,
    val permissions: ChatPermissions = ChatPermissions(),
)

fun List<Conversation>.directThread(username: String) =
    firstOrNull { !it.isGroup && it.peerUsername.equals(username, ignoreCase = true) }
