package com.hanhanawa.walnxdo.ui.state

import com.hanhanawa.walnxdo.model.ChatMessage
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.data.forum.TopicList
import com.hanhanawa.walnxdo.data.forum.FlagDto
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import com.hanhanawa.walnxdo.model.ForumDraft
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.add
import kotlinx.serialization.json.JsonNull
import com.hanhanawa.walnxdo.data.forum.ForumHttpException
import com.hanhanawa.walnxdo.model.TopicPoll
import com.hanhanawa.walnxdo.data.forum.toPoll
import kotlinx.coroutines.Job
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.forum.ForumFailure
import com.hanhanawa.walnxdo.data.forum.ForumRepository
import com.hanhanawa.walnxdo.data.forum.ForumResult
import com.hanhanawa.walnxdo.data.forum.ForumWriteApi
import com.hanhanawa.walnxdo.data.forum.PickedAttachment
import com.hanhanawa.walnxdo.data.forum.openChat
import com.hanhanawa.walnxdo.data.forum.prepareBody
import com.hanhanawa.walnxdo.data.forum.publishedReply
import com.hanhanawa.walnxdo.data.forum.publishedTopicId
import com.hanhanawa.walnxdo.data.forum.request
import com.hanhanawa.walnxdo.data.forum.requiredBody
import com.hanhanawa.walnxdo.data.forum.sendChat
import com.hanhanawa.walnxdo.data.forum.toPosts
import com.hanhanawa.walnxdo.model.ChatNotifyLevel
import com.hanhanawa.walnxdo.model.ForumUser
import com.hanhanawa.walnxdo.model.NotificationLevel
import com.hanhanawa.walnxdo.model.TopicDetail
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.reactionGlyphs
import com.hanhanawa.walnxdo.model.reactionId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

internal val LocalForumActions = staticCompositionLocalOf<ForumActions> { error("Missing forum session") }

internal data class ForumReport(
    val types: List<FlagDto>,
    val send: suspend ForumWriteApi.(Int, String?) -> Unit,
    val done: () -> Unit,
)

internal class ForumActions(
    private val scope: CoroutineScope,
    private val client: ForumRepository,
    private val account: ForumUser?,
    private val applyPoll: (Long, TopicPoll) -> Unit,
    private val applyPost: (Long, TopicPost, String?) -> Unit,
) {
    private val submission = Mutex()
    private val quietWrites = androidx.compose.runtime.mutableStateSetOf<String>()
    private var pending: Job? = null
    private val store = LocalForumStore
    val writable = account != null && client.writes != null
    val canCreateTopic = writable && account?.canCreateTopic == true
    val canCreatePoll = writable && account?.canCreatePoll == true
    val canCreateBanner = canCreateTopic && account?.staff == true
    var sending by mutableStateOf(false)
        private set
    @get:StringRes
    var notice by mutableStateOf<Int?>(null)
        private set

    fun cancel() {
        if (!sending) return
        pending?.cancel()
        sending = false
        notice = R.string.forum_write_unknown
    }

    fun dismiss() {
        notice = null
    }

    private fun <T> submit(
        operation: suspend ForumWriteApi.() -> T,
        completed: (() -> Unit)? = null,
        quietKey: String? = null,
        success: (T) -> Unit,
    ) {
        if (sending && quietKey == null) return
        val api = client.writes
        if (account == null || api == null) {
            notice = if (account == null) R.string.forum_sign_in_required else R.string.forum_write_read_only
            return
        }
        if (quietKey != null && !quietWrites.add(quietKey)) return
        if (quietKey == null) sending = true
        val job = scope.launch(start = CoroutineStart.LAZY) {
            val result = try {
                submission.withLock { request { operation(api()) } }
            } finally {
                if (quietKey == null) {
                    if (pending === coroutineContext[Job]) sending = false
                } else {
                    quietWrites.remove(quietKey)
                }
                completed?.invoke()
            }
            when (result) {
                is ForumResult.Success -> success(result.value)
                is ForumResult.Failure -> notice = when (result.reason) {
                    ForumFailure.Forbidden -> R.string.forum_write_forbidden
                    ForumFailure.Network, ForumFailure.UnexpectedContent -> R.string.forum_write_unknown
                    else -> result.reason.message
                }
            }
        }
        if (quietKey == null) pending = job
        job.start()
    }

    fun saveDraft(draft: LocalDraft, done: () -> Unit) {
        val original = draft.remote
        val category = draft.categoryId
        val reply = draft.target as? DraftTarget.Reply
        val key = draft.cloudKey
        submit({
            // A new reply must not replace a draft started on another device.
            val sequence = original?.sequence ?: when {
                reply == null -> 0
                else -> {
                    val snapshot = client.draft(key)
                    if (snapshot.draft != null && snapshot.draft != JsonNull) {
                        throw ForumHttpException(ForumFailure.DraftConflict, 409, null)
                    }
                    snapshot.sequence
                }
            }
            val body = prepareBody(draft.body, draft.pickedFiles)
            val data = buildJsonObject {
                original?.payload?.forEach { (name, value) ->
                    if (reply == null || name != "replyToPostNumber") put(name, value)
                }
                put("reply", body)
                if (draft.target == DraftTarget.Topic) {
                    put("action", "createTopic")
                    put("title", draft.title)
                    draft.archetypeId?.let { put("archetypeId", it) }
                    draft.postVoting?.let { put("createAsPostVoting", it) }
                    category?.let { put("categoryId", it) }
                    if (draft.tags != original?.tags) putJsonArray("tags") { draft.tags.forEach { add(it) } }
                }
                if (reply != null) {
                    put("action", "reply")
                    put("reply_to_post_number", draft.floor)
                }
            }
            val saved = saveDraft(key, sequence, data.toString())
            ForumDraft(
                key, draft.title, body, saved.sequence, reply?.topicId ?: original?.topicId,
                category, draft.tags, draft.floor, original?.action, data,
                archetypeId = draft.archetypeId, postVoting = draft.postVoting,
            )
        }) { synced ->
            store.serverDrafts.removeAll { it.key == key }
            store.serverDrafts.add(0, synced)
            done()
        }
    }

    fun deleteDraft(draft: ForumDraft, done: () -> Unit) {
        submit({
            deleteDraft(draft.key, draft.sequence)
            // Discourse also returns success when it ignores an outdated sequence.
            val current = client.draft(draft.key)
            if (current.draft != null && current.draft != JsonNull) throw ForumHttpException(ForumFailure.DraftConflict, 409, null)
        }) {
            store.serverDrafts.removeAll { it.key == draft.key }
            done()
        }
    }

    fun withdraw(id: Long, done: () -> Unit) {
        submit({ withdraw(id) }) {
            store.serverPending.removeAll { it.key == id.toString() }
            store.withdrawnPendingPosts[id] = true
            done()
        }
    }

    fun createTopic(draft: LocalDraft, categoryId: Long, done: (Long?) -> Unit) {
        val key = draft.cloudKey
        submit({
            publish(
                body = prepareBody(draft.body, draft.pickedFiles),
                draftKey = key,
                title = draft.title,
                category = categoryId,
                tags = draft.tags,
                archetype = draft.archetypeId,
                voting = draft.postVoting,
            ).publishedTopicId()
        }) { id ->
            store.serverDrafts.removeAll { it.key == key }
            if (id == null) notice = R.string.forum_enqueued
            done(id)
        }
    }

    fun reply(topic: Long, text: String, floor: Int?, files: List<PickedAttachment>, draftKey: String? = null, done: () -> Unit) {
        val detail = store.topicDetails[topic]
        if (detail == null || detail.repliesLocked || !detail.canReply) {
            notice = R.string.forum_write_forbidden
            return
        }
        submit({
            publish(body = prepareBody(text, files), topic = topic, floor = floor, draftKey = draftKey).publishedReply(topic)
        }) { post ->
            if (draftKey != null) store.serverDrafts.removeAll { it.key == draftKey }
            if (post == null) notice = R.string.forum_enqueued
            if (post != null) applyPost(topic, post, null)
            done()
        }
    }

    suspend fun rawPost(id: Long) = client.rawPost(id)

    fun edit(topic: Long, post: TopicPost, title: String?, raw: String?, files: List<PickedAttachment>, done: () -> Unit) {
        val detail = store.topicDetails[topic]
        if (detail == null || detail.posts.none { it.id == post.id && it.canEdit } || title != null && !detail.canEdit) {
            notice = R.string.forum_write_forbidden
            return
        }
        submit({
            if (title != null) editTitle(topic, title)
            if (raw == null) return@submit post
            val updated = editPost(post.id, prepareBody(raw, files)).requiredBody().post
            if (updated.id != post.id) throw SerializationException("Wrong edited post")
            listOf(updated).toPosts(topic).getValue(post.id)
        }) { updated ->
            applyPost(topic, updated, title)
            done()
        }
    }

    var report by mutableStateOf<ForumReport?>(null)
        private set

    fun topicFlags(topic: TopicDetail, first: TopicPost?): List<FlagDto> {
        val allowed = topic.flagTypes ?: first?.flagTypes.orEmpty()
        return store.flags.filter { "Topic" in it.targets && it.id in allowed }
    }

    fun flagTopic(topic: TopicDetail, first: TopicPost?, done: () -> Unit) {
        report = ForumReport(topicFlags(topic, first), { reason, text -> flagPost(topic.id, true, reason, text) }, done)
    }

    fun postFlags(post: TopicPost) = store.flags.filter { "Post" in it.targets && it.id in post.flagTypes }

    fun flagPost(post: TopicPost, done: () -> Unit) {
        report = ForumReport(postFlags(post), { reason, text -> flagPost(post.id, false, reason, text) }, done)
    }

    val boostFlags get() = store.flags.filter { "DiscourseBoosts::Boost" in it.targets }

    fun flagBoost(id: Long, done: () -> Unit) {
        report = ForumReport(boostFlags, { reason, text -> flagBoost(id, reason, text) }, done)
    }

    fun chatFlags(message: ChatMessage) = store.flags.filter {
        "Chat::Message" in it.targets && message.availableFlags?.contains(it.key) != false
    }

    fun flagMessage(channel: Long, message: ChatMessage) {
        report = ForumReport(chatFlags(message), { reason, text -> flagMessage(channel, message.id, reason, text) }) {
            notice = R.string.topic_post_reported_feedback
        }
    }

    fun cancelReport() {
        report = null
    }

    fun submitReport(reason: Int, text: String) {
        val target = report ?: return
        submit({ target.send(this, reason, text.trim().ifEmpty { null }) }) {
            report = null
            target.done()
        }
    }

    fun block(name: String, blocked: Boolean, done: () -> Unit) {
        if (!writable || !blocked && AppPreferences.ignoredUsers.none { it.equals(name, true) }) {
            AppPreferences.setUserBlocked(name, blocked)
            return done()
        }
        setForumIgnored(name, blocked) {
            if (!blocked) AppPreferences.setUserBlocked(name, false)
            done()
        }
    }

    fun setForumIgnored(name: String, ignored: Boolean, done: () -> Unit = {}) {
        val expires = if (ignored) (Clock.System.now() + 365.days).toString() else null
        submit({ ignore(name, if (ignored) "ignore" else "normal", expires) }) {
            AppPreferences.ignoredUsers.removeAll { it.equals(name, true) }
            if (ignored) AppPreferences.ignoredUsers.add(name)
            done()
        }
    }

    fun delete(topic: Long, post: Long?, done: () -> Unit) {
        submit({ if (post == null) deleteTopic(topic) else deletePost(post) }) { done() }
    }

    fun subscribe(topic: Long, selected: NotificationLevel, done: () -> Unit) {
        submit({ subscribe(topic, selected.code) }) {
            store.subscribedTopics[topic] = selected
            done()
        }
    }

    fun unread(topic: Long, done: () -> Unit) {
        submit({ markUnread(topic) }) {
            store.unreadTopics[topic] = true
            if (topic !in store.forumUnread) store.forumUnread.add(0, topic)
            done()
        }
    }

    fun readLater(topic: Long, note: String?) {
        fun update() {
            if (note != null) {
                store.readLaterTopics[topic] = note
                store.unreadTopics[topic] = true
                return
            }
            store.readLaterTopics.remove(topic)
            store.unreadTopics.remove(topic)
            store.forumUnread.remove(topic)
        }
        if (!writable) return update()
        if (note != null) return unread(topic, ::update)
        submit({ bulkTopics(listOf(topic), "dismiss_posts") }) { result ->
            if (topic in result.ids) update() else notice = R.string.forum_write_rejected
        }
    }

    fun recordReading(topic: Long, times: Map<Int, Long>, done: (() -> Unit)? = null) {
        val fields = times.mapKeys { "timings[${it.key}]" } + ("topic_time" to times.values.sum())
        if (done != null) {
            if (!writable) return done()
            return submit({ timings(topic, fields) }) { done() }
        }
        val api = client.writes ?: return
        scope.launch {
            val result = request { api().timings(topic, fields) }
            if (result is ForumResult.Success && topic !in store.unreadTopics) {
                val last = store.topicDetails[topic]?.highestPostNumber ?: return@launch
                // The reader reuses times as soon as it submits this batch.
                if ("timings[$last]" in fields) store.forumUnread.remove(topic)
            }
        }
    }

    fun revisions(post: Long): ForumRequest {
        var previous: Int? = null
        return ForumRequest(scope) { append ->
            when (val result = client.revisions(post, previous.takeIf { append })) {
                is ForumResult.Failure -> ForumLoad(failure = result.reason, appending = append)
                is ForumResult.Success -> {
                    result.value.data.forEach { store.rememberAvatar(it.author, it.avatarTemplate) }
                    val existing = store.revisions[post].takeIf { append }.orEmpty()
                    store.revisions[post] = (existing + result.value.data).associateBy { it.id }.values.toList()
                    previous = result.value.next
                    ForumLoad(hasMore = previous != null)
                }
            }
        }
    }

    fun reaction(post: Long, emoji: String, done: () -> Unit = {}) {
        submit({ react(post, reactionId(emoji)).requiredBody() }, quietKey = "reaction:$post") { update ->
            val current = update.current?.id
            store.setReaction(post, current?.let { reactionGlyphs[it] ?: it })
            done()
        }
    }

    fun vote(post: Long, value: Int) {
        submit({
            if (value == 0) unvote(post) else vote(post, if (value > 0) "up" else "down")
        }, quietKey = "vote:$post") { store.setAnswerVote(post, value) }
    }

    fun voting(poll: TopicPoll) = "poll:${poll.key}" in quietWrites

    fun votePoll(current: TopicPoll, selected: List<String>) {
        submit({
            val response = when {
                selected.isEmpty() -> retractPoll(current.postId, current.name)
                current.ranked -> {
                    val ranks = buildMap {
                        current.options.forEachIndexed { index, option ->
                            put("options[$index][digest]", option.id)
                            put("options[$index][rank]", (selected.indexOf(option.id) + 1).toString())
                        }
                    }
                    poll(current.postId, current.name, emptyList(), ranks)
                }
                else -> poll(current.postId, current.name, selected)
            }.requiredBody()
            if (response.poll.name != current.name) throw SerializationException("Wrong poll")
            val updated = response.poll.toPoll(current.topicId, current.postId, response.vote.orEmpty())
            if (response.vote == null) updated.copy(selected = selected) else updated
        }, quietKey = "poll:${current.key}") { updated -> applyPoll(current.topicId, updated) }
    }

    fun boost(post: Long, body: String, done: () -> Unit) {
        submit({ boost(post, body).requiredBody() }) { created ->
            store.addBoost(post, created.id, body)
            done()
        }
    }

    fun recallBoost(post: Long, id: Long, text: String, name: String, done: () -> Unit) {
        submit({ deleteBoost(id) }) {
            store.recallBoostUser(post, text, name)
            done()
        }
    }

    fun follow(name: String, enabled: Boolean) {
        submit({ if (enabled) follow(name) else unfollow(name) }) {
            store.setFollowing(name, enabled)
        }
    }

    fun topicBookmark(topic: Long, note: String? = null, done: () -> Unit = {}) {
        val remove = note == null && topic in store.bookmarkedTopics
        val id = store.topicBookmarkIds[topic]
        fun update(serverId: Long?) {
            if (remove) store.removeTopicBookmark(topic) else store.saveTopicBookmark(topic, note.orEmpty(), serverId)
            done()
        }
        if (topic in store.bookmarkedTopics && id == null) {
            notice = R.string.forum_bookmark_missing
            return
        }
        submit({
            if (id == null) return@submit bookmark(topic, "Topic", note.orEmpty()).requiredBody().id
            if (remove) deleteBookmark(id) else editBookmark(id, mapOf("name" to note.orEmpty()))
            id
        }, success = ::update)
    }

    fun saveFloor(topic: Long, post: TopicPost, title: String, note: String, done: () -> Unit) {
        val existing = store.postBookmark(topic, post.id)
        if (existing != null && existing.serverId == null) {
            notice = R.string.forum_bookmark_missing
            return
        }
        submit({
            val id = existing?.serverId ?: return@submit bookmark(post.id, "Post", note).requiredBody().id
            editBookmark(id, mapOf("name" to note))
            id
        }) { id ->
            store.setPostBookmark(topic, post.id, post.floor, post.author, title, note, id)
            done()
        }
    }

    fun removeFloor(topic: Long, post: Long, done: () -> Unit = {}) {
        fun remove() {
            store.removePostBookmark(topic, post)
            done()
        }
        val id = store.postBookmark(topic, post)?.serverId
        if (id == null) {
            notice = R.string.forum_bookmark_missing
            return
        }
        submit({ deleteBookmark(id) }) { remove() }
    }

    fun markRead(id: Long?) {
        if (!writable && id != null) return
        submit({ markRead(id?.let { mapOf("id" to it) }.orEmpty()) }, quietKey = id?.let { "notification:$it" }) {
            store.markNotificationsRead(id)
        }
    }

    suspend fun preferences() = client.preferences(requireNotNull(account))

    fun profile(changes: Map<String, String>, avatar: PickedAttachment?, done: () -> Unit) {
        val name = account?.username ?: return
        submit({
            if (changes.isNotEmpty()) updateUser(name, changes)
            if (avatar != null) {
                val file = avatar.upload(this, "avatar")
                pickAvatar(name, file.id)
            }
        }) { done() }
    }

    fun privateMessage(names: List<String>, title: String, body: String, done: (Long?) -> Unit) {
        submit({
            publish(body, title, archetype = "private_message", recipients = names.joinToString(",")).publishedTopicId()
        }) { topic ->
            if (topic == null) notice = R.string.forum_enqueued
            done(topic)
        }
    }

    fun direct(names: List<String>, done: (Long) -> Unit) {
        val user = account ?: return
        val accountId = user.id ?: return
        submit({ openChat(names, accountId) }) { channel ->
            if (store.conversations.none { it.id == channel.id }) store.conversations.add(channel)
            store.conversationMembers[channel.id] = names + user.username
            done(channel.id)
        }
    }

    fun moveLetter(topic: TopicSummary, archive: Boolean) {
        submit({ if (archive) archiveLetter(topic.id) else restoreLetter(topic.id) }) {
            val source = if (archive) TopicList.Inbox else TopicList.Archive
            val destination = if (archive) TopicList.Archive else TopicList.Inbox
            store.mailboxes[source] = store.mailboxes[source].orEmpty().filterNot { it.id == topic.id }
            store.mailboxes[destination] = (listOf(topic) + store.mailboxes[destination].orEmpty()).distinctBy { it.id }
        }
    }

    fun startThread(channel: Long, message: Long, done: (Long) -> Unit) {
        submit({ createThread(channel, mapOf("original_message_id" to message)).requiredBody().id }, success = done)
    }

    fun send(
        id: Long, text: String, quote: Long?, edit: Long?, file: PickedAttachment?,
        thread: Long? = null, done: (Long) -> Unit,
    ) {
        submit({ sendChat(id, text, quote, edit, file, thread) }, success = done)
    }

    fun pinMessages(channel: Long, ids: List<Long>, refresh: () -> Unit, done: () -> Unit) {
        submit({
            ids.forEach { pinMessage(channel, it) }
        }, refresh) { done() }
    }

    fun deleteMessages(channel: Long, ids: List<Long>, done: () -> Unit) {
        submit({ deleteMessages(channel, mapOf("message_ids" to ids)) }) { done() }
    }

    fun chatReaction(id: Long, message: Long, emoji: String, remove: Boolean, done: () -> Unit) {
        val action = if (remove) "remove" else "add"
        val reaction = reactionId(emoji)
        submit({
            reactMessage(id, message, mapOf("emoji" to reaction, "react_action" to action))
        }, quietKey = "chat:$id:$message:$reaction") { done() }
    }

    fun pin(id: Long, message: Long, pinned: Boolean, done: () -> Unit) {
        submit({ if (pinned) pinMessage(id, message) else unpinMessage(id, message) }) { done() }
    }

    fun recall(id: Long, message: Long, done: () -> Unit) {
        submit({ deleteMessage(id, message) }) { done() }
    }

    fun joinChannel(id: Long, done: () -> Unit) {
        submit({ join(id) }) { done() }
    }

    fun leaveChannel(id: Long, done: () -> Unit) {
        submit({ leave(id) }) { done() }
    }

    fun renameChannel(id: Long, title: String, done: () -> Unit) {
        submit({ rename(id, mapOf("name" to title)) }) { done() }
    }

    fun addMember(id: Long, name: String, done: () -> Unit) {
        submit({ addMembers(id, mapOf("usernames" to listOf(name))) }) { done() }
    }

    fun removeMember(id: Long, name: String, done: () -> Unit) {
        val user = store.users.firstOrNull { it.username == name }?.id
        if (user == null || user <= 0) {
            notice = R.string.forum_not_found
            return
        }
        submit({ removeMember(id, user) }) { done() }
    }

    fun channelNotifications(id: Long, level: String, done: () -> Unit) {
        val settings = buildJsonObject {
            putJsonObject("notifications_settings") {
                put("muted", level == ChatNotifyLevel.Muted)
                when (level) {
                    ChatNotifyLevel.All -> put("notification_level", "always")
                    ChatNotifyLevel.Mentions -> put("notification_level", "mention")
                }
            }
        }
        submit({ channelSettings(id, settings) }) { done() }
    }

    fun readChannel(id: Long, message: Long, thread: Long? = null, done: () -> Unit) {
        if (!writable) return
        submit({
            if (thread != null) return@submit readThread(id, thread)
            readChannel(id, message)
        }, quietKey = "read:$id:$thread:$message") { done() }
    }
}
