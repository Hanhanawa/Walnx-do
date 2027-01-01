package com.hanhanawa.walnxdo.ui.state

import com.hanhanawa.walnxdo.data.forum.ChatMatch
import com.hanhanawa.walnxdo.model.ChatWindow
import com.hanhanawa.walnxdo.data.forum.FlagDto
import com.hanhanawa.walnxdo.model.ChatMessage
import com.hanhanawa.walnxdo.data.forum.PickedAttachment
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import com.hanhanawa.walnxdo.data.forum.ForumSite
import com.hanhanawa.walnxdo.data.forum.SearchMatches
import com.hanhanawa.walnxdo.data.forum.TopicList
import com.hanhanawa.walnxdo.model.TopicType
import com.hanhanawa.walnxdo.model.Conversation
import com.hanhanawa.walnxdo.model.ForumBookmark
import com.hanhanawa.walnxdo.model.ForumCategory
import com.hanhanawa.walnxdo.model.ForumDraft
import com.hanhanawa.walnxdo.model.ForumEntry
import com.hanhanawa.walnxdo.model.ForumNotification
import com.hanhanawa.walnxdo.model.ForumUser
import com.hanhanawa.walnxdo.model.LocalTopicRevision
import com.hanhanawa.walnxdo.model.PendingPost
import com.hanhanawa.walnxdo.model.PostBoost
import com.hanhanawa.walnxdo.model.ReactionGroup
import com.hanhanawa.walnxdo.model.TopicDetail
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.NotificationLevel
import com.hanhanawa.walnxdo.model.AvatarFlair
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.model.boostContentKey
import com.hanhanawa.walnxdo.model.mergeReactionGroups
import com.hanhanawa.walnxdo.model.ProfileGroup
import com.hanhanawa.walnxdo.model.ProfileBadge

data class LocalProfileOverride(
    val displayName: String? = null,
    val bio: String? = null,
    val title: String? = null,
    val location: String? = null,
    val website: String? = null,
)

data class LocalPostBookmark(
    val topicId: Long,
    val postId: Long,
    val floor: Int,
    val author: String,
    val topicTitle: String,
    val note: String = "",
    val archived: Boolean = false,
    val serverId: Long? = null,
    val bookmarkedAt: Long = System.currentTimeMillis(),
    val excerpt: String = "",
)

sealed interface DraftTarget {
    data object Topic : DraftTarget
    data object Revision : DraftTarget
    data class Reply(val topicId: Long) : DraftTarget
}

internal fun newTopicDraftKey() = "new_topic_" + java.util.UUID.randomUUID().toString().replace("-", "").take(29)

data class LocalDraft(
    val key: String,
    val title: String = "",
    val body: String = "",
    val target: DraftTarget = DraftTarget.Topic,
    val category: String = "",
    val categoryId: Long? = null,
    val tags: List<String> = emptyList(),
    val archetypeId: String? = null,
    val postVoting: Boolean? = null,
    val attachments: List<String> = emptyList(),
    val pickedFiles: List<PickedAttachment> = emptyList(),
    val floor: Int? = null,
    val remote: ForumDraft? = null,
) {
    val cloudKey: String
        get() = remote?.key ?: when (target) {
            is DraftTarget.Reply -> "topic_${target.topicId}"
            else -> key
        }
}

internal data class ForumAvatar(val userId: Long?, val template: String?, val flair: AvatarFlair?)

object LocalForumStore {
    var topics by mutableStateOf(emptyList<TopicSummary>())
        private set
    val knownTopics = mutableStateMapOf<Long, TopicSummary>()
    val topicDetails = mutableStateMapOf<Long, TopicDetail>()
    val revisions = mutableStateMapOf<Long, List<LocalTopicRevision>>()
    var categories by mutableStateOf(emptyList<ForumCategory>())
        private set
    internal var composerCategories by mutableStateOf(emptyList<ForumCategory>())
        private set
    internal var topicTypes by mutableStateOf(emptyList<TopicType>())
        private set
    internal var canTagTopics by mutableStateOf(false)
        private set
    internal var categoryIcons by mutableStateOf(emptyMap<Long?, String?>())
        private set
    private var categoryNames = emptyMap<Long?, String>()
    var tags by mutableStateOf(emptyList<String>())
        private set
    internal var flags by mutableStateOf<List<FlagDto>>(emptyList())
    private var topTags = emptyList<String>()
    private val userProfiles = mutableStateListOf<ForumUser>()
    private val userPositions = mutableStateMapOf<String, Int>()
    val users get() = userProfiles.toList()
    val currentUser by derivedStateOf(structuralEqualityPolicy()) { userProfiles.firstOrNull { it.isCurrentUser } }
    val currentUsername get() = currentUser?.username

    // Ambiguous ownership disables both owner and non-owner actions.
    internal fun owns(post: TopicPost): Boolean? {
        val accountId = currentUser?.id ?: return null
        if (post.userId != null && post.userId <= 0) return null
        val byId = post.userId?.let { it == accountId }
        if (post.yours != null && byId != null && post.yours != byId) return null
        return post.yours ?: byId
    }

    internal fun ownsTopic(detail: TopicDetail, first: TopicPost?): Boolean? {
        val accountId = currentUser?.id ?: return null
        val authorId = detail.authorId ?: return null
        val owns = accountId == authorId
        if (first?.userId != null && first.userId != authorId) return null
        if (first?.yours != null && first.yours != owns) return null
        return owns
    }

    internal val searches = mutableStateMapOf<String, SearchMatches>()
    internal val activities = mutableStateMapOf<Pair<String, String>, List<ForumEntry>>()
    internal val relations = mutableStateMapOf<Pair<String, String>, List<String>>()
    internal val mailboxes = mutableStateMapOf<TopicList, List<TopicSummary>>()
    internal val serverHistory = mutableStateListOf<Pair<Long, Long?>>()
    internal val serverDrafts = mutableStateListOf<ForumDraft>()
    internal val serverPending = mutableStateListOf<ForumDraft>()
    internal val followingFeed = mutableStateListOf<ForumEntry>()
    private val syncedTopics = mutableSetOf<Long>()
    private val syncedPosts = mutableSetOf<String>()
    private val importedReactions = mutableSetOf<Long>()
    internal val reactionUsers = mutableStateMapOf<Long, List<ReactionGroup>>()
    private var sessionOwner: Any? = null

    fun releaseSession(owner: Any) {
        if (sessionOwner !== owner) return
        sessionOwner = null
        changeSession(null)
    }

    fun changeSession(account: ForumUser?, owner: Any? = null) {
        if (owner != null) sessionOwner = owner
        AppPreferences.selectReader(account?.id)
        AppPreferences.homeFeedSort = PrefValues.SortLatest
        AppPreferences.homeFeedTag = ""
        searches.clear()
        activities.clear()
        relations.clear()
        mailboxes.clear()
        serverHistory.clear()
        browsingHistory.clear()
        topicContacts.clear()
        recentChatReactions = emptyList()
        revisions.clear()
        lastReadPost.clear()
        forumUnread.clear()
        readLaterTopics.clear()
        unreadTopics.clear()
        serverDrafts.clear()
        serverPending.clear()
        withdrawnPendingPosts.clear()
        followingFeed.clear()
        notifications.clear()
        badges.clear()
        groups.clear()
        profileTopicIds.clear()
        pinnedTopics.clear()
        featuredTopics.clear()
        beginBookmarkSync()
        topicNotes.clear()
        bookmarkedAt.clear()
        archivedTopicIds.clear()
        topicBookmarkIds.clear()
        answerVotes.clear()
        subscribedTopics.clear()
        addedBoosts.clear()
        boostSenders.clear()
        recalledBoostUsers.clear()
        deletedTopics.clear()
        deletedPosts.clear()
        profileOverrides.clear()
        profileAvatarImages.clear()
        avatars.clear()
        channelPins.clear()
        chatWindows.clear()
        chatSearches.clear()
        bookmarkedPosts.clear()
        followingUsers.clear()
        importedReactions.forEach { postReactions.remove(it) }
        importedReactions.clear()
        reactionUsers.clear()
        conversations.removeAll { it.channelId != null }
        availableChannels.clear()
        // Channels can disappear before sign-out.
        val localIds = conversations.mapTo(mutableSetOf()) { it.id }
        conversationMembers.keys.retainAll(localIds)
        mutedConversations.keys.retainAll(localIds)
        archivedConversations.keys.retainAll(localIds)
        conversationNotifyLevel.keys.retainAll(localIds)
        topics = emptyList()
        knownTopics.clear()
        topicDetails.clear()
        categories = emptyList()
        composerCategories = emptyList()
        topicTypes = emptyList()
        canTagTopics = false
        categoryIcons = emptyMap()
        categoryNames = emptyMap()
        tags = emptyList()
        topTags = emptyList()
        flags = emptyList()
        reportedPosts.clear()
        reportedTopics.clear()
        reportedBoostUsers.clear()
        AppPreferences.ignoredUsers.clear()
        AppPreferences.ignoredUsers.addAll(account?.ignored.orEmpty())
        userPositions.clear()
        userProfiles.clear()
        if (account != null) addUsers(listOf(account))
    }

    internal fun avatar(username: String, userId: Long?): ForumAvatar? = avatars[username.lowercase()]?.takeIf {
        userId == null || it.userId == userId
    }

    internal fun rememberAvatar(username: String, template: String?, userId: Long? = null, flair: AvatarFlair? = null) {
        if (username.isBlank()) return
        val key = username.lowercase()
        val account = user(username)?.takeIf { it.isCurrentUser }
        if (userId != null && account != null && account.id != userId) return
        val previous = avatar(username, userId)
        val updated = ForumAvatar(
            userId = userId ?: previous?.userId,
            template = template?.takeIf { it.isNotBlank() } ?: previous?.template,
            flair = flair ?: previous?.flair,
        )
        if (updated != previous) avatars[key] = updated
    }

    internal fun rememberAvatar(post: TopicPost) = rememberAvatar(post.author, post.avatarTemplate, post.userId, post.flair)

    internal fun rememberAvatar(user: ForumUser) = rememberAvatar(user.username, user.avatarTemplate, user.id, user.flair)

    internal fun user(username: String): ForumUser? = userPositions[username.lowercase()]?.let(userProfiles::get)

    fun addUsers(incoming: List<ForumUser>) {
        for (user in incoming) {
            val key = user.username.lowercase()
            val index = userPositions[key]
            rememberAvatar(user)
            if (index == null) {
                userPositions[key] = userProfiles.size
                userProfiles.add(user)
                continue
            }
            val prior = userProfiles[index]
            if (prior.id != null && user.id != null && prior.id != user.id) {
                if (!prior.isCurrentUser) userProfiles[index] = user
                continue
            }
            val id = user.id ?: prior.id
            val template = user.avatarTemplate ?: prior.avatarTemplate
            val flair = user.flair ?: prior.flair
            val status = user.status ?: prior.status
            if (prior.id == id && prior.avatarTemplate == template && prior.flair == flair && prior.status == status) continue
            userProfiles[index] = prior.copy(id = id, avatarTemplate = template, flair = flair, status = status)
        }
    }

    internal fun updateUser(profile: ForumUser) {
        val index = userPositions[profile.username.lowercase()] ?: return addUsers(listOf(profile))
        val previous = userProfiles[index]
        if (previous.id != null && profile.id != null && previous.id != profile.id) return addUsers(listOf(profile))
        val keepSelfFlags = profile.isCurrentUser || previous.isCurrentUser
        userProfiles[index] = profile.copy(
            isCurrentUser = keepSelfFlags,
            canCreateTopic = if (keepSelfFlags) profile.canCreateTopic || previous.canCreateTopic else profile.canCreateTopic,
            canCreatePoll = if (keepSelfFlags) profile.canCreatePoll || previous.canCreatePoll else profile.canCreatePoll,
            canUseTemplates = if (keepSelfFlags) profile.canUseTemplates || previous.canUseTemplates else profile.canUseTemplates,
            staff = if (keepSelfFlags) profile.staff || previous.staff else profile.staff,
            ignored = if (keepSelfFlags) profile.ignored.ifEmpty { previous.ignored } else profile.ignored,
            avatarTemplate = profile.avatarTemplate ?: previous.avatarTemplate,
            flair = profile.flair ?: previous.flair,
            status = profile.status ?: previous.status,
            topicsCount = profile.topicsCount ?: previous.topicsCount,
            daysVisited = profile.daysVisited ?: previous.daysVisited,
            likesCount = profile.likesCount ?: previous.likesCount,
            unreadNotifications = profile.unreadNotifications ?: previous.unreadNotifications,
        )
    }

    internal fun rememberTopics(incoming: List<TopicSummary>, full: Boolean = false) {
        for (topic in incoming) {
            val current = knownTopics[topic.id]
            if (!full && current != null && (current.author.isNotEmpty() || topic.author.isEmpty())) continue
            knownTopics[topic.id] = topic.withCategory()
        }
    }

    internal fun setFollowing(username: String, enabled: Boolean) {
        followingUsers[username] = enabled
    }

    internal fun beginBookmarkSync() {
        syncedTopics.clear()
        syncedPosts.clear()
    }

    internal fun importBookmarks(items: List<ForumBookmark>, complete: Boolean) {
        rememberTopics(items.map { it.topic })
        for (item in items) {
            rememberAvatar(item.author, item.avatarTemplate, item.userId, item.flair)
            val topic = item.topic
            val postId = item.postId
            if (postId == null) {
                if (!syncedTopics.add(topic.id)) continue
                if (item.id == null) topicBookmarkIds.remove(topic.id)
                if (item.id != null) topicBookmarkIds[topic.id] = item.id
                topicNotes[topic.id] = item.note
                bookmarkedAt[topic.id] = item.savedAt
                continue
            }
            val key = postBookmarkKey(topic.id, postId)
            if (item.floor == null || !syncedPosts.add(key)) continue
            bookmarkedPosts[key] = LocalPostBookmark(
                topic.id, postId, item.floor, item.author, topic.title, item.note,
                archived = bookmarkedPosts[key]?.archived == true,
                serverId = item.id, bookmarkedAt = item.savedAt, excerpt = item.excerpt,
            )
        }
        // Only the last successful page can prove a bookmark was removed remotely.
        if (!complete) return
        topicNotes.keys.filterNot(syncedTopics::contains).forEach(::removeTopicBookmark)
        bookmarkedPosts.keys.retainAll(syncedPosts)
    }

    internal fun updateSite(site: ForumSite) {
        categories = site.categories
        composerCategories = site.categories.filter { it.canCreate }
        topicTypes = site.topicTypes
        canTagTopics = site.canTagTopics
        categoryIcons = site.categories.associate { it.id to it.iconGlyph }
        flags = site.flags
        if (topTags != site.tags) {
            topTags = site.tags
            updateTags()
        }
        val names = site.categories.associate { it.id to it.name }
        if (names == categoryNames) return
        categoryNames = names
        // Publish one snapshot per response.
        val updated = knownTopics.mapValues { it.value.withCategory() }
        topics = topics.map { topic ->
            val cached = updated[topic.id]
            if (cached != null && topic === knownTopics[topic.id]) cached else topic.withCategory()
        }
        knownTopics.putAll(updated)
        topicDetails.putAll(topicDetails.mapValues { (_, topic) ->
            topic.withCategories()
        })
    }

    private fun TopicDetail.withCategories(): TopicDetail = copy(
        category = categoryNames[categoryId].orEmpty(),
        suggestedTopics = suggestedTopics.map { it.withCategory() },
    )

    private fun TopicSummary.withCategory(): TopicSummary {
        val name = categoryNames[categoryId].orEmpty()
        return if (category == name) this else copy(category = name)
    }

    private fun updateTags() {
        val unique = topTags.toCollection(linkedSetOf())
        topics.forEach { unique.addAll(it.tags) }
        tags = unique.toList()
    }

    fun updateFeed(incoming: List<TopicSummary>, append: Boolean) {
        val page = incoming.associateByTo(linkedMapOf(), { it.id }, { it.withCategory() })
        knownTopics.putAll(page)
        val combined = if (append) {
            // Pinned and bumped topics can repeat across pages.
            buildList {
                for (topic in topics) add(page.remove(topic.id) ?: topic)
                addAll(page.values)
            }
        } else page.values.toList()
        if (combined == topics) return
        topics = combined
        updateTags()
    }

    fun updateTopic(detail: TopicDetail, loadBoostUser: (Long) -> Unit) {
        val category = categoryNames[detail.categoryId].orEmpty()
        if (detail.id !in lastReadPost && detail.lastReadFloor != null) {
            detail.posts.firstOrNull { it.floor == detail.lastReadFloor }?.let { lastReadPost[detail.id] = it.id }
        }
        val previous = topicDetails[detail.id]?.posts.orEmpty()
        topicDetails[detail.id] = detail.withCategories()
        val summary = knownTopics[detail.id]
        knownTopics[detail.id] = TopicSummary(
            id = detail.id,
            title = detail.title,
            author = detail.author,
            authorId = detail.authorId,
            category = category,
            categoryId = detail.categoryId,
            replies = detail.replyCount,
            excerpt = summary?.excerpt.orEmpty(),
            unread = summary?.unread == true,
            views = detail.views,
            likes = detail.likes,
            pinned = detail.pinned,
            tags = detail.tags,
        )
        val index = topics.indexOfFirst { it.id == detail.id }
        if (index >= 0) {
            val item = topics[index]
            val updated = knownTopics.getValue(detail.id)
            if (item != updated) topics = topics.toMutableList().apply { this[index] = updated }
            if (item.tags != updated.tags) updateTags()
        }
        // Appends reuse the leading posts. Only index old rows after an insertion or a reorder.
        var shifted: Map<Long, TopicPost>? = null
        val received = mutableListOf<ForumUser>()
        for ((position, post) in detail.posts.withIndex()) {
            val row = previous.getOrNull(position)
            if (row === post) continue
            if (shifted == null && row != null && row.id != post.id) {
                shifted = previous.subList(position, previous.size).associateBy { it.id }
            }
            val prior = shifted?.get(post.id) ?: row?.takeIf { it.id == post.id }
            if (prior === post) continue
            val mine = post.myReaction
            if (mine != null && post.id !in postReactions && importedReactions.add(post.id)) postReactions[post.id] = mine
            if (prior != null && prior.author == post.author && prior.userId == post.userId &&
                prior.avatarTemplate == post.avatarTemplate && prior.flair === post.flair && prior.boosts === post.boosts
            ) continue
            post.boosts.forEach { boost ->
                boost.sender?.let(::rememberAvatar) ?: loadBoostUser(boost.id)
            }
            received.add(ForumUser(
                post.author, title = post.userTitle.orEmpty(), bio = "", id = post.userId,
                avatarTemplate = post.avatarTemplate, flair = post.flair,
            ))
        }
        addUsers(received)
    }

    fun draft(key: String): LocalDraft? {
        val remote = serverDrafts.firstOrNull { it.key == key } ?: return null
        return remote.editable(key, remote)
    }

    internal fun ForumDraft.editable(localKey: String, original: ForumDraft? = null) = LocalDraft(
        key = localKey, title = title, body = body, floor = floor, tags = tags,
        target = when {
            original != null && (isRevision || isPrivateMessage) -> DraftTarget.Revision
            topicId != null -> DraftTarget.Reply(topicId)
            else -> DraftTarget.Topic
        },
        category = categoryNames[categoryId].orEmpty(),
        categoryId = categoryId,
        archetypeId = archetypeId,
        postVoting = postVoting,
        remote = original,
    )

    private const val DayMillis = 86_400_000L
    val browsingHistory = mutableStateMapOf<Long, Long>()

    fun recordVisit(topicId: Long) {
        if (topicId in AppPreferences.hiddenVisits) AppPreferences.saveHiddenVisits(AppPreferences.hiddenVisits - topicId)
        browsingHistory[topicId] = System.currentTimeMillis()
    }

    // The forum only exposes a read endpoint. Keep removed topics out of subsequent pages.
    internal fun removeVisits(ids: Set<Long>) {
        AppPreferences.saveHiddenVisits(AppPreferences.hiddenVisits + ids)
        ids.forEach { browsingHistory.remove(it) }
        serverHistory.removeAll { it.first in ids }
        val owner = currentUser?.id
        if (AppPreferences.readingPosition(owner)?.topicId in ids) AppPreferences.saveReadingPosition(owner, null)
    }

    fun isRecentBookmark(timestamp: Long): Boolean =
        timestamp >= System.currentTimeMillis() - 7 * DayMillis

    // Topic actions
    private val topicNotes = mutableStateMapOf<Long, String>()
    val bookmarkedTopics: Map<Long, String> get() = topicNotes
    private val bookmarkedAt = mutableStateMapOf<Long, Long>()

    fun bookmarkTime(topicId: Long): Long = bookmarkedAt[topicId] ?: 0L

    internal val topicBookmarkIds = mutableMapOf<Long, Long>()

    fun saveTopicBookmark(topicId: Long, note: String = "", serverId: Long? = null) {
        syncedTopics.add(topicId)
        if (serverId != null) topicBookmarkIds[topicId] = serverId
        if (topicId !in topicNotes) bookmarkedAt[topicId] = System.currentTimeMillis()
        topicNotes[topicId] = note.trim()
    }

    private val archivedTopicIds = mutableStateListOf<Long>()

    fun isTopicBookmarkArchived(topicId: Long): Boolean = topicId in archivedTopicIds

    fun setTopicBookmarkArchived(topicId: Long, archived: Boolean) {
        if (topicId !in topicNotes) return
        if (archived && topicId !in archivedTopicIds) archivedTopicIds.add(topicId)
        if (!archived) archivedTopicIds.remove(topicId)
    }

    fun removeTopicBookmark(topicId: Long) {
        syncedTopics.add(topicId)
        topicBookmarkIds.remove(topicId)
        topicNotes.remove(topicId)
        bookmarkedAt.remove(topicId)
        archivedTopicIds.remove(topicId)
    }

    val bookmarkedPosts = mutableStateMapOf<String, LocalPostBookmark>()

    private fun postBookmarkKey(topicId: Long, postId: Long): String = "$topicId:$postId"

    fun postBookmark(topicId: Long, postId: Long): LocalPostBookmark? =
        bookmarkedPosts[postBookmarkKey(topicId, postId)]

    fun setPostBookmark(topicId: Long, postId: Long, floor: Int, author: String, topicTitle: String, note: String, serverId: Long? = null) {
        val key = postBookmarkKey(topicId, postId)
        val previous = bookmarkedPosts[key]
        syncedPosts.add(key)
        bookmarkedPosts[key] = LocalPostBookmark(
            topicId, postId, floor, author, topicTitle, note.trim(),
            serverId = serverId,
            archived = previous?.archived == true,
            bookmarkedAt = previous?.bookmarkedAt ?: System.currentTimeMillis(),
            excerpt = previous?.excerpt.orEmpty(),
        )
    }

    fun setPostBookmarkArchived(topicId: Long, postId: Long, archived: Boolean) {
        val key = postBookmarkKey(topicId, postId)
        val current = bookmarkedPosts[key] ?: return
        bookmarkedPosts[key] = current.copy(archived = archived)
    }

    fun removePostBookmark(topicId: Long, postId: Long) {
        val key = postBookmarkKey(topicId, postId)
        syncedPosts.add(key)
        bookmarkedPosts.remove(key)
    }

    val answerVotes = mutableStateMapOf<Long, Int>()

    fun answerScore(post: TopicPost): Int? = post.answerScore?.let { score ->
        score + (answerVotes[post.id] ?: post.myAnswerVote) - post.myAnswerVote
    }

    fun setAnswerVote(postId: Long, vote: Int) {
        answerVotes[postId] = vote
    }

    // Boosts
    internal val boostSenders = mutableStateMapOf<Long, ForumUser>()
    private val addedBoosts = mutableStateMapOf<Long, List<PostBoost>>()
    private val recalledBoostUsers = mutableStateMapOf<String, Boolean>()
    private val reportedBoostUsers = mutableStateMapOf<String, Boolean>()

    private fun recallKey(postId: Long, content: String, user: String) =
        "$postId:${boostContentKey(content)}:${user.lowercase()}"

    fun boostsFor(post: TopicPost): List<PostBoost> {
        val combined = post.boosts + addedBoosts[post.id].orEmpty()
        return combined
            .map { boost ->
                val sender = boost.sender ?: boostSenders[boost.id]
                boost.copy(
                    sender = sender,
                    users = boost.users.ifEmpty { listOfNotNull(sender?.username) }.filterNot { user ->
                        recalledBoostUsers.containsKey(recallKey(post.id, boost.content, user))
                    },
                )
            }
            .filter { it.users.isNotEmpty() && it.content.isNotBlank() }
    }

    fun addBoost(postId: Long, id: Long, content: String) {
        val author = currentUsername ?: return
        val clean = content.trim()
        val existing = addedBoosts[postId].orEmpty()
        val next = PostBoost(
            id = id,
            users = listOf(author),
            content = clean,
        )
        recalledBoostUsers.remove(recallKey(postId, clean, author))
        addedBoosts[postId] = existing + next
    }

    fun recallBoostUser(postId: Long, content: String, user: String) {
        recalledBoostUsers[recallKey(postId, content, user)] = true
    }

    fun isBoostReported(postId: Long, user: String): Boolean =
        reportedBoostUsers.containsKey("$postId:${user.lowercase()}")

    fun reportBoostUser(postId: Long, user: String) {
        reportedBoostUsers["$postId:${user.lowercase()}"] = true
    }

    // Pending replies
    val withdrawnPendingPosts = mutableStateMapOf<Long, Boolean>()

    fun visiblePendingPosts(pending: List<PendingPost>): List<PendingPost> =
        pending.filterNot { withdrawnPendingPosts.containsKey(it.id) }
    internal val forumUnread = mutableStateListOf<Long>()
    val readLaterTopics = mutableStateMapOf<Long, String>()
    val unreadTopics = mutableStateMapOf<Long, Boolean>()
    val lastReadPost = mutableStateMapOf<Long, Long>()
    // Each user can have one reaction per post.
    val postReactions = mutableStateMapOf<Long, String>()

    fun setReaction(postId: Long, emoji: String?) {
        importedReactions.add(postId)
        if (emoji == null) {
            postReactions.remove(postId)
            return
        }
        postReactions[postId] = emoji
    }

    fun postReactionGroups(post: TopicPost): List<ReactionGroup> = mergeReactionGroups(
        reactionUsers[post.id] ?: post.reactions,
        postReactions[post.id],
        currentUsername,
        if (post.id in reactionUsers) null else post.myReaction,
    )
    val reportedTopics = mutableStateMapOf<Long, String>()
    val reportedPosts = mutableStateMapOf<Long, String>()
    val deletedTopics = mutableStateMapOf<Long, String>()
    val deletedPosts = mutableStateMapOf<Long, String>()
    val subscribedTopics = mutableStateMapOf<Long, NotificationLevel>()
    val topicContacts = mutableStateMapOf<Long, String>()

    // Profiles
    val groups = mutableStateListOf<ProfileGroup>()
    val badges = mutableStateMapOf<String, List<ProfileBadge>>()
    internal val profileTopicIds = mutableStateMapOf<Pair<String, TopicList>, List<Long>>()
    val pinnedTopics = mutableStateMapOf<String, List<Long>>()
    val featuredTopics = mutableStateMapOf<String, List<Long>>()
    val followingUsers = mutableStateMapOf<String, Boolean>()
    val profileOverrides = mutableStateMapOf<String, LocalProfileOverride>()
    private val avatars = mutableStateMapOf<String, ForumAvatar>()
    val profileAvatarImages = mutableStateMapOf<String, String>()

    // Messages and chat
    var recentChatReactions by mutableStateOf(emptyList<String>())
    val conversations = mutableStateListOf<Conversation>()
    val archivedConversations = mutableStateMapOf<Long, Boolean>()
    val mutedConversations = mutableStateMapOf<Long, Boolean>()
    val conversationNotifyLevel = mutableStateMapOf<Long, String>()
    internal val chatWindows = mutableStateMapOf<ChatWindow, List<ChatMessage>>()
    internal val chatSearches = mutableStateMapOf<Pair<Long?, String>, List<ChatMatch>>()
    val channelPins = mutableStateMapOf<Long, List<ChatMessage>>()
    val conversationMembers = mutableStateMapOf<Long, List<String>>()
    val availableChannels = mutableStateListOf<Conversation>()

    val notifications = mutableStateListOf<ForumNotification>()

    fun markNotificationsRead(id: Long?) {
        if (id != null) {
            val index = notifications.indexOfFirst { it.id == id && it.unread }
            if (index < 0) return
            notifications[index] = notifications[index].copy(unread = false)
        }
        if (id == null) {
            for ((index, item) in notifications.withIndex()) {
                if (item.unread) notifications[index] = item.copy(unread = false)
            }
        }
        val current = currentUser ?: return
        val unread = current.unreadNotifications ?: return
        updateUser(current.copy(unreadNotifications = if (id == null) 0 else (unread - 1).coerceAtLeast(0)))
    }
}
