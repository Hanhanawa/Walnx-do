package com.hanhanawa.walnxdo.ui.state

import com.hanhanawa.walnxdo.model.TopicPoll
import com.hanhanawa.walnxdo.model.TopicPost
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.browser.clearBrowserSession
import com.hanhanawa.walnxdo.data.forum.FeedFilter
import com.hanhanawa.walnxdo.data.forum.ForumFailure
import com.hanhanawa.walnxdo.data.forum.ForumRepository
import com.hanhanawa.walnxdo.data.forum.ForumResult
import com.hanhanawa.walnxdo.data.forum.TopicPage
import com.hanhanawa.walnxdo.data.login.BrowserGrant
import com.hanhanawa.walnxdo.data.login.ForumSessionStore
import com.hanhanawa.walnxdo.data.login.PasswordLogin
import com.hanhanawa.walnxdo.data.login.passwordSession
import com.hanhanawa.walnxdo.model.ForumUser
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal enum class LoadTrigger { Automatic, Refresh, Retry }

internal data class ForumLoad(
    val loading: Boolean = false,
    val failure: ForumFailure? = null,
    val hasMore: Boolean = false,
    val appending: Boolean = false,
    val trigger: LoadTrigger = LoadTrigger.Automatic,
) {
    val refreshing get() = loading && !appending && trigger == LoadTrigger.Refresh
    val retrying get() = loading && !appending && trigger == LoadTrigger.Retry
    val canOpenVerification get() = !appending || trigger == LoadTrigger.Retry
    val appendFailure get() = failure.takeIf { appending }
    var verificationOpened = false

    fun pageLoading(hasContent: Boolean) =
        retrying || (loading && !appending && trigger == LoadTrigger.Automatic && !hasContent)

    // A stale callback must not advance a new cursor.
    fun nextPage(advance: (ForumLoad) -> Unit): (() -> Unit)? =
        if (hasMore && !loading && failure == null) ({ advance(this) }) else null
}

@get:StringRes
internal val ForumFailure.message: Int
    get() = when (this) {
        ForumFailure.VerificationRequired -> R.string.forum_verification
        ForumFailure.SignInRequired -> R.string.forum_sign_in_required
        ForumFailure.LoginRejected -> R.string.login_request_rejected
        ForumFailure.InvalidCredentials -> R.string.login_invalid_credentials
        ForumFailure.IncorrectPassword -> R.string.login_incorrect_password
        ForumFailure.PasswordExpired -> R.string.login_password_expired
        ForumFailure.AccountNotActivated -> R.string.login_not_activated
        ForumFailure.AccountNotApproved -> R.string.login_not_approved
        ForumFailure.AccountSuspended -> R.string.login_suspended
        ForumFailure.DraftConflict -> R.string.draft_conflict
        ForumFailure.WriteRejected -> R.string.forum_write_rejected
        ForumFailure.AuthorizationExpired -> R.string.login_authorization_expired
        ForumFailure.Forbidden -> R.string.forum_forbidden
        ForumFailure.NotFound -> R.string.forum_not_found
        ForumFailure.RateLimited -> R.string.forum_rate_limited
        ForumFailure.UnexpectedContent -> R.string.forum_invalid_response
        ForumFailure.HttpError -> R.string.forum_unavailable
        ForumFailure.Network -> R.string.forum_network_error
    }

internal class ForumViewModel(
    private val sessions: ForumSessionStore,
    private val repository: (String?) -> ForumRepository = ::ForumRepository,
) : ViewModel() {
    private var client = repository(null)
    private var started = false
    private var session = sessionScope()
    private var attempt = 0L
    var restorePending by mutableStateOf(true)
        private set
    private var restoring: Job? = null
    var initializing by mutableStateOf(true)
        private set
    private var siteLoaded: TimeMark? = null
    private var feedJob: Job? = null
    private var feedFilter = FeedFilter(categoryId = AppPreferences.defaultCategory.toLongOrNull())
    private var nextPage: Int? = null
    private val pages = mutableStateMapOf<Long, TopicPage>()
    private val topicLoads = mutableStateMapOf<Long, ForumLoad>()

    var actions by mutableStateOf(ForumActions(session, client, null, ::applyPoll, ::applyPost))
        private set
    var sections by mutableStateOf(ForumSections(session, client, null))
        private set

    private fun sessionScope() = CoroutineScope(
        viewModelScope.coroutineContext + SupervisorJob(viewModelScope.coroutineContext[Job]),
    )

    var feed by mutableStateOf(ForumLoad(loading = true))
        private set
    var site by mutableStateOf(ForumLoad())
        private set

    fun start() {
        if (started) return
        started = true
        reload()
    }

    private fun restore(trigger: LoadTrigger) {
        if (restoring?.isActive == true) return
        feed = ForumLoad(loading = true, trigger = trigger)
        restoring = session.launch {
            val saved = sessions.restore(repository)
            if (saved != null) {
                val result = saved.client.currentUser()
                if (result is ForumResult.Success && result.value.id == saved.accountId) {
                    changeSession(saved.client, result.value, trigger)
                    sessions.bind(session, saved.accountId, client, null)
                    return@launch
                }
                if (result is ForumResult.Failure && result.reason != ForumFailure.SignInRequired) {
                    feed = ForumLoad(failure = result.reason)
                    initializing = false
                    return@launch
                }
                sessions.clear()
            }
            restorePending = false
            initializing = false
            reload(trigger)
        }
    }

    suspend fun signIn(key: String): ForumFailure? {
        if (key.isEmpty() || key.any { it !in '!'..'~' }) return ForumFailure.SignInRequired
        return signIn(key) { ForumResult.Success(repository(key)) }?.reason
    }

    suspend fun signInWithPassword(attempt: PasswordLogin) = signIn { passwordSession(attempt) }

    suspend fun authorize(grant: BrowserGrant) = signIn { grant.openSession() }?.reason

    private suspend fun signIn(
        apiKey: String? = null,
        open: suspend () -> ForumResult<ForumRepository>,
    ): ForumResult.Failure? {
        val ticket = ++attempt
        val candidate = when (val result = open()) {
            is ForumResult.Failure -> return result
            is ForumResult.Success -> result.value
        }
        if (ticket != attempt) return ForumResult.Failure(ForumFailure.AuthorizationExpired)
        val user = when (val result = candidate.currentUser()) {
            is ForumResult.Failure -> return result
            is ForumResult.Success -> result.value
        }
        if (ticket != attempt) return ForumResult.Failure(ForumFailure.AuthorizationExpired)
        val previousUser = LocalForumStore.currentUser
        if (previousUser != null && previousUser.id != user.id) clearBrowserSession()
        changeSession(candidate, user)
        sessions.bind(session, requireNotNull(user.id), client, apiKey)?.join()
        return if (ticket == attempt) null else ForumResult.Failure(ForumFailure.AuthorizationExpired)
    }

    fun logOut() {
        attempt++
        clearBrowserSession()
        changeSession(repository(null), null)
        sessions.clear()
    }

    private fun changeSession(next: ForumRepository, account: ForumUser?, trigger: LoadTrigger = LoadTrigger.Automatic) {
        restorePending = false
        initializing = false
        session.cancel()
        session = sessionScope()
        client = next
        pages.clear()
        topicLoads.clear()
        nextPage = null
        siteLoaded = null
        feed = ForumLoad()
        site = ForumLoad()
        LocalForumStore.changeSession(account, owner = this)
        feedFilter = FeedFilter(categoryId = AppPreferences.defaultCategory.toLongOrNull())
        actions = ForumActions(session, client, account, ::applyPoll, ::applyPost)
        sections = ForumSections(session, client, account)
        if (started) reload(trigger)
    }

    fun refresh() {
        if (!feed.refreshing && !feed.retrying) reload(LoadTrigger.Refresh)
    }

    fun retryFeed() {
        if (feed.failure != null && !feed.appending) reload(LoadTrigger.Retry)
    }

    fun retryAfterVerification(topicId: Long? = null, postId: Long? = null, floor: Int? = null) {
        if (topicId == null) {
            feed.verificationOpened = false
            reload(LoadTrigger.Retry)
            return
        }
        val load = topicLoads[topicId]
        load?.verificationOpened = false
        if (load?.appending == true) {
            loadMorePosts(topicId, load)
            return
        }
        openTopic(topicId, postId, floor, LoadTrigger.Retry)
    }

    fun reload(trigger: LoadTrigger = LoadTrigger.Automatic) {
        if (restorePending) return restore(trigger)
        val loaded = siteLoaded
        val failure = site.failure
        val retrySite = trigger != LoadTrigger.Automatic && failure != null
        if (retrySite || failure == null && (loaded == null || loaded.elapsedNow() >= 15.minutes)) loadSite()
        feedJob?.cancel()
        loadFeed(null, trigger)
    }

    fun loadSite(trigger: LoadTrigger = LoadTrigger.Automatic) {
        if (site.loading || restorePending) return
        site = ForumLoad(loading = true, trigger = trigger)
        session.launch {
            when (val result = client.site()) {
                is ForumResult.Success -> {
                    siteLoaded = TimeSource.Monotonic.markNow()
                    LocalForumStore.updateSite(result.value)
                    site = ForumLoad()
                }
                is ForumResult.Failure -> site = ForumLoad(failure = result.reason)
            }
        }
    }

    fun filterFeed(categoryId: Long?, sort: String, tag: String) {
        val filter = FeedFilter(
            categoryId = categoryId,
            tag = tag,
            unread = sort == PrefValues.SortUnread && LocalForumStore.currentUser != null,
            repliesOnly = sort == PrefValues.SortNewReplies,
        )
        if (feedFilter == filter || restorePending) return
        feedJob?.cancel()
        feedFilter = filter
        nextPage = null
        LocalForumStore.updateFeed(emptyList(), append = false)
        loadFeed(null, LoadTrigger.Automatic)
    }

    fun loadNextPage(expected: ForumLoad = feed) {
        if (feed !== expected || feed.loading) return
        loadFeed(nextPage ?: return, if (feed.appendFailure != null) LoadTrigger.Retry else LoadTrigger.Automatic)
    }

    fun dismissFeedFailure() {
        feed = feed.copy(failure = null)
    }

    private fun loadFeed(page: Int?, trigger: LoadTrigger) {
        feed = ForumLoad(loading = true, hasMore = nextPage != null, appending = page != null, trigger = trigger)
        feedJob = session.launch {
            when (val result = client.homeFeed(page, feedFilter)) {
                is ForumResult.Success -> {
                    val loaded = result.value
                    LocalForumStore.updateFeed(loaded.topics, append = page != null)
                    LocalForumStore.addUsers(loaded.users)
                    nextPage = loaded.nextPage
                    feed = ForumLoad(hasMore = nextPage != null)
                }
                is ForumResult.Failure -> feed = feed.copy(loading = false, failure = result.reason)
            }
        }
    }

    fun topicLoad(id: Long, postId: Long? = null): ForumLoad {
        val load = topicLoads[id] ?: return ForumLoad()
        if (postId == null || !load.hasMore) return load
        if (pages[id]?.pending?.contains(postId) == true) return ForumLoad(loading = true)
        return load
    }

    fun openTopic(id: Long, postId: Long?, floor: Int? = null, trigger: LoadTrigger = LoadTrigger.Automatic) {
        if (id in LocalForumStore.deletedTopics || topicLoad(id).loading) return
        val cached = pages[id]
        if (cached != null && postId !in cached.pending && (floor == null || cached.detail.posts.any { it.floor == floor })) {
            val load = topicLoad(id)
            if (load.failure != null && !load.hasMore) {
                topicLoads[id] = ForumLoad(hasMore = cached.pending.isNotEmpty())
            }
            return
        }
        topicLoads[id] = ForumLoad(loading = true, trigger = trigger)
        session.launch {
            val page = cached ?: when (val result = client.topic(id)) {
                is ForumResult.Failure -> {
                    topicLoads[id] = ForumLoad(failure = result.reason)
                    return@launch
                }
                is ForumResult.Success -> result.value
            }
            if (floor != null && page.detail.posts.none { it.floor == floor }) {
                when (val result = client.atFloor(page, floor)) {
                    is ForumResult.Success -> showTopic(result.value, page)
                    is ForumResult.Failure -> topicLoads[id] = ForumLoad(failure = result.reason)
                }
                return@launch
            }
            if (postId != null && postId in page.pending) {
                if (cached == null) showTopic(page)
                topicLoads[id] = ForumLoad(loading = true, trigger = trigger)
                loadBatch(page, postId)
                return@launch
            }
            showTopic(page)
        }
    }

    fun topicStream(id: Long): List<Long> = pages[id]?.stream.orEmpty()

    fun pendingPostIds(id: Long): List<Long> = pages[id]?.pending.orEmpty()

    // Timeline retries must not replace the reading page.
    suspend fun loadTimelinePost(id: Long, postId: Long): ForumFailure? {
        val owner = session
        snapshotFlow { topicLoad(id).loading }.first { !it }
        val page = pages[id] ?: return ForumFailure.NotFound
        if (owner !== session || id in LocalForumStore.deletedTopics) return ForumFailure.NotFound
        if (postId !in page.pending) return null
        val request = owner.async { client.posts(page, postId) }
        val result = try {
            request.await()
        } finally {
            request.cancel()
        }
        if (owner !== session || id in LocalForumStore.deletedTopics) return ForumFailure.NotFound
        when (result) {
            is ForumResult.Failure -> return result.reason
            is ForumResult.Success -> showTopic(result.value, page, updateLoad = false)
        }
        return null
    }

    fun loadMorePosts(id: Long, expected: ForumLoad = topicLoad(id)) {
        val page = pages[id] ?: return
        if (topicLoad(id) !== expected || expected.loading || page.pending.isEmpty()) return
        topicLoads[id] = ForumLoad(
            loading = true, hasMore = true, appending = true,
            trigger = if (expected.appendFailure != null) LoadTrigger.Retry else LoadTrigger.Automatic,
        )
        session.launch { loadBatch(page, null) }
    }

    private suspend fun loadBatch(page: TopicPage, target: Long?) {
        when (val result = client.posts(page, target)) {
            is ForumResult.Success -> showTopic(result.value, page)
            is ForumResult.Failure -> topicLoads[page.detail.id] = topicLoad(page.detail.id).copy(
                loading = false,
                failure = result.reason,
            )
        }
    }

    private fun applyPoll(id: Long, poll: TopicPoll) {
        val page = pages[id] ?: return
        val posts = page.detail.posts.map { post ->
            if (post.id != poll.postId) return@map post
            post.copy(polls = post.polls.map { if (it.name == poll.name) poll else it })
        }
        storeTopic(page.copy(detail = page.detail.copy(posts = posts)))
    }

    private fun applyPost(id: Long, post: TopicPost, title: String?) {
        val page = pages[id] ?: return
        storeTopic(page.withPost(post, title))
    }

    private fun TopicPage.withPost(post: TopicPost, title: String? = null): TopicPage {
        val parent = post.replyToFloor?.let { floor -> detail.posts.firstOrNull { it.floor == floor } }
        val saved = post.copy(parentId = parent?.id, replyTo = parent?.author)
        val index = detail.posts.indexOfFirst { it.id == post.id }
        val added = index < 0 && post.id !in stream
        val posts = when {
            index >= 0 -> detail.posts.toMutableList().apply { set(index, saved) }
            added -> detail.posts + saved
            else -> {
                val cached = detail.posts.associateBy { it.id }
                stream.mapNotNull { if (it == post.id) saved else cached[it] }
            }
        }
        return copy(
            detail = detail.copy(
                title = title ?: detail.title,
                posts = posts,
                replyCount = detail.replyCount + if (added) 1 else 0,
                highestPostNumber = maxOf(detail.highestPostNumber, post.floor),
            ),
            stream = if (added) stream + post.id else stream,
            pending = if (added || index >= 0) pending else pending - post.id,
        )
    }

    private fun storeTopic(page: TopicPage) {
        pages[page.detail.id] = page
        LocalForumStore.updateTopic(page.detail, sections::loadBoostUser)
    }

    private fun showTopic(page: TopicPage, base: TopicPage? = null, updateLoad: Boolean = true) {
        val id = page.detail.id
        val current = pages[id]
        if (current == null || current.users !== page.users) LocalForumStore.addUsers(page.users)
        // Preserve writes confirmed during this fetch.
        val merged = when {
            base == null || current == null || current === base -> page
            else -> {
                val before = base.detail.posts.associateBy { it.id }
                val writes = current.detail.posts.filter { before[it.id] !== it }
                val detail = page.detail.copy(title = current.detail.title)
                writes.fold(page.copy(detail = detail)) { result, post -> result.withPost(post) }
            }
        }
        storeTopic(merged)
        if (updateLoad) {
            topicLoads[id] = ForumLoad(hasMore = merged.pending.isNotEmpty())
        } else {
            val existing = topicLoads[id]
            if (existing != null && !existing.loading) {
                topicLoads[id] = existing.copy(hasMore = merged.pending.isNotEmpty())
            }
        }
    }

    override fun onCleared() {
        attempt++
        session.cancel()
        LocalForumStore.releaseSession(this)
    }
}
