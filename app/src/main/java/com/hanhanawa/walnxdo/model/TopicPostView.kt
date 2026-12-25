package com.hanhanawa.walnxdo.model

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import com.hanhanawa.walnxdo.ui.component.resolveParentPost
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

internal fun homeTopics(): List<TopicSummary> = LocalForumStore.topics

private val topicPath = Regex("""/t/(?:[^/0-9][^/]*/)?(\d+)(?:/(\d+))?/?""")

internal fun forumLinkHandler(openPost: (Long, Long) -> Unit): (PostRelatedLink) -> Boolean = handler@{ link ->
    val path = link.uri?.path ?: return@handler false
    val match = topicPath.matchEntire(path) ?: return@handler false
    val topicId = match.groupValues[1].toLongOrNull() ?: return@handler false
    val floor = match.groupValues[2].ifEmpty { "1" }.toIntOrNull() ?: return@handler false
    val post = topicDetailFor(topicId)?.posts?.firstOrNull { it.floor == floor } ?: return@handler false
    openPost(topicId, post.id)
    true
}

// Display times can be relative. Sort by floor instead.
internal val replyChronology = compareBy<TopicPost> { it.floor }

internal class TopicPostView(source: TopicDetail, extraReplies: List<TopicPost>) {
    private val original = source.posts + extraReplies
    val nextFloor get() = (original.maxOfOrNull { it.floor } ?: 0) + 1
    private val retained = original.filterNot { LocalForumStore.deletedPosts.containsKey(it.id) }
    val detail = source.copy(posts = retained.filterNot { post ->
        if (post.floor == 1) AppPreferences.isTopicFiltered(source.title, post.author, post.plainText())
        else AppPreferences.isPostFiltered(post.author, post.plainText())
    })
    val replies = detail.posts.filter { it.floor != 1 }
    val hiddenReplyCount = retained.count { it.floor != 1 } - replies.size
    private val replyIds = replies.mapTo(mutableSetOf()) { it.id }

    fun filteredReplies(mode: String, search: String): List<TopicPost> {
        val query = search.trim()
        return replies.filter { post ->
            val matchesMode = when {
                mode == "op" -> post.isOp
                mode == "hot" -> post.likeCount >= 10
                mode.startsWith("author:") -> post.author == mode.removePrefix("author:")
                else -> true
            }
            matchesMode && (
                query.isEmpty() || post.author.contains(query, true) ||
                    post.markdown.contains(query, true) || post.plainText().contains(query, true)
                )
        }
    }

    fun isTopLevel(post: TopicPost): Boolean =
        post.floor != 1 && (post.parentId == null || post.parentId !in replyIds)

    // Resolve the parent before filtering so a hidden post cannot redirect to another reply.
    fun parentOf(post: TopicPost): TopicPost? {
        val parent = resolveParentPost(post, original) ?: return null
        return detail.posts.firstOrNull { it.id == parent.id }
    }

    fun parentFiltered(post: TopicPost): Boolean =
        resolveParentPost(post, original)?.let { parent -> detail.posts.none { it.id == parent.id } } == true
}

@Composable
internal fun rememberTopicPostView(topicId: Long, extraReplies: List<TopicPost>): TopicPostView? {
    val source = remember(topicId) { derivedStateOf { topicDetailFor(topicId) } }.value ?: return null
    return remember(source, extraReplies) {
        derivedStateOf { TopicPostView(source, extraReplies) }
    }.value
}

internal fun topicDetailFor(topicId: Long): TopicDetail? {
    if (topicId in LocalForumStore.deletedTopics) return null
    val topic = LocalForumStore.topicDetails[topicId] ?: return null
    return topic.copy(
        title = LocalForumStore.editedTitles[topicId] ?: topic.title,
        posts = topic.posts.map { post ->
            LocalForumStore.editedBodies[post.id]?.let { post.copy(markdown = it) } ?: post
        },
    )
}
