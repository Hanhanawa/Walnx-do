package com.hanhanawa.walnxdo.ui.screen.topic

import android.app.Activity
import android.app.RemoteInput
import android.content.ActivityNotFoundException
import android.view.inputmethod.EditorInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.wear.input.RemoteInputIntentHelper
import androidx.wear.input.wearableExtender
import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import androidx.compose.material.icons.rounded.PersonAdd
import com.hanhanawa.walnxdo.ui.component.WearHtmlContent
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.runtime.mutableFloatStateOf
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.layout.LocalPinnableContainer
import com.hanhanawa.walnxdo.ui.component.markdown.LocalReadingDocument
import com.hanhanawa.walnxdo.ui.component.markdown.rememberReadingDocument
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.derivedStateOf
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.Article
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.postMetadataStyle
import com.hanhanawa.walnxdo.model.PendingPost
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.ui.state.isVisible
import com.hanhanawa.walnxdo.ui.state.forumLinkHandler
import com.hanhanawa.walnxdo.ui.state.rememberTopicPostView
import com.hanhanawa.walnxdo.model.replyChronology
import com.hanhanawa.walnxdo.ui.component.ActionMenu
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.ComposeCircleAction
import com.hanhanawa.walnxdo.ui.component.ComposeCircleActionStyle
import com.hanhanawa.walnxdo.ui.component.ComposeFloatingActionBar
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.DialogAction
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.PageRetryKey
import com.hanhanawa.walnxdo.ui.component.pageRetry
import com.hanhanawa.walnxdo.ui.component.HeadingAnchor
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.LongPressMenuButton
import com.hanhanawa.walnxdo.ui.component.LongPressMenuPage
import com.hanhanawa.walnxdo.ui.component.OperationList
import com.hanhanawa.walnxdo.ui.component.ParentPostPreviewDialog
import com.hanhanawa.walnxdo.ui.component.PostAuthorRow
import com.hanhanawa.walnxdo.ui.component.PostTime
import com.hanhanawa.walnxdo.ui.component.PostCard
import com.hanhanawa.walnxdo.ui.component.PostContentCard
import com.hanhanawa.walnxdo.ui.component.ReadingReturnChip
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.TopicInfoCard
import com.hanhanawa.walnxdo.ui.component.TopicLongPressDialog
import com.hanhanawa.walnxdo.ui.component.TopicSummaryBar
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.rememberDialogExit
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.choiceRows
import com.hanhanawa.walnxdo.data.TopicLink
import com.hanhanawa.walnxdo.data.sharePlainText
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.ForumLoad
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.ReadingPosition
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import com.hanhanawa.walnxdo.data.copyText

private enum class ReadingBottomAction { Return, Actions }

private const val TopicSortActivity = "activity"
private const val TopicSortLatest = "latest"
private const val TopicSortEarliest = "earliest"
private const val TopicSortVotes = "votes"
private const val BoostTextKey = "boost_text"
private const val BoostTextLimit = 80

@Composable
internal fun TopicScreen(
    topicId: Long,
    load: ForumLoad,
    onRetry: () -> Unit,
    onLoadMore: (ForumLoad) -> Unit,
    filterMode: String = "all",
    initialSearch: String? = null,
    initialPostId: Long? = null,
    initialHeadingIndex: Int? = null,
    resumePosition: ReadingPosition? = null,
    onOpenReader: (Long, Int, Float) -> Unit,
    onBack: (() -> Unit)? = null,
    onOpenTopic: (Long) -> Unit = {},
    onOpenFloor: (Long, Int) -> Unit,
    reactionRequest: (Long) -> ForumRequest,
    onOpenReplyEditor: ((String?, Long?) -> Unit)? = null,
    onOpenReplyWithAction: ((String?, String?, Long?) -> Unit)? = null,
    onOpenReplyWithQuote: ((String, String, Long) -> Unit)? = null,
    onOpenPostActions: (Long) -> Unit = {},
    timelinePostId: Long? = null,
    onTimelinePostConsumed: () -> Unit = {},
    onOpenTimeline: (Long?, String, String) -> Unit = { _, _, _ -> },
    onOpenTools: (Long?, String, String) -> Unit,
    onOpenMermaidViewer: (() -> Unit)? = null,
    onOpenUser: (String) -> Unit = {},
) {
    val context = rememberAppContext()
    val readerId = LocalForumStore.currentUser?.id
    val state = key(readerId) { rememberTransformingLazyColumnState() }
    if (LocalForumStore.deletedTopics.containsKey(topicId)) {
        ScreenList(pageTitle = context.getString(R.string.topic_detail_title), onBack = onBack) { spec ->
            item { EmptyState(spec, Icons.Rounded.Delete, context.getString(R.string.topic_deleted_local)) }
        }
        return
    }
    val actions = LocalForumActions.current
    val view = rememberTopicPostView(topicId)
    if (!load.hasMore && load.showLoadFailure(onBack, hasContent = view != null, onRetry)) return
    if (view == null) {
        ScreenList(isLoading = true, onBack = onBack) { }
        return
    }
    LaunchedEffect(topicId) { LocalForumStore.recordVisit(topicId) }
    val detail = view.detail
    val visiblePosts = detail.posts
    val mainPost = visiblePosts.firstOrNull { it.floor == 1 }
    val allReplies = view.replies
    val mainDocument = rememberReadingDocument(mainPost)
    var resumeBlock by rememberSaveable(topicId, mainPost?.id) { mutableIntStateOf(-1) }
    var resumeFraction by rememberSaveable(topicId, mainPost?.id) { mutableFloatStateOf(0f) }
    var resumeOffset by rememberSaveable(topicId, mainPost?.id) { mutableIntStateOf(0) }
    var resumeTop by rememberSaveable(topicId, mainPost?.id) { mutableStateOf<Int?>(null) }
    var fromReader by rememberSaveable(topicId) { mutableStateOf(false) }
    var keepMainForReturn by remember(topicId, mainPost?.id) { mutableStateOf(false) }

    var activeFilter by rememberSaveable(topicId, filterMode) { mutableStateOf(filterMode) }
    var activeSearch by rememberSaveable(topicId, initialSearch) { mutableStateOf(initialSearch.orEmpty()) }
    var activeSort by rememberSaveable(topicId) { mutableStateOf(TopicSortActivity) }
    var showFilterDialog by rememberSaveable(topicId) { mutableStateOf(false) }
    val filterHiddenCount = view.hiddenReplyCount
    val filteredReplies = remember(view, activeFilter, activeSearch) {
        view.filteredReplies(activeFilter, activeSearch)
    }
    val displayedReplies by remember(view, filteredReplies, activeSort) {
        derivedStateOf {
            when (activeSort) {
                TopicSortLatest -> filteredReplies.sortedWith(replyChronology.reversed())
                TopicSortEarliest -> filteredReplies.sortedWith(replyChronology)
                TopicSortVotes -> filteredReplies.sortedByDescending { if (view.isVotingAnswer(it)) LocalForumStore.answerScore(it) else null }
                else -> filteredReplies
            }
        }
    }
    val acceptedReplies = remember(allReplies) { allReplies.filter { it.acceptedAnswer } }
    val acceptedCount = acceptedReplies.size
    val saved = LocalForumStore.bookmarkedTopics.containsKey(topicId)
    val pendingPosts by remember(detail.pendingPosts) {
        derivedStateOf { LocalForumStore.visiblePendingPosts(detail.pendingPosts) }
    }
    val hasStatusNotices = detail.repliesLocked || detail.slowModeSeconds != null ||
        detail.closeAt != null || pendingPosts.isNotEmpty()
    val currentUsername = LocalForumStore.currentUsername
    val canReply = !detail.repliesLocked && detail.canReply && actions.writable
    var showQuickReply by rememberSaveable(topicId) { mutableStateOf(false) }
    var showPendingDialog by rememberSaveable(topicId) { mutableStateOf(false) }
    var answerVoteTarget by remember(topicId) { mutableStateOf<TopicPost?>(null) }
    val openReply: (String?, Long?) -> Unit = { replyTo, targetPostId ->
        if (canReply) {
            if (onOpenReplyEditor != null) onOpenReplyEditor(replyTo, targetPostId) else showQuickReply = true
        }
    }
    val openReplyBoost: (String, String, Long) -> Unit = { user, content, postId ->
        if (canReply) {
            when {
                onOpenReplyWithQuote != null -> onOpenReplyWithQuote(user, content, postId)
                onOpenReplyWithAction != null -> onOpenReplyWithAction(user, "quote", postId)
                else -> openReply(user, postId)
            }
        }
    }
    var selectedPostForAction by remember(topicId) { mutableStateOf<TopicPost?>(null) }
    var longPressedHeader by remember(topicId) { mutableStateOf(false) }
    var longPressedRelated by remember(topicId) { mutableStateOf<com.hanhanawa.walnxdo.model.TopicSummary?>(null) }
    var deleteTargetPost by remember(topicId) { mutableStateOf<TopicPost?>(null) }
    var deleteTargetTopic by remember(topicId) { mutableStateOf(false) }
    var longPressFeedback by remember(topicId) { mutableStateOf<String?>(null) }
    val related by remember(topicId, detail.suggestedTopics) {
        derivedStateOf { detail.suggestedTopics.filter { it.id != topicId && it.isVisible() } }
    }
    var bottomAction by remember(topicId) { mutableStateOf<ReadingBottomAction?>(null) }
    var boostTargetId by rememberSaveable(topicId, readerId) { mutableStateOf<Long?>(null) }
    val boostInput = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val postId = boostTargetId ?: return@rememberLauncherForActivityResult
        boostTargetId = null
        if (result.resultCode != Activity.RESULT_OK || !canReply) return@rememberLauncherForActivityResult
        val body = result.data?.let(RemoteInput::getResultsFromIntent)?.getCharSequence(BoostTextKey)?.toString()
        if (body.isNullOrBlank()) return@rememberLauncherForActivityResult
        if (body.length > BoostTextLimit) {
            longPressFeedback = context.getString(R.string.topic_boost_too_long, BoostTextLimit)
            return@rememberLauncherForActivityResult
        }
        actions.boost(postId, body) {
            longPressFeedback = context.getString(R.string.topic_boost_published)
        }
    }
    val onBoostTarget: (Long) -> Unit = { id ->
        val input = RemoteInput.Builder(BoostTextKey)
            .setLabel(context.getString(R.string.topic_boost_placeholder))
            .wearableExtender {
                setEmojisAllowed(true)
                setInputActionType(EditorInfo.IME_ACTION_SEND)
            }
            .build()
        val intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
        RemoteInputIntentHelper.putRemoteInputsExtra(intent, listOf(input))
        RemoteInputIntentHelper.putConfirmLabelExtra(intent, context.getString(R.string.topic_boost_publish_action))
        bottomAction = null
        boostTargetId = id
        try {
            boostInput.launch(intent)
        } catch (_: ActivityNotFoundException) {
            boostTargetId = null
            longPressFeedback = context.getString(R.string.topic_boost_input_unavailable)
        }
    }
    // Retain the floor label through exit.
    var returnLabel by remember(topicId) { mutableStateOf("") }
    val hasActiveFilter = activeFilter != "all" || activeSearch.isNotBlank() || activeSort != TopicSortActivity
    val hasFilterPrompt = filterHiddenCount > 0 && AppPreferences.showFilterPrompt

    // Reading history
    var jumpHistory by rememberSaveable(topicId, stateSaver = ReadingJumpHistorySaver) {
        mutableStateOf(listOf<ReadingJumpEntry>())
    }
    // Page inserts can shift the origin index.
    var timelineOrigin by rememberSaveable(topicId, stateSaver = ReadingJumpHistorySaver) {
        mutableStateOf(emptyList<ReadingJumpEntry>())
    }
    var headingAnchor by remember(topicId) { mutableStateOf<HeadingAnchor?>(null) }
    var pendingJumpPostId by remember(topicId) { mutableStateOf<Long?>(null) }
    var highlightedPostId by remember(topicId) { mutableStateOf<Long?>(null) }
    var handledInitialPostId by rememberSaveable(topicId) { mutableLongStateOf(-1L) }
    var parentPreviewPost by remember(topicId) { mutableStateOf<TopicPost?>(null) }
    var pendingReturn by remember(topicId) { mutableStateOf<ReadingJumpEntry?>(null) }
    val jumpInsets = readingJumpInsets()
    val repliesHeader = remember { ReadingSectionHeader() }
    val hasSolutionCard = acceptedReplies.isNotEmpty()

    val readingItems = remember(
        topicId, LocalConfiguration.current, mainPost?.id, hasStatusNotices, hasSolutionCard,
        hasFilterPrompt, displayedReplies, related, load.hasMore, load.appendFailure,
    ) {
        val headers = buildMap {
            put("page-header", context.getString(R.string.topic_page_header))
            put("topic-info-$topicId", context.getString(R.string.topic_info_section))
            if (hasStatusNotices) put("topic-status-$topicId", context.getString(R.string.topic_status_section))
            if (mainPost == null) put("main-post-hidden", context.getString(R.string.topic_main_post))
            else put("post-${mainPost.id}", "#1")
            if (hasSolutionCard) put("solution-$topicId", context.getString(R.string.topic_solution_section))
            put("replies-header", context.getString(R.string.topic_replies_section))
            if (hasFilterPrompt) put("reply-filter-prompt", context.getString(R.string.topic_filter_prompt_section))
            if (displayedReplies.isEmpty() && !load.hasMore) put("empty-replies", context.getString(R.string.topic_replies_section))
        }
        val footers = buildMap {
            if (load.appendFailure != null) put(PageRetryKey, context.getString(R.string.network_retry))
            if (related.isNotEmpty()) put("related-header", context.getString(R.string.topic_more_topics))
            related.forEach { put("related-${it.id}", context.getString(R.string.topic_more_topics)) }
            put("page-footer", context.getString(R.string.topic_page_footer))
        }
        ReadingItems(headers, displayedReplies, footers)
    }

    val loadedCount = allReplies.size + filterHiddenCount
    var previousHiddenCount by rememberSaveable(topicId, loadedCount) { mutableIntStateOf(filterHiddenCount) }
    LaunchedEffect(filterHiddenCount, loadedCount) {
        val newlyHidden = filterHiddenCount > previousHiddenCount
        previousHiddenCount = filterHiddenCount
        if (newlyHidden && hasFilterPrompt) {
            state.scrollItemToTop(readingItems.indexOf("reply-filter-prompt"), jumpInsets)
            bottomAction = null
        }
    }

    fun resetListFilters() {
        activeFilter = "all"
        activeSearch = ""
        activeSort = TopicSortActivity
    }

    fun jumpToPost(target: TopicPost, headingIndex: Int? = null, origin: ReadingJumpEntry? = state.readingPosition(readingItems)) {
        bottomAction = null
        if (origin != null) jumpHistory = jumpHistory + origin
        if (target.floor != 1 && displayedReplies.none { it.id == target.id }) resetListFilters()
        headingAnchor = headingIndex?.let { HeadingAnchor(target.id, it) }
        pendingJumpPostId = target.id
    }

    val openForumLink = forumLinkHandler { id, floor ->
        val target = visiblePosts.firstOrNull { it.floor == floor }
        when {
            id != topicId -> onOpenFloor(id, floor)
            target != null -> jumpToPost(target)
            LocalForumStore.topicDetails[id]?.posts?.any { it.floor == floor } == true ->
                longPressFeedback = context.getString(R.string.topic_floor_missing)
            else -> onOpenFloor(id, floor)
        }
    }

    fun previewParent(post: TopicPost) {
        parentPreviewPost = view.parentOf(post)
        if (parentPreviewPost == null) longPressFeedback = context.getString(R.string.topic_floor_missing)
    }

    fun returnToPreviousPosition() {
        val last = jumpHistory.lastOrNull() ?: return
        jumpHistory = jumpHistory.dropLast(1)
        bottomAction = null
        val postId = last.key.removePrefix("post-").toLongOrNull()
        if (postId != null && readingItems.indexOf(last.key) < 0) {
            val post = allReplies.firstOrNull { it.id == postId }
            if (post != null) {
                resetListFilters()
            }
        }
        pendingReturn = last
    }

    fun jumpToTopicTop() {
        bottomAction = null
        if (!state.canScrollBackward || pendingReturn != null) return
        val origin = state.readingPosition(readingItems)
        if (origin != null) jumpHistory = jumpHistory + origin
        keepMainForReturn = origin != null && mainPost != null &&
            state.layoutInfo.visibleItems.any { it.key == "post-${mainPost.id}" }
        pendingReturn = ReadingJumpEntry("page-header", context.getString(R.string.topic_page_header), 0)
    }

    fun openTimelineOrTools(open: (Long?, String, String) -> Unit) {
        val origin = state.readingPosition(readingItems)
        timelineOrigin = listOfNotNull(origin)
        val postId = origin?.key?.removePrefix("post-")?.toLongOrNull()
            ?: state.layoutInfo.visibleItems.firstNotNullOfOrNull { item ->
                (item.key as? String)?.removePrefix("post-")?.toLongOrNull()
            }
            ?: mainPost?.id
        open(postId, activeFilter, activeSearch)
    }

    ReadingProgress(topicId) {
        val item = state.layoutInfo.visibleItems.minByOrNull { kotlin.math.abs(it.index - state.anchorItemIndex) }
            ?: return@ReadingProgress null
        if (mainPost != null && item.key == "post-${mainPost.id}") return@ReadingProgress mainPost
        readingItems.replyAt(item.index, item.key)
    }

    // Jump highlight
    LaunchedEffect(highlightedPostId) {
        val id = highlightedPostId ?: return@LaunchedEffect
        delay(2000)
        if (highlightedPostId == id) highlightedPostId = null
    }
    LaunchedEffect(jumpHistory, pendingJumpPostId, pendingReturn) {
        if (pendingJumpPostId == null && pendingReturn == null && jumpHistory.isNotEmpty()) {
            returnLabel = jumpHistory.last().label
            bottomAction = ReadingBottomAction.Return
        }
    }
    LaunchedEffect(keepMainForReturn, bottomAction, pendingReturn) {
        if (!keepMainForReturn || bottomAction == ReadingBottomAction.Return || pendingReturn != null) return@LaunchedEffect
        withFrameNanos { }
        if (bottomAction != ReadingBottomAction.Return && pendingReturn == null) keepMainForReturn = false
    }
    val reduced = LocalReduceMotion.current
    LaunchedEffect(pendingReturn, readingItems) {
        val last = pendingReturn ?: return@LaunchedEffect
        val index = readingItems.indexOf(last.key)
        try {
            withFrameNanos { }
            if (index !in 0 until state.layoutInfo.totalItemsCount) {
                longPressFeedback = context.getString(R.string.topic_position_gone)
                return@LaunchedEffect
            }
            if (last.key == "page-header" && !reduced) {
                state.animateScrollToItem(index)
            } else {
                state.restoreReadingAnchor(index, last.scrollOffset, last.top)
            }
            withFrameNanos { }
            val restored = state.layoutInfo.visibleItems.any {
                it.index == index && (it.key == last.key || last.key == "page-header" || last.key == "page-footer")
            }
            if (restored) {
                highlightedPostId = last.key.removePrefix("post-").toLongOrNull()
            } else {
                longPressFeedback = context.getString(R.string.topic_position_restore_failed)
            }
        } finally {
            pendingReturn = null
        }
    }
    LaunchedEffect(pendingJumpPostId, headingAnchor, readingItems) {
        val targetId = pendingJumpPostId ?: return@LaunchedEffect
        val targetHeading = headingAnchor
        val targetIndex = readingItems.indexOf("post-$targetId")
        try {
            if (targetIndex < 0) {
                longPressFeedback = context.getString(R.string.topic_floor_missing)
            } else if (state.scrollItemToTop(targetIndex, jumpInsets, targetHeading)) {
                highlightedPostId = targetId
            } else {
                longPressFeedback = context.getString(R.string.topic_anchor_missing)
            }
        } finally {
            if (targetId == pendingJumpPostId && targetHeading === headingAnchor) {
                bottomAction = null
                pendingJumpPostId = null
                headingAnchor = null
            }
        }
    }
    // Never substitute a different post for a hidden or missing target.
    LaunchedEffect(initialPostId, initialHeadingIndex) {
        val targetId = initialPostId ?: return@LaunchedEffect
        if (handledInitialPostId == targetId) return@LaunchedEffect
        handledInitialPostId = targetId
        val target = visiblePosts.firstOrNull { it.id == targetId }
        if (target == null) longPressFeedback = context.getString(R.string.topic_floor_missing)
        else jumpToPost(target, initialHeadingIndex, origin = null)
    }

    // Resolve IDs after filtering; stream indices can be stale.
    val missingPostMessage = stringResource(R.string.failure_post_not_found)
    LaunchedEffect(timelinePostId, visiblePosts) {
        val targetId = timelinePostId ?: return@LaunchedEffect
        snapshotFlow { state.layoutInfo.visibleItems.isNotEmpty() }.first { it }
        val target = visiblePosts.firstOrNull { it.id == targetId }
        if (target == null) {
            longPressFeedback = missingPostMessage
        } else {
            jumpToPost(target, origin = timelineOrigin.firstOrNull() ?: state.readingPosition(readingItems))
        }
        timelineOrigin = emptyList()
        onTimelinePostConsumed()
    }

    // Menu scrolling must not replace the reading anchor.
    val activeScreen = LocalScreenIsActive.current
    var positionHandled by key(readerId) { rememberSaveable(topicId) { mutableStateOf(false) } }
    val restoreEnabled = AppPreferences.restoreLastPage
    LaunchedEffect(state, topicId, readerId, activeScreen, restoreEnabled) {
        if (!activeScreen || !restoreEnabled) return@LaunchedEffect
        snapshotFlow { state.layoutInfo.visibleItems.isNotEmpty() }.first { it }
        if (!positionHandled && resumePosition != null && timelinePostId == null && !fromReader &&
            initialPostId == null && !state.canScrollBackward && !state.isScrollInProgress
        ) {
            val index = readingItems.indexOf("post-${resumePosition.postId}")
            if (index >= 0) state.restoreReadingAnchor(index, resumePosition.offset, resumePosition.top)
        }
        positionHandled = true
        snapshotFlow {
            if (state.isScrollInProgress || pendingJumpPostId != null || pendingReturn != null) return@snapshotFlow null
            val anchor = state.layoutInfo.visibleItems.firstOrNull { it.index == state.anchorItemIndex } ?: return@snapshotFlow null
            val key = anchor.key as? String ?: return@snapshotFlow null
            if (!key.startsWith("post-")) return@snapshotFlow null
            val id = key.removePrefix("post-").toLongOrNull()?.takeIf { it > 0 } ?: return@snapshotFlow null
            ReadingPosition(topicId, id, state.anchorItemScrollOffset, anchor.offset)
        }.collect { position ->
            if (position != null) AppPreferences.saveReadingPosition(readerId, position)
        }
    }
    LaunchedEffect(activeScreen, mainPost?.id) {
        if (!activeScreen || !fromReader) return@LaunchedEffect
        fromReader = false
        if (mainPost != null && resumeBlock >= 0) {
            val index = readingItems.indexOf("post-${mainPost.id}")
            if (index >= 0) {
                withFrameNanos { }
                state.restoreReadingAnchor(index, resumeOffset, resumeTop)
            }
        }
    }
    LaunchedEffect(state, mainDocument, mainPost?.id) {
        if (mainDocument == null || mainPost == null) return@LaunchedEffect
        snapshotFlow { state.isScrollInProgress }.collect { moving ->
            if (moving || !state.canScrollBackward || !state.lastScrolledForward) return@collect
            withFrameNanos { }
            val location = state.layoutInfo.visibleItems.firstOrNull { it.index == state.anchorItemIndex } ?: return@collect
            if (!state.isScrollInProgress && location.key == "post-${mainPost.id}" && mainDocument.blockIndex >= 0) {
                resumeBlock = mainDocument.blockIndex
                resumeFraction = mainDocument.blockFraction
                resumeOffset = state.anchorItemScrollOffset
                resumeTop = location.offset
            }
        }
    }

    // Quick actions
    LaunchedEffect(state) {
        snapshotFlow {
            Triple(state.isScrollInProgress, state.lastScrolledForward, state.lastScrolledBackward)
        }.collect { (scrolling, forward, backward) ->
            if (scrolling && pendingJumpPostId == null && pendingReturn == null) {
                bottomAction = if (backward && !forward) ReadingBottomAction.Actions else null
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
            OperationList(
                menuKey = "topic-$topicId",
                isRefreshing = load.loading && !load.appending,
                onEndReached = load.nextPage(onLoadMore),
            endIndex = readingItems.endIndex,
                menuTitle = context.getString(R.string.topic_panel_title),
                listState = state,
                pageTitle = context.getString(R.string.topic_detail_title),
                onBack = onBack,
                onPanelOpening = { bottomAction = null },
                actions = listOfNotNull(
                    IconAction(Icons.Rounded.FilterList, context.getString(R.string.topic_filter_sort)) { showFilterDialog = true },
                    IconAction(
                        icon = if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        label = context.getString(if (saved) R.string.topic_saved_remove else R.string.topic_saved),
                        onClick = {
                            actions.topicBookmark(topicId)
                        },
                    ).takeIf { actions.writable },
                    IconAction(
                        icon = Icons.Rounded.Share,
                        label = context.getString(R.string.topic_share),
                        onClick = {
                            val floor = visiblePosts.firstOrNull { it.id == initialPostId }?.floor
                            val link = TopicLink(topicId, floor)
                            context.sharePlainText(link.shareText(detail.title, AppPreferences.anonymousShare))
                        },
                    ),
                    mainPost?.takeIf { it.content.isNotBlank() }?.let { post ->
                        IconAction(Icons.AutoMirrored.Rounded.MenuBook, context.getString(R.string.reader_mode)) {
                            fromReader = true
                            onOpenReader(post.id, resumeBlock, resumeFraction)
                        }
                    },
                    IconAction(Icons.Rounded.Build, context.getString(R.string.tools_tool_title)) {
                        openTimelineOrTools(onOpenTools)
                    },
                    IconAction(Icons.Rounded.MoreHoriz, context.getString(R.string.topic_more_actions)) { onOpenPostActions(0L) },
                ),
            ) { spec ->
                item(key = "topic-info-${detail.id}") {
                    TopicInfoCard(
                        spec = spec,
                        title = detail.title,
                        category = detail.category,
                        categoryId = detail.categoryId,
                        tags = detail.tags,
                        qaMode = detail.qaMode,
                        pinned = detail.pinned,
                        solvedCount = acceptedCount,
                        onLongClick = { longPressedHeader = true },
                    )
                }
                if (hasStatusNotices) {
                    item(key = "topic-status-${detail.id}") {
                        TopicStatusNoticeCard(
                            detail = detail,
                            pendingPosts = pendingPosts,
                            spec = spec,
                            onOpenPending = { showPendingDialog = true },
                        )
                    }
                }
                if (mainPost != null) {
                    item(key = "post-${mainPost.id}", contentType = "main-post") {
                        val container = LocalPinnableContainer.current
                        if (keepMainForReturn && container != null) {
                            DisposableEffect(container) {
                                val handle = container.pin()
                                onDispose { handle.release() }
                            }
                        }
                        CompositionLocalProvider(LocalReadingDocument provides mainDocument) {
                            PostCard(
                                reactionRequest = reactionRequest,
                                post = mainPost,
                                transformationSpec = spec,
                                onReply = if (canReply) {
                                    { openReply(mainPost.author, mainPost.id) }
                                } else {
                                    null
                                },
                                onBoostTarget = onBoostTarget.takeIf { canReply },
                                onLongClick = { selectedPostForAction = mainPost },
                                onOpenUser = onOpenUser,
                                onOpenMermaid = onOpenMermaidViewer?.let { { _ -> it() } },
                                headingAnchor = headingAnchor,
                                highlighted = highlightedPostId == mainPost.id,
                                onOpenForumLink = openForumLink,
                                onReplyBoost = if (canReply) {
                                    { user, content -> openReplyBoost(user, content, mainPost.id) }
                                } else null,
                                onBoostFeedback = { longPressFeedback = it },
                                onOpenParentPreview = { previewParent(mainPost) },
                            )
                        }
                    }
                } else {
                    item(key = "main-post-hidden") { EmptyState(spec, Icons.Rounded.VisibilityOff, context.getString(R.string.topic_main_hidden)) }
                }
                if (hasSolutionCard) {
                    item(key = "solution-${topicId}") {
                        SolutionSummaryCard(
                            answers = acceptedReplies,
                            spec = spec,
                            onOpenAnswer = { answer -> jumpToPost(answer) },
                        )
                    }
                }
            item(key = "replies-header", contentType = repliesHeader) {
                val jump = displayedReplies.firstOrNull()?.let { first ->
                    Modifier.clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.topic_jump_first_reply),
                    ) { jumpToPost(first) }
                } ?: Modifier
                val count = when {
                    activeFilter != "all" || activeSearch.isNotBlank() -> filteredReplies.size
                    load.hasMore -> detail.replyCount
                    else -> displayedReplies.size
                }
                SectionHeader(
                    spec,
                    context.getString(R.string.topic_replies_count, count),
                    repliesHeader.labelModifier.then(jump),
                )
            }
            if (hasFilterPrompt) {
                item(key = "reply-filter-prompt") {
                    ScaledItem(transformationSpec = spec) {
                        Text(
                            text = context.getString(R.string.topic_hidden_replies, filterHiddenCount),
                            modifier = Modifier.align(Alignment.Center),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            if (displayedReplies.isEmpty() && !load.hasMore) {
                item(key = "empty-replies") {
                    EmptyState(spec, Icons.AutoMirrored.Rounded.Comment, context.getString(
                        if (activeFilter != "all" || activeSearch.isNotBlank()) R.string.list_filter_empty else R.string.topic_no_replies,
                    ))
                }
            }
            items(displayedReplies, key = { "post-${it.id}" }, contentType = { "reply" }) { post ->
                val score = if (view.isVotingAnswer(post)) LocalForumStore.answerScore(post) else null
                PostCard(
                    reactionRequest = reactionRequest,
                    post = post,
                    transformationSpec = spec,
                    onReply = if (canReply) {
                        { openReply(post.author, post.id) }
                    } else {
                        null
                    },
                    onBoostTarget = onBoostTarget.takeIf { canReply },
                    onLongClick = { selectedPostForAction = post },
                    onOpenUser = onOpenUser,
                    onOpenMermaid = onOpenMermaidViewer?.let { { _ -> it() } },
                    headingAnchor = headingAnchor,
                    highlighted = highlightedPostId == post.id,
                    onOpenParentPreview = { previewParent(post) },
                    onOpenForumLink = openForumLink,
                    onReplyBoost = if (canReply) {
                        { user, content -> openReplyBoost(user, content, post.id) }
                    } else null,
                    onBoostFeedback = { longPressFeedback = it },
                    answerScore = score,
                    myAnswerVote = LocalForumStore.answerVotes[post.id] ?: post.myAnswerVote,
                    onAnswerVoteClick = if (score != null && actions.writable && LocalForumStore.owns(post) == false) {
                        { answerVoteTarget = post }
                    } else {
                        null
                    },
                )
            }
            pageRetry(spec, load, onLoadMore)
            if (related.isNotEmpty()) {
                item(key = "related-header") { SectionHeader(spec, context.getString(R.string.topic_more_topics)) }
                items(related, key = { "related-${it.id}" }, contentType = { "feed-topic" }) { topic ->
                    TopicSummaryBar(
                        topic = topic,
                        transformationSpec = spec,
                        onClick = { onOpenTopic(topic.id) },
                        onLongClick = { longPressedRelated = topic },
                    )
                }
            }
        }

            ComposeFloatingActionBar(
                visible = boostTargetId == null && bottomAction == ReadingBottomAction.Actions,
                modifier = Modifier.align(Alignment.BottomCenter),
                hiddenContentVisible = bottomAction == ReadingBottomAction.Return && jumpHistory.isNotEmpty(),
                hiddenContent = { settled ->
                    LaunchedEffect(settled, returnLabel) {
                        if (settled) {
                            delay(ReadingReturnDurationMillis)
                            if (bottomAction == ReadingBottomAction.Return) bottomAction = null
                        }
                    }
                    ReadingReturnChip(returnLabel) {
                        if (settled && bottomAction == ReadingBottomAction.Return) returnToPreviousPosition()
                    }
                },
                actions = listOf(
                    ComposeCircleAction(
                        icon = Icons.Rounded.Timeline,
                        label = context.getString(R.string.topic_timeline),
                        style = ComposeCircleActionStyle.Primary,
                        onClick = {
                            bottomAction = null
                            openTimelineOrTools(onOpenTimeline)
                        },
                    ),
                    ComposeCircleAction(
                        icon = Icons.Rounded.FilterList,
                        label = context.getString(R.string.topic_filter_sort),
                        style = ComposeCircleActionStyle.Default,
                        onClick = {
                            bottomAction = null
                            showFilterDialog = true
                        },
                    ),
                    ComposeCircleAction(
                        icon = Icons.Rounded.VerticalAlignTop,
                        label = stringResource(R.string.scroll_to_top),
                        style = ComposeCircleActionStyle.Default,
                        onClick = ::jumpToTopicTop,
                    ),
                ),
            )
        }

    longPressedHeader.takeIf { it }?.let {
        val ownTopic = LocalForumStore.ownsTopic(detail, mainPost)
        val reportedTopic = LocalForumStore.reportedTopics.containsKey(topicId)
        val blockedAuthor = AppPreferences.isBlockedUser(detail.author)
        val menuActions = buildList {
            add(
                DialogAction(Icons.Rounded.ContentCopy, context.getString(R.string.topic_copy_title), context.getString(R.string.topic_copy_title_desc)) {
                    longPressFeedback = context.copyText(detail.title, context.getString(R.string.topic_title_copied))
                },
            )
            if (actions.writable && ownTopic == true && (detail.canDelete || mainPost?.canDelete == true)) {
                add(
                    DialogAction(Icons.Rounded.Delete, context.getString(R.string.topic_delete), context.getString(R.string.topic_delete_desc), destructive = true) {
                        deleteTargetTopic = true
                    },
                )
            } else if (actions.writable && ownTopic == false && actions.topicFlags(detail, mainPost).isNotEmpty()) {
                add(
                    DialogAction(
                        Icons.Rounded.Gavel,
                        context.getString(if (reportedTopic) R.string.topic_report_again else R.string.topic_report),
                        context.getString(R.string.topic_report_desc),
                    ) {
                        actions.flagTopic(detail, mainPost) {
                            LocalForumStore.reportedTopics[topicId] = context.getString(R.string.topic_reported_state)
                            longPressFeedback = context.getString(R.string.topic_reported_feedback)
                        }
                    },
                )
            }
            if ((ownTopic == false || !actions.writable && ownTopic == null) && detail.author.isNotBlank()) {
                add(
                    DialogAction(
                        if (blockedAuthor) Icons.Rounded.PersonAdd else Icons.Rounded.Block,
                        context.getString(if (blockedAuthor) R.string.topic_unblock_user else R.string.topic_block_user, detail.author),
                        context.getString(if (actions.writable && !blockedAuthor) R.string.forum_ignore_year else R.string.topic_block_desc),
                        destructive = !blockedAuthor,
                    ) {
                        actions.block(detail.author, !blockedAuthor) {
                            longPressFeedback = context.getString(if (blockedAuthor) R.string.topic_unblocked_feedback else R.string.topic_blocked_feedback)
                        }
                    },
                )
            }
        }
        ActionMenu(
            visible = true,
            title = context.getString(R.string.topic_panel_title),
            onDismiss = { longPressedHeader = false },
            actions = menuActions,
        )
    }
    selectedPostForAction?.let { post ->
        PostActionsDialog(
            post = post,
            topicId = topicId,
            topicTitle = detail.title,
            onDismiss = { selectedPostForAction = null },
            onMore = { postId -> onOpenPostActions(postId) },
            onDeleteRequest = { target -> deleteTargetPost = target },
            onFeedback = { message -> longPressFeedback = message },
        )
    }
    longPressedRelated?.let { topic ->
        TopicLongPressDialog(
            topic = topic,
            onDismiss = { longPressedRelated = null },
        )
    }
    deleteTargetPost?.let { post ->
        ConfirmDialog(
            visible = true,
            title = context.getString(R.string.topic_delete_post_title),
            message = context.getString(R.string.topic_delete_post_message, post.author, post.floor),
            destructive = true,
            icon = Icons.Rounded.Delete,
            onDismiss = { deleteTargetPost = null },
            onConfirm = {
                deleteTargetPost = null
                actions.delete(topicId, post.id) {
                    LocalForumStore.deletedPosts[post.id] = context.getString(R.string.topic_deleted_state)
                    longPressFeedback = context.getString(R.string.topic_post_deleted_feedback)
                }
            },
        )
    }
    if (deleteTargetTopic) {
        ConfirmDialog(
            visible = true,
            title = context.getString(R.string.topic_delete_topic_title),
            message = context.getString(R.string.topic_delete_topic_message, detail.title),
            destructive = true,
            icon = Icons.Rounded.Delete,
            onDismiss = { deleteTargetTopic = false },
            onConfirm = {
                deleteTargetTopic = false
                actions.delete(topicId, null) {
                    LocalForumStore.deletedTopics[topicId] = context.getString(R.string.topic_deleted_state)
                    onBack?.invoke()
                }
            },
        )
    }
    LaunchedEffect(longPressFeedback) {
        longPressFeedback?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            longPressFeedback = null
        }
    }

    parentPreviewPost?.let { preview ->
        val parent = view.parentOf(preview)
        ParentPostPreviewDialog(
            post = preview,
            parent = parent,
            parentFiltered = view.parentFiltered(preview),
            onDismiss = { parentPreviewPost = null },
            onOpenFloor = { target ->
                parentPreviewPost = null
                jumpToPost(target)
            },
            onTraceParent = { next -> parentPreviewPost = next },
        )
    }
    if (showQuickReply && canReply && currentUsername != null) {
        QuickReplyDialog(
            sending = actions.sending,
            onDismiss = { showQuickReply = false },
            onSend = { content, close ->
                actions.reply(topicId, content, null, emptyList()) { close() }
            },
        )
    }
    if (showFilterDialog) {
        val authorOptions = allReplies.map { it.author }.distinct()
        val sortOptions = buildList {
            add(TopicSortActivity)
            add(TopicSortLatest)
            add(TopicSortEarliest)
            if (detail.qaMode) add(TopicSortVotes)
        }
        val filterOptions = listOf(
            "all" to context.getString(R.string.topic_filter_all_replies),
            "op" to context.getString(R.string.topic_filter_op_only),
            "hot" to context.getString(R.string.topic_filter_hot),
        ) + authorOptions.map { "author:$it" to context.getString(R.string.topic_filter_author, it) }
        val exit = rememberDialogExit(
            onDismissRequest = { showFilterDialog = false },
            onConfirm = { showFilterDialog = false },
        )
        LongPressMenuPage(
            icon = Icons.Rounded.FilterList,
            title = context.getString(R.string.topic_filter_sort),
            onDismissRequest = exit.cancel,
            modifier = exit.modifier,
        ) { spec ->
            item(key = "filter-sort-title") { SectionHeader(spec, context.getString(R.string.topic_sort_mode)) }
            val sorts = sortOptions.map { option ->
                option to context.getString(when (option) {
                    TopicSortLatest -> R.string.topic_sort_latest
                    TopicSortEarliest -> R.string.topic_sort_earliest
                    TopicSortVotes -> R.string.topic_sort_votes
                    else -> R.string.topic_sort_activity
                })
            }
            choiceRows(spec, "sort", sorts, activeSort) { activeSort = it; exit.confirm() }
            item(key = "filter-filter-title") { SectionHeader(spec, context.getString(R.string.topic_reply_filter)) }
            choiceRows(spec, "filter", filterOptions, activeFilter) { activeFilter = it; exit.confirm() }
            if (hasActiveFilter) {
                item(key = "filter-clear") {
                    SettingsJumpPageWidget(
                        spec, context.getString(R.string.topic_filter_clear),
                        onClick = { resetListFilters(); exit.confirm() }, icon = Icons.Rounded.ClearAll,
                    )
                }
            }
        }
    }
    var withdrawing by remember { mutableStateOf<PendingPost?>(null) }
    withdrawing?.let { pending ->
        ConfirmDialog(
            visible = true,
            title = context.getString(R.string.topic_pending_withdraw),
            message = context.getString(R.string.profile_pending_delete_confirm, detail.title),
            destructive = true,
            onDismiss = { withdrawing = null },
            onConfirm = {
                withdrawing = null
                actions.withdraw(pending.id) {
                    longPressFeedback = context.getString(R.string.topic_pending_withdrawn)
                }
            },
        )
    }
    if (showPendingDialog) {
        val exit = rememberDialogExit(
            onDismissRequest = { showPendingDialog = false },
            onConfirm = { showPendingDialog = false },
        )
        LongPressMenuPage(
            icon = Icons.Rounded.PendingActions,
            title = context.getString(R.string.topic_pending_replies),
            onDismissRequest = exit.cancel,
            modifier = exit.modifier,
        ) { spec ->
            if (pendingPosts.isEmpty()) {
                item(key = "pending-empty") {
                    EmptyState(spec, Icons.AutoMirrored.Rounded.Article, context.getString(R.string.topic_pending_empty))
                }
            }
            pendingPosts.forEach { pending ->
                item(key = "pending-content-${pending.id}") {
                    PostContentCard(transformationSpec = spec) {
                        Column(Modifier.fillMaxWidth()) {
                            val author = pending.author.ifBlank { currentUsername.orEmpty() }
                            if (author.isNotBlank()) {
                                PostAuthorRow(author = author, userId = readerId.takeIf { author == currentUsername }, floorHint = pending.floorHint)
                            } else if (pending.floorHint.isNotBlank()) {
                                AutoMarqueeText(pending.floorHint, style = MaterialTheme.typography.postMetadataStyle)
                            }
                            WearHtmlContent(pending.markdown, insetByCard = true)
                            PostTime(pending.time)
                        }
                    }
                }
                if (actions.writable) item(key = "pending-withdraw-${pending.id}") {
                    LongPressMenuButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Delete,
                        label = context.getString(R.string.topic_pending_withdraw),
                        destructive = true,
                        onClick = { withdrawing = pending },
                    )
                }
            }
        }
    }
    answerVoteTarget?.let { selected ->
        val target = displayedReplies.firstOrNull { it.id == selected.id } ?: return@let
        if (!actions.writable || LocalForumStore.owns(target) != false || !view.isVotingAnswer(target)) return@let
        val score = LocalForumStore.answerScore(target) ?: return@let
        val myVote = LocalForumStore.answerVotes[target.id] ?: target.myAnswerVote
        AnswerVoteDialog(
            post = target,
            score = score,
            myVote = myVote,
            onVote = { vote ->
                actions.vote(target.id, if (vote == myVote) 0 else vote)
                answerVoteTarget = null
            },
            onDismiss = { answerVoteTarget = null },
        )
    }
}
