package com.hanhanawa.walnxdo.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.model.ForumEntry
import com.hanhanawa.walnxdo.model.PostRelatedLink
import com.hanhanawa.walnxdo.model.TopicDetail
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.resolveParentPost
import com.hanhanawa.walnxdo.model.plainText

internal fun TopicSummary.isVisible(): Boolean =
    id !in LocalForumStore.deletedTopics && !AppPreferences.isTopicFiltered(title, author, excerpt)

internal fun List<ForumEntry>.visibleEntries(): List<ForumEntry> = mapNotNull { entry ->
    val post = entry.post
    if (post.id in LocalForumStore.deletedPosts) return@mapNotNull null
    val topic = LocalForumStore.knownTopics[entry.topic.id] ?: entry.topic
    if (!topic.isVisible()) return@mapNotNull null
    if (AppPreferences.isPostFiltered(post.author, post.markdown)) return@mapNotNull null
    entry.copy(topic = topic)
}

private val topicPath = Regex("""/t/(?:[^/0-9][^/]*/)?(\d+)(?:/(\d+))?/?""")

internal fun forumLinkHandler(openFloor: (Long, Int) -> Unit): (PostRelatedLink) -> Boolean = handler@{ link ->
    val path = link.uri?.path ?: return@handler false
    val match = topicPath.matchEntire(path) ?: return@handler false
    val topicId = match.groupValues[1].toLongOrNull() ?: return@handler false
    val floor = match.groupValues[2].ifEmpty { "1" }.toIntOrNull() ?: return@handler false
    if (topicId <= 0 || floor <= 0) return@handler false
    openFloor(topicId, floor)
    true
}

internal class TopicPostView(source: TopicDetail) {
    private val original = source.posts
    val detail: TopicDetail
    val replies: List<TopicPost>
    val hiddenReplyCount: Int

    init {
        val authors = AppPreferences.filteredAuthors
        val keywords = AppPreferences.keywordFilterEnabled && AppPreferences.keywords.isNotEmpty()
        val filterReplies = AppPreferences.filterReplies
        val deleted = LocalForumStore.deletedPosts
        var hidden = 0
        val visible = when {
            authors.isEmpty() && !keywords && deleted.isEmpty() -> original
            else -> original.filterNot { post ->
                if (post.id in deleted) return@filterNot true
                if (post.floor == 1) return@filterNot AppPreferences.isTopicFiltered(source.title, post.author, post.plainText())
                if (!filterReplies) return@filterNot false
                val filtered = post.author in authors || keywords && AppPreferences.keywordMatches(post.plainText())
                if (filtered) hidden++
                filtered
            }
        }
        detail = if (visible === original) source else source.copy(posts = visible)
        replies = when (visible.indexOfFirst { it.floor == 1 }) {
            -1 -> visible
            0 -> visible.subList(1, visible.size)
            else -> visible.filter { it.floor != 1 }
        }
        hiddenReplyCount = hidden
    }

    fun hasFloor(floor: Int): Boolean = original.any { it.floor == floor }

    fun filteredReplies(mode: String, search: String): List<TopicPost> {
        val query = search.trim()
        if (mode == "all" && query.isEmpty()) return replies
        return replies.filter { post ->
            val matchesMode = when {
                mode == "op" -> detail.authorId != null && post.userId == detail.authorId
                mode == "hot" -> post.likeCount >= 10
                mode.startsWith("author:") -> post.author == mode.removePrefix("author:")
                else -> true
            }
            matchesMode && (
                query.isEmpty() || post.author.contains(query, true) ||
                    post.markdown.contains(query, true) || post.cooked == null && post.plainText().contains(query, true)
                )
        }
    }

    // A reply to a specific floor is a comment even if its parent is filtered or not loaded yet.
    fun isVotingAnswer(post: TopicPost): Boolean =
        detail.qaMode && post.floor > 1 && post.postType == 1 && post.replyToFloor == null && post.parentId == null

    // Resolve the parent before filtering so a hidden post cannot redirect to another reply.
    fun parentOf(post: TopicPost): TopicPost? {
        val parent = resolveParentPost(post, original) ?: return null
        return detail.posts.firstOrNull { it.id == parent.id }
    }

    fun parentFiltered(post: TopicPost): Boolean =
        resolveParentPost(post, original)?.let { parent -> detail.posts.none { it.id == parent.id } } == true
}

@Composable
internal fun rememberTopicPostView(topicId: Long): TopicPostView? {
    val source = remember(topicId) { derivedStateOf { topicDetailFor(topicId) } }.value ?: return null
    return remember(source) {
        derivedStateOf { TopicPostView(source) }
    }.value
}

internal fun topicDetailFor(topicId: Long): TopicDetail? {
    if (topicId in LocalForumStore.deletedTopics) return null
    return LocalForumStore.topicDetails[topicId]
}
