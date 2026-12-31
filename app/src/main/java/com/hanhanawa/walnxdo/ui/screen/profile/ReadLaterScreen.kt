package com.hanhanawa.walnxdo.ui.screen.profile

import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.runtime.LaunchedEffect
import com.hanhanawa.walnxdo.ui.component.pageRetry
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.ModuleSwipeActions
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.TopicSummaryBar
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

@Composable
internal fun ReadLaterScreen(
    request: ForumRequest?,
    onBack: () -> Unit,
    onOpenTopic: (Long) -> Unit,
) {
    val writer = LocalForumActions.current
    LaunchedEffect(request) { request?.reload() }
    val listState = rememberTransformingLazyColumnState()
    val entries = LocalForumStore.readLaterTopics.keys.toList()
    val topics = entries.mapNotNull { LocalForumStore.knownTopics[it] }
    val unread = LocalForumStore.forumUnread.filterNot { it in entries }.mapNotNull { LocalForumStore.knownTopics[it] }
    val missing = entries.filter { id -> id !in LocalForumStore.knownTopics }

    if (request.showLoadFailure(onBack, entries.isNotEmpty() || unread.isNotEmpty())) return
    ScreenList(pageTitle = stringResource(R.string.read_later_title), onBack = onBack, listState = listState,
        isLoading = request?.pageLoading(entries.isNotEmpty() || unread.isNotEmpty()) == true,
        isRefreshing = request?.refreshing == true,
        onEndReached = request?.onNextPage,
    ) { spec ->
        if (entries.isEmpty() && unread.isEmpty() && request?.showEmpty != false) {
            item { EmptyState(spec, Icons.Rounded.Schedule, stringResource(R.string.read_later_empty)) }
        }
        if (entries.isNotEmpty()) {
            item { SectionHeader(spec, stringResource(R.string.read_later_pending_count, entries.size)) }
            items(topics, key = { "read-later-${it.id}" }) { topic ->
                val note = LocalForumStore.readLaterTopics[topic.id].orEmpty()
                val bookmarked = topic.id in LocalForumStore.bookmarkedTopics
                ModuleSwipeActions(
                    transformationSpec = spec,
                    scrolling = listState.isScrollInProgress,
                    primary = IconAction(
                        icon = if (writer.writable) Icons.Rounded.MarkEmailRead else Icons.Rounded.RemoveCircleOutline,
                        label = stringResource(if (writer.writable) R.string.forum_mark_topic_read else R.string.read_later_remove),
                        onClick = { writer.readLater(topic.id, null) },
                    ),
                    secondary = IconAction(
                        icon = if (bookmarked) Icons.Rounded.BookmarkRemove else Icons.Rounded.BookmarkAdd,
                        label = if (bookmarked) stringResource(R.string.read_later_unbookmark) else stringResource(R.string.read_later_bookmark),
                        onClick = {
                            writer.topicBookmark(topic.id)
                        },
                    ).takeIf { writer.writable },
                ) {
                    TopicSummaryBar(
                        topic = topic,
                        transformationSpec = spec,
                        transformed = false,
                        note = note.takeIf { it.isNotBlank() }?.let { stringResource(R.string.read_later_note, it) },
                        onClick = { onOpenTopic(topic.id) },
                    )
                }
            }
            items(missing, key = { "read-later-missing-$it" }) { id ->
                ActionButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.BookmarkRemove,
                    label = stringResource(R.string.read_later_unavailable, id),
                    secondaryText = stringResource(R.string.read_later_unavailable_hint),
                    onClick = { writer.readLater(id, null) },
                )
            }
        }
        if (unread.isNotEmpty()) {
            item { SectionHeader(spec, stringResource(R.string.home_sort_unread)) }
            items(unread, key = { "unread-${it.id}" }) { topic ->
                TopicSummaryBar(topic, spec, onClick = { onOpenTopic(topic.id) })
            }
        }
        pageRetry(spec, request)
    }
}
