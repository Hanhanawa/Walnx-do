package com.hanhanawa.walnxdo.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hanhanawa.walnxdo.model.ComposerDefaults
import com.hanhanawa.walnxdo.model.Conversation
import com.hanhanawa.walnxdo.model.ForumCategory
import com.hanhanawa.walnxdo.model.ForumNotification
import com.hanhanawa.walnxdo.model.ForumUser
import com.hanhanawa.walnxdo.model.LocalTopicRevision
import com.hanhanawa.walnxdo.model.PendingPost
import com.hanhanawa.walnxdo.model.PollResultVisibility
import com.hanhanawa.walnxdo.model.PostBoost
import com.hanhanawa.walnxdo.model.ReactionGroup
import com.hanhanawa.walnxdo.model.TopicDetail
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.model.boostContentKey
import com.hanhanawa.walnxdo.model.mergeReactionGroups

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
    val bookmarkedAt: Long = System.currentTimeMillis(),
)

sealed interface DraftTarget {
    data object Topic : DraftTarget
    data object Revision : DraftTarget
    data class Reply(val topicId: Long) : DraftTarget
}

data class LocalDraft(
    val key: String,
    val title: String = "",
    val body: String = "",
    val target: DraftTarget = DraftTarget.Topic,
    val category: String = "",
    val tags: List<String> = emptyList(),
    val topicType: String = ComposerDefaults.TopicTypeDiscussion,
    val template: String = ComposerDefaults.TemplateNone,
    val pollEnabled: Boolean = false,
    val pollQuestion: String = "",
    val pollOptions: List<String> = listOf("", ""),
    val pollMultiple: Boolean = false,
    val pollRating: Boolean = false,
    val pollVisibility: String = PollResultVisibility.Always,
    val pollDeadline: String = ComposerDefaults.PollDeadlineSevenDays,
    val attachments: List<String> = emptyList(),
)

object LocalForumStore {
    val topics = mutableStateListOf<TopicSummary>()
    val topicDetails = mutableStateMapOf<Long, TopicDetail>()
    val revisions = mutableStateMapOf<Long, List<LocalTopicRevision>>()
    val categories = mutableStateListOf<ForumCategory>()
    val tags = mutableStateListOf<String>()
    val users = mutableStateListOf<ForumUser>()
    val currentUser get() = users.firstOrNull { it.isCurrentUser }
    val currentUsername get() = currentUser?.username

    fun logOut() {
        val index = users.indexOfFirst { it.isCurrentUser }
        if (index >= 0) users[index] = users[index].copy(isCurrentUser = false)
    }

    val drafts = mutableStateListOf<LocalDraft>()

    fun saveDraft(draft: LocalDraft) {
        drafts.removeAll { it.key == draft.key }
        drafts.add(0, draft)
    }

    val editedTitles = mutableStateMapOf<Long, String>()
    val editedBodies = mutableStateMapOf<Long, String>()

    private const val DayMillis = 86_400_000L
    val browsingHistory = mutableStateMapOf<Long, Long>()

    fun recordVisit(topicId: Long) {
        browsingHistory[topicId] = System.currentTimeMillis()
    }

    fun isRecentBookmark(timestamp: Long): Boolean =
        timestamp >= System.currentTimeMillis() - 7 * DayMillis

    // Topic actions
    private val topicNotes = mutableStateMapOf<Long, String>()
    val bookmarkedTopics: Map<Long, String> get() = topicNotes
    private val bookmarkedAt = mutableStateMapOf<Long, Long>()

    fun bookmarkTime(topicId: Long): Long = bookmarkedAt[topicId] ?: 0L

    fun saveTopicBookmark(topicId: Long, note: String = "") {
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
        topicNotes.remove(topicId)
        bookmarkedAt.remove(topicId)
        archivedTopicIds.remove(topicId)
    }

    // Post bookmarks use topicId:postId, independently of topic bookmarks.
    val bookmarkedPosts = mutableStateMapOf<String, LocalPostBookmark>()

    fun postBookmarkKey(topicId: Long, postId: Long): String = "$topicId:$postId"

    fun postBookmark(topicId: Long, postId: Long): LocalPostBookmark? =
        bookmarkedPosts[postBookmarkKey(topicId, postId)]

    fun setPostBookmark(topicId: Long, postId: Long, floor: Int, author: String, topicTitle: String, note: String) {
        bookmarkedPosts[postBookmarkKey(topicId, postId)] =
            LocalPostBookmark(
                topicId, postId, floor, author, topicTitle, note.trim(),
                archived = postBookmark(topicId, postId)?.archived == true,
                bookmarkedAt = postBookmark(topicId, postId)?.bookmarkedAt ?: System.currentTimeMillis(),
            )
    }

    fun setPostBookmarkArchived(topicId: Long, postId: Long, archived: Boolean) {
        val key = postBookmarkKey(topicId, postId)
        val current = bookmarkedPosts[key] ?: return
        bookmarkedPosts[key] = current.copy(archived = archived)
    }

    fun removePostBookmark(topicId: Long, postId: Long) {
        bookmarkedPosts.remove(postBookmarkKey(topicId, postId))
    }

    // Answer votes: 1 for up, -1 for down, absent for no vote.
    val answerVotes = mutableStateMapOf<Long, Int>()

    fun answerScore(post: TopicPost): Int = post.answerScore + (answerVotes[post.id] ?: 0)

    fun setAnswerVote(postId: Long, vote: Int) {
        if (vote == 0) answerVotes.remove(postId) else answerVotes[postId] = vote
    }

    // Boosts
    val addedBoosts = mutableStateMapOf<Long, List<PostBoost>>()
    val deletedBoosts = mutableStateMapOf<Long, Boolean>()
    val recalledBoostUsers = mutableStateMapOf<String, Boolean>()
    val reportedBoostUsers = mutableStateMapOf<String, Boolean>()

    private fun recallKey(postId: Long, content: String, user: String) =
        "$postId:${boostContentKey(content)}:${user.lowercase()}"

    fun boostsFor(post: TopicPost): List<PostBoost> {
        val combined = post.boosts + addedBoosts[post.id].orEmpty()
        return combined
            .filterNot { deletedBoosts.containsKey(it.id) }
            .map { boost ->
                boost.copy(
                    users = boost.users.filterNot { user ->
                        recalledBoostUsers.containsKey(recallKey(post.id, boost.content, user))
                    },
                )
            }
            .filter { it.users.isNotEmpty() && it.content.isNotBlank() }
    }

    fun addBoost(postId: Long, content: String): Boolean {
        val author = currentUsername ?: return false
        val clean = content.trim()
        if (clean.isEmpty()) return false
        val existing = addedBoosts[postId].orEmpty()
        val next = PostBoost(
            id = -(postId * 1000L + existing.size + 1L),
            users = listOf(author),
            content = clean,
        )
        recalledBoostUsers.remove(recallKey(postId, clean, author))
        addedBoosts[postId] = existing + next
        return true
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
    val readLaterTopics = mutableStateMapOf<Long, String>()
    val unreadTopics = mutableStateMapOf<Long, Boolean>()
    val lastReadPost = mutableStateMapOf<Long, Long>()
    val pollVotes = mutableStateMapOf<Long, Long>()
    val pollMultiVotes = mutableStateMapOf<Long, List<Long>>()
    val pollRatings = mutableStateMapOf<Long, Int>()
    // Each user can have one reaction per post.
    val postReactions = mutableStateMapOf<Long, String>()

    fun togglePostReaction(postId: Long, emoji: String): Boolean {
        val current = postReactions[postId]
        return if (current == emoji) {
            postReactions.remove(postId)
            false
        } else {
            postReactions[postId] = emoji
            true
        }
    }

    fun removePostReaction(postId: Long) {
        postReactions.remove(postId)
    }

    fun postReactionGroups(post: TopicPost): List<ReactionGroup> =
        mergeReactionGroups(post.reactions, postReactions[post.id])
    val reportedTopics = mutableStateMapOf<Long, String>()
    val reportedPosts = mutableStateMapOf<Long, String>()
    val deletedTopics = mutableStateMapOf<Long, String>()
    val deletedPosts = mutableStateMapOf<Long, String>()
    val sharedTopics = mutableStateMapOf<Long, String>()
    val subscribedTopics = mutableStateMapOf<Long, String>()
    val topicAdmins = mutableStateMapOf<Long, String>()

    // Profiles
    val followingUsers = mutableStateMapOf<String, Boolean>()
    val profileOverrides = mutableStateMapOf<String, LocalProfileOverride>()
    val profileAvatarImages = mutableStateMapOf<String, String>()

    // Messages and chat
    var recentChatReactions by mutableStateOf(emptyList<String>())
    val conversations = mutableStateListOf<Conversation>()
    val archivedConversations = mutableStateMapOf<Long, Boolean>()
    val mutedConversations = mutableStateMapOf<Long, Boolean>()
    val conversationNotifyLevel = mutableStateMapOf<Long, String>()
    val conversationMembers = mutableStateMapOf<Long, List<String>>()
    val joinedChannels = mutableStateMapOf<Long, Boolean>()
    val availableChannels = mutableStateListOf<Conversation>()

    fun nextConversationId(conversations: List<Conversation>): Long =
        maxOf(availableChannels.maxOfOrNull { it.id } ?: 0L, conversations.maxOfOrNull { it.id } ?: 0L) + 1

    val notifications = mutableStateListOf<ForumNotification>()
}
