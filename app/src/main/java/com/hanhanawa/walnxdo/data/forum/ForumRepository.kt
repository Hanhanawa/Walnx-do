package com.hanhanawa.walnxdo.data.forum

import com.hanhanawa.walnxdo.model.ChatWindow
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.intOrNull
import com.hanhanawa.walnxdo.model.LocalTopicRevision
import com.hanhanawa.walnxdo.model.PendingPost
import kotlinx.serialization.json.contentOrNull
import com.hanhanawa.walnxdo.data.login.ForumCookies
import com.hanhanawa.walnxdo.model.ChatMessage
import com.hanhanawa.walnxdo.model.ForumBookmark
import com.hanhanawa.walnxdo.model.ForumCategory
import com.hanhanawa.walnxdo.model.PostVoting
import com.hanhanawa.walnxdo.model.TopicType
import com.hanhanawa.walnxdo.model.ForumDraft
import com.hanhanawa.walnxdo.model.ForumEntry
import com.hanhanawa.walnxdo.model.ForumNotification
import com.hanhanawa.walnxdo.model.ForumUser
import com.hanhanawa.walnxdo.model.TopicDetail
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.NotificationLevel
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.model.documentBody
import com.hanhanawa.walnxdo.model.previewText
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import com.hanhanawa.walnxdo.model.ProfileGroup
import com.hanhanawa.walnxdo.model.ProfileBadge
import okhttp3.HttpUrl.Companion.toHttpUrl

internal sealed interface ForumResult<out T> {
    data class Success<T>(val value: T) : ForumResult<T>
    data class Failure(val reason: ForumFailure, val detail: String? = null) : ForumResult<Nothing>
}

internal data class ForumSite(
    val categories: List<ForumCategory>,
    val tags: List<String>,
    val flags: List<FlagDto> = emptyList(),
    val topicTypes: List<TopicType> = emptyList(),
    val canTagTopics: Boolean = false,
)

internal data class ForumPage<T, C>(val data: T, val next: C?)

private val forumOrigin = "https://linux.do/".toHttpUrl()

internal data class SearchMatches(val entries: List<ForumEntry>, val users: List<ForumUser>)

internal class ProfileSummary(
    val stats: SummaryDto,
    val topics: List<TopicSummary>,
    val replies: List<Reply>,
    val links: List<Link>,
    val badges: List<ProfileBadge>,
) {
    val participants = (stats.mostRepliedTo + stats.mostLikedBy + stats.mostLiked).map {
        ForumUser(it.username, title = "", bio = "", id = it.id, avatarTemplate = it.avatarTemplate, flair = it.flair())
    }

    class Reply(val topic: TopicSummary, val floor: Int, val likes: Int?)
    class Link(val topic: TopicSummary, val floor: Int, val title: String, val clicks: Int)
}

internal data class ChatMatch(val window: ChatWindow, val title: String, val message: ChatMessage)

internal data class BusUpdate(val cursors: Map<String, Long>, val changed: Set<String>, val unread: Int?)

internal data class NotificationCursor(val createdAt: String, val id: Long)

internal enum class TopicList(val path: String) {
    Created("created-by"),
    Voted("voted-by"),
    Inbox("private-messages"),
    Sent("private-messages-sent"),
    Archive("private-messages-archive"),
}

internal data class FeedFilter(
    val categoryId: Long? = null,
    val tag: String = "",
    val unread: Boolean = false,
    val repliesOnly: Boolean = false,
) {
    val parameters = buildMap {
        if (categoryId != null) {
            put("category", categoryId.toString())
            put("no_subcategories", "true")
        }
        if (tag.isNotEmpty()) put("tags[]", tag)
        if (repliesOnly) {
            put("min_posts", "2")
            put("order", "activity")
        }
    }
}

internal data class FeedPage(
    val topics: List<TopicSummary>,
    val users: List<ForumUser>,
    val nextPage: Int?,
    val visits: Map<Long, Long> = emptyMap(),
)

internal data class TopicPage(
    val detail: TopicDetail,
    val stream: List<Long>,
    val pending: List<Long>,
    private val actionIds: Set<Long> = emptySet(),
    val users: List<ForumUser> = emptyList(),
) {
    fun batch(target: Long?): List<Long> {
        val start = target?.let { pending.indexOf(it) }?.coerceAtLeast(0) ?: 0
        return pending.subList(start, minOf(start + 20, pending.size))
    }

    fun merge(received: List<PostDto>, requested: List<Long> = emptyList()): TopicPage {
        // Small actions occupy real floors but are not replies.
        val (actions, messages) = received.partition { it.isSmallAction }
        val hidden = if (actions.isEmpty()) actionIds else actionIds + actions.map { it.id }
        val incoming = messages.toPosts(detail.id)
        val previous = detail.posts
        val ordered = ArrayList<TopicPost>(previous.size + incoming.size)
        val remaining: List<Long>
        if (requested.isEmpty()) {
            // A floor jump can replace or reorder the entire stream.
            val cached = previous.associateBy { it.id }
            remaining = ArrayList(stream.size)
            for (id in stream) {
                if (id in hidden) continue
                val post = incoming[id] ?: cached[id]
                if (post == null) remaining.add(id) else ordered.add(post)
            }
        } else {
            // batch() selects a contiguous slice of pending, including any deleted posts.
            val start = pending.indexOf(requested.first())
            remaining = when (start) {
                0 -> pending.subList(requested.size, pending.size)
                else -> pending.toMutableList().apply { subList(start, start + requested.size).clear() }
            }
            var index = 0
            for (id in stream) {
                val prior = previous.getOrNull(index)
                if (prior?.id == id) {
                    ordered.add(prior)
                    index++
                } else {
                    incoming[id]?.let(ordered::add)
                }
                if (ordered.size == previous.size + incoming.size) break
            }
        }
        ordered.resolveParents(refresh = requested.isEmpty())
        return copy(
            detail = detail.copy(
                posts = ordered,
                replyCount = (ordered.size + remaining.size - 1).coerceAtLeast(0),
            ),
            pending = remaining,
            actionIds = hidden,
        )
    }
}

internal class ForumRepository(
    val writes: (suspend () -> ForumWriteApi)? = null,
    val cookies: ForumCookies? = null,
    createApi: () -> ForumApi,
) {
    private val api by lazy(createApi)
    private val connect by lazy { createConnectApi(cookies) }

    suspend fun connectProgress(level: Int) = request { connect.progress(level) }

    constructor(userApiKey: String?) : this(createApi = { createForumApi(forumHttpClient(userApiKey)) })

    suspend fun revisions(id: Long, number: Int?) = request {
        val change = api.revision(id, number?.toString() ?: "latest")
        if (change.postId != id || number != null && change.revision != number) throw SerializationException("Revision mismatch")
        val rows = change.changes?.markdown?.let { documentBody(it).select("table.markdown tr") }
        if (rows.isNullOrEmpty() || rows.any { it.select("td").size != 2 }) throw SerializationException("Revision unavailable")
        // Each cell contains its own line endings, including trailing blank lines.
        val previous = rows.joinToString("") { it.child(0).wholeText() }
        val current = rows.joinToString("") { it.child(1).wholeText() }
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).display(change.created)
        val versions = listOf(
            LocalTopicRevision(
                change.version.toString(), change.reason.orEmpty(), time,
                change.displayUsername ?: change.username.orEmpty(), current, change.avatarTemplate,
            ),
            LocalTopicRevision((change.version - 1).toString(), "", "", "", previous),
        )
        ForumPage(versions, change.previous?.takeIf { it in 2 until change.revision })
    }

    suspend fun rawPost(id: Long) = request {
        val post = api.rawPost(id)
        if (post.id != id) throw SerializationException("Wrong post")
        post.raw
    }

    suspend fun currentUser() = request {
        val user = api.currentSession().currentUser
            ?: throw ForumHttpException(ForumFailure.SignInRequired, 200, null)
        if (user.id <= 0 || user.username.isBlank()) throw SerializationException("Invalid current_user")
        user.toUser().copy(
            isCurrentUser = true,
            ignored = user.ignored,
            canCreateTopic = user.canCreateTopic,
            canCreatePoll = user.canCreatePoll,
            canUseTemplates = user.canUseTemplates,
            staff = user.staff,
        )
    }

    suspend fun site() = request {
        val site = api.site()
        val categories = site.categories.distinctBy { it.id }.map { category ->
            ForumCategory(
                id = category.id,
                name = category.name,
                topicCount = category.topicCount,
                topicTemplate = category.topicTemplate.orEmpty(),
                minimumRequiredTags = category.minimumRequiredTags,
                canCreate = category.permission == 1,
                restricted = category.restricted,
                titlePlaceholder = category.titlePlaceholder?.takeIf(String::isNotBlank),
                postVoting = when {
                    category.votingOnly == true -> PostVoting.Only
                    category.votingDefault == JsonPrimitive(true) -> PostVoting.Default
                    category.votingDefault is JsonPrimitive -> PostVoting.Optional
                    else -> PostVoting.Disabled
                },
                iconGlyph = category.icon?.takeIf { category.styleType == "icon" }?.let(::solidIconGlyph),
            )
        }
        ForumSite(
            categories = categories,
            tags = site.topTags.names(),
            flags = site.actions.filter { it.enabled && it.isFlag && it.key != "notify_user" },
            topicTypes = site.archetypes.filter { it.id != "private_message" && it.id.isNotBlank() && it.name.isNotBlank() }
                .distinctBy { it.id }.sortedBy { it.id != site.defaultArchetype },
            canTagTopics = site.canTagTopics,
        )
    }

    suspend fun emojiSources() = request {
        api.emojis().values.asSequence().flatten().mapNotNull { emoji ->
            val name = emoji.name.trim().lowercase().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val url = forumOrigin.resolve(emoji.url.trim())?.takeIf { it.isForumImage() } ?: return@mapNotNull null
            name to url.toString()
        }.toMap()
    }

    suspend fun templates() = request {
        api.templates().templates.filter { it.content.isNotBlank() }.distinctBy { it.id }
    }

    suspend fun tagChoices(categoryId: Long?, query: String, selected: Map<String, Long?>) = request {
        api.tagChoices(categoryId, query, selected.values.filterNotNull(), selected.filterValues { it == null }.keys.toList())
    }

    suspend fun homeFeed(page: Int?, filter: FeedFilter) = request {
        if (filter.unread) return@request api.unread(page, filter.parameters).feed("/unread", page)
        api.latest(page, filter.parameters).feed("/latest", page)
    }

    suspend fun unread(page: Int?) = request {
        val feed = api.unread(page).feed("/unread", page)
        ForumPage(feed, feed.nextPage)
    }

    suspend fun history(page: Int?) = request {
        val feed = api.history(page).feed("/read", page)
        ForumPage(feed, feed.nextPage)
    }

    suspend fun topics(username: String, type: TopicList, page: Int?) = request {
        val feed = api.userTopics(type.path, username, page).feed("/topics/${type.path}/$username", page)
        ForumPage(feed, feed.nextPage)
    }

    private fun LatestResponse.feed(path: String, page: Int?): FeedPage {
        val users = users.associate { it.id to it.toUser() }
        val list = topicList
        val topics = list.topics.distinctBy { it.id }.map { topic ->
            TopicSummary(
                id = topic.id,
                title = topic.title,
                author = users[topic.posters.firstOrNull()?.userId]?.username.orEmpty(),
                authorId = topic.posters.firstOrNull()?.userId,
                categoryId = topic.categoryId,
                category = "",
                replies = (topic.postsCount - 1).coerceAtLeast(0),
                excerpt = topic.excerpt?.let { documentBody(it).previewText() }.orEmpty(),
                unread = path == "/unread" || topic.unreadPosts > 0,
                views = topic.views,
                likes = topic.likeCount,
                pinned = topic.pinned,
                tags = topic.tags.names(),
            )
        }
        val visits = list.topics.mapNotNull { topic ->
            topic.lastVisitedAt?.let { topic.id to it.epochMillis() }
        }.toMap()
        return FeedPage(topics, users.values.toList(), list.moreTopicsUrl.nextPage(path, page), visits)
    }

    suspend fun postExcerpt(topicId: Long, floor: Int) = request {
        val post = api.postByNumber(topicId, floor)
        if (post.topicId != topicId || post.postNumber != floor) throw SerializationException("Post location mismatch")
        if (post.isSmallAction) return@request ""
        val body = documentBody(post.cooked)
        body.select("aside.quote, blockquote, .lightbox-wrapper .meta").remove()
        body.previewText().take(240)
    }

    suspend fun topic(id: Long) = request {
        val topic = api.topic(id)
        if (topic.id != id) throw SerializationException("Topic ID mismatch")
        val stream = topic.postStream.stream.distinct()
        val author = topic.details.createdBy?.username.orEmpty()
        val (suggestions, users) = topic.related()
        val detail = TopicDetail(
            id = id,
            title = topic.title,
            author = author,
            authorId = topic.details.createdBy?.id?.takeIf { it > 0 },
            isPrivateMessage = topic.archetype == "private_message",
            suggestedTopics = suggestions,
            notificationLevel = NotificationLevel.entries.firstOrNull { it.code == topic.details.notificationLevel },
            categoryId = topic.categoryId,
            category = "",
            views = topic.views,
            likes = topic.likeCount,
            pinned = topic.pinned,
            tags = topic.tags.names(),
            closed = topic.closed == true,
            archived = topic.archived == true,
            lastReadFloor = topic.lastRead,
            pendingPosts = topic.pending.map { pending ->
                PendingPost(
                    pending.id, pending.username.orEmpty(), pending.createdAt?.let { SimpleDateFormat("MM-dd HH:mm", Locale.ROOT).display(it) }.orEmpty(),
                    pending.raw ?: pending.rawText.orEmpty(),
                )
            },
            slowModeSeconds = topic.slowModeSeconds?.takeIf { it > 0 },
            qaMode = topic.postVoting,
            canReply = topic.details.canReply,
            canEdit = topic.details.canEdit,
            canDelete = topic.details.canDelete,
            flagTypes = topic.actions?.filter { it.canAct }?.map { it.id }?.toSet(),
            closeAt = topic.timer?.takeIf { it.type == "close" }?.executeAt?.let {
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).display(it)
            },
            replyCount = (topic.postsCount - 1).coerceAtLeast(0),
            highestPostNumber = maxOf(topic.highestPostNumber, stream.size),
            posts = emptyList(),
        )
        TopicPage(detail, stream, stream, users = users).merge(topic.postStream.posts)
    }

    suspend fun posts(topic: TopicPage, target: Long? = null) = request {
        val ids = topic.batch(target)
        val detail = topic.detail
        val response = api.posts(detail.id, ids)
        if (response.id != detail.id) throw SerializationException("Post batch ID mismatch")
        // Deleted posts can be absent from a successful batch.
        topic.merge(response.postStream.posts.filter { it.id in ids }, ids)
    }

    suspend fun atFloor(page: TopicPage, floor: Int) = request {
        val detail = page.detail
        val window = api.topicAt(detail.id, floor)
        if (window.id != detail.id) throw SerializationException("Topic ID mismatch")
        val stream = window.postStream.stream.distinct()
        val related = if (window.suggestedTopics == null) null else window.related()
        val updated = page.copy(
            users = related?.second ?: page.users,
            detail = detail.copy(
                highestPostNumber = maxOf(detail.highestPostNumber, window.highestPostNumber),
                closed = window.closed ?: detail.closed,
                archived = window.archived ?: detail.archived,
                canReply = window.details.canReply,
                canEdit = window.details.canEdit,
                canDelete = window.details.canDelete,
                suggestedTopics = related?.first ?: detail.suggestedTopics,
            ),
            stream = stream,
            pending = stream,
        ).merge(window.postStream.posts)
        if (updated.detail.posts.none { it.floor == floor }) throw ForumHttpException(ForumFailure.NotFound, 404, null)
        updated
    }

    suspend fun search(query: String, page: Int?) = request {
        val result = api.search(query, page)
        val group = result.grouped
        if (!group.error.isNullOrBlank()) throw SerializationException("Search failed")
        val topics = result.topics.associateBy { it.id }
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
        val entries = result.posts.mapNotNull { post ->
            val topic = topics[post.topicId] ?: return@mapNotNull null
            time.entry(topic.id, topic.title, topic.categoryId, post.id, post.floor, post.username,
                post.createdAt, post.blurb, post.likes, topic, post.avatarTemplate, post.userId, post.flair())
        }
        val more = group.morePosts == true || group.moreFullPageResults == true
        val next = ((page ?: 1) + 1).takeIf { more && it <= 10 }
        ForumPage(SearchMatches(entries, result.users.map { it.toUser() }), next)
    }

    suspend fun profile(username: String, account: ForumUser?) = request {
        val user = api.user(username).user
        val self = account?.username.equals(username, true)
        if (!user.username.equals(username, true) || self && account?.id != user.id) {
            throw SerializationException("User mismatch")
        }
        val featured = user.featuredTopic?.topicReference()?.let { topic ->
            val first = topic.posters?.firstOrNull()
            val authorId = first?.userId
            val owner = first?.user?.takeIf { authorId == null || authorId == it.id }
            topic.asSummary(owner?.username.orEmpty(), authorId ?: owner?.id)
        }
        user.toUser().copy(isCurrentUser = self, featuredTopic = featured)
    }

    suspend fun preferences(account: ForumUser) = request {
        val user = api.user(account.username).user
        if (user.id != account.id) throw SerializationException("User mismatch")
        user.options.orEmpty().mapNotNull { (name, value) ->
            (value as? JsonPrimitive)?.contentOrNull?.let { name to it }
        }.toMap()
    }

    suspend fun summary(username: String) = request {
        val response = api.summary(username)
        val summary = response.summary
        val topics = response.topics.filter { it.displayable }.associateBy { it.id }
        val badges = response.badges.associateBy { it.id }
        val categories = summary.categories.associate { it.id to it.name }
        fun SearchTopicDto.topic(author: String = "") = asSummary(author, category = categories[categoryId].orEmpty())
        // The topic pool also contains topics referenced only by a reply or link.
        ProfileSummary(
            stats = summary,
            topics = summary.topicIds.orEmpty().distinct().mapNotNull { topics[it]?.topic(username) },
            replies = summary.replies.mapNotNull { reply ->
                val topic = reply.topic ?: topics[reply.topicId] ?: return@mapNotNull null
                if (!topic.displayable || reply.floor <= 0) return@mapNotNull null
                ProfileSummary.Reply(topic.topic(), reply.floor, reply.likes)
            },
            links = summary.links.mapNotNull { link ->
                val topic = link.topic ?: topics[link.topicId] ?: return@mapNotNull null
                if (!topic.displayable || link.floor <= 0) return@mapNotNull null
                ProfileSummary.Link(topic.topic(), link.floor, link.title?.takeIf { it.isNotBlank() } ?: link.url, link.clicks)
            },
            badges = summary.badges.orEmpty().distinctBy { it.badgeId }.mapNotNull { badges[it.badgeId]?.toBadge() },
        )
    }

    suspend fun actions(username: String, filter: String, offset: Int?) = request {
        val actions = api.actions(username, filter, offset ?: 0, 30).actions
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
        val entries = actions.mapNotNull { action ->
            if (action.deleted == true || action.hidden == true) return@mapNotNull null
            time.entry(
                action.topicId, action.title, action.categoryId, action.postId ?: return@mapNotNull null,
                action.floor ?: return@mapNotNull null, action.username, action.createdAt, action.excerpt,
                avatarTemplate = action.avatarTemplate, userId = action.userId, flair = action.flair(),
            )
        }
        ForumPage(entries, ((offset ?: 0) + actions.size).takeIf { actions.size == 30 })
    }

    suspend fun boostUser(id: Long) = request {
        val boost = api.boost(id)
        if (boost.id != id) throw SerializationException("Boost ID mismatch")
        boost.user?.toUser()
    }

    suspend fun interactions(username: String, boosts: Boolean, before: Long?) = request {
        val results = when (boosts) {
            true -> api.boosts(username, before).boosts
            false -> api.reactions(username, before)
        }
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
        val entries = results.mapNotNull { item ->
            val post = item.post ?: return@mapNotNull null
            val id = item.postId ?: post.id ?: return@mapNotNull null
            val floor = post.floor ?: post.url?.substringAfterLast("/${post.topicId}/", "")?.toIntOrNull()
                ?: return@mapNotNull null
            val author = post.user?.username ?: post.username ?: return@mapNotNull null
            time.entry(post.topicId, post.title, post.categoryId, id, floor, author, item.createdAt, post.excerpt,
                avatarTemplate = post.user?.avatarTemplate ?: post.avatarTemplate,
                userId = post.user?.id ?: post.userId, flair = post.user?.flair() ?: post.flair())
                .copy(reactions = listOfNotNull(item.reaction?.value), boost = item.cooked?.let { documentBody(it).previewText() })
        }
        ForumPage(entries, results.lastOrNull()?.id?.takeIf { results.size == 20 && it != before })
    }

    suspend fun reactionUsers(postId: Long) = request {
        api.reactionUsers(postId).reactions.map { it.toGroup() }
    }

    suspend fun follows(username: String, kind: String) = request {
        api.follows(username, kind).map { it.toUser() }
    }

    suspend fun following(username: String, before: String?) = request {
        val result = api.following(username, before)
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
        val entries = result.posts.map { post ->
            time.entry(post.topicId, post.topic.title, post.topic.categoryId, post.id, post.floor,
                post.user.username, post.createdAt, post.excerpt, avatarTemplate = post.user.avatarTemplate,
                userId = post.user.id, flair = post.user.flair())
        }
        ForumPage(entries, result.posts.lastOrNull()?.createdAt?.takeIf { result.extras.hasMore && it != before })
    }

    suspend fun badges(username: String) = request {
        api.badges(username.lowercase()).badges.distinctBy { it.id }.map { it.toBadge() }
    }

    suspend fun groups(username: String, page: Int?, loaded: Int) = request {
        val response = api.groups(username, page)
        val groups = response.groups.map {
            ProfileGroup(it.name, it.owner, it.bio ?: it.excerpt.orEmpty(), it.count, canSeeMembers = it.canSeeMembers)
        }
        val next = response.more.nextPage("/groups", page)?.takeIf { groups.isNotEmpty() && loaded + groups.size < response.total }
        ForumPage(groups, next)
    }

    suspend fun members(name: String, offset: Int?) = request {
        val result = api.members(name, offset)
        val next = (result.meta.offset + result.members.size).takeIf { it < result.meta.total && result.members.isNotEmpty() }
        ForumPage(result.members.map { it.toUser() }, next)
    }

    suspend fun bookmarks(username: String, page: Int?) = request {
        val response = api.bookmarks(username, page)
        // Discourse omits user_bookmark_list for an empty collection.
        val list = response.list ?: response.bookmarks?.let { BookmarkListDto(it) }
            ?: throw SerializationException("Missing bookmarks")
        val bookmarks = list.bookmarks.mapNotNull { item ->
            if (item.hidden == true || item.deleted == true) return@mapNotNull null
            val id = item.topicId ?: return@mapNotNull null
            if (item.type != "Topic" && item.type != "Post") return@mapNotNull null
            val author = item.user?.username.orEmpty()
            val excerpt = item.excerpt?.let { documentBody(it).previewText() }.orEmpty()
            val isTopic = item.type == "Topic" || item.floor == 1
            val topic = TopicSummary(
                id = id, title = item.title ?: return@mapNotNull null, categoryId = item.categoryId,
                author = author.takeIf { isTopic }.orEmpty(),
                excerpt = excerpt.takeIf { isTopic }.orEmpty(),
                category = "", replies = 0, unread = false,
            )
            ForumBookmark(
                topic, item.targetId.takeIf { item.type == "Post" }, item.floor,
                author, item.name.orEmpty(), item.createdAt.epochMillis(), item.id, item.user?.avatarTemplate, excerpt,
                userId = item.user?.id, flair = item.user?.flair(),
            )
        }
        ForumPage(bookmarks, list.more.nextPage("/u/$username/bookmarks", page))
    }

    suspend fun draft(key: String) = api.draft(key)

    suspend fun drafts(offset: Int?) = request {
        val result = api.drafts(offset)
        val drafts = result.drafts.map { draft ->
            val payload = when (val data = draft.data) {
                is JsonPrimitive -> forumJson.decodeFromString<JsonObject>(data.content)
                is JsonObject -> data
                else -> throw SerializationException("Invalid draft")
            }
            val body = forumJson.decodeFromJsonElement<DraftBodyDto>(payload)
            ForumDraft(
                key = draft.key,
                title = body.title ?: draft.title.orEmpty(),
                body = body.reply.orEmpty(),
                sequence = draft.sequence,
                topicId = draft.topicId ?: draft.key.takeIf { it.startsWith("topic_") }
                    ?.removePrefix("topic_")?.substringBefore('_')?.toLongOrNull(),
                categoryId = body.categoryId ?: draft.categoryId,
                archetypeId = body.archetypeId,
                postVoting = body.createAsPostVoting,
                tags = body.tags.orEmpty().names(),
                floor = body.replyFloor ?: body.replyToPostNumber,
                action = body.action,
                payload = payload,
            )
        }
        val more = result.more ?: (drafts.size == 20)
        ForumPage(drafts, ((offset ?: 0) + drafts.size).takeIf { more && drafts.isNotEmpty() })
    }

    suspend fun pending(username: String) = request {
        api.pending(username).posts.map {
            ForumDraft(
                it.id.toString(), it.title.orEmpty(), it.raw ?: it.rawText.orEmpty(),
                topicId = it.topicId, categoryId = it.categoryId,
                pendingAuthor = ForumUser(
                    username = it.username?.takeIf(String::isNotBlank) ?: username,
                    id = it.createdById, avatarTemplate = it.avatarTemplate,
                    title = "", bio = "",
                ),
            )
        }
    }

    suspend fun notifications(userId: Long, cursor: NotificationCursor?) = request {
        val response = api.notifications(cursor?.createdAt, cursor?.id)
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
        val notifications = response.notifications.map { item ->
            if (item.userId != userId) throw SerializationException("Notification recipient mismatch")
            val data = item.data
            ForumNotification(
                id = item.id,
                type = item.notificationType(),
                actor = data.displayUsername ?: data.username ?: data.originalUsername.orEmpty(),
                title = data.topicTitle ?: item.title?.let { documentBody(it).previewText() } ?: data.badgeName.orEmpty(),
                excerpt = data.boost.orEmpty(),
                topicId = item.topicId,
                time = time.display(item.createdAt),
                unread = !item.read,
                floor = item.floor,
                channelId = data.channelId,
                avatarTemplate = item.avatarTemplate,
            )
        }
        val next = response.more.pageLink("/notifications")?.let { link ->
            val id = link.queryParameter("before_id")?.toLongOrNull() ?: return@let null
            val created = link.queryParameter("before_created_at") ?: return@let null
            NotificationCursor(created, id).takeUnless { it == cursor }
        }
        ForumPage(notifications.distinctBy { it.id }, next)
    }

    suspend fun channels(userId: Long) = request {
        val response = api.channels()
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
        (response.public + response.direct).filter { it.membership?.following != false }.map { channel ->
            val unread = response.tracking?.channels?.get(channel.id.toString())?.count ?: 0
            channel.conversation(time, userId, unread)
        }
    }

    suspend fun directory(userId: Long, offset: Int?) = request {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
        val channels = api.directory(offset).channels.map { it.conversation(time, userId, 0) }
        ForumPage(channels, ((offset ?: 0) + 25).takeIf { channels.size == 25 })
    }

    suspend fun channel(id: Long, userId: Long) = request {
        val channel = api.channel(id).channel
        if (channel.id != id) throw SerializationException("Channel mismatch")
        channel.conversation(SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT), userId, 0)
    }

    suspend fun channelMembers(channelId: Long, offset: Int?) = request {
        val start = offset ?: 0
        val result = api.channelMembers(channelId, start)
        val members = result.memberships.map { it.user.toUser() }
        val next = start + members.size
        val more = result.meta?.total?.let { next < it } ?: (members.size == 50)
        ForumPage(members, next.takeIf { more && members.isNotEmpty() })
    }

    suspend fun channelPins(channelId: Long, account: ForumUser) = request {
        val time = SimpleDateFormat("HH:mm", Locale.ROOT)
        api.channelPins(channelId).pins.mapNotNull { pin ->
            val message = pin.message ?: return@mapNotNull null
            if (message.deletedAt != null) return@mapNotNull null
            message.toMessage(channelId, account, time).copy(pinned = true)
        }
    }

    suspend fun searchMessages(query: String, channelId: Long?, account: ForumUser, offset: Int?) = request {
        val start = offset ?: 0
        val result = api.searchMessages(query, channelId, start)
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
        val matches = result.messages.map { item ->
            val id = channelId ?: item.channelId ?: throw SerializationException("Missing chat channel")
            val message = item.toMessage(id, account, time)
            ChatMatch(ChatWindow(id, item.threadId, item.id), item.channel?.title.orEmpty(), message)
        }
        ForumPage(matches, (start + matches.size).takeIf { result.meta.more && matches.isNotEmpty() })
    }

    suspend fun messages(channelId: Long, account: ForumUser, before: Long?, thread: Long? = null, target: Long? = null) = request {
        val direction = before?.let { "past" }
        val result = when (thread) {
            null -> api.messages(channelId, direction, before ?: target)
            else -> api.threadMessages(channelId, thread, direction, before ?: target)
        }
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
        val messages = result.messages.distinctBy { it.id }.sortedBy { it.id }.map { item ->
            if (thread != null && item.threadId != null && item.threadId != thread) throw SerializationException("Thread mismatch")
            item.toMessage(channelId, account, time)
        }
        if (before == null && target != null && messages.none { it.id == target }) {
            throw ForumHttpException(ForumFailure.NotFound, 404, null)
        }
        ForumPage(messages, messages.firstOrNull()?.id?.takeIf { result.meta.older && it != before })
    }

    suspend fun poll(client: String, sequence: Long, cursors: Map<String, Long>) = request {
        val next = cursors.toMutableMap()
        val changed = mutableSetOf<String>()
        var unread: Int? = null
        for (event in api.poll(client, cursors + ("__seq" to sequence))) {
            val data = event.data as? JsonObject
            if (event.channel == "/__status") {
                // A status frame establishes cursors without replaying old messages.
                for ((channel, value) in data.orEmpty()) {
                    if (channel in next) next[channel] = (value as? JsonPrimitive)?.longOrNull ?: continue
                }
                continue
            }
            val previous = next[event.channel] ?: continue
            val id = event.id ?: continue
            if (id <= previous) continue
            next[event.channel] = id
            changed.add(event.channel)
            if (event.channel.startsWith("/notification/")) {
                val count = data?.get("all_unread_notifications_count") ?: data?.get("unread_notifications")
                unread = (count as? JsonPrimitive)?.intOrNull ?: unread
            }
        }
        BusUpdate(next, changed, unread)
    }
}

internal suspend fun <T> request(load: suspend () -> T): ForumResult<T> = withContext(Dispatchers.Default) {
    try {
        ForumResult.Success(load())
    } catch (error: ForumHttpException) {
        ForumResult.Failure(error.failure, error.detail)
    } catch (_: SerializationException) {
        ForumResult.Failure(ForumFailure.UnexpectedContent)
    } catch (_: IOException) {
        ForumResult.Failure(ForumFailure.Network)
    }
}
