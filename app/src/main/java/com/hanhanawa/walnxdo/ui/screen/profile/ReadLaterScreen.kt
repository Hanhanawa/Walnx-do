package com.hanhanawa.walnxdo.ui.screen.profile

import com.hanhanawa.walnxdo.model.homeTopics
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Delete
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
fun ReadLaterScreen(
    onBack: () -> Unit,
    onOpenTopic: (Long) -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val entries = LocalForumStore.readLaterTopics.keys.toList()
    val topics = homeTopics().filter { it.id in entries }
        .sortedBy { entries.indexOf(it.id) }
    val missing = entries.filter { id -> homeTopics().none { it.id == id } }

    ScreenList(pageTitle = stringResource(R.string.read_later_title), onBack = onBack, listState = listState) { spec ->
        if (topics.isEmpty() && missing.isEmpty()) {
            item { EmptyState(spec, Icons.Rounded.Schedule, stringResource(R.string.read_later_empty)) }
        } else {
            item { SectionHeader(spec, stringResource(R.string.read_later_pending_count, entries.size)) }
            items(topics, key = { "read-later-${it.id}" }) { topic ->
                val note = LocalForumStore.readLaterTopics[topic.id].orEmpty()
                val bookmarked = topic.id in LocalForumStore.bookmarkedTopics
                ModuleSwipeActions(
                    transformationSpec = spec,
                    scrolling = listState.isScrollInProgress,
                    primary = IconAction(
                        icon = Icons.Rounded.Delete,
                        label = stringResource(R.string.read_later_remove),
                        onClick = { LocalForumStore.readLaterTopics.remove(topic.id) },
                        destructive = true,
                    ),
                    secondary = IconAction(
                        icon = if (bookmarked) Icons.Rounded.BookmarkRemove else Icons.Rounded.BookmarkAdd,
                        label = if (bookmarked) stringResource(R.string.read_later_unbookmark) else stringResource(R.string.read_later_bookmark),
                        onClick = {
                            if (bookmarked) {
                                LocalForumStore.removeTopicBookmark(topic.id)
                                return@IconAction
                            }
                            LocalForumStore.saveTopicBookmark(topic.id)
                        },
                    ),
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
                    onClick = { LocalForumStore.readLaterTopics.remove(id) },
                )
            }
        }
    }
}
