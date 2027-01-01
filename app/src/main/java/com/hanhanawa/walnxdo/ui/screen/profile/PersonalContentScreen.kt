package com.hanhanawa.walnxdo.ui.screen.profile

import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import androidx.compose.material.icons.rounded.BookmarkRemove
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.ui.state.TopicPostView
import com.hanhanawa.walnxdo.ui.state.isVisible
import com.hanhanawa.walnxdo.ui.state.visibleEntries
import com.hanhanawa.walnxdo.ui.component.ActionMenu
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.DialogAction
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.ModuleSwipeActions
import com.hanhanawa.walnxdo.ui.component.OperationList
import com.hanhanawa.walnxdo.ui.component.FeedChip
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.postMetadataStyle
import com.hanhanawa.walnxdo.ui.component.SearchPage
import com.hanhanawa.walnxdo.ui.component.PostExcerpt
import com.hanhanawa.walnxdo.ui.component.ProfilePostChip
import com.hanhanawa.walnxdo.ui.component.TopicLongPressDialog
import com.hanhanawa.walnxdo.ui.component.TopicSummaryBar
import com.hanhanawa.walnxdo.ui.component.pageRetry
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.LocalPostBookmark
import com.hanhanawa.walnxdo.ui.state.message
import com.hanhanawa.walnxdo.ui.state.SearchHistoryState

private enum class BookmarkFilter(@StringRes val labelRes: Int) {
    All(R.string.profile_bookmark_all), Recent(R.string.profile_bookmark_recent), Archived(R.string.profile_bookmark_archived);

    fun accepts(archived: Boolean, savedAt: Long) = when (this) {
        All -> true
        Recent -> !archived && LocalForumStore.isRecentBookmark(savedAt)
        Archived -> archived
    }
}

private fun savedTopics(filter: BookmarkFilter) = LocalForumStore.bookmarkedTopics.keys.mapNotNull { id ->
    if (!filter.accepts(LocalForumStore.isTopicBookmarkArchived(id), LocalForumStore.bookmarkTime(id))) return@mapNotNull null
    LocalForumStore.knownTopics[id]?.takeIf { it.isVisible() }
}.sortedByDescending { LocalForumStore.bookmarkTime(it.id) }

private fun savedFloors(filter: BookmarkFilter) = LocalForumStore.bookmarkedPosts.values
    .filter { filter.accepts(it.archived, it.bookmarkedAt) }
    .sortedByDescending { it.bookmarkedAt }

private fun startOfWeek(): Long = java.util.Calendar.getInstance().apply {
    firstDayOfWeek = java.util.Calendar.MONDAY
    set(java.util.Calendar.DAY_OF_WEEK, firstDayOfWeek)
    set(java.util.Calendar.HOUR_OF_DAY, 0)
    set(java.util.Calendar.MINUTE, 0)
    set(java.util.Calendar.SECOND, 0)
    set(java.util.Calendar.MILLISECOND, 0)
}.timeInMillis

@Composable
private fun TransformingLazyColumnItemScope.PersonalSwipeRow(
    spec: TransformationSpec,
    state: TransformingLazyColumnState,
    action: IconAction?,
    content: @Composable (transformed: Boolean) -> Unit,
) {
    if (action == null) return content(true)
    ModuleSwipeActions(spec, state.isScrollInProgress, action, revealOnLongPress = false) {
        content(false)
    }
}

@Composable
private fun TransformingLazyColumnItemScope.FloorBookmarkCard(
    spec: TransformationSpec,
    bookmark: LocalPostBookmark,
    transformed: Boolean,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
) {
    val context = rememberAppContext()
    val title = LocalForumStore.knownTopics[bookmark.topicId]?.title
        ?: bookmark.topicTitle.ifBlank { context.getString(R.string.profile_topic_id_fallback, bookmark.topicId) }
    FeedChip(
        label = bookmark.author.ifBlank { title },
        transformed = transformed,
        author = bookmark.author,
        transformationSpec = spec,
        openLabel = context.getString(R.string.profile_open_reply),
        actionsLabel = context.getString(R.string.tools_post_actions),
        onClick = onClick,
        onLongClick = onLongClick,
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PostExcerpt(bookmark.topicId, bookmark.floor, bookmark.excerpt, stringResource(R.string.post_no_excerpt))
            AutoMarqueeText(
                text = context.getString(R.string.composer_floor_label, title, bookmark.floor),
                style = MaterialTheme.typography.postMetadataStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (bookmark.note.isNotBlank()) {
                Text(
                    text = context.getString(R.string.profile_note, bookmark.note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

enum class PersonalListKind(@StringRes val titleRes: Int) {
    Bookmarks(R.string.home_menu_bookmarks),
    Drafts(R.string.home_menu_drafts),
    History(R.string.home_menu_history),
    Following(R.string.home_menu_following),
}

@Composable
internal fun PersonalContentScreen(
    kind: String,
    request: ForumRequest?,
    onOpenTopic: (Long) -> Unit,
    onOpenTopicPost: (Long, Long) -> Unit = { topicId, _ -> onOpenTopic(topicId) },
    onOpenDraft: (String) -> Unit = {},
    onNewDraft: () -> Unit,
    onBack: (() -> Unit)? = null,
) = key(kind, LocalForumStore.currentUser?.id) {
    val writer = LocalForumActions.current
    val context = rememberAppContext()
    val type = PersonalListKind.entries.firstOrNull { it.name == kind } ?: PersonalListKind.Bookmarks
    val isDrafts = type == PersonalListKind.Drafts
    val isBookmarks = type == PersonalListKind.Bookmarks
    val typeTitle = context.getString(type.titleRes)
    val filterLabels = when (type) {
        PersonalListKind.Bookmarks -> BookmarkFilter.entries.map { context.getString(it.labelRes) }
        PersonalListKind.History -> listOf(
            context.getString(R.string.profile_history_all),
            context.getString(R.string.profile_history_week),
            context.getString(R.string.profile_history_earlier),
        )
        PersonalListKind.Following -> listOf(
            context.getString(R.string.profile_following_all),
            context.getString(R.string.profile_following_topics),
            context.getString(R.string.profile_following_replies),
        )
        else -> listOf(context.getString(R.string.profile_all))
    }
    var filterIndex by rememberSaveable(type.name) { mutableIntStateOf(0) }
    var query by rememberSaveable(type.name) { mutableStateOf("") }
    val choices = filterLabels.mapIndexed { index, label -> index.toString() to label }
    val personalSearchHistory = remember(type) { SearchHistoryState() }
    var confirmClear by rememberSaveable(type.name) { mutableStateOf(false) }
    var deleteVisit by remember(type) { mutableStateOf<TopicSummary?>(null) }
    val listState = rememberTransformingLazyColumnState()
    val history = LocalForumStore.browsingHistory
    val weekStart = remember { startOfWeek() }
    val followed = LocalForumStore.followingUsers
    var selectedFloor by remember(type) { mutableStateOf<LocalPostBookmark?>(null) }
    val following = if (type == PersonalListKind.Following) {
        LocalForumStore.followingFeed.visibleEntries().filter { followed[it.post.author] == true }
    } else emptyList()
    val firstPosts = following.filter { it.post.floor == 1 }.associateBy { it.topic.id }
    val replies = if (type == PersonalListKind.Following && filterIndex != 1) {
        val remote = following.filter { it.post.floor > 1 }.map { it.topic to it.post }
        val local = LocalForumStore.topicDetails.values.flatMap { detail ->
            if (detail.isPrivateMessage) return@flatMap emptyList()
            val topic = LocalForumStore.knownTopics[detail.id]?.takeIf { it.isVisible() } ?: return@flatMap emptyList()
            TopicPostView(detail).replies.filter { followed[it.author] == true }.map { topic to it }
        }
        (remote + local).distinctBy { it.second.id }
    } else emptyList()
    var longPressedTopic by remember(type) { mutableStateOf<TopicSummary?>(null) }
    val serverDrafts = when {
        !isDrafts || LocalForumStore.currentUser == null -> emptyList()
        query.isBlank() -> LocalForumStore.serverDrafts
        else -> LocalForumStore.serverDrafts.filter {
            it.title.contains(query, ignoreCase = true) || it.body.contains(query, ignoreCase = true)
        }
    }
    val displayState = if (isDrafts && query.isNotBlank()) key(query) { rememberTransformingLazyColumnState() } else listState

    val term = query.trim()
    val topics = when (type) {
        PersonalListKind.Bookmarks -> savedTopics(BookmarkFilter.entries[filterIndex])
        PersonalListKind.Drafts -> emptyList()
        PersonalListKind.History -> {
            val local = history.toList().sortedByDescending { it.second }
            (local + LocalForumStore.serverHistory).distinctBy { it.first }.mapNotNull { (id, visited) ->
                if (filterIndex == 1 && (visited == null || visited < weekStart)) return@mapNotNull null
                if (filterIndex == 2 && (visited == null || visited >= weekStart)) return@mapNotNull null
                LocalForumStore.knownTopics[id]?.takeIf { it.isVisible() }
            }
        }
        PersonalListKind.Following -> {
            val local = LocalForumStore.knownTopics.values.filter {
                followed[it.author] == true && it.isVisible() && LocalForumStore.topicDetails[it.id]?.isPrivateMessage != true
            }
            if (filterIndex == 2) emptyList() else (firstPosts.values.map { it.topic } + local).distinctBy { it.id }
        }
    }.filter {
        term.isEmpty() || it.title.contains(term, true) || it.author.contains(term, true) ||
            (isBookmarks && LocalForumStore.bookmarkedTopics[it.id].orEmpty().contains(term, true))
    }
    val floorBookmarks = if (isBookmarks) {
        savedFloors(BookmarkFilter.entries[filterIndex])
            .filter { it.postId !in LocalForumStore.deletedPosts && LocalForumStore.knownTopics[it.topicId]?.isVisible() == true }
            .filterNot { bookmark ->
                if (!AppPreferences.filterReplies) return@filterNot false
                if (AppPreferences.isAuthorFiltered(bookmark.author)) return@filterNot true
                if (!AppPreferences.keywordFilterEnabled) return@filterNot false
                val post = LocalForumStore.topicDetails[bookmark.topicId]?.posts?.find { it.id == bookmark.postId }
                AppPreferences.keywordMatches(post?.markdown ?: bookmark.excerpt)
            }
            .filter { bm ->
                term.isEmpty() || bm.topicTitle.contains(term, true) || bm.author.contains(term, true) || bm.note.contains(term, true)
            }
    } else {
        emptyList()
    }

    val canSearch = isDrafts || isBookmarks || type == PersonalListKind.History
    val searchTitle = context.getString(when (type) {
        PersonalListKind.History -> R.string.profile_search_history
        PersonalListKind.Drafts -> R.string.profile_search_drafts
        else -> R.string.profile_search_bookmarks
    })
    val filterTitle = context.getString(when (type) {
        PersonalListKind.History -> R.string.profile_time_range
        PersonalListKind.Following -> R.string.following_filter
        else -> R.string.bookmark_filter
    })
    val filtered = query.isNotEmpty() || filterIndex != 0
    val heading = listOfNotNull(typeTitle, filterLabels[filterIndex].takeIf { filterIndex != 0 }, query.takeIf { it.isNotEmpty() }).joinToString(" · ")
    deleteVisit?.let { topic ->
        ConfirmDialog(
            visible = true,
            title = context.getString(R.string.history_remove),
            subject = topic.title,
            message = context.getString(R.string.history_remove_hint),
            destructive = true,
            onDismiss = { deleteVisit = null },
            onConfirm = {
                LocalForumStore.removeVisits(setOf(topic.id))
                deleteVisit = null
            },
        )
    }
    ConfirmDialog(
        visible = confirmClear,
        title = context.getString(R.string.profile_clear_history),
        message = context.getString(R.string.history_clear_confirmation),
        destructive = true,
        onDismiss = { confirmClear = false },
        onConfirm = {
            LocalForumStore.removeVisits(LocalForumStore.serverHistory.mapTo(history.keys.toMutableSet()) { it.first })
            AppPreferences.saveReadingPosition(LocalForumStore.currentUser?.id, null)
            filterIndex = 0
            query = ""
            confirmClear = false
        },
    )
    SubNavigation { page, open, back ->
        if (isDrafts && page.startsWith("remote:")) {
            val draft = LocalForumStore.serverDrafts.firstOrNull { "remote:${it.key}" == page }
            if (draft == null) return@SubNavigation LaunchedEffect(page) { back() }
            return@SubNavigation ForumDraftPreview(draft, back, onOpenDraft)
        }
        if (page == "search") {
            SearchPage(
                title = searchTitle,
                history = personalSearchHistory,
                initialQuery = query,
                allowEmptyQuery = query.isNotBlank(),
                onBack = back,
                onSearch = { value ->
                    query = value
                    back()
                },
            )
            return@SubNavigation
        }
        if (page == "contentFilter") {
            ChoicePage(filterTitle, choices, filterIndex.toString(), back) {
                filterIndex = it.toInt()
                if (filterIndex == 0) query = ""
                back()
            }
            return@SubNavigation
        }
        val actions = buildList {
            if (canSearch) add(IconAction(Icons.Rounded.Search, searchTitle) { open("search") })
            if (isDrafts && writer.canCreateTopic) {
                add(IconAction(Icons.Rounded.Edit, context.getString(R.string.forum_new_draft), onNewDraft))
            }
            if (filterLabels.size > 1) {
                add(IconAction(Icons.Rounded.FilterList, filterTitle) { open("contentFilter") })
            }
            if (type == PersonalListKind.Bookmarks && request != null) {
                add(IconAction(Icons.Rounded.Refresh, context.getString(R.string.ops_refresh), request::refresh, enabled = !request.refreshing))
            }
            if (type == PersonalListKind.History) {
                add(IconAction(
                    Icons.Rounded.Delete, context.getString(R.string.profile_clear_history),
                    onClick = { confirmClear = true },
                    enabled = history.isNotEmpty() || LocalForumStore.serverHistory.isNotEmpty(), destructive = true,
                ))
            }
        }
        val hasContent = topics.isNotEmpty() || replies.isNotEmpty() || floorBookmarks.isNotEmpty() || serverDrafts.isNotEmpty()
        if (request.showLoadFailure(onBack, hasContent)) return@SubNavigation
        OperationList(
            menuKey = "personal-${type.name}",
            pageTitle = heading,
            onBack = onBack,
            listState = displayState,
            actions = actions,
            isLoading = request?.pageLoading(hasContent) == true,
            isRefreshing = request?.refreshing == true,
            onEndReached = request?.onNextPage.takeUnless { isDrafts && filtered },
            descriptions = buildMap {
                put(filterTitle, filterLabels[filterIndex])
                if (query.isNotBlank()) put(searchTitle, query)
            },
        ) { spec ->
            if (isDrafts) {
                if (serverDrafts.isEmpty() && request?.showEmpty != false) {
                    item {
                        EmptyState(
                            spec, Icons.Rounded.Drafts,
                            context.getString(if (filtered) R.string.list_filter_empty else R.string.profile_no_drafts),
                            hint = if (filtered) context.getString(R.string.list_filter_empty_hint) else null,
                        )
                    }
                }
                forumDraftItems(spec, serverDrafts, open, displayState.takeIf { writer.writable }, showCategory = !filtered)
            }
            if (!isDrafts) {
                if (topics.isEmpty() && floorBookmarks.isEmpty() && replies.isEmpty() && request?.showEmpty != false) {
                    item {
                        EmptyState(
                            transformationSpec = spec,
                            icon = when (type) {
                                PersonalListKind.Bookmarks -> Icons.Rounded.Bookmark
                                PersonalListKind.Drafts -> Icons.Rounded.Drafts
                                PersonalListKind.History -> Icons.Rounded.History
                                PersonalListKind.Following -> Icons.Rounded.People
                            },
                            text = when {
                                filtered -> context.getString(R.string.list_filter_empty)
                                isBookmarks -> context.getString(R.string.profile_no_bookmarks)
                                else -> context.getString(R.string.profile_empty_item, typeTitle)
                            },
                            hint = if (filtered) context.getString(R.string.list_filter_empty_hint) else null,
                        )
                    }
                } else {
                    items(topics, key = { "${type.name}-${it.id}" }) { topic ->
                        if (type == PersonalListKind.Following) {
                            FeedChip(
                                label = topic.author,
                                author = topic.author,
                                transformationSpec = spec,
                                onClick = { onOpenTopic(topic.id) },
                                onLongClick = { longPressedTopic = topic },
                            ) {
                                val excerpt = topic.excerpt.ifBlank { firstPosts[topic.id]?.post?.markdown.orEmpty() }
                                PostExcerpt(topic.id, 1, excerpt, topic.title, Modifier.weight(1f))
                            }
                            return@items
                        }
                        val remove = when {
                            type == PersonalListKind.History -> IconAction(
                                Icons.Rounded.Delete, context.getString(R.string.delete),
                                onClick = { deleteVisit = topic }, destructive = true,
                            )
                            writer.writable -> IconAction(
                                Icons.Rounded.BookmarkRemove, context.getString(R.string.topic_bookmark_remove),
                                onClick = { if (topic.id in LocalForumStore.bookmarkedTopics) writer.topicBookmark(topic.id) },
                            )
                            else -> null
                        }
                        PersonalSwipeRow(spec, displayState, remove) { transformed ->
                            TopicSummaryBar(
                                topic = topic,
                                transformationSpec = spec,
                                transformed = transformed,
                                showCategory = !filtered,
                                onClick = { onOpenTopic(topic.id) },
                                onLongClick = { longPressedTopic = topic },
                                note = LocalForumStore.bookmarkedTopics[topic.id]?.takeIf { isBookmarks && it.isNotBlank() },
                            )
                        }
                    }
                }
                if (type == PersonalListKind.Bookmarks && floorBookmarks.isNotEmpty()) {
                    item(key = "personal-floor-bookmarks-title") {
                        ScaledItem(transformationSpec = spec) {
                            Text(
                                text = context.getString(R.string.profile_floor_bookmarks, floorBookmarks.size),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    items(floorBookmarks, key = { "personal-floor-bookmark-${it.topicId}-${it.postId}" }) { bm ->
                        val remove = IconAction(
                            Icons.Rounded.BookmarkRemove, context.getString(R.string.topic_bookmark_remove),
                            onClick = { writer.removeFloor(bm.topicId, bm.postId) },
                        ).takeIf { writer.writable }
                        PersonalSwipeRow(spec, displayState, remove) { transformed ->
                            FloorBookmarkCard(spec, bm, transformed, onLongClick = { selectedFloor = bm }) {
                                onOpenTopicPost(bm.topicId, bm.postId)
                            }
                        }
                    }
                }
            }
            items(replies, key = { (topic, post) -> "following-${topic.id}-${post.id}" }) { (topic, post) ->
                ProfilePostChip(
                    topic = topic,
                    post = post,
                    transformationSpec = spec,
                    onClick = { onOpenTopicPost(topic.id, post.id) },
                    onLongClick = { longPressedTopic = topic },
                )
            }
            // Searching only covers cloud pages already loaded for this account.
            if (!isDrafts || !filtered) pageRetry(spec, request)
        }
    }
    longPressedTopic?.let { topic ->
        TopicLongPressDialog(
            topic = topic,
            onDismiss = { longPressedTopic = null },
        )
    }
    selectedFloor?.let { bm ->
        ActionMenu(
            visible = true, title = context.getString(R.string.tools_post_actions), onDismiss = { selectedFloor = null },
            actions = listOfNotNull(
                DialogAction(
                    icon = if (bm.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    label = context.getString(if (bm.archived) R.string.bookmark_restore else R.string.bookmark_archive),
                ) { LocalForumStore.setPostBookmarkArchived(bm.topicId, bm.postId, !bm.archived) },
                DialogAction(Icons.Rounded.BookmarkRemove, context.getString(R.string.topic_bookmark_remove)) {
                    writer.removeFloor(bm.topicId, bm.postId)
                }.takeIf { writer.writable },
            ),
        )
    }
}
