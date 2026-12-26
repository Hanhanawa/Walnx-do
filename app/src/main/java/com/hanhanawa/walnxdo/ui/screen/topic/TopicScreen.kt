package com.hanhanawa.walnxdo.ui.screen.topic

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
import com.hanhanawa.walnxdo.ui.component.AnimatedPostRows
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.Article
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnVisibleItemInfo
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.PendingPost
import com.hanhanawa.walnxdo.model.TopicDetail
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.forumLinkHandler
import com.hanhanawa.walnxdo.model.homeTopics
import com.hanhanawa.walnxdo.model.plainText
import com.hanhanawa.walnxdo.model.reactionUserCount
import com.hanhanawa.walnxdo.model.rememberTopicPostView
import com.hanhanawa.walnxdo.model.replyChronology
import com.hanhanawa.walnxdo.ui.component.ActionMenu
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.Chip
import com.hanhanawa.walnxdo.ui.component.ChipEmphasis
import com.hanhanawa.walnxdo.ui.component.CompactChipButton
import com.hanhanawa.walnxdo.ui.component.ComposeCircleAction
import com.hanhanawa.walnxdo.ui.component.ComposeCircleActionStyle
import com.hanhanawa.walnxdo.ui.component.ComposeFloatingActionBar
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.DialogAction
import com.hanhanawa.walnxdo.ui.component.EmojiReactionPicker
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.HeadingAnchor
import com.hanhanawa.walnxdo.ui.component.HeartReaction
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.LongPressMenuButton
import com.hanhanawa.walnxdo.ui.component.LongPressMenuPage
import com.hanhanawa.walnxdo.ui.component.OperationList
import com.hanhanawa.walnxdo.ui.component.ParentPostPreviewDialog
import com.hanhanawa.walnxdo.ui.component.PollCard
import com.hanhanawa.walnxdo.ui.component.PostAuthorRow
import com.hanhanawa.walnxdo.ui.component.PostCard
import com.hanhanawa.walnxdo.ui.component.PostCardDefaults
import com.hanhanawa.walnxdo.ui.component.PostContentCard
import com.hanhanawa.walnxdo.ui.component.ReactionUsersDialog
import com.hanhanawa.walnxdo.ui.component.ReadingReturnChip
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.TopicCategoryTag
import com.hanhanawa.walnxdo.ui.component.TopicLongPressDialog
import com.hanhanawa.walnxdo.ui.component.TopicSummaryBar
import com.hanhanawa.walnxdo.ui.component.reactionLabel
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.rememberDialogExit
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.choiceRows
import com.hanhanawa.walnxdo.ui.component.timeTextSafeTop
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

// Use the same content type for grouping and header measurement.
internal class ReadingSectionHeader {
    private var labelHeight = 0
    val labelModifier = Modifier.onSizeChanged { labelHeight = it.height }

    fun labelTopPx(item: TransformingLazyColumnVisibleItemInfo, paddingDifferencePx: Int): Int {
        val top = (item.measuredHeight - labelHeight + paddingDifferencePx) / 2
        return item.offset + top * item.transformedHeight / item.measuredHeight
    }
}

internal data class ReadingJumpInsets(
    val postTopPx: Int,
    val safeTopPx: Int,
    val headerPaddingDifferencePx: Int,
)

@Composable
internal fun readingJumpInsets(): ReadingJumpInsets {
    val safeTop = timeTextSafeTop()
    val padding = ListHeaderDefaults.SubHeaderContentPadding
    return with(LocalDensity.current) {
        ReadingJumpInsets(
            postTopPx = maxOf(42.dp, safeTop).roundToPx(),
            safeTopPx = safeTop.roundToPx(),
            headerPaddingDifferencePx = padding.calculateTopPadding().roundToPx() -
                padding.calculateBottomPadding().roundToPx(),
        )
    }
}

// The list centers oversized cards. Realign their top edge after measurement.
internal suspend fun TransformingLazyColumnState.scrollItemToTop(
    index: Int,
    insets: ReadingJumpInsets,
    heading: HeadingAnchor? = null,
): Boolean {
    if (index < 0) return false
    withFrameNanos { }
    if (index >= layoutInfo.totalItemsCount) return false
    scrollToItem(index)
    withFrameNanos { }
    withFrameNanos { }
    val item = layoutInfo.visibleItems.firstOrNull { it.index == index } ?: return false
    val delta = item.offset - insets.postTopPx
    if (kotlin.math.abs(delta) > 2) scrollBy(delta.toFloat())
    if (heading == null) {
        // Include the section gap only for the first post in a group.
        if (insets.safeTopPx == 0) return true
        repeat(3) {
            val previous = layoutInfo.visibleItems.firstOrNull { it.index == index - 1 } ?: return true
            val header = previous.contentType as? ReadingSectionHeader ?: return true
            val overlap = insets.safeTopPx - header.labelTopPx(previous, insets.headerPaddingDifferencePx)
            if (overlap <= 0 || scrollBy(-overlap.toFloat()) == 0f) return true
        }
        return true
    }

    // Wait for async content before correcting the transformed position.
    val coordinates = withTimeoutOrNull(2000) {
        snapshotFlow { heading.coordinates }.first { it?.isAttached == true }
    } ?: return false
    repeat(3) {
        withFrameNanos { }
        if (!coordinates.isAttached) return false
        val offset = coordinates.positionInRoot().y - insets.postTopPx
        if (kotlin.math.abs(offset) <= 2f) return true
        if (kotlin.math.abs(scrollBy(offset)) < 1f) {
            return coordinates.isAttached && coordinates.positionInRoot().y in 0f..layoutInfo.viewportSize.height.toFloat()
        }
    }
    return coordinates.isAttached && coordinates.positionInRoot().y in 0f..layoutInfo.viewportSize.height.toFloat()
}

// Store the visual top as well as the center offset to handle resizing.
private data class ReadingJumpEntry(
    val key: String,
    val label: String,
    val scrollOffset: Int,
    val top: Int? = null,
)

private val ReadingJumpHistorySaver = listSaver<List<ReadingJumpEntry>, Any>(
    save = { history -> history.map { listOf(it.key, it.label, it.scrollOffset, it.top) } },
    restore = { saved ->
        // Older records contain only the key, label and center offset.
        val rows = if (saved.firstOrNull() is String) saved.chunked(3) else saved.filterIsInstance<List<*>>()
        rows.mapNotNull { fields ->
            ReadingJumpEntry(
                fields.getOrNull(0) as? String ?: return@mapNotNull null,
                fields.getOrNull(1) as? String ?: return@mapNotNull null,
                fields.getOrNull(2) as? Int ?: return@mapNotNull null,
                fields.getOrNull(3) as? Int,
            )
        }
    },
)

internal suspend fun TransformingLazyColumnState.restoreReadingAnchor(index: Int, offset: Int, top: Int?) {
    scrollToItem(index, offset)
    if (top == null) return
    repeat(3) {
        withFrameNanos { }
        if (isScrollInProgress) return
        val item = layoutInfo.visibleItems.firstOrNull { it.index == index } ?: return
        val delta = item.offset - top
        if (kotlin.math.abs(delta) <= 1 || kotlin.math.abs(scrollBy(delta.toFloat())) < 1f) return
    }
}

internal const val ReadingReturnDurationMillis = 3200L

private enum class ReadingBottomAction { Return, Actions }

private const val TopicSortActivity = "activity"
private const val TopicSortLatest = "latest"
private const val TopicSortEarliest = "earliest"
private const val TopicSortVotes = "votes"

@Composable
fun TopicScreen(
    topicId: Long,
    filterMode: String = "all",
    initialSearch: String? = null,
    initialPostId: Long? = null,
    initialHeadingIndex: Int? = null,
    onOpenReader: (Long, Int, Float) -> Unit,
    onBack: (() -> Unit)? = null,
    onOpenTopic: (Long) -> Unit = {},
    onOpenTopicPost: (Long, Long) -> Unit,
    onOpenReplyEditor: ((String?, Long?) -> Unit)? = null,
    onOpenReplyWithAction: ((String?, String?, Long?) -> Unit)? = null,
    onOpenReplyWithQuote: ((String, String, Long) -> Unit)? = null,
    extraReplies: List<TopicPost> = emptyList(),
    onOpenPostActions: (Long) -> Unit = {},
    timelinePostId: Long? = null,
    onTimelinePostConsumed: () -> Unit = {},
    onOpenTimeline: (Long?, String, String) -> Unit = { _, _, _ -> },
    onOpenTools: (Long?, String, String) -> Unit,
    onOpenMermaidViewer: (() -> Unit)? = null,
    onOpenUser: (String) -> Unit = {},
) {
    val context = rememberAppContext()
    val state = rememberTransformingLazyColumnState()
    if (LocalForumStore.deletedTopics.containsKey(topicId)) {
        ScreenList(pageTitle = context.getString(R.string.topic_detail_title), onBack = onBack) { spec ->
            item { EmptyState(spec, Icons.Rounded.Delete, context.getString(R.string.topic_deleted_local)) }
        }
        return
    }
    val extraPosts = remember(topicId) { mutableStateListOf<TopicPost>() }
    val view = rememberTopicPostView(topicId, extraReplies + extraPosts)
        ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    LaunchedEffect(topicId) { LocalForumStore.recordVisit(topicId) }
    val detail = view.detail
    val visiblePosts = detail.posts
    val mainPost = visiblePosts.firstOrNull { it.floor == 1 }
    val allReplies = view.replies
    val mainDocument = rememberReadingDocument(mainPost?.markdown)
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
    val displayedReplies by remember(filteredReplies, activeSort) {
        derivedStateOf {
            when (activeSort) {
                TopicSortLatest -> filteredReplies.sortedWith(replyChronology.reversed())
                TopicSortEarliest -> filteredReplies.sortedWith(replyChronology)
                TopicSortVotes -> filteredReplies.sortedByDescending { LocalForumStore.answerScore(it) }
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
    val hasStatusNotices = detail.closed || detail.slowModeSeconds != null ||
        detail.closeAt != null || pendingPosts.isNotEmpty()
    val currentUsername = LocalForumStore.currentUsername
    val canReply = !detail.closed && (onOpenReplyEditor != null || currentUsername != null)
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
    val related = homeTopics().asSequence()
        .filter { it.id != topicId }
        .filterNot { LocalForumStore.deletedTopics.containsKey(it.id) || AppPreferences.isTopicFiltered(it.title, it.author, it.excerpt) }
        .take(2)
        .toList()
    var bottomAction by remember(topicId) { mutableStateOf<ReadingBottomAction?>(null) }
    var boostTargetId by rememberSaveable(topicId) { mutableStateOf<Long?>(null) }
    val onBoostTarget: (Long?) -> Unit = { id ->
        bottomAction = null
        boostTargetId = id
    }
    // Keep the previous floor visible during the exit animation.
    var returnLabel by remember(topicId) { mutableStateOf("") }
    val hasActiveFilter = activeFilter != "all" || activeSearch.isNotBlank() || activeSort != TopicSortActivity
    val hasFilterPrompt = filterHiddenCount > 0 && AppPreferences.showFilterPrompt &&
        (AppPreferences.keywordFilterEnabled || AppPreferences.blockUsersEnabled)

    // Reading history
    var jumpHistory by rememberSaveable(topicId, stateSaver = ReadingJumpHistorySaver) {
        mutableStateOf(listOf<ReadingJumpEntry>())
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

    // Map equality ignores order, but the scroll index depends on it.
    val (readingItems, itemKeys) = remember(
        topicId, LocalConfiguration.current, mainPost?.id, hasStatusNotices, hasSolutionCard,
        detail.poll != null, hasFilterPrompt, displayedReplies, related,
    ) {
        val index = buildMap {
            put("page-header", context.getString(R.string.topic_page_header))
            put("topic-info-$topicId", context.getString(R.string.topic_info_section))
            if (hasStatusNotices) put("topic-status-$topicId", context.getString(R.string.topic_status_section))
            if (mainPost == null) put("main-post-hidden", context.getString(R.string.topic_main_post))
            else put("post-${mainPost.id}", "#1")
            if (hasSolutionCard) put("solution-$topicId", context.getString(R.string.topic_solution_section))
            if (detail.poll != null) put("poll-$topicId", context.getString(R.string.topic_poll_section))
            put("replies-header", context.getString(R.string.topic_replies_section))
            if (hasFilterPrompt) put("reply-filter-prompt", context.getString(R.string.topic_filter_prompt_section))
            if (displayedReplies.isEmpty()) put("empty-replies", context.getString(R.string.topic_replies_section))
            displayedReplies.forEach { put("post-${it.id}", "#${it.floor}") }
            if (related.isNotEmpty()) put("related-header", context.getString(R.string.topic_more_topics))
            related.forEach { put("related-${it.id}", context.getString(R.string.topic_more_topics)) }
            put("page-footer", context.getString(R.string.topic_page_footer))
        }
        index to index.keys.toList()
    }

    var previousHiddenCount by rememberSaveable(topicId) { mutableIntStateOf(filterHiddenCount) }
    LaunchedEffect(filterHiddenCount) {
        val newlyHidden = filterHiddenCount > previousHiddenCount
        previousHiddenCount = filterHiddenCount
        if (newlyHidden && hasFilterPrompt) {
            state.scrollItemToTop(itemKeys.indexOf("reply-filter-prompt"), jumpInsets)
            bottomAction = null
        }
    }

    fun resetListFilters() {
        activeFilter = "all"
        activeSearch = ""
        activeSort = TopicSortActivity
    }

    fun readingPosition(): ReadingJumpEntry? {
        val index = state.anchorItemIndex
        val item = state.layoutInfo.visibleItems.firstOrNull { it.index == index } ?: return null
        val key = item.key as? String ?: itemKeys.getOrNull(index) ?: return null
        val label = readingItems[key] ?: return null
        return ReadingJumpEntry(key, label, state.anchorItemScrollOffset, item.offset)
    }

    fun jumpToPost(target: TopicPost, headingIndex: Int? = null, record: Boolean = true) {
        val origin = if (record) readingPosition() else null
        bottomAction = null
        if (origin != null) jumpHistory = jumpHistory + origin
        if (target.floor != 1 && displayedReplies.none { it.id == target.id }) resetListFilters()
        headingAnchor = headingIndex?.let { HeadingAnchor(target.id, it) }
        pendingJumpPostId = target.id
    }

    val openForumLink = forumLinkHandler { targetTopicId, targetPostId ->
        if (targetTopicId != topicId) {
            onOpenTopicPost(targetTopicId, targetPostId)
        } else {
            val target = visiblePosts.firstOrNull { it.id == targetPostId }
            if (target != null) jumpToPost(target) else longPressFeedback = context.getString(R.string.topic_floor_missing)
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
        if (postId != null && last.key !in readingItems) {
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
        val origin = readingPosition()
        if (origin != null) jumpHistory = jumpHistory + origin
        keepMainForReturn = origin != null && mainPost != null &&
            state.layoutInfo.visibleItems.any { it.key == "post-${mainPost.id}" }
        // Jump to the page header, not the first post.
        pendingReturn = ReadingJumpEntry("page-header", readingItems.getValue("page-header"), 0)
    }

    fun currentVisiblePostId(): Long? {
        val key = readingPosition()?.key
        return key?.removePrefix("post-")?.toLongOrNull()
            ?: state.layoutInfo.visibleItems.firstNotNullOfOrNull { item ->
                (item.key as? String)?.removePrefix("post-")?.toLongOrNull()
            }
            ?: mainPost?.id
    }

    // Jump highlight
    LaunchedEffect(highlightedPostId) {
        val id = highlightedPostId ?: return@LaunchedEffect
        delay(2000)
        if (highlightedPostId == id) highlightedPostId = null
    }
    // Manual scrolling hides the shortcut without clearing history.
    LaunchedEffect(jumpHistory, pendingJumpPostId, pendingReturn) {
        if (pendingJumpPostId == null && pendingReturn == null && jumpHistory.isNotEmpty()) {
            returnLabel = jumpHistory.last().label
            bottomAction = ReadingBottomAction.Return
        }
    }
    // Release the pending jump on completion, cancellation or timeout.
    LaunchedEffect(keepMainForReturn, bottomAction, pendingReturn) {
        if (!keepMainForReturn || bottomAction == ReadingBottomAction.Return || pendingReturn != null) return@LaunchedEffect
        withFrameNanos { }
        if (bottomAction != ReadingBottomAction.Return && pendingReturn == null) keepMainForReturn = false
    }
    val reduced = LocalReduceMotion.current
    LaunchedEffect(pendingReturn, itemKeys) {
        val last = pendingReturn ?: return@LaunchedEffect
        val index = itemKeys.indexOf(last.key)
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
    LaunchedEffect(pendingJumpPostId, headingAnchor, itemKeys) {
        val targetId = pendingJumpPostId ?: return@LaunchedEffect
        val targetHeading = headingAnchor
        val targetIndex = itemKeys.indexOf("post-$targetId")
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
        else jumpToPost(target, initialHeadingIndex, record = false)
    }

    // Restore the list anchor before recording the next jump.
    val missingPostMessage = stringResource(R.string.failure_post_not_found)
    LaunchedEffect(timelinePostId) {
        val targetId = timelinePostId ?: return@LaunchedEffect
        snapshotFlow { state.layoutInfo.visibleItems.isNotEmpty() }.first { it }
        onTimelinePostConsumed()
        val target = visiblePosts.firstOrNull { it.id == targetId }
        if (target == null) longPressFeedback = missingPostMessage
        else jumpToPost(target)
    }

    // Opening the menu scrolls to the top. Use the last settled paragraph.
    val activeScreen = LocalScreenIsActive.current
    LaunchedEffect(activeScreen, mainPost?.id) {
        if (!activeScreen || !fromReader) return@LaunchedEffect
        fromReader = false
        if (mainPost != null && resumeBlock >= 0) {
            val index = itemKeys.indexOf("post-${mainPost.id}")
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
            val location = readingPosition() ?: return@collect
            if (!state.isScrollInProgress && location.key == "post-${mainPost.id}" && mainDocument.blockIndex >= 0) {
                resumeBlock = mainDocument.blockIndex
                resumeFraction = mainDocument.blockFraction
                resumeOffset = location.scrollOffset
                resumeTop = location.top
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
                            if (saved) LocalForumStore.removeTopicBookmark(topicId)
                            else LocalForumStore.saveTopicBookmark(topicId)
                        },
                    ),
                    IconAction(
                        icon = Icons.Rounded.Share,
                        label = context.getString(if (LocalForumStore.sharedTopics.containsKey(topicId)) R.string.topic_shared else R.string.topic_share),
                        onClick = {
                            LocalForumStore.sharedTopics[topicId] = context.getString(R.string.time_just_now)
                            Toast.makeText(context, context.getString(R.string.topic_share_ready, topicId), Toast.LENGTH_SHORT).show()
                        },
                    ),
                    mainPost?.takeIf { it.markdown.isNotBlank() }?.let { post ->
                        IconAction(Icons.AutoMirrored.Rounded.MenuBook, context.getString(R.string.reader_mode)) {
                            fromReader = true
                            onOpenReader(post.id, resumeBlock, resumeFraction)
                        }
                    },
                    IconAction(Icons.Rounded.Build, context.getString(R.string.tools_tool_title)) {
                        onOpenTools(currentVisiblePostId(), activeFilter, activeSearch)
                    },
                    IconAction(Icons.Rounded.MoreHoriz, context.getString(R.string.topic_more_actions)) { onOpenPostActions(0L) },
                ),
            ) { spec ->
                item(key = "topic-info-${detail.id}") {
                    TopicInfoCard(
                        detail = detail,
                        solvedCount = acceptedCount,
                        spec = spec,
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
                    item(key = "post-${mainPost.id}") {
                        val container = LocalPinnableContainer.current
                        if (keepMainForReturn && container != null) {
                            DisposableEffect(container) {
                                val handle = container.pin()
                                onDispose { handle.release() }
                            }
                        }
                        CompositionLocalProvider(LocalReadingDocument provides mainDocument) {
                            PostCard(
                                post = mainPost,
                                transformationSpec = spec,
                                startExpanded = true,
                                onReply = if (canReply) {
                                    { openReply(mainPost.author, mainPost.id) }
                                } else {
                                    null
                                },
                                editingBoost = boostTargetId == mainPost.id,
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
            detail.poll?.let { poll ->
                item(key = "poll-${topicId}") {
                    PollCard(topicId = topicId, poll = poll, spec = spec)
                }
            }
            item(key = "replies-header", contentType = repliesHeader) {
                val jump = displayedReplies.firstOrNull()?.let { first ->
                    Modifier.clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.topic_jump_first_reply),
                    ) { jumpToPost(first) }
                } ?: Modifier
                SectionHeader(
                    spec,
                    context.getString(R.string.topic_replies_count, filteredReplies.size),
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
            if (displayedReplies.isEmpty()) {
                item(key = "empty-replies") {
                    EmptyState(spec, Icons.AutoMirrored.Rounded.Comment, context.getString(
                        if (activeFilter != "all" || activeSearch.isNotBlank()) R.string.list_filter_empty else R.string.topic_no_replies,
                    ))
                }
            }
            items(displayedReplies, key = { "post-${it.id}" }) { post ->
                val answer = detail.qaMode && view.isTopLevel(post)
                PostCard(
                    post = post,
                    transformationSpec = spec,
                    onReply = if (canReply) {
                        { openReply(post.author, post.id) }
                    } else {
                        null
                    },
                    editingBoost = boostTargetId == post.id,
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
                    answerScore = if (answer) LocalForumStore.answerScore(post) else null,
                    myAnswerVote = LocalForumStore.answerVotes[post.id] ?: 0,
                    onAnswerVoteClick = if (answer) {
                        { answerVoteTarget = post }
                    } else {
                        null
                    },
                )
            }
            if (related.isNotEmpty()) {
                item(key = "related-header") { SectionHeader(spec, context.getString(R.string.topic_more_topics)) }
                items(related, key = { "related-${it.id}" }) { topic ->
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
                    // Start the timeout after the pill finishes entering.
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
                            onOpenTimeline(
                                currentVisiblePostId(),
                                activeFilter,
                                activeSearch,
                            )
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
        val ownTopic = detail.author.equals(currentUsername, ignoreCase = true)
        val reportedTopic = LocalForumStore.reportedTopics.containsKey(topicId)
        val blockedAuthor = AppPreferences.isBlockedUser(detail.author)
        val actions = buildList {
            add(
                DialogAction(Icons.Rounded.ContentCopy, context.getString(R.string.topic_copy_title), context.getString(R.string.topic_copy_title_desc)) {
                    longPressFeedback = context.getString(R.string.topic_title_copied)
                },
            )
            if (ownTopic) {
                add(
                    DialogAction(Icons.Rounded.Delete, context.getString(R.string.topic_delete), context.getString(R.string.topic_delete_desc), destructive = true) {
                        deleteTargetTopic = true
                    },
                )
            } else {
                add(
                    DialogAction(
                        Icons.Rounded.Gavel,
                        context.getString(if (reportedTopic) R.string.topic_report_again else R.string.topic_report),
                        context.getString(R.string.topic_report_desc),
                    ) {
                        LocalForumStore.reportedTopics[topicId] = context.getString(R.string.topic_reported_state)
                        longPressFeedback = context.getString(R.string.topic_reported_feedback)
                    },
                )
                add(
                    DialogAction(
                        Icons.Rounded.Block,
                        context.getString(if (blockedAuthor) R.string.topic_unblock_user else R.string.topic_block_user, detail.author),
                        context.getString(R.string.topic_block_desc),
                        destructive = !blockedAuthor,
                    ) {
                        AppPreferences.setUserBlocked(detail.author, !blockedAuthor)
                        longPressFeedback = context.getString(if (blockedAuthor) R.string.topic_unblocked_feedback else R.string.topic_blocked_feedback)
                    },
                )
            }
        }
        ActionMenu(
            visible = true,
            title = context.getString(R.string.topic_panel_title),
            onDismiss = { longPressedHeader = false },
            actions = actions,
        )
    }
    selectedPostForAction?.let { post ->
        PostActionsDialog(
            post = post,
            topicId = topicId,
            topicTitle = detail.title,
            canReply = canReply,
            onDismiss = { selectedPostForAction = null },
            onReply = { target -> openReply(target.author, target.id) },
            onMore = { postId -> onOpenPostActions(postId) },
            onDeleteRequest = { target -> deleteTargetPost = target },
            onFeedback = { message -> longPressFeedback = message },
            onOpenUser = onOpenUser,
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
                LocalForumStore.deletedPosts[post.id] = context.getString(R.string.topic_deleted_state)
                deleteTargetPost = null
                longPressFeedback = context.getString(R.string.topic_post_deleted_feedback)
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
                LocalForumStore.deletedTopics[topicId] = context.getString(R.string.topic_deleted_state)
                deleteTargetTopic = false
                onBack?.invoke()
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
            onDismiss = { showQuickReply = false },
            onSend = { content ->
                extraPosts.add(
                    TopicPost(
                        id = detail.id * 100 + 100 + extraPosts.size,
                        author = currentUsername,
                        floor = (visiblePosts.maxOfOrNull { it.floor } ?: 1) + 1,
                        time = context.getString(R.string.time_just_now),
                        markdown = content,
                    ),
                )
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
    if (showPendingDialog) {
        val exit = rememberDialogExit(
            onDismissRequest = { showPendingDialog = false },
            onConfirm = { showPendingDialog = false },
        )
        LongPressMenuPage(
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
                            PostAuthorRow(
                                author = pending.author,
                                time = pending.time + if (pending.floorHint.isNotBlank()) " · ${pending.floorHint}" else "",
                            )
                            Text(
                                text = pending.markdown.replace(Regex("[`*>#]"), "").trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                item(key = "pending-withdraw-${pending.id}") {
                    LongPressMenuButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Delete,
                        label = context.getString(R.string.topic_pending_withdraw),
                        destructive = true,
                        onClick = {
                            LocalForumStore.withdrawnPendingPosts[pending.id] = true
                            longPressFeedback = context.getString(R.string.topic_pending_withdrawn)
                        },
                    )
                }
            }
        }
    }
    answerVoteTarget?.let { target ->
        val myVote = LocalForumStore.answerVotes[target.id] ?: 0
        AnswerVoteDialog(
            post = target,
            score = LocalForumStore.answerScore(target),
            myVote = myVote,
            onVote = { vote ->
                LocalForumStore.setAnswerVote(target.id, if (vote == myVote) 0 else vote)
                answerVoteTarget = null
            },
            onDismiss = { answerVoteTarget = null },
        )
    }
}

@Composable
internal fun PostActionsDialog(
    post: TopicPost,
    onDismiss: () -> Unit,
    onReply: (TopicPost) -> Unit,
    onMore: (Long) -> Unit,
    onDeleteRequest: (TopicPost) -> Unit,
    onFeedback: (String) -> Unit,
    onAuthorBlocked: (() -> Unit)? = null,
    onOpenUser: (String) -> Unit = {},
    topicId: Long = 0L,
    topicTitle: String = "",
    canReply: Boolean,
) {
    val context = rememberAppContext()
    val myReaction = LocalForumStore.postReactions[post.id]
    val myReactionLabel = myReaction?.let { reactionLabel(it) }
    val isOwn = post.author.equals(LocalForumStore.currentUsername, ignoreCase = true)
    val blocked = AppPreferences.isBlockedUser(post.author)
    val reactionGroups = LocalForumStore.postReactionGroups(post)
    val reactionUserTotal = reactionUserCount(reactionGroups)
    val isMainFloor = post.floor == 1
    val floorBookmark = if (isMainFloor) null else LocalForumStore.postBookmark(topicId, post.id)
    var menuVisible by remember(post.id) { mutableStateOf(true) }
    var showReactionPicker by remember(post.id) { mutableStateOf(false) }
    var showReactionUsers by remember(post.id) { mutableStateOf(false) }
    var showNoteEditor by remember(post.id) { mutableStateOf(false) }
    val noteInput = rememberSaveable(post.id, saver = TextFieldState.Saver) { TextFieldState() }
    if (showReactionPicker) {
        EmojiReactionPicker(
            highlightedEmojis = setOfNotNull(myReaction),
            onEmojiSelected = { emoji ->
                LocalForumStore.togglePostReaction(post.id, emoji)
                showReactionPicker = false
                onDismiss()
            },
            onDismiss = {
                showReactionPicker = false
                onDismiss()
            },
        )
        return
    }
    if (showReactionUsers) {
        ReactionUsersDialog(
            groups = reactionGroups,
            initialEmoji = null,
            onDismiss = { showReactionUsers = false },
            onOpenUser = { username ->
                showReactionUsers = false
                onDismiss()
                onOpenUser(username)
            },
        )
        return
    }
    if (showNoteEditor) {
        val exit = rememberDialogExit(
            onDismissRequest = { showNoteEditor = false },
            onConfirm = { showNoteEditor = false },
        )
        LongPressMenuPage(
            title = context.getString(R.string.topic_floor_bookmark_title),
            message = context.getString(R.string.topic_floor_author, post.floor, post.author),
            onDismissRequest = exit.cancel,
            modifier = exit.modifier,
        ) { spec ->
            item(key = "note-input") {
                BasicTextField(
                    state = noteInput,
                    inputTransformation = InputTransformation.maxLengthTrim(80),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(8.dp),
                    decorator = { field ->
                        if (noteInput.text.isEmpty()) {
                            Text(context.getString(R.string.topic_note_placeholder), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        field()
                    },
                )
            }
            item(key = "note-save") {
                LongPressMenuButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.Bookmark,
                    label = context.getString(R.string.topic_save),
                    onClick = {
                        LocalForumStore.setPostBookmark(
                            topicId = topicId,
                            postId = post.id,
                            floor = post.floor,
                            author = post.author,
                            topicTitle = topicTitle,
                            note = noteInput.text.toString(),
                        )
                        exit.confirm()
                        onDismiss()
                        onFeedback(context.getString(R.string.topic_floor_bookmarked, post.floor))
                    },
                )
            }
        }
        return
    }
    if (!menuVisible) {
        LaunchedEffect(post.id) { onDismiss() }
        return
    }
    val actions = buildList {
        add(
            DialogAction(Icons.Rounded.ContentCopy, context.getString(R.string.topic_copy_body), context.getString(R.string.topic_copy_body_desc)) {
                onFeedback(context.getString(R.string.topic_body_copied))
            },
        )
        if (!AppPreferences.showPostActions) {
            add(
                DialogAction(
                    Icons.AutoMirrored.Rounded.Reply,
                    if (!canReply) context.getString(R.string.topic_reply_closed) else context.getString(R.string.topic_reply_user, post.author),
                    if (!canReply) context.getString(R.string.topic_reply_closed_desc) else context.getString(R.string.topic_reply_desc),
                    enabled = canReply,
                ) {
                    onReply(post)
                },
            )
            if (AppPreferences.loggedIn && !isOwn && myReaction == null) {
                add(DialogAction(Icons.Rounded.FavoriteBorder, context.getString(R.string.topic_like)) {
                    LocalForumStore.togglePostReaction(post.id, HeartReaction)
                })
            }
        }
        if (!isMainFloor && floorBookmark == null) {
            add(
                DialogAction(
                    Icons.Rounded.BookmarkBorder,
                    context.getString(R.string.topic_bookmark_floor),
                    context.getString(R.string.topic_bookmark_floor_desc, post.floor),
                ) {
                    noteInput.setTextAndPlaceCursorAtEnd("")
                    showNoteEditor = true
                },
            )
        } else if (floorBookmark != null) {
            add(
                DialogAction(
                    Icons.Rounded.Edit,
                    context.getString(R.string.topic_edit_note),
                    if (floorBookmark.note.isBlank()) context.getString(R.string.topic_note_empty)
                    else context.getString(R.string.topic_note_current, floorBookmark.note),
                ) {
                    noteInput.setTextAndPlaceCursorAtEnd(floorBookmark.note)
                    showNoteEditor = true
                },
            )
            add(
                DialogAction(
                    Icons.Rounded.Bookmark,
                    context.getString(R.string.topic_unbookmark_floor),
                    context.getString(R.string.topic_unbookmark_floor_desc, post.floor),
                    destructive = true,
                ) {
                    LocalForumStore.removePostBookmark(topicId, post.id)
                    onFeedback(context.getString(R.string.topic_unbookmark_floor_feedback))
                },
            )
        }
        if (!AppPreferences.showPostActions && AppPreferences.loggedIn) {
            if (!isOwn) {
                add(
                    DialogAction(
                        Icons.Rounded.AddReaction,
                        if (myReactionLabel != null) context.getString(R.string.topic_change_reaction, myReactionLabel)
                        else context.getString(R.string.topic_reaction),
                        context.getString(R.string.topic_reaction_desc),
                    ) {
                        showReactionPicker = true
                    },
                )
            }
            if (reactionUserTotal > 0) {
                add(
                    DialogAction(
                        Icons.Rounded.EmojiEmotions,
                        context.getString(R.string.topic_view_reactions, reactionUserTotal),
                        context.getString(R.string.topic_view_reactions_desc),
                    ) {
                        showReactionUsers = true
                    },
                )
            }
            if (!isOwn && myReactionLabel != null) {
                add(
                    DialogAction(
                        Icons.Rounded.AddReaction,
                        context.getString(R.string.topic_remove_reaction, myReactionLabel),
                        context.getString(R.string.topic_remove_reaction_desc),
                    ) {
                        LocalForumStore.removePostReaction(post.id)
                        onFeedback(context.getString(R.string.topic_reaction_removed))
                    },
                )
            }
        }
        if (isOwn) {
            add(
                DialogAction(
                    Icons.Rounded.Delete,
                    context.getString(R.string.topic_delete_post),
                    context.getString(R.string.topic_delete_desc),
                    destructive = true,
                ) {
                    onDeleteRequest(post)
                },
            )
        } else {
            add(
                DialogAction(
                    Icons.Rounded.Gavel,
                    context.getString(if (LocalForumStore.reportedPosts.containsKey(post.id)) R.string.topic_post_reply_report else R.string.topic_post_report),
                    context.getString(R.string.topic_post_report_desc),
                ) {
                    LocalForumStore.reportedPosts[post.id] = context.getString(R.string.topic_reported_state)
                    onFeedback(context.getString(R.string.topic_post_reported_feedback))
                },
            )
            add(
                DialogAction(
                    Icons.Rounded.Block,
                    context.getString(if (blocked) R.string.topic_post_unblock_user else R.string.topic_post_block_user, post.author),
                    context.getString(R.string.topic_post_block_desc),
                    destructive = !blocked,
                ) {
                    AppPreferences.setUserBlocked(post.author, !blocked)
                    when {
                        blocked -> onFeedback(context.getString(R.string.topic_post_unblocked_feedback, post.author))
                        onAuthorBlocked != null -> onAuthorBlocked()
                        else -> onFeedback(context.getString(R.string.topic_post_blocked_feedback, post.author))
                    }
                },
            )
        }
        add(
            DialogAction(
                Icons.Rounded.MoreHoriz,
                context.getString(R.string.topic_post_more),
                context.getString(R.string.topic_post_more_desc),
            ) {
                onMore(post.id)
            },
        )
    }
    ActionMenu(
        visible = true,
        title = context.getString(R.string.topic_post_actions),
        onDismiss = { menuVisible = false },
        actions = actions,
    )
}

// Topic status
@Composable
private fun TransformingLazyColumnItemScope.TopicStatusNoticeCard(
    detail: TopicDetail,
    pendingPosts: List<PendingPost>,
    spec: TransformationSpec,
    onOpenPending: () -> Unit,
) {
    val context = rememberAppContext()
    ScaledItem(
        transformationSpec = spec,
        modifier = Modifier.minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PostCardDefaults.spacing)) {
            if (detail.closed) {
                Chip(
                    transformationSpec = spec,
                    label = context.getString(R.string.topic_closed),
                    secondaryLabel = context.getString(R.string.topic_closed_desc),
                    icon = Icons.Rounded.Lock,
                    emphasis = ChipEmphasis.ERROR,
                    transformed = false,
                )
            }
            detail.closeAt?.let { closeAt ->
                Chip(
                    transformationSpec = spec,
                    label = context.getString(R.string.topic_auto_close, closeAt),
                    secondaryLabel = context.getString(R.string.topic_auto_close_desc),
                    icon = Icons.Rounded.Schedule,
                    transformed = false,
                )
            }
            detail.slowModeSeconds?.let { seconds ->
                val label = when {
                    seconds >= 60 -> context.getString(R.string.topic_slow_mode_minutes, seconds / 60)
                    else -> context.getString(R.string.topic_slow_mode_seconds, seconds)
                }
                Chip(
                    transformationSpec = spec,
                    label = label,
                    secondaryLabel = context.getString(R.string.topic_slow_mode_desc),
                    icon = Icons.Rounded.Schedule,
                    transformed = false,
                )
            }
            if (pendingPosts.isNotEmpty()) {
                Chip(
                    transformationSpec = spec,
                    label = context.getString(R.string.topic_pending_count, pendingPosts.size),
                    secondaryLabel = context.getString(R.string.topic_pending_visibility),
                    icon = Icons.Rounded.PendingActions,
                    transformed = false,
                )
                CompactChipButton(
                    label = context.getString(R.string.topic_pending_open, pendingPosts.size),
                    onClick = onOpenPending,
                    modifier = Modifier.fillMaxWidth(),
                    emphasis = ChipEmphasis.MEDIUM,
                    height = 36.dp,
                )
            }
        }
    }
}

// Answer voting
@Composable
internal fun AnswerVoteDialog(
    post: TopicPost,
    score: Int,
    myVote: Int,
    onVote: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = rememberAppContext()
    val scheme = MaterialTheme.colorScheme
    val scoreLabel = if (score > 0) "+$score" else score.toString()
    val voteLabel = context.getString(
        when (myVote) {
            1 -> R.string.topic_answer_upvoted
            -1 -> R.string.topic_answer_downvoted
            else -> R.string.topic_answer_no_vote
        },
    )
    val exit = rememberDialogExit(onDismissRequest = onDismiss, onConfirm = onDismiss)
    LongPressMenuPage(
        title = context.getString(R.string.topic_answer_vote),
        message = context.getString(R.string.topic_answer_author_floor, post.author, post.floor),
        onDismissRequest = exit.cancel,
        modifier = exit.modifier,
    ) { spec ->
        item(key = "answer-vote-score") {
            Text(
                text = context.getString(R.string.topic_answer_score, scoreLabel, voteLabel),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        item(key = "answer-vote-up") {
            LongPressMenuButton(
                transformationSpec = spec,
                icon = if (myVote == 1) Icons.Rounded.Check else Icons.Rounded.ThumbUp,
                label = context.getString(if (myVote == 1) R.string.topic_answer_upvoted_cancel else R.string.topic_answer_upvote),
                onClick = {
                    onVote(1)
                    exit.confirm()
                },
            )
        }
        item(key = "answer-vote-down") {
            LongPressMenuButton(
                transformationSpec = spec,
                icon = if (myVote == -1) Icons.Rounded.Check else Icons.Rounded.ThumbDown,
                label = context.getString(if (myVote == -1) R.string.topic_answer_downvoted_cancel else R.string.topic_answer_downvote),
                onClick = {
                    onVote(-1)
                    exit.confirm()
                },
            )
        }
    }
}

// Accepted answers
@Composable
private fun TransformingLazyColumnItemScope.SolutionSummaryCard(
    answers: List<TopicPost>,
    spec: TransformationSpec,
    onOpenAnswer: (TopicPost) -> Unit,
) {
    val context = rememberAppContext()
    var expanded by rememberSaveable(answers.map { it.id }) { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val first = answers.first()
    PostContentCard(
        transformationSpec = spec,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PostCardDefaults.ActionSpacing),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = scheme.primary,
            )
            AutoMarqueeText(
                text = if (expanded) context.getString(R.string.topic_solution_all, answers.size) else context.getString(R.string.topic_solved),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                color = scheme.primary,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            )
            if (answers.size > 1 && !expanded) {
                Badge(
                    text = context.getString(R.string.topic_answer_count, answers.size),
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                )
            }
        }
        AnimatedPostRows(expanded) { showingAll, interactive ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PostCardDefaults.spacing)) {
                if (!showingAll) {
                    SolutionAnswerPreview(first)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PostCardDefaults.ActionSpacing),
                    ) {
                        CompactChipButton(
                            label = context.getString(R.string.topic_expand),
                            onClick = { expanded = true },
                            modifier = Modifier.weight(1f),
                            enabled = interactive,
                            reserveTouchTarget = true,
                            emphasis = ChipEmphasis.MEDIUM,
                        )
                        CompactChipButton(
                            label = context.getString(R.string.topic_jump_floor_n, first.floor),
                            onClick = { onOpenAnswer(first) },
                            modifier = Modifier.weight(1f),
                            enabled = interactive,
                            reserveTouchTarget = true,
                            emphasis = ChipEmphasis.MEDIUM,
                        )
                    }
                } else {
                    answers.forEach { answer ->
                        Column(verticalArrangement = Arrangement.spacedBy(PostCardDefaults.spacing)) {
                            SolutionAnswerPreview(answer)
                            CompactChipButton(
                                label = context.getString(R.string.topic_jump_floor_n, answer.floor),
                                onClick = { onOpenAnswer(answer) },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = interactive,
                                reserveTouchTarget = true,
                                emphasis = ChipEmphasis.MEDIUM,
                            )
                        }
                    }
                    CompactChipButton(
                        label = context.getString(R.string.topic_collapse),
                        onClick = { expanded = false },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = interactive,
                        reserveTouchTarget = true,
                        emphasis = ChipEmphasis.MEDIUM,
                    )
                }
            }
        }
    }
}

@Composable
private fun SolutionAnswerPreview(answer: TopicPost) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        PostAuthorRow(answer)
        AutoMarqueeText(
            text = answer.plainText().ifBlank { stringResource(R.string.post_no_excerpt) },
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            maxLines = 3,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransformingLazyColumnItemScope.TopicInfoCard(
    detail: TopicDetail,
    solvedCount: Int,
    spec: TransformationSpec,
    onLongClick: (() -> Unit)?,
) {
    val context = rememberAppContext()
    val scheme = MaterialTheme.colorScheme
    val longPressActionLabel = stringResource(R.string.topic_info_actions)
    val longPressModifier = if (onLongClick != null) {
        Modifier
            .pointerInput(detail.id) {
                detectTapGestures(onLongPress = { onLongClick() })
            }
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(longPressActionLabel) {
                        onLongClick()
                        true
                    },
                )
            }
    } else {
        Modifier
    }
    ScaledItem(transformationSpec = spec) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ButtonDefaults.shape)
                .background(scheme.surfaceContainer)
                .then(longPressModifier)
                .padding(PostCardDefaults.contentPadding),
            verticalArrangement = Arrangement.spacedBy(PostCardDefaults.spacing),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TopicCategoryTag(detail.category)
                    if (detail.qaMode) {
                        Badge(
                            text = context.getString(R.string.topic_badge_qa),
                            containerColor = scheme.tertiaryContainer,
                            contentColor = scheme.onTertiaryContainer,
                        )
                    }
                }
                if (detail.pinned && AppPreferences.showBadges) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = stringResource(R.string.topic_badge_pinned),
                        modifier = Modifier.size(18.dp),
                        tint = scheme.primary,
                    )
                }
            }
            AutoMarqueeText(
                text = detail.title,
                modifier = Modifier.fillMaxWidth(),
                color = scheme.onSurface,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 3,
            )
            if (detail.tags.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    maxItemsInEachRow = 2,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    detail.tags.forEach { tag ->
                        Badge(
                            text = "#$tag",
                            containerColor = scheme.surfaceContainerHigh,
                            contentColor = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (solvedCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ButtonDefaults.shape)
                        .background(scheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = scheme.onPrimaryContainer,
                    )
                    AutoMarqueeText(
                        text = context.getString(R.string.topic_solved_count, solvedCount),
                        modifier = Modifier.weight(1f),
                        color = scheme.onPrimaryContainer,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickReplyDialog(
    onDismiss: () -> Unit,
    onSend: (String) -> Unit,
) {
    val context = rememberAppContext()
    val replyState = rememberSaveable(saver = TextFieldState.Saver) { TextFieldState() }
    val scheme = MaterialTheme.colorScheme
    val exit = rememberDialogExit(onDismissRequest = onDismiss) {
        val text = replyState.text.toString().trim()
        if (text.isNotEmpty()) {
            onSend(text)
            onDismiss()
        }
    }
    LongPressMenuPage(
        title = context.getString(R.string.topic_quick_reply),
        onDismissRequest = exit.cancel,
        modifier = exit.modifier,
    ) { spec ->
        item(key = "quick-reply-input") {
            BasicTextField(
                state = replyState,
                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 4),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(scheme.surfaceContainer)
                    .padding(10.dp),
                decorator = { field ->
                    if (replyState.text.isEmpty()) {
                        Text(
                            text = context.getString(R.string.composer_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    field()
                },
            )
        }
        item(key = "quick-reply-send") {
            LongPressMenuButton(
                transformationSpec = spec,
                icon = Icons.AutoMirrored.Rounded.Send,
                label = context.getString(R.string.reply_editor_send),
                enabled = replyState.text.isNotBlank(),
                onClick = exit.confirm,
            )
        }
    }
}
