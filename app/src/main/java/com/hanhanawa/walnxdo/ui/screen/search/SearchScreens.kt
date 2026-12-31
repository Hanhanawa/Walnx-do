package com.hanhanawa.walnxdo.ui.screen.search

import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.ForumEntry
import com.hanhanawa.walnxdo.ui.state.TopicPostView
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.ui.state.isVisible
import com.hanhanawa.walnxdo.model.plainText
import com.hanhanawa.walnxdo.ui.state.visibleEntries
import com.hanhanawa.walnxdo.ui.component.ActionMenu
import com.hanhanawa.walnxdo.ui.component.DialogAction
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.OperationList
import com.hanhanawa.walnxdo.ui.component.ProfilePostChip
import com.hanhanawa.walnxdo.ui.component.SearchPage
import com.hanhanawa.walnxdo.ui.component.TopicLongPressDialog
import com.hanhanawa.walnxdo.ui.component.TopicSummaryBar
import com.hanhanawa.walnxdo.ui.component.UserFeedChip
import com.hanhanawa.walnxdo.ui.component.pageRetry
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.SearchHistoryState

@Composable
internal fun SearchScreen(
    history: SearchHistoryState,
    onBack: () -> Unit,
    onOpenResults: (String) -> Unit,
) {
    SearchPage(
        title = stringResource(R.string.search_page_title),
        history = history,
        initialQuery = "",
        onBack = onBack,
        onSearch = onOpenResults,
    )
}

@Composable
internal fun SearchResultsScreen(
    query: String,
    request: ForumRequest,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenTopic: (Long) -> Unit,
    onOpenTopicPost: (Long, Long) -> Unit,
    onOpenUser: (String) -> Unit = {},
) {
    val writer = LocalForumActions.current
    var selectedUser by remember(query) { mutableStateOf<String?>(null) }
    val listState = rememberTransformingLazyColumnState()
    var longPressedTopic by remember { mutableStateOf<TopicSummary?>(null) }

    val keyword = query.trim()
    val remote = LocalForumStore.searches[keyword]
    val matches by remember(remote) { derivedStateOf { remote?.entries.orEmpty().visibleEntries() } }
    val visibleTopics by remember { derivedStateOf { LocalForumStore.topics.filter(TopicSummary::isVisible) } }
    val localTopics = remember(keyword, visibleTopics) {
        if (keyword.isEmpty()) emptyList() else visibleTopics.filter { topic ->
            topic.title.contains(keyword, true) ||
                topic.excerpt.contains(keyword, true) ||
                topic.category.contains(keyword, true) ||
                topic.author.contains(keyword, true)
        }
    }
    val localPosts by remember(keyword) {
        derivedStateOf {
            if (keyword.isEmpty()) return@derivedStateOf emptyList()
            visibleTopics.flatMap { topic ->
                val detail = LocalForumStore.topicDetails[topic.id] ?: return@flatMap emptyList()
                val view = TopicPostView(detail)
                view.replies.asSequence()
                    .filter { it.author.contains(keyword, true) || it.plainText().contains(keyword, true) }
                    .take(2)
                    .map { ForumEntry(topic, it) }
                    .toList()
            }
        }
    }
    val topicResults = remember(matches, localTopics) {
        (matches.filter { it.post.floor == 1 }.map { it.topic } + localTopics).distinctBy { it.id }
    }
    val postResults = remember(matches, localPosts) {
        (matches.filter { it.post.floor != 1 } + localPosts).distinctBy { it.post.id }
    }
    val users = LocalForumStore.users
    val userResults = remember(keyword, users, remote) {
        val remoteNames = remote?.users.orEmpty().map { it.username }.toSet()
        if (keyword.isEmpty()) emptyList() else users.filter { user ->
            user.username in remoteNames || user.username.contains(keyword, true) ||
                user.displayName.contains(keyword, true) ||
                user.title.contains(keyword, true) ||
                user.bio.contains(keyword, true)
        }
    }.filterNot { AppPreferences.isAuthorFiltered(it.username) }
    val hasAny = topicResults.isNotEmpty() || postResults.isNotEmpty() || userResults.isNotEmpty()

    if (request.showLoadFailure(onBack, hasAny)) return
    OperationList(
        menuKey = "search-results",
        pageTitle = stringResource(R.string.search_results_for, keyword),
        isLoading = request.pageLoading(hasAny),
        isRefreshing = request.refreshing,
        onEndReached = request.onNextPage,
        listState = listState,
        onBack = onBack,
        actions = listOf(
            IconAction(Icons.Rounded.Search, stringResource(R.string.search_edit_terms), onEdit),
            IconAction(Icons.Rounded.Refresh, stringResource(R.string.search_again), request::refresh),
        ),
    ) { spec ->
        if (!hasAny && request.showEmpty) {
            item { EmptyState(spec, Icons.Rounded.SearchOff, stringResource(R.string.search_no_results), stringResource(R.string.search_edit_hint)) }
        }
        items(topicResults, key = { "search-topic-${it.id}" }) { topic ->
            TopicSummaryBar(
                topic = topic,
                transformationSpec = spec,
                showCategory = keyword.isEmpty(),
                onClick = { onOpenTopic(topic.id) },
                onLongClick = { longPressedTopic = topic },
            )
        }
        items(postResults, key = { "search-post-${it.topic.id}-${it.post.id}" }) { result ->
            ProfilePostChip(
                topic = result.topic,
                post = result.post,
                transformationSpec = spec,
                onClick = { onOpenTopicPost(result.topic.id, result.post.id) },
                onLongClick = { longPressedTopic = result.topic },
            )
        }
        items(userResults, key = { "search-user-${it.username}" }) { user ->
            UserFeedChip(
                transformationSpec = spec,
                username = user.username,
                displayName = user.displayName,
                description = listOf("@${user.username}", user.title).filter { it.isNotBlank() }.joinToString(" · "),
                onClick = { onOpenUser(user.username) },
                onLongClick = if (!writer.writable || user.isCurrentUser) null else ({ selectedUser = user.username }),
            )
        }
        pageRetry(spec, request)
    }
    selectedUser?.let { username ->
        val following = LocalForumStore.followingUsers[username] == true
        ActionMenu(
            visible = true,
            title = "@$username",
            onDismiss = { selectedUser = null },
            actions = listOf(
                DialogAction(
                    icon = if (following) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAdd,
                    label = stringResource(if (following) R.string.user_unfollow else R.string.profile_follow),
                ) { writer.follow(username, !following) },
            ),
        )
    }
    longPressedTopic?.let { topic ->
        TopicLongPressDialog(
            topic = topic,
            onDismiss = { longPressedTopic = null },
        )
    }

}
