package com.hanhanawa.walnxdo.ui.screen.search

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.ForumUser
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.model.homeTopics
import com.hanhanawa.walnxdo.model.plainText
import com.hanhanawa.walnxdo.model.rememberTopicPostView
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
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

@Composable
fun SearchScreen(
    history: List<String>,
    onRemoveHistory: (String) -> Unit,
    onRecordHistory: (String) -> Unit,
    onBack: () -> Unit,
    onOpenResults: (String) -> Unit,
) {
    SearchPage(
        title = stringResource(R.string.search_page_title),
        history = history,
        initialQuery = "",
        onBack = onBack,
        onSearch = { value ->
            onRecordHistory(value)
            onOpenResults(value)
        },
        onRemoveHistory = onRemoveHistory,
    )
}

@Composable
fun SearchResultsScreen(
    query: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenTopic: (Long) -> Unit,
    onOpenTopicPost: (Long, Long) -> Unit,
    onOpenUser: (String) -> Unit = {},
    localReplies: Map<Long, List<TopicPost>> = emptyMap(),
) {
    var selectedUser by remember(query) { mutableStateOf<String?>(null) }
    var refresh by remember(query) { mutableIntStateOf(0) }
    val listState = rememberTransformingLazyColumnState()
    LaunchedEffect(refresh) { if (refresh > 0) listState.scrollToItem(0) }
    var longPressedTopic by remember { mutableStateOf<TopicSummary?>(null) }

    val keyword = query.trim()
    val visibleTopics = remember { homeTopics() }.filterNot { topic ->
        topic.id in LocalForumStore.deletedTopics ||
            AppPreferences.isTopicFiltered(topic.title, topic.author, topic.excerpt)
    }
    val topicResults = remember(keyword, visibleTopics, refresh) {
        if (keyword.isEmpty()) emptyList() else visibleTopics.filter { topic ->
            topic.title.contains(keyword, true) ||
                topic.excerpt.contains(keyword, true) ||
                topic.category.contains(keyword, true) ||
                topic.author.contains(keyword, true)
        }
    }
    val postResults = if (keyword.isEmpty()) emptyList() else visibleTopics.flatMap { topic ->
        val view = rememberTopicPostView(topic.id, localReplies[topic.id].orEmpty()) ?: return@flatMap emptyList()
        // Filter hidden posts before taking the first two matches.
        remember(keyword, topic, view, refresh) {
            view.replies.asSequence()
                .filter { it.author.contains(keyword, true) || it.plainText().contains(keyword, true) }
                .take(2)
                .map { SearchResult(topic, it) }
                .toList()
        }
    }
    val users = LocalForumStore.users.toList()
    val userResults: List<ForumUser> = remember(keyword, users, refresh) {
        if (keyword.isEmpty()) emptyList() else users.filter { user ->
            user.username.contains(keyword, true) ||
                user.displayName.contains(keyword, true) ||
                user.title.contains(keyword, true) ||
                user.bio.contains(keyword, true)
        }
    }.filterNot { AppPreferences.blockUsersEnabled && AppPreferences.isBlockedUser(it.username) }
    val hasAny = topicResults.isNotEmpty() || postResults.isNotEmpty() || userResults.isNotEmpty()

    OperationList(
        menuKey = "search-results",
        pageTitle = stringResource(R.string.search_results_for, keyword),
        listState = listState,
        onBack = onBack,
        actions = listOf(
            IconAction(Icons.Rounded.Search, stringResource(R.string.search_edit_terms), onEdit),
            IconAction(Icons.Rounded.Refresh, stringResource(R.string.search_again)) { refresh++ },
        ),
    ) { spec ->
        if (!hasAny) {
            item { EmptyState(spec, Icons.Rounded.SearchOff, stringResource(R.string.search_no_results), stringResource(R.string.search_edit_hint)) }
        }
        items(topicResults, key = { "search-topic-${it.id}" }) { topic ->
            TopicSummaryBar(
                topic = topic,
                transformationSpec = spec,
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
                description = "@${user.username} · ${user.title} · ${stringResource(R.string.user_trust_level, user.trustLevel)}",
                onClick = { onOpenUser(user.username) },
                onLongClick = if (user.isCurrentUser) null else ({ selectedUser = user.username }),
            )
        }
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
                ) { LocalForumStore.followingUsers[username] = !following },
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

private data class SearchResult(
    val topic: TopicSummary,
    val post: TopicPost,
)
