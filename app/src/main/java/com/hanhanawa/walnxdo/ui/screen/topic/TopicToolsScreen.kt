package com.hanhanawa.walnxdo.ui.screen.topic

import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.runtime.produceState
import com.hanhanawa.walnxdo.ui.component.markdown.NativeDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.nodes.Element
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.DocumentFormat
import com.hanhanawa.walnxdo.model.TopicDetail
import com.hanhanawa.walnxdo.model.plainText
import com.hanhanawa.walnxdo.ui.state.rememberTopicPostView
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Chip
import com.hanhanawa.walnxdo.ui.component.DialogIcon
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.NoticeDialog
import com.hanhanawa.walnxdo.ui.component.PostAuthorRow
import com.hanhanawa.walnxdo.ui.component.PostTime
import com.hanhanawa.walnxdo.ui.component.postPreviewStyle
import com.hanhanawa.walnxdo.ui.component.PostContentCard
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SearchPage
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.UserAvatar
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import kotlinx.coroutines.flow.first
import com.hanhanawa.walnxdo.ui.state.SearchHistoryState

@Composable
internal fun rememberReadingElements(detail: TopicDetail, tag: String): List<Element>? {
    val parts by produceState<List<Element>?>(null, detail.posts, tag) {
        value = null
        value = withContext(Dispatchers.Default) {
            detail.posts.flatMap { post ->
                val document = NativeDocument.parse(post.content, post.format == DocumentFormat.MARKDOWN, lazy = false)
                document.blocks.flatMap { nodes ->
                    nodes.filterIsInstance<Element>().flatMap { parent -> parent.getElementsByTag(tag).toList() }
                }
            }
        }
    }
    return parts
}

@Composable
fun TopicToolsScreen(
    topicId: Long,
    onOpenMatch: (Long) -> Unit,
    onOpenTimeline: () -> Unit,
    onOpenCodeViewer: () -> Unit,
    onOpenTableViewer: () -> Unit,
    onBack: () -> Unit,
) {
    val context = rememberAppContext()
    val detail = rememberTopicPostView(topicId)?.detail
        ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    var query by rememberSaveable(topicId) { mutableStateOf("") }
    val searchHistory = remember(topicId) { SearchHistoryState() }
    val searchResults = remember(detail.posts, query) {
        if (query.isBlank()) emptyList() else detail.posts.filter { post ->
            post.author.contains(query.trim(), true) ||
                post.markdown.contains(query.trim(), true) ||
                post.plainText().contains(query.trim(), true)
        }
    }
    val participants = remember(detail.posts) { detail.posts.groupBy { it.author }.values.toList() }
    var showStats by rememberSaveable(topicId) { mutableStateOf(false) }

    SubNavigation { page, open, back ->
        if (page == "participants") {
            ScreenList(pageTitle = stringResource(R.string.tools_participants_title), onBack = back) { spec ->
                item { SectionHeader(spec, stringResource(R.string.tools_participants_summary, participants.size)) }
                items(participants, key = { it.first().author }) { posts ->
                    val first = posts.first()
                    val join = stringResource(R.string.composer_post_type_join)
                    val floors = remember(posts, join) { posts.map { it.floor }.sorted().joinToString(join) { "#$it" } }
                    Chip(
                        transformationSpec = spec,
                        label = first.author,
                        secondaryLabel = stringResource(R.string.tools_participants_floors, floors),
                        leadingContent = { UserAvatar(first.author, userId = first.userId) },
                    )
                }
            }
            return@SubNavigation
        }
        if (page == "topicSearch") {
            SearchPage(
                title = context.getString(R.string.tools_tool_search),
                history = searchHistory,
                initialQuery = query,
                onBack = back,
                onSearch = { value ->
                    query = value
                    back()
                },
            )
            return@SubNavigation
        }

    ScreenList(pageTitle = context.getString(R.string.tools_tool_title), onBack = onBack) { spec ->
        item {
            ActionButton(
                transformationSpec = spec,
                icon = Icons.Rounded.Groups,
                label = context.getString(R.string.tools_tool_participants, participants.size),
                secondaryText = context.getString(R.string.tools_tool_participants_desc),
                onClick = { open("participants") },
            )
        }
        item {
            ActionButton(
                transformationSpec = spec,
                icon = Icons.Rounded.Timeline,
                label = stringResource(R.string.topic_timeline),
                secondaryText = stringResource(R.string.topic_timeline_summary),
                onClick = onOpenTimeline,
            )
        }
        item {
            ActionButton(
                transformationSpec = spec,
                icon = Icons.Rounded.BarChart,
                label = context.getString(R.string.tools_tool_stats),
                secondaryText = context.getString(R.string.tools_tool_stats_desc, detail.views, detail.replyCount, detail.likes),
                onClick = { showStats = true },
            )
        }
        item {
            ActionButton(
                transformationSpec = spec,
                icon = Icons.Rounded.Search,
                label = if (query.isBlank()) context.getString(R.string.tools_tool_search) else context.getString(R.string.tools_tool_search_result, query.trim()),
                secondaryText = context.getString(R.string.tools_tool_search_hint),
                onClick = { open("topicSearch") },
            )
        }
        if (query.isNotEmpty() && searchResults.isEmpty()) {
            item { EmptyState(spec, Icons.Rounded.Search, context.getString(R.string.search_no_results)) }
        }
        if (searchResults.isNotEmpty()) {
            item { SectionHeader(spec, context.getString(R.string.tools_tool_search_hits, searchResults.size)) }
            items(searchResults, key = { "tool-search-${it.id}" }) { post ->
                PostContentCard(
                    transformationSpec = spec,
                    onClick = { onOpenMatch(post.id) },
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        PostAuthorRow(post)
                        AutoMarqueeText(
                            text = post.plainText(),
                            maxLines = 3,
                            style = postPreviewStyle(),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        PostTime(post.time)
                    }
                }
            }
        }
        item { SectionHeader(spec, context.getString(R.string.tools_tool_rich_content)) }
        item {
            ActionButton(
                transformationSpec = spec,
                icon = Icons.Rounded.Code,
                label = context.getString(R.string.tools_tool_code_viewer),
                secondaryText = context.getString(R.string.tools_tool_code_viewer_desc),
                onClick = onOpenCodeViewer,
            )
        }
        item {
            ActionButton(
                transformationSpec = spec,
                icon = Icons.Rounded.TableRows,
                label = context.getString(R.string.tools_tool_table_viewer),
                secondaryText = context.getString(R.string.tools_tool_table_viewer_desc),
                onClick = onOpenTableViewer,
            )
        }
    }
    }
    if (showStats) {
        NoticeDialog(
            visible = true,
            onDismissRequest = { showStats = false },
            icon = { DialogIcon(Icons.Rounded.BarChart) },
            title = { AutoMarqueeText(context.getString(R.string.tools_tool_stats), maxLines = 2) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(context.getString(R.string.tools_tool_stats_desc, detail.views, detail.replyCount, detail.likes), style = MaterialTheme.typography.labelMedium)
                    Text(context.getString(R.string.tools_stats_participants, participants.size, detail.posts.size), style = MaterialTheme.typography.labelMedium)
                    val lastReadId = LocalForumStore.lastReadPost[topicId]
                    val progressText = when (val floor = detail.posts.firstOrNull { it.id == lastReadId }?.floor ?: detail.lastReadFloor) {
                        null -> context.getString(R.string.tools_stats_unrecorded)
                        1 -> context.getString(R.string.tools_stats_main_floor)
                        else -> "#$floor"
                    }
                    Text(context.getString(R.string.tools_stats_progress, progressText), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmLabel = context.getString(R.string.common_got_it),
            onConfirm = { showStats = false },
        )
    }
}
