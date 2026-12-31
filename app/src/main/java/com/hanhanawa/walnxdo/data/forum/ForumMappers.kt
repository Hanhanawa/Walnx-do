package com.hanhanawa.walnxdo.data.forum

import kotlinx.serialization.json.intOrNull
import com.hanhanawa.walnxdo.model.ChatPermissions
import com.hanhanawa.walnxdo.model.ChatNotifyLevel
import com.hanhanawa.walnxdo.model.TopicPoll
import com.hanhanawa.walnxdo.model.TopicPollOption
import com.hanhanawa.walnxdo.model.PollResultVisibility
import kotlinx.serialization.json.contentOrNull
import com.hanhanawa.walnxdo.data.login.LoginSite
import com.hanhanawa.walnxdo.model.ChatMessage
import com.hanhanawa.walnxdo.model.Conversation
import com.hanhanawa.walnxdo.model.ForumCategory
import com.hanhanawa.walnxdo.model.ForumEntry
import com.hanhanawa.walnxdo.model.ForumUser
import com.hanhanawa.walnxdo.model.UserStatus
import kotlinx.serialization.json.JsonNull
import com.hanhanawa.walnxdo.model.NotificationType
import com.hanhanawa.walnxdo.model.PostBoost
import com.hanhanawa.walnxdo.model.PostRelatedLink
import com.hanhanawa.walnxdo.model.ReactionGroup
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.AvatarFlair
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.model.documentBody
import com.hanhanawa.walnxdo.model.previewText
import com.hanhanawa.walnxdo.model.withEmojiGlyphs
import com.hanhanawa.walnxdo.model.reactionGlyphs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties
import kotlin.time.Instant
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import okhttp3.HttpUrl.Companion.toHttpUrl
import com.hanhanawa.walnxdo.model.ProfileBadge
import com.hanhanawa.walnxdo.model.PostBadge

private val solidIcons by lazy {
    Properties().apply {
        ForumCategory::class.java.getResourceAsStream("/fa-solid.properties")?.use { load(it) }
    }
}

internal fun solidIconGlyph(icon: String): String? {
    val key = icon.trim().lowercase().removePrefix("fa-solid ").removePrefix("fas ").removePrefix("fa ")
        .removePrefix("fa-solid-").removePrefix("fas-").removePrefix("fa-")
    return solidIcons.getProperty(key)
}

private fun String?.flairColor(): Int? {
    val hex = this?.trim()?.removePrefix("#") ?: return null
    if ((hex.length != 3 && hex.length != 6) || hex.any { it.digitToIntOrNull(16) == null }) return null
    val rgb = if (hex.length == 3) hex.map { "$it$it" }.joinToString("") else hex
    return rgb.toInt(16) or 0xff000000.toInt()
}

internal fun FlairFields.flair(): AvatarFlair? {
    val value = flairUrl as? JsonPrimitive ?: return null
    val source = value.takeIf { it.isString }?.content?.trim()?.takeIf { it.isNotEmpty() } ?: return AvatarFlair()
    val image = source.takeIf { it.startsWith('/') || it.startsWith("https://", ignoreCase = true) }
    return AvatarFlair(
        name = flairName?.trim()?.takeIf { it.isNotEmpty() },
        imageUrl = image,
        glyph = if (image == null) solidIconGlyph(source) else null,
        color = flairColor.flairColor(),
        background = flairBackground.flairColor(),
    )
}

private val chatImageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "avif")

internal fun ChatMessageDto.toMessage(expectedChannel: Long, account: ForumUser, time: SimpleDateFormat): ChatMessage {
    if (channelId != null && channelId != expectedChannel) throw SerializationException("Channel mismatch")
    val timestamp = createdAt.epochMillis()
    val content = cooked?.let { documentBody(it) }
    val paragraph = content?.children()?.singleOrNull()
    val images = uploads.mapNotNull { upload ->
        val extension = upload.extension ?: upload.filename?.substringAfterLast('.')
        val url = upload.thumbnail?.url ?: upload.url?.takeIf { extension?.lowercase() in chatImageExtensions }
        url?.takeUnless { it.isBlank() || content?.getElementsByAttributeValue("src", it)?.isNotEmpty() == true }
    }
    val plain = content == null || content.childrenSize() == 0 ||
        (paragraph?.normalName() == "p" && paragraph.attributesSize() == 0 && paragraph.childrenSize() == 0 && content.ownText().isBlank())
    return ChatMessage(
        id = id,
        fromMe = user?.id == account.id,
        threadId = threadId,
        availableFlags = flags,
        senderUsername = user?.username,
        sender = user?.toUser(),
        raw = message,
        text = content?.previewText() ?: message.orEmpty().withEmojiGlyphs(),
        plainText = plain,
        cooked = cooked,
        timestampMillis = timestamp,
        time = time.format(Date(timestamp)),
        edited = edited,
        pinned = pinned,
        quotedSender = reply?.user?.username.orEmpty(),
        quotedContent = reply?.excerpt?.let { documentBody(it).previewText() }.orEmpty(),
        attachmentLabel = uploads.firstNotNullOfOrNull { it.filename },
        attachmentImages = images,
        reactions = reactions.map { reaction ->
            val users = reaction.users.map { it.username }.toMutableList()
            if (reaction.reacted && account.username !in users) users.add(account.username)
            ReactionGroup(reactionGlyphs[reaction.emoji] ?: reaction.emoji, users, (reaction.count - users.size).coerceAtLeast(0))
        },
        recalled = deletedAt != null,
    )
}

internal fun SearchTopicDto.asSummary(author: String, authorId: Long? = null, category: String = "") = TopicSummary(
    id = id,
    title = title,
    author = author,
    authorId = authorId,
    categoryId = categoryId,
    category = category,
    replies = (postsCount - 1).coerceAtLeast(0),
    excerpt = excerpt?.let { documentBody(it).previewText() }.orEmpty(),
    unread = false,
    views = views,
    likes = likeCount,
    tags = tags.names(),
    pinned = pinned == true,
)

// Optional references must not invalidate the containing topic or user profile.
internal fun JsonElement.topicReference(): SearchTopicDto? = try {
    forumJson.decodeFromJsonElement<SearchTopicDto>(this).takeIf { it.displayable }
} catch (_: SerializationException) {
    null
}

internal fun TopicResponse.related(): Pair<List<TopicSummary>, List<ForumUser>> {
    val topics = suggestedTopics.orEmpty().mapNotNull { it.topicReference() }.filter { it.id != id }.distinctBy { it.id }
    val embedded = topics.mapNotNull { topic ->
        val first = topic.posters?.firstOrNull() ?: return@mapNotNull null
        first.user?.takeIf { first.userId == null || first.userId == it.id }
    }
    val people = (users.orEmpty() + embedded + listOfNotNull(details.createdBy)).map { it.toUser() }
    val names = buildMap<Long, String> {
        postStream.posts.forEach { post -> post.userId?.let { put(it, post.username) } }
        people.forEach { user -> user.id?.let { put(it, user.username) } }
    }
    val summaries = topics.map { topic ->
        val first = topic.posters?.firstOrNull()
        val authorId = first?.userId ?: first?.user?.id
        topic.asSummary(authorId?.let(names::get).orEmpty(), authorId)
    }
    return summaries to people
}

internal fun BadgeDto.toBadge() = ProfileBadge(
    id, name, description?.let { documentBody(it).previewText() }.orEmpty(), icon, slug,
)

// A sparse response omits status; an explicit null clears an earlier value.
private fun JsonElement.toUserStatus(): UserStatus? {
    val source = this as? JsonObject ?: return UserStatus()
    if (source.isEmpty()) return null
    fun text(key: String) = (source[key] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim().orEmpty()
    val endsAt = when (source["ends_at"]) {
        null, JsonNull -> null
        else -> Instant.parseOrNull(text("ends_at"))?.toEpochMilliseconds() ?: return UserStatus()
    }
    val emoji = text("emoji").trim(':')
    val icon = when {
        emoji.isEmpty() -> ""
        emoji.any { it.isSurrogate() || it.category == CharCategory.OTHER_SYMBOL } -> emoji
        else -> ":$emoji:"
    }
    val label = "$icon ${text("description")}".trim().withEmojiGlyphs()
    return UserStatus(label, endsAt)
}

internal fun UserDto.toUser() = ForumUser(
    status = status.toUserStatus(),
    flair = flair(),
    avatarTemplate = avatarTemplate,
    id = id,
    username = username,
    displayName = name?.takeIf { it.isNotBlank() } ?: username,
    title = title.orEmpty().withEmojiGlyphs(),
    bioRaw = bioRaw,
    bio = (bio ?: bioExcerpt)?.let { documentBody(it).previewText() } ?: bioRaw.orEmpty(),
    bioCooked = bio,
    location = location.orEmpty(),
    website = website.orEmpty(),
    followers = followers,
    following = following,
    isFollowed = isFollowed,
    unreadNotifications = unread,
    trustLevel = trustLevel,
)

// Pagination links supply parameters, never a request URL.
internal fun String?.pageLink(path: String) = this?.let { "https://linux.do/".toHttpUrl().resolve(it) }
    ?.takeIf { LoginSite.permits(it.toString()) && it.pathSegments.joinToString("/", "/").removeSuffix(".json").equals(path, true) }

internal fun String?.nextPage(path: String, current: Int?) = pageLink(path)?.queryParameter("page")
    ?.toIntOrNull()?.takeIf { it > (current ?: 0) }

internal fun String.epochMillis() = Instant.parseOrNull(this)?.toEpochMilliseconds()
    ?: throw SerializationException("Invalid timestamp")

internal fun SimpleDateFormat.display(iso: String): String = format(Date(iso.epochMillis()))

internal fun SimpleDateFormat.entry(
    topicId: Long,
    title: String,
    categoryId: Long?,
    postId: Long,
    floor: Int,
    author: String,
    createdAt: String,
    excerpt: String?,
    likes: Int = 0,
    summary: SearchTopicDto? = null,
    avatarTemplate: String? = null,
    userId: Long? = null,
    flair: AvatarFlair? = null,
): ForumEntry {
    val text = excerpt?.let { documentBody(it).previewText() }.orEmpty()
    val topic = TopicSummary(
        id = topicId,
        title = title,
        author = author.takeIf { floor == 1 }.orEmpty(),
        authorId = userId.takeIf { floor == 1 },
        excerpt = text.takeIf { floor == 1 }.orEmpty(),
        categoryId = categoryId,
        category = "",
        unread = false,
        replies = ((summary?.postsCount ?: 0) - 1).coerceAtLeast(0),
        views = summary?.views ?: 0,
        tags = summary?.tags.orEmpty().names(),
    )
    return ForumEntry(topic, TopicPost(
        id = postId, author = author, floor = floor, time = display(createdAt),
        avatarTemplate = avatarTemplate, userId = userId, flair = flair,
        markdown = text, cooked = excerpt, likeCount = likes,
    ))
}

internal fun NotificationDto.notificationType(): NotificationType {
    if (data.reviewableId != null) return NotificationType.Review
    return when (type) {
        1, 15 -> NotificationType.Mention
        2, 9, 802 -> NotificationType.Reply
        3 -> NotificationType.Quote
        4 -> NotificationType.Edit
        5, 19 -> NotificationType.Like
        6, 7 -> NotificationType.PrivateMessage
        11, 39 -> NotificationType.Link
        20, 45 -> NotificationType.Moderator
        24 -> NotificationType.BookmarkReminder
        25 -> NotificationType.Reaction
        29, 30, 31, 33, 40 -> NotificationType.ChatMention
        32 -> NotificationType.GroupMention
        43 -> NotificationType.Boost
        800 -> NotificationType.Follow
        else -> NotificationType.System
    }
}

internal fun ChannelDto.conversation(time: SimpleDateFormat, userId: Long, unread: Int): Conversation {
    val peers = chatable?.users.orEmpty().filter { it.id != userId }
    val peer = peers.singleOrNull()?.takeUnless { chatable?.group == true }
    val name = title?.takeIf { it.isNotBlank() } ?: peers.joinToString { it.username }
    val groupChat = chatableType == "DirectMessage" && chatable?.group == true
    val canSend = status == "open" && meta?.canJoin == true && !meta.silenced
    return Conversation(
        id = id,
        channelId = id,
        title = name,
        avatar = name.take(1).uppercase(),
        lastMessage = (last?.excerpt ?: last?.cooked)?.let { documentBody(it).previewText() }.orEmpty(),
        time = last?.createdAt?.let { time.display(it) }.orEmpty(),
        unread = unread,
        isGroup = peer == null,
        peerUsername = peer?.username,
        messages = emptyList(),
        description = description?.let { documentBody(it).previewText() }.orEmpty(),
        memberCount = memberCount,
        pinCount = pinCount,
        participants = peers.map { it.toUser() },
        notificationLevel = membership?.let {
            when {
                it.muted -> ChatNotifyLevel.Muted
                it.notificationLevel == "always" -> ChatNotifyLevel.All
                it.notificationLevel == "mention" -> ChatNotifyLevel.Mentions
                else -> null
            }
        },
        permissions = ChatPermissions(
            canJoin = status == "open" && meta?.canJoin == true,
            canSend = canSend,
            canRename = groupChat,
            canAddMembers = groupChat && canSend,
            canRemoveMembers = meta?.canRemoveMembers == true,
            canManagePins = meta?.canManagePins == true,
            canDeleteSelf = canSend && meta.canDeleteSelf,
            canDeleteOthers = meta?.canDeleteOthers == true,
            threading = threading,
            canFlag = meta?.canFlag == true,
        ),
    )
}

internal fun List<JsonElement>.names() = mapNotNull { tag ->
    val name = when (tag) {
        is JsonObject -> tag["name"]
        else -> tag
    }
    (name as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
}.distinct()

internal fun PostReactionDto.toGroup(): ReactionGroup {
    val names = users.map { it.username }.distinctBy { it.lowercase() }
    return ReactionGroup(reactionGlyphs[id] ?: id, names, (count - names.size).coerceAtLeast(0))
}

internal fun PollDto.toPoll(topicId: Long, postId: Long, vote: List<JsonElement>): TopicPoll {
    val ranked = type == "ranked_choice"
    val selected = when {
        ranked -> vote.filterIsInstance<JsonObject>().mapNotNull { entry ->
            val rank = (entry["rank"] as? JsonPrimitive)?.intOrNull ?: return@mapNotNull null
            val digest = (entry["digest"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
            (rank to digest).takeIf { rank > 0 }
        }.sortedBy { it.first }.map { it.second }
        else -> vote.filterIsInstance<JsonPrimitive>().mapNotNull { it.contentOrNull }
    }
    val closeTime = close?.epochMillis()
    return TopicPoll(
        topicId = topicId,
        postId = postId,
        name = name,
        selected = selected,
        question = title?.let { documentBody(it).previewText() }.orEmpty(),
        options = options.map { TopicPollOption(it.id, documentBody(it.html).previewText(), it.votes) },
        multiple = type == "multiple",
        minChoices = (min ?: 1).coerceAtLeast(1),
        maxChoices = max ?: options.size,
        rating = type == "number",
        ranked = ranked,
        resultVisibility = when (results) {
            "on_vote" -> PollResultVisibility.AfterVote
            "on_close" -> PollResultVisibility.AfterClose
            else -> results
        },
        deadline = closeTime?.let { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(Date(it)) },
        closed = status != "open" || closeTime != null && closeTime <= System.currentTimeMillis(),
    )
}

private fun JsonElement.toPostBadge(): PostBadge? {
    val grant = this as? JsonObject ?: return null
    val badge = grant["badge"] as? JsonObject ?: grant
    val name = (badge["name"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
        ?.takeIf { it.isNotEmpty() } ?: return null
    val icon = (badge["icon"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
        ?.takeIf { it.isNotEmpty() }
    return PostBadge(
        name = name,
        glyph = icon?.let(::solidIconGlyph),
        badgeTypeId = (badge["badge_type_id"] as? JsonPrimitive)?.intOrNull ?: 0,
    )
}

internal fun List<PostDto>.toPosts(topicId: Long): Map<Long, TopicPost> {
    val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
    return associate { post ->
        if (post.topicId != null && post.topicId != topicId) throw SerializationException("Post topic mismatch")
        val body = documentBody(post.cooked)
        val polls = post.polls.map { it.toPoll(topicId, post.id, post.pollVotes[it.name].orEmpty()) }
        val cooked = when {
            polls.isEmpty() -> post.cooked
            else -> {
                val names = body.select("div.poll[data-poll-name]").filter { it.closest("blockquote, aside.quote") == null }
                    .map { it.attr("data-poll-name") }
                val missing = polls.filterNot { it.name in names }
                for (poll in missing) body.appendElement("div").addClass("poll").attr("data-poll-name", poll.name)
                if (missing.isEmpty()) post.cooked else body.html()
            }
        }
        post.id to TopicPost(
            id = post.id,
            floor = post.postNumber,
            author = post.username,
            userId = post.userId,
            avatarTemplate = post.avatarTemplate,
            displayName = post.name?.trim()?.takeIf { it.isNotEmpty() },
            flair = post.flair(),
            replyToFloor = post.replyToPostNumber,
            time = time.display(post.createdAt),
            userTitle = post.userTitle?.trim()?.withEmojiGlyphs(),
            userStatus = post.userStatus.toUserStatus(),
            yours = post.yours,
            admin = post.admin == true,
            moderator = post.moderator == true,
            staff = post.staff == true,
            badges = (post.badgesGranted as? JsonArray).orEmpty().mapNotNull(JsonElement::toPostBadge)
                .distinctBy { it.name.lowercase() },
            likeCount = post.actions.firstOrNull { it.id == 2 }?.count ?: 0,
            acceptedAnswer = post.acceptedAnswer,
            canViewHistory = post.canViewHistory,
            flagTypes = post.actions.filter { it.canAct }.map { it.id }.toSet(),
            canEdit = post.canEdit,
            canDelete = post.canDelete,
            postType = post.postType,
            answerScore = post.votes,
            myAnswerVote = when (post.direction) {
                "up" -> 1
                "down" -> -1
                else -> 0
            },
            editCount = ((post.publicVersion ?: post.version) - 1).coerceAtLeast(0),
            relatedLinks = post.links.distinctBy { it.url }.map {
                PostRelatedLink(it.title.orEmpty(), it.url, it.reflection, it.clicks)
            },
            boosts = post.boosts.map { boost ->
                PostBoost(boost.id, listOfNotNull(boost.user?.username), documentBody(boost.cooked).previewText(), sender = boost.user?.toUser())
            },
            reactions = post.reactions.map { it.toGroup() },
            myReaction = post.myReaction?.id?.let { reactionGlyphs[it] ?: it },
            cooked = cooked,
            markdown = body.previewText(),
            polls = polls,
        )
    }
}

internal fun MutableList<TopicPost>.resolveParents(refresh: Boolean) {
    // Index only the floors we still need. Existing parents can disappear on refresh.
    val parents = hashMapOf<Int, TopicPost?>()
    for (post in this) {
        val floor = post.replyToFloor ?: continue
        if (refresh || post.parentId == null) parents[floor] = null
    }
    if (parents.isEmpty()) return
    for (post in this) parents.replace(post.floor, post)
    for ((index, post) in withIndex()) {
        val floor = post.replyToFloor ?: continue
        if (!refresh && post.parentId != null) continue
        val parent = parents[floor]
        if (post.parentId == parent?.id && post.replyTo == parent?.author) continue
        this[index] = post.copy(parentId = parent?.id, replyTo = parent?.author)
    }
}
