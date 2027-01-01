package com.hanhanawa.walnxdo.ui.state

import com.hanhanawa.walnxdo.data.forum.ConnectCard
import com.hanhanawa.walnxdo.data.forum.ForumFailure
import com.hanhanawa.walnxdo.data.forum.ProfileSummary
import com.hanhanawa.walnxdo.model.ChatWindow
import com.hanhanawa.walnxdo.model.ComposerLimits
import java.util.UUID
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import com.hanhanawa.walnxdo.model.ChatNotifyLevel
import com.hanhanawa.walnxdo.model.Conversation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import com.hanhanawa.walnxdo.data.forum.ForumPage
import com.hanhanawa.walnxdo.data.forum.ForumRepository
import com.hanhanawa.walnxdo.data.forum.ForumResult
import com.hanhanawa.walnxdo.data.forum.NotificationCursor
import com.hanhanawa.walnxdo.data.forum.SearchMatches
import com.hanhanawa.walnxdo.data.forum.TopicList
import com.hanhanawa.walnxdo.model.ForumEntry
import com.hanhanawa.walnxdo.model.ForumUser
import com.hanhanawa.walnxdo.model.TopicTemplate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal class ForumRequest(
    private val scope: CoroutineScope,
    private val fetch: suspend (Boolean) -> ForumLoad,
) {
    var load by mutableStateOf(ForumLoad(loading = true))
        private set
    private var loaded by mutableStateOf(false)
    val refreshing get() = load.refreshing
    val settled get() = !load.loading && load.failure == null
    val showEmpty get() = settled || load.loading && (loaded || load.appending)
    val onNextPage get() = load.nextPage { if (it === load) next() }
    private var job: Job? = null
    private var lastFetchSucceeded = false

    fun pageLoading(hasContent: Boolean = false) = load.pageLoading(loaded || hasContent)

    fun open() {
        if (job == null) reload()
    }

    fun reload() {
        if (job?.isActive != true && load.failure == null) run(append = false)
    }

    fun refresh() = restart(LoadTrigger.Refresh)

    fun retry() = restart(LoadTrigger.Retry)

    private fun restart(trigger: LoadTrigger) {
        if (refreshing || load.retrying) return
        job?.cancel()
        run(append = false, trigger = trigger)
    }

    // Queue live updates behind pagination.
    private suspend fun requestFirstPage(): Job? {
        val previous = job
        previous?.join()
        if (previous !== job) return null
        run(append = false)
        return job
    }

    suspend fun reloadOnEvent() {
        if (job != null) requestFirstPage()
    }

    suspend fun refreshFirstPage(): Boolean {
        val refresh = requestFirstPage() ?: return false
        refresh.join()
        // Cached pages must not advance the notification cursor.
        return refresh === job && !refresh.isCancelled && lastFetchSucceeded
    }

    fun next() {
        if (load.loading) return
        if (load.failure != null) return run(load.appending, LoadTrigger.Retry)
        if (load.hasMore) run(append = true)
    }

    private fun run(append: Boolean, trigger: LoadTrigger = LoadTrigger.Automatic) {
        val cached = load.takeIf { loaded && settled && !append && trigger == LoadTrigger.Automatic }
        load = ForumLoad(loading = true, appending = append, hasMore = append || load.hasMore, trigger = trigger)
        job = scope.launch {
            val result = fetch(append)
            lastFetchSucceeded = result.failure == null
            if (lastFetchSucceeded) loaded = true
            // Keep cached content on background failure.
            load = if (!lastFetchSucceeded && cached != null) cached else result
        }
    }
}

internal val LocalComposerLimits = androidx.compose.runtime.compositionLocalOf { ComposerLimits() }
internal val LocalForumSections = staticCompositionLocalOf<ForumSections> { error("Missing forum session") }

// Detect cursor cycles only after successful fetches.
private class PageCursor<C> {
    private val seen = mutableSetOf<C>()
    var next: C? = null
        private set

    fun advance(value: C?, append: Boolean) {
        if (!append) seen.clear()
        next = value?.takeIf(seen::add)
    }

    suspend fun <T> load(
        append: Boolean,
        fetch: suspend (C?) -> ForumResult<ForumPage<T, C>>,
        apply: (T) -> Unit,
    ): ForumLoad = when (val result = fetch(next.takeIf { append })) {
        is ForumResult.Failure -> ForumLoad(failure = result.reason, appending = append)
        is ForumResult.Success -> {
            advance(result.value.next, append)
            apply(result.value.data)
            ForumLoad(hasMore = next != null)
        }
    }
}

// Preserve only edits, additions and removals confirmed while this page was in flight.
private inline fun <T, K> mergePage(
    before: List<T>,
    current: List<T>,
    page: List<T>,
    append: Boolean,
    key: (T) -> K,
): List<T> {
    if (before === current) return if (append) (current + page).distinctBy(key) else page.distinctBy(key)
    val removed = before.associateByTo(mutableMapOf(), key)
    val changed = current.filter { removed.remove(key(it)) != it }
    val kept = if (append) current else changed
    return (kept + page.filterNot { key(it) in removed }).distinctBy(key)
}

private inline fun <T> ForumResult<T>.publish(apply: (T) -> Unit): ForumLoad = when (this) {
    is ForumResult.Failure -> ForumLoad(failure = reason)
    is ForumResult.Success -> {
        apply(value)
        ForumLoad()
    }
}

internal class ForumSections(
    private val scope: CoroutineScope,
    private val client: ForumRepository,
    private val account: ForumUser?,
) {
    private val requests = mutableMapOf<String, ForumRequest>()
    private val messageRequests = mutableMapOf<ChatWindow, ForumRequest>()
    private val store = LocalForumStore

    private fun <T, C> pages(
        key: String,
        fetch: suspend (C?) -> ForumResult<ForumPage<T, C>>,
        apply: (T, Boolean) -> Unit,
    ) = requests.getOrPut(key) {
        val cursor = PageCursor<C>()
        ForumRequest(scope) { append -> cursor.load(append, fetch) { apply(it, append) } }
    }

    private fun single(key: String, load: suspend () -> ForumLoad) =
        requests.getOrPut(key) { ForumRequest(scope) { load() } }

    private fun <T> single(key: String, fetch: suspend () -> ForumResult<T>, apply: (T) -> Unit) =
        single(key) { fetch().publish(apply) }

    private val excerpts = mutableStateMapOf<Pair<Long, Int>, String>()

    fun excerpt(topicId: Long, floor: Int) = excerpts[topicId to floor]

    fun excerptRequest(topicId: Long, floor: Int) =
        single("excerpt:$topicId:$floor", { client.postExcerpt(topicId, floor) }) {
            excerpts[topicId to floor] = it
        }

    fun search(query: String) = pages("search:$query", { page: Int? -> client.search(query, page) }) { matches, append ->
        val previous = store.searches[query].takeIf { append }
        store.rememberTopics(matches.entries.map { it.topic })
        store.addUsers(matches.users)
        matches.entries.forEach { store.rememberAvatar(it.post) }
        store.searches[query] = SearchMatches(
            (previous?.entries.orEmpty() + matches.entries).distinctBy { it.post.id },
            (previous?.users.orEmpty() + matches.users).distinctBy { it.id },
        )
    }

    fun profile(username: String) = single("profile:$username") {
        val follows = store.followingUsers.toMap()
        val unread = store.currentUser?.unreadNotifications
        client.profile(username, account).publish { profile ->
            val name = profile.username
            val latest = store.followingUsers[name]
            val updated = when {
                profile.isCurrentUser && store.currentUser?.unreadNotifications != unread ->
                    profile.copy(unreadNotifications = store.currentUser?.unreadNotifications)
                latest != follows[name] -> profile.copy(isFollowed = latest)
                else -> profile
            }
            store.rememberAvatar(updated)
            store.updateUser(updated)
            if (account != null) updated.isFollowed?.let { store.setFollowing(name, it) }
        }
    }

    private val trustCards = mutableStateMapOf<Int, ConnectCard>()
    val trustCard get() = store.currentUser?.trustLevel?.let(trustCards::get)

    val trustRequest: ForumRequest?
        get() {
            val user = store.currentUser ?: return null
            if (account == null || account.id != user.id || !account.username.equals(user.username, true)) return null
            val level = user.trustLevel?.takeIf { it in 0..4 } ?: return profile(user.username)
            return single("connect:$level", { client.connectProgress(level) }) { card ->
                val previous = trustCards.put(level, card)
                if (!card.empty) return@single
                val activity = summary(user.username)
                when {
                    previous?.empty != true -> activity.open()
                    !activity.load.loading -> activity.refresh()
                }
            }
        }

    val summaries = mutableStateMapOf<String, ProfileSummary>()

    fun summary(username: String) = single("summary:$username", { client.summary(username) }) { profile ->
        summaries[username] = profile
        val summary = profile.stats
        profile.participants.forEach(store::rememberAvatar)
        val user = store.user(username) ?: return@single
        store.updateUser(user.copy(
            topicsCount = summary.topicCount, likesCount = summary.likesReceived, daysVisited = summary.daysVisited,
        ))
    }

    fun activity(username: String, filter: String): ForumRequest {
        val key = username to filter
        val apply = { entries: List<ForumEntry>, append: Boolean ->
            store.rememberTopics(entries.map { it.topic })
            entries.forEach { store.rememberAvatar(it.post) }
            val previous = store.activities[key].takeIf { append }.orEmpty()
            store.activities[key] = (previous + entries).distinctBy { it.post.id to it.boost }
        }
        val name = "activity:$username:$filter"
        if (filter == "boosts" || filter == "reactions") {
            return pages(name, { before: Long? -> client.interactions(username, filter == "boosts", before) }, apply)
        }
        return pages(name, { offset: Int? -> client.actions(username, filter, offset) }, apply)
    }

    fun topics(username: String, type: TopicList) = requests.getOrPut("topics:$username:$type") {
        val cursor = PageCursor<Int>()
        ForumRequest(scope) { append ->
            val before = store.mailboxes[type].orEmpty()
            cursor.load(append, { client.topics(username, type, it) }) { feed ->
                store.addUsers(feed.users)
                if (type == TopicList.Created || type == TopicList.Voted) {
                    store.rememberTopics(feed.topics, full = true)
                    val key = username to type
                    val previous = store.profileTopicIds[key].takeIf { append }.orEmpty()
                    store.profileTopicIds[key] = (previous + feed.topics.map { it.id }).distinct()
                    return@load
                }
                val current = store.mailboxes[type].orEmpty()
                store.mailboxes[type] = mergePage(before, current, feed.topics, append) { it.id }
            }
        }
    }

    fun loadBoostUser(id: Long) {
        single("boost:$id", { client.boostUser(id) }) { user ->
            if (user == null) return@single
            store.boostSenders[id] = user
            store.rememberAvatar(user)
        }.open()
    }

    fun reactionUsers(postId: Long) = single("reactions:$postId", { client.reactionUsers(postId) }) {
        store.reactionUsers[postId] = it
    }

    fun userList(username: String, kind: String): ForumRequest {
        if (kind == "badges") {
            return single("badges:$username", { client.badges(username) }) { store.badges[username] = it }
        }
        return single("relations:$username:$kind") {
            val before = store.followingUsers.toMap()
            client.follows(username, kind).publish { people ->
                store.addUsers(people)
                val names = people.mapTo(linkedSetOf()) { it.username }
                store.relations[username to kind] = names.toList()
                if (kind != "following" || !account?.username.equals(username, true)) return@publish
                for (name in before.keys + names) {
                    if (store.followingUsers[name] == before[name]) store.setFollowing(name, name in names)
                }
            }
        }
    }

    fun members(name: String) = pages("members:$name", { offset: Int? -> client.members(name, offset) }) { users, append ->
        val groups = store.groups
        val index = groups.indexOfFirst { it.name == name }
        if (index < 0) return@pages
        val group = groups[index]
        if (!group.canSeeMembers) return@pages
        val previous = group.members.takeIf { append }.orEmpty()
        groups[index] = group.copy(members = (previous + users).distinctBy { it.id })
        store.addUsers(users)
    }

    val groups = account?.let { user ->
        pages("groups", { page: Int? ->
            client.groups(user.username, page, if (page == null) 0 else store.groups.size)
        }) { groups, append ->
            if (!append) {
                for (group in store.groups) requests.remove("members:${group.name}")
                store.groups.clear()
            }
            val names = store.groups.mapTo(mutableSetOf()) { it.name }
            store.groups.addAll(groups.filter { names.add(it.name) })
        }
    }

    val bookmarks = account?.let { user ->
        val cursor = PageCursor<Int>()
        ForumRequest(scope) { append ->
            cursor.load(append, { client.bookmarks(user.username, it) }) { items ->
                if (!append) store.beginBookmarkSync()
                store.importBookmarks(items, complete = cursor.next == null)
            }
        }
    }

    val unread = account?.let {
        val cursor = PageCursor<Int>()
        ForumRequest(scope) { append ->
            val before = store.forumUnread.toList()
            cursor.load(append, client::unread) { feed ->
                store.addUsers(feed.users)
                store.rememberTopics(feed.topics, full = true)
                val current = store.forumUnread.toList()
                val merged = mergePage(before, current, feed.topics.map { it.id }, append) { it }
                if (merged == current) return@load
                store.forumUnread.clear()
                store.forumUnread.addAll(merged)
            }
        }
    }

    val history = account?.let {
        pages("history", client::history) { feed, append ->
            store.addUsers(feed.users)
            store.rememberTopics(feed.topics, full = true)
            if (!append) store.serverHistory.clear()
            val ids = store.serverHistory.mapTo(AppPreferences.hiddenVisits.toMutableSet()) { it.first }
            feed.topics.filter { ids.add(it.id) }.forEach { store.serverHistory.add(it.id to feed.visits[it.id]) }
        }
    }

    val following = account?.let { user ->
        pages("following", { before: String? -> client.following(user.username, before) }) { entries, append ->
            store.rememberTopics(entries.map { it.topic })
            entries.forEach { store.rememberAvatar(it.post) }
            if (!append) store.followingFeed.clear()
            val ids = store.followingFeed.mapTo(mutableSetOf()) { it.post.id }
            store.followingFeed.addAll(entries.filter { ids.add(it.post.id) })
            entries.forEach { store.followingUsers.putIfAbsent(it.post.author, true) }
        }
    }

    var topicTemplates by mutableStateOf(emptyList<TopicTemplate>())
        private set

    val templates = account?.takeIf { it.canUseTemplates }?.let {
        single("templates", client::templates) { topicTemplates = it }
    }

    suspend fun tagChoices(categoryId: Long?, query: String, selected: Map<String, Long?>) =
        client.tagChoices(categoryId, query, selected)

    val drafts = account?.let {
        val cursor = PageCursor<Int>()
        ForumRequest(scope) { append ->
            val before = store.serverDrafts.toList()
            cursor.load(append, client::drafts) { drafts ->
                val current = store.serverDrafts.toList()
                val merged = mergePage(before, current, drafts, append) { it.key }
                if (merged == current) return@load
                store.serverDrafts.clear()
                store.serverDrafts.addAll(merged)
            }
        }
    }

    val pending = account?.let { user ->
        single("pending", { client.pending(user.username) }) { posts ->
            posts.forEach { it.pendingAuthor?.let(store::rememberAvatar) }
            store.serverPending.clear()
            store.serverPending.addAll(posts.filterNot { it.key.toLong() in store.withdrawnPendingPosts })
        }
    }

    val accountId get() = account?.id
    val notifications = accountId?.let { id ->
        val cursor = PageCursor<NotificationCursor>()
        ForumRequest(scope) { append ->
            val before = store.notifications.toList()
            val result = client.notifications(id, cursor.next.takeIf { append })
            if (!scope.isActive || store.currentUser?.id != id) return@ForumRequest ForumLoad()
            if (result is ForumResult.Failure) return@ForumRequest ForumLoad(failure = result.reason, appending = append)
            val page = (result as ForumResult.Success).value
            val current = store.notifications.toList()
            val items = when {
                current === before -> page.data
                else -> {
                    val read = before.filter { it.unread }.mapTo(mutableSetOf()) { it.id }
                    current.filter { it.unread }.forEach { read.remove(it.id) }
                    page.data.map { if (it.unread && it.id in read) it.copy(unread = false) else it }
                }
            }
            items.forEach { store.rememberAvatar(it.actor, it.avatarTemplate) }
            // An overlapping refresh preserves older pages and their cursor.
            val last = items.lastOrNull()?.id
            val overlap = !append && page.next != null && current.any { it.id == last }
            if (!overlap) cursor.advance(page.next, append)
            val merged = when {
                append -> (current + items).distinctBy { it.id }
                overlap -> (items + current.dropWhile { it.id != last }.drop(1)).distinctBy { it.id }
                else -> items
            }
            if (merged != current) {
                store.notifications.clear()
                store.notifications.addAll(merged)
            }
            ForumLoad(hasMore = cursor.next != null)
        }
    }

    private fun rememberChannel(channel: Conversation, previous: Conversation?): Conversation {
        store.addUsers(channel.participants)
        channel.notificationLevel?.let { level ->
            store.conversationNotifyLevel[channel.id] = level
            store.mutedConversations[channel.id] = level == ChatNotifyLevel.Muted
        }
        return channel.copy(messages = previous?.messages.orEmpty())
    }

    val channels = account?.id?.let { id ->
        single("channels", { client.channels(id) }) { channels ->
            val previous = store.conversations.associateBy { it.id }
            val updated = channels.map { rememberChannel(it, previous[it.id]) }
            store.conversations.removeAll { it.channelId != null }
            store.conversations.addAll(updated)
        }
    }

    val directory = account?.id?.let { id ->
        pages("directory", { offset: Int? -> client.directory(id, offset) }) { channels, append ->
            if (!append) store.availableChannels.clear()
            val ids = store.availableChannels.mapTo(mutableSetOf()) { it.id }
            store.availableChannels.addAll(channels.filter { ids.add(it.id) })
        }
    }

    fun channel(channelId: Long) = account?.id?.let { id ->
        single("channel:$channelId", { client.channel(channelId, id) }) { channel ->
            val index = store.conversations.indexOfFirst { it.channelId == channelId }
            val previous = store.conversations.getOrNull(index)
            val updated = rememberChannel(channel, previous).copy(unread = previous?.unread ?: 0)
            if (index < 0) store.conversations.add(updated) else store.conversations[index] = updated
            if (channel.pinCount == 0) store.applyChatPins(channelId, emptyList())
            // Skip channel history and pins for threads and search hits.
            val messages = messageRequests[ChatWindow(channelId)] ?: return@single
            val detail = requests["channel:$channelId"]?.load
            when {
                detail?.refreshing == true -> messages.refresh()
                detail?.retrying == true -> messages.retry()
                else -> messages.reload()
            }
            if ((channel.pinCount ?: 0) > 0) channelPins(channelId)?.reload()
        }
    }

    fun channelMembers(channelId: Long) = account?.id?.let {
        pages("memberships:$channelId", { offset: Int? -> client.channelMembers(channelId, offset) }) { members, append ->
            store.addUsers(members)
            val previous = store.conversationMembers[channelId].takeIf { append }.orEmpty()
            store.conversationMembers[channelId] = (previous + members.map { it.username }).distinct()
        }
    }

    fun channelPins(channelId: Long) = account?.takeIf { it.id != null }?.let { user ->
        single("pins:$channelId", { client.channelPins(channelId, user) }) { pinned ->
            store.addUsers(pinned.mapNotNull { it.sender })
            store.applyChatPins(channelId, pinned)
        }
    }

    fun searchMessages(channelId: Long?, query: String) = account?.let { user ->
        val key = channelId to query
        pages("chat-search:$channelId:$query", { offset: Int? ->
            client.searchMessages(query, channelId, user, offset)
        }) { matches, append ->
            matches.forEach { it.message.sender?.let(store::rememberAvatar) }
            val previous = store.chatSearches[key].takeIf { append }.orEmpty()
            store.chatSearches[key] = (previous + matches).distinctBy { it.window }
        }
    }

    fun messages(channelId: Long) = messages(ChatWindow(channelId))

    fun messages(window: ChatWindow) = account?.takeIf { it.id != null }?.let { user ->
        val channelId = window.channelId
        messageRequests.getOrPut(window) {
            val cursor = PageCursor<Long>()
            ForumRequest(scope) { append ->
                val atRequest = store.chatMessages(window)
                val result = client.messages(channelId, user, cursor.next.takeIf { append }, window.threadId, window.target)
                if (result is ForumResult.Failure) return@ForumRequest ForumLoad(failure = result.reason, appending = append)
                val page = (result as ForumResult.Success).value
                store.addUsers(page.data.mapNotNull { it.sender })
                val pins = store.channelPins[channelId]?.mapTo(mutableSetOf()) { it.id }
                val incoming = if (pins == null) page.data else page.data.map { message ->
                    val pinned = !message.recalled && message.id in pins
                    if (pinned == message.pinned) message else message.copy(pinned = pinned)
                }
                val latest = store.chatMessages(window)
                val first = incoming.firstOrNull()?.id
                val overlap = !append && page.next != null && atRequest.binarySearchBy(first) { it.id } >= 0
                val merged = mergeChatPage(atRequest, latest, incoming, append, overlap)
                if (!overlap) cursor.advance(page.next, append)
                if (merged !== latest) store.publishChat(window, merged)
                ForumLoad(hasMore = cursor.next != null)
            }
        }
    }

    private val busId = UUID.randomUUID().toString().replace("-", "")
    private var sequence = 0L
    private val cursors = mutableMapOf<String, Long>()

    private var notificationTracker: NotificationTracker? = null
    private var pendingNotifications = false

    suspend fun live(
        listing: Boolean,
        window: ChatWindow?,
        level: SystemNotificationLevel?,
        onNotification: (Long) -> Unit,
    ) {
        val userId = accountId ?: return
        val inbox = notifications ?: return
        if (client.writes == null || !scope.isActive) return
        if (level == null) notificationTracker = null
        val tracker = level?.let { notificationTracker ?: NotificationTracker().also { notificationTracker = it } }
        val notification = "/notification/$userId"
        val stream = window?.takeIf { it.target == null }?.let {
            val channel = "/chat/${it.channelId}"
            it.threadId?.let { thread -> "$channel/thread/$thread" } ?: channel
        }
        var backoff = 15
        while (true) {
            val subscriptions = buildSet {
                add(notification)
                if (stream != null) add(stream)
                if (listing) {
                    add("/chat/new-channel")
                    add("/chat/channel-edits")
                    add("/chat/user-tracking-state/$userId")
                    for (item in store.conversations) item.channelId?.let { add("/chat/$it/new-messages") }
                }
            }
            val positions = subscriptions.associateWith { cursors[it] ?: -1L }
            val result = client.poll(busId, ++sequence, positions)
            if (!scope.isActive || store.currentUser?.id != userId) return
            if (result !is ForumResult.Success) {
                if (result is ForumResult.Failure &&
                    (result.reason == ForumFailure.SignInRequired || result.reason == ForumFailure.Forbidden)
                ) return
                delay(backoff.seconds)
                backoff = (backoff * 2).coerceAtMost(60)
                continue
            }
            backoff = 15
            val update = result.value
            if (notification in update.changed) {
                val user = store.currentUser ?: return
                update.unread?.let { store.updateUser(user.copy(unreadNotifications = it)) }
                if (tracker == null) inbox.reloadOnEvent()
            }
            if (listing && update.changed.any { it.startsWith("/chat/") }) {
                channels?.reloadOnEvent()
            }
            if (stream != null && stream in update.changed) {
                messages(window)?.reloadOnEvent()
            }
            // Subscribe before priming. Never notify for historical pages.
            if (tracker != null && (pendingNotifications || !tracker.initialized || notification in update.changed)) {
                val refreshed = inbox.refreshFirstPage()
                if (!scope.isActive || store.currentUser?.id != userId) return
                pendingNotifications = !refreshed
                if (refreshed && tracker.advance(store.notifications, level)) onNotification(userId)
            }
            cursors.putAll(update.cursors)
            delay(if (listing || stream != null) 10.seconds else 30.seconds)
        }
    }
}
