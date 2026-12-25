package com.hanhanawa.walnxdo.ui.screen.topic

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.produceState
import com.hanhanawa.walnxdo.ui.component.markdown.CodeBlockViewer
import com.hanhanawa.walnxdo.ui.component.markdown.NativeDocument
import com.hanhanawa.walnxdo.ui.component.markdown.copySourceCode
import com.hanhanawa.walnxdo.ui.component.markdown.readingRows
import com.hanhanawa.walnxdo.ui.component.markdown.sourceCode
import com.hanhanawa.walnxdo.ui.component.markdown.sourceLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.nodes.Element
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.hanhanawa.walnxdo.ui.component.screenContentWidth
import androidx.compose.runtime.mutableIntStateOf
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.NotificationLevel
import com.hanhanawa.walnxdo.model.TopicDetail
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.plainText
import com.hanhanawa.walnxdo.model.rememberTopicPostView
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.DialogIcon
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.LongPressMenuButton
import com.hanhanawa.walnxdo.ui.component.LongPressMenuPage
import com.hanhanawa.walnxdo.ui.component.NoticeDialog
import com.hanhanawa.walnxdo.ui.component.OperationList
import com.hanhanawa.walnxdo.ui.component.PostAuthorRow
import com.hanhanawa.walnxdo.ui.component.PostContentCard
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SearchPage
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.TopicCategoryTag
import com.hanhanawa.walnxdo.ui.component.UserAvatar
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.rememberDialogExit
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.PrefValues
import kotlinx.coroutines.flow.first

private fun notificationLevelLabel(context: Context, level: String): String = context.getString(
    when (level) {
        NotificationLevel.None -> R.string.tools_unfollow
        NotificationLevel.Tracking -> R.string.tools_tracking
        NotificationLevel.Watching -> R.string.tools_watching
        NotificationLevel.Muted -> R.string.tools_muted
        else -> R.string.tools_follow
    }
)

private fun notificationLevelDescription(context: Context, level: String): String = context.getString(
    when (level) {
        NotificationLevel.None -> R.string.tools_unfollow_desc
        NotificationLevel.Tracking -> R.string.tools_tracking_desc
        NotificationLevel.Watching -> R.string.tools_watching_desc
        NotificationLevel.Muted -> R.string.tools_muted_desc
        else -> R.string.tools_follow_desc
    }
)

@Composable
private fun rememberReadingElements(detail: TopicDetail, tag: String): List<Element>? {
    val parts by produceState<List<Element>?>(null, detail.posts, tag) {
        value = null
        value = withContext(Dispatchers.Default) {
            detail.posts.flatMap { post ->
                NativeDocument.parse(post.markdown, isMarkdown = true, lazy = false).blocks.flatMap { nodes ->
                    nodes.filterIsInstance<Element>().flatMap { parent -> parent.getElementsByTag(tag).toList() }
                }
            }
        }
    }
    return parts
}

internal fun TopicDetail.mermaidBlocks(): List<String> =
    Regex("```mermaid\\s*\\n([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
        .findAll(posts.joinToString("\n\n") { it.markdown })
        .map { it.groupValues[1].trim() }
        .filter { it.isNotEmpty() }
        .toList()

@Composable
fun TopicToolsScreen(
    topicId: Long,
    extraReplies: List<TopicPost> = emptyList(),
    onOpenMatch: (Long) -> Unit,
    onOpenTimeline: () -> Unit,
    onOpenCodeViewer: () -> Unit,
    onOpenTableViewer: () -> Unit,
    onBack: () -> Unit,
) {
    val context = rememberAppContext()
    val detail = rememberTopicPostView(topicId, extraReplies)?.detail
        ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    var query by rememberSaveable(topicId) { mutableStateOf("") }
    val searchHistory = remember(topicId) { mutableStateListOf<String>() }
    val searchResults = remember(detail.posts, query) {
        if (query.isBlank()) emptyList() else detail.posts.filter { post ->
            post.author.contains(query.trim(), true) ||
                post.markdown.contains(query.trim(), true) ||
                post.plainText().contains(query.trim(), true)
        }
    }
    val note = LocalForumStore.bookmarkedTopics[topicId]
    val level = LocalForumStore.subscribedTopics[topicId] ?: NotificationLevel.Following
    val admin = LocalForumStore.topicAdmins[topicId]
    val participants = detail.posts.distinctBy { it.author }
    var overviewDialog by rememberSaveable(topicId) { mutableStateOf<String?>(null) }

    SubNavigation { page, open, back ->
        if (page == "topicSearch") {
            SearchPage(
                title = context.getString(R.string.tools_tool_search),
                history = searchHistory,
                initialQuery = query,
                onBack = back,
                onSearch = { value ->
                    query = value
                    searchHistory.remove(value)
                    if (value.isNotBlank()) searchHistory.add(0, value)
                    back()
                },
                onRemoveHistory = { searchHistory.remove(it) },
            )
            return@SubNavigation
        }

    ScreenList(pageTitle = context.getString(R.string.tools_tool_title), onBack = onBack) { spec ->
        item {
            InfoCard(
                transformationSpec = spec,
                modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TopicCategoryTag(detail.category)
                AutoMarqueeText(
                    text = detail.title,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = buildString {
                        append(context.getString(R.string.tools_tool_notify_level, notificationLevelLabel(context, level)))
                        if (note != null) append(context.getString(R.string.tools_tool_bookmark_suffix, if (note.isBlank()) "" else context.getString(R.string.tools_tool_bookmark_note, note)))
                        if (admin != null) append(context.getString(R.string.tools_tool_admin_suffix, admin))
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            ActionButton(
                transformationSpec = spec,
                icon = Icons.Rounded.Groups,
                label = context.getString(R.string.tools_tool_participants, participants.size),
                secondaryText = context.getString(R.string.tools_tool_participants_desc),
                onClick = { overviewDialog = "participants" },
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
                icon = Icons.Rounded.Visibility,
                label = context.getString(R.string.tools_tool_stats),
                secondaryText = context.getString(R.string.tools_tool_stats_desc, detail.views, detail.replyCount, detail.likes),
                onClick = { overviewDialog = "stats" },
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
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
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
    when (overviewDialog) {
        "participants" -> NoticeDialog(
            visible = true,
            onDismissRequest = { overviewDialog = null },
            icon = { DialogIcon(Icons.Rounded.Groups) },
            title = { AutoMarqueeText(context.getString(R.string.tools_participants_title), maxLines = 2) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(context.getString(R.string.tools_participants_summary, participants.size), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    participants.forEach { postUser ->
                        val floors = detail.posts.filter { it.author == postUser.author }.map { it.floor }.sorted()
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Badge(text = postUser.author, modifier = Modifier.weight(1f, fill = false))
                            AutoMarqueeText(
                                text = context.getString(R.string.tools_participants_floors, floors.joinToString(context.getString(R.string.composer_post_type_join)) { "#$it" }),
                                modifier = Modifier.weight(1.5f, fill = false),
                                maxLines = 2,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmLabel = context.getString(R.string.common_got_it),
            onConfirm = { overviewDialog = null },
        )
        "stats" -> NoticeDialog(
            visible = true,
            onDismissRequest = { overviewDialog = null },
            icon = { DialogIcon(Icons.Rounded.Visibility) },
            title = { AutoMarqueeText(context.getString(R.string.tools_tool_stats), maxLines = 2) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(context.getString(R.string.tools_tool_stats_desc, detail.views, detail.replyCount, detail.likes), style = MaterialTheme.typography.labelMedium)
                    Text(context.getString(R.string.tools_stats_participants, participants.size, detail.posts.size), style = MaterialTheme.typography.labelMedium)
                    val lastReadId = LocalForumStore.lastReadPost[topicId]
                    val progressText = when (val floor = detail.posts.firstOrNull { it.id == lastReadId }?.floor) {
                        null -> context.getString(R.string.tools_stats_unrecorded)
                        1 -> context.getString(R.string.tools_stats_main_floor)
                        else -> "#$floor"
                    }
                    Text(context.getString(R.string.tools_stats_progress, progressText), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmLabel = context.getString(R.string.common_got_it),
            onConfirm = { overviewDialog = null },
        )
    }
}

@Composable
fun PostActionsScreen(
    topicId: Long,
    extraReplies: List<TopicPost> = emptyList(),
    postId: Long,
    onEditTopic: () -> Unit,
    onEditPost: () -> Unit,
    onBack: () -> Unit,
) {
    val context = rememberAppContext()
    val detail = rememberTopicPostView(topicId, extraReplies)?.detail
        ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    val isTopic = postId == 0L
    val post = detail.posts.firstOrNull { if (isTopic) it.floor == 1 else it.id == postId }
    if (!isTopic && post == null) return LoadFailurePage(R.string.failure_post_not_found, onBack)
    val isLocalReply = extraReplies.any { it.id == postId }
    val existingNote = LocalForumStore.bookmarkedTopics[topicId]
    val notifyLevel = LocalForumStore.subscribedTopics[topicId] ?: NotificationLevel.Following
    val notifyLevels = listOf(
        NotificationLevel.None,
        NotificationLevel.Following,
        NotificationLevel.Tracking,
        NotificationLevel.Watching,
        NotificationLevel.Muted,
    )
    val admin = LocalForumStore.topicAdmins[topicId]
    val candidates = LocalForumStore.users.filterNot { it.isCurrentUser }
    val lastReadId = LocalForumStore.lastReadPost[topicId]
    val lastReadFloor = detail.posts.firstOrNull { it.id == lastReadId }?.floor
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    val bookmarkInput = rememberSaveable(topicId, saver = TextFieldState.Saver) { TextFieldState(existingNote.orEmpty()) }
    SubNavigation { page, open, back ->
        if (page == "assign") {
            ChoicePage(
                title = context.getString(R.string.tools_assign_admin),
                iconContent = if (AppPreferences.showAvatars) ({ UserAvatar(it) }) else null,
                choices = candidates.map { it.username to "${it.displayName} · TL${it.trustLevel} · ${it.title}" },
                selected = admin.orEmpty(),
                onBack = back,
                onChoose = { selected ->
                    LocalForumStore.topicAdmins[topicId] = selected
                    back()
                    dialog = "assigned"
                },
            )
            return@SubNavigation
        }
        if (page == "notifications") {
            ChoicePage(
                title = context.getString(R.string.tools_notify_levels_title),
                choices = notifyLevels.map { it to notificationLevelDescription(context, it) },
                selected = notifyLevel,
                onBack = back,
                onChoose = { selected ->
                    LocalForumStore.subscribedTopics[topicId] = selected
                    back()
                    dialog = "notify"
                },
            )
            return@SubNavigation
        }
        if (page == "export") {
            ChoicePage(
                title = context.getString(R.string.tools_export_title),
                choices = listOf(
                    "markdown" to context.getString(R.string.tools_export_md),
                    "text" to context.getString(R.string.tools_export_text),
                    "json" to context.getString(R.string.tools_export_json),
                ),
                selected = "markdown",
                onBack = back,
                onChoose = { format ->
                    back()
                    dialog = "exported_$format"
                },
            )
            return@SubNavigation
        }

        ScreenList(pageTitle = context.getString(if (isTopic) R.string.tools_topic_actions else R.string.tools_post_actions), onBack = onBack) { spec ->
            item {
                InfoCard(
                    transformationSpec = spec,
                    modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    when (isTopic) {
                        true -> TopicCategoryTag(detail.category)
                        false -> Badge(
                            text = context.getString(R.string.composer_floor_label, post?.author ?: detail.author, post?.floor ?: 1),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    AutoMarqueeText(
                        text = if (isTopic) detail.title else post?.markdown.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (isTopic && (admin != null || lastReadFloor != null)) {
                        Text(
                            text = buildString {
                                if (admin != null) append(context.getString(R.string.tools_admin_label, admin))
                                if (admin != null && lastReadFloor != null) append(" · ")
                                if (lastReadFloor != null) append(context.getString(R.string.tools_last_read_floor, lastReadFloor))
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (isTopic) {
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Edit,
                        label = context.getString(R.string.tools_edit_topic),
                        enabled = post != null,
                        secondaryText = context.getString(R.string.tools_edit_topic_desc),
                        onClick = onEditTopic,
                    )
                }
            } else {
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Edit,
                        label = context.getString(R.string.tools_edit_post),
                        enabled = !isLocalReply,
                        secondaryText = context.getString(if (isLocalReply) R.string.tools_edit_post_local_disabled else R.string.tools_edit_post_desc),
                        onClick = onEditPost,
                    )
                }
            }
            if (isTopic && existingNote != null) {
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Edit,
                        label = context.getString(R.string.tools_edit_bookmark_note),
                        secondaryText = if (existingNote.isBlank()) context.getString(R.string.tools_no_note) else context.getString(R.string.tools_current_note, existingNote),
                        onClick = {
                            bookmarkInput.setTextAndPlaceCursorAtEnd(existingNote)
                            dialog = "bookmark"
                        },
                    )
                }
            }
            if (isTopic) {
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = if (notifyLevel == NotificationLevel.Muted || notifyLevel == NotificationLevel.None) Icons.Rounded.NotificationsOff else Icons.Rounded.NotificationsActive,
                        label = context.getString(R.string.tools_tool_notify_level, notificationLevelLabel(context, notifyLevel)),
                        secondaryText = context.getString(R.string.tools_subscribe_summary),
                        onClick = { open("notifications") },
                    )
                }
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Image,
                        label = context.getString(R.string.tools_share_image),
                        secondaryText = context.getString(R.string.tools_share_image_desc),
                        onClick = {
                            LocalForumStore.sharedTopics[topicId] = context.getString(R.string.tools_share_saved)
                            dialog = "shareImage"
                        },
                    )
                }
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Download,
                        label = context.getString(R.string.tools_export),
                        secondaryText = context.getString(R.string.tools_export_desc),
                        onClick = { open("export") },
                    )
                }
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.ManageAccounts,
                        label = if (admin == null) context.getString(R.string.tools_assign_admin) else context.getString(R.string.tools_admin_label, admin),
                        secondaryText = context.getString(R.string.tools_assign_admin_desc),
                        enabled = candidates.isNotEmpty(),
                        onClick = { open("assign") },
                    )
                }
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.MarkEmailUnread,
                        label = context.getString(R.string.tools_mark_unread),
                        secondaryText = context.getString(R.string.tools_mark_unread_desc),
                        onClick = {
                            LocalForumStore.unreadTopics[topicId] = true
                            LocalForumStore.readLaterTopics[topicId] = context.getString(R.string.tools_read_later_note)
                            dialog = "unread"
                        },
                    )
                }
            }
            if (post != null) item {
                ActionButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.Schedule,
                    label = context.getString(R.string.tools_record_read),
                    secondaryText = if (isTopic) context.getString(R.string.tools_record_read_desc_topic)
                        else context.getString(R.string.tools_record_read_desc_floor, post.floor),
                    onClick = {
                        LocalForumStore.lastReadPost[topicId] = post.id
                        dialog = "readPos"
                    },
                )
            }
        }
    }

    LaunchedEffect(dialog) {
        val message = when (dialog) {
            "notify" -> context.getString(R.string.tools_notify_updated)
            "unread" -> context.getString(R.string.tools_marked_unread)
            "readPos" -> context.getString(R.string.tools_read_recorded)
            "assigned" -> context.getString(R.string.tools_assigned)
            "exported_markdown" -> context.getString(R.string.tools_exported_md)
            "exported_text" -> context.getString(R.string.tools_exported_text)
            "exported_json" -> context.getString(R.string.tools_exported_json)
            else -> null
        }
        if (message != null) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            dialog = null
        }
    }

    when (dialog) {
        "bookmark" -> {
            val exit = rememberDialogExit(onDismissRequest = { dialog = null }, onConfirm = { dialog = null })
            LongPressMenuPage(
                title = context.getString(R.string.tools_bookmark_note),
                onDismissRequest = exit.cancel,
                modifier = exit.modifier,
            ) { spec ->
                item(key = "bookmark-note-input") {
                    BasicTextField(
                        state = bookmarkInput,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(8.dp),
                        decorator = { field ->
                            if (bookmarkInput.text.isEmpty()) {
                                Text(context.getString(R.string.tools_bookmark_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            field()
                        },
                    )
                }
                item(key = "bookmark-note-save") {
                    LongPressMenuButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Check,
                        label = context.getString(R.string.tools_save),
                        onClick = {
                            LocalForumStore.saveTopicBookmark(topicId, bookmarkInput.text.toString())
                            exit.confirm()
                        },
                    )
                }
            }
        }
        "shareImage" -> ShareImageDialog(detail = detail, onDismiss = { dialog = null })
    }
}

@Composable
private fun ShareImageDialog(
    detail: TopicDetail,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val context = rememberAppContext()
    NoticeDialog(
        visible = true,
        onDismissRequest = onDismiss,
        icon = { DialogIcon(Icons.Rounded.Image) },
        title = { AutoMarqueeText(context.getString(R.string.tools_share_preview), maxLines = 2) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(scheme.surfaceContainerHigh)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TopicCategoryTag(detail.category)
                AutoMarqueeText(
                    text = detail.title,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    color = scheme.onSurface,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                )
                AutoMarqueeText(
                    text = detail.posts.firstOrNull { it.floor == 1 }?.plainText().orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 3,
                )
                Text(
                    text = context.getString(R.string.tools_share_meta, detail.author, detail.replyCount, detail.id),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.primary,
                )
            }
        },
        confirmLabel = context.getString(R.string.tools_save_share_image),
        onConfirm = {
            LocalForumStore.sharedTopics[detail.id] = context.getString(R.string.tools_share_saved)
            onDismiss()
        },
    )
}

@Composable
fun CodeViewerScreen(
    topicId: Long,
    extraReplies: List<TopicPost> = emptyList(),
    onBack: () -> Unit,
) {
    val context = rememberAppContext()
    val detail = rememberTopicPostView(topicId, extraReplies)?.detail
        ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    val blocks = rememberReadingElements(detail, "pre")
    var selected by remember { mutableStateOf<Element?>(null) }
    val scheme = MaterialTheme.colorScheme
    ScreenList(pageTitle = context.getString(R.string.tools_code_viewer_title), onBack = onBack, isLoading = blocks == null) { spec ->
        if (blocks == null) return@ScreenList
        if (blocks.isEmpty()) {
            item { EmptyState(spec, Icons.Rounded.Code, context.getString(R.string.tools_no_code)) }
        } else {
            items(blocks.size, key = { "code-$it" }) { index ->
                val block = blocks[index]
                val code = remember(block) { block.sourceCode() }
                InfoCard(
                    transformationSpec = spec,
                    modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Badge(
                        text = listOfNotNull(context.getString(R.string.tools_code_block_index, index + 1), block.sourceLanguage()).joinToString(" · "),
                        containerColor = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer,
                    )
                    AutoMarqueeText(
                        text = code.removeSuffix("\n"),
                        maxLines = 6,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = scheme.onSurface,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                            .clip(MaterialTheme.shapes.medium).background(scheme.surfaceContainerHigh)
                            .combinedClickable(
                                onClickLabel = context.getString(R.string.markdown_open_code_fullscreen),
                                onClick = { selected = block },
                                onLongClickLabel = context.getString(R.string.tools_copy_code),
                                onLongClick = { copySourceCode(context, code, index + 1) },
                            ).padding(8.dp),
                    )
                    ActionButton(
                        icon = Icons.Rounded.ContentCopy, label = context.getString(R.string.tools_copy_code),
                        onClick = { copySourceCode(context, code, index + 1) }, modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
    selected?.let { CodeBlockViewer(it) { selected = null } }
}

@Composable
fun TableViewerScreen(
    topicId: Long,
    extraReplies: List<TopicPost> = emptyList(),
    onBack: () -> Unit,
) {
    val context = rememberAppContext()
    val detail = rememberTopicPostView(topicId, extraReplies)?.detail
        ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    val tables = rememberReadingElements(detail, "table")
    if (tables == null) {
        ScreenList(pageTitle = context.getString(R.string.tools_table_title), onBack = onBack, isLoading = true) {}
        return
    }
    val rows = remember(tables) { tables.flatMap { it.readingRows() } }
    TableRowsScreen(rows, onBack, topicId)
}

@Composable
internal fun TableRowsScreen(rows: List<List<String>>, onBack: () -> Unit, topicId: Long = 0L) {
    val context = rememberAppContext()
    val scroll = rememberScrollState()
    val scheme = MaterialTheme.colorScheme
    var query by rememberSaveable(topicId) { mutableStateOf("") }
    val searchHistory = remember(topicId) { mutableStateListOf<String>() }
    var hiddenColumns by remember(topicId) { mutableStateOf(setOf<Int>()) }
    var freezeFirst by rememberSaveable(topicId) { mutableStateOf(false) }
    var zebra by rememberSaveable(topicId) { mutableStateOf(false) }
    var fontSizeIndex by rememberSaveable(topicId) { mutableIntStateOf(1) }
    var landscape by rememberSaveable(topicId) { mutableStateOf(false) }
    val fontSizes = listOf(
        context.getString(R.string.tools_table_size_s),
        context.getString(R.string.tools_table_size_m),
        context.getString(R.string.tools_table_size_l),
    )
    val cellTextStyle = when (fontSizeIndex) {
        0 -> MaterialTheme.typography.bodyExtraSmall
        2 -> MaterialTheme.typography.bodyMedium
        else -> MaterialTheme.typography.bodySmall
    }
    val viewportWidth = screenContentWidth()
    val wide = AppPreferences.tableWidth == PrefValues.TableWide || landscape
    val colWidth = (viewportWidth * if (wide) 0.68f else 0.5f).coerceIn(72.dp, 144.dp)
    val frozenWidth = (viewportWidth * 0.35f).coerceIn(48.dp, 72.dp)
    val columnCount = rows.maxOfOrNull { it.size } ?: 0
    val header = rows.firstOrNull().orEmpty()
    val visibleColumnIndices = (0 until columnCount).filter { it !in hiddenColumns }
    val cellHeight = with(LocalDensity.current) {
        val line = cellTextStyle.lineHeight.takeIf { it.isSp } ?: cellTextStyle.fontSize * 1.5f
        (line.toDp() * 3 + 8.dp).coerceAtLeast(48.dp)
    }
    val listState = rememberTransformingLazyColumnState()
    val dataRows = remember(rows, query, visibleColumnIndices) {
        rows.drop(1).filter { row ->
            query.isBlank() || visibleColumnIndices.any { row.getOrNull(it)?.contains(query, ignoreCase = true) == true }
        }
    }
    val displayed = remember(header, dataRows) { listOf(header) + dataRows }
    fun cells(row: List<String>, separator: String) = visibleColumnIndices.joinToString(separator) { row.getOrElse(it) { "" } }
    fun copy(value: String, label: String) {
        val result = runCatching {
            val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
            checkNotNull(clipboard).setPrimaryClip(android.content.ClipData.newPlainText(label, value))
        }
        Toast.makeText(context, if (result.isSuccess) label else context.getString(R.string.table_copy_error), Toast.LENGTH_SHORT).show()
    }
    fun copyTable(format: String) {
        val content = when (format) {
            "Markdown" -> buildString {
                fun markdown(row: List<String>) = "| " + visibleColumnIndices.joinToString(" | ") {
                    row.getOrElse(it) { "" }.replace("|", "\\|")
                } + " |"
                appendLine(markdown(header))
                appendLine(visibleColumnIndices.joinToString(" | ", prefix = "| ", postfix = " |") { "---" })
                dataRows.forEach { appendLine(markdown(it)) }
            }
            "CSV" -> displayed.joinToString("\n") { row ->
                visibleColumnIndices.joinToString(",") { index ->
                    val value = row.getOrElse(index) { "" }.replace("\"", "\"\"")
                    "\"$value\""
                }
            }
            else -> displayed.joinToString("\n") { cells(it, "\t") }
        }
        copy(content, context.getString(R.string.table_format_copied, format))
    }

    SubNavigation { page, open, back ->
        if (page == "tableSearch") {
            SearchPage(
                title = context.getString(R.string.tools_table_search),
                history = searchHistory,
                initialQuery = query,
                onBack = back,
                onSearch = { value ->
                    query = value
                    searchHistory.remove(value)
                    if (value.isNotBlank()) searchHistory.add(0, value)
                    back()
                },
                onRemoveHistory = { searchHistory.remove(it) },
            )
            return@SubNavigation
        }
        if (page == "columns") {
            ScreenList(pageTitle = context.getString(R.string.tools_table_columns_title, visibleColumnIndices.size, columnCount), onBack = back) { spec ->
                items(columnCount, key = { "column-toggle-$it" }) { index ->
                    val visibleColumn = index !in hiddenColumns
                    val last = visibleColumn && visibleColumnIndices.size == 1
                    SettingsSwitchWidget(
                        spec, header.getOrNull(index)?.takeIf { it.isNotBlank() } ?: context.getString(R.string.tools_table_col_default, index + 1),
                        checked = visibleColumn, enabled = !last,
                        secondaryLabel = if (last) context.getString(R.string.table_col_last) else null,
                        onCheckedChange = { hiddenColumns = if (it) hiddenColumns - index else hiddenColumns + index },
                    )
                }
                item {
                    SettingsJumpPageWidget(spec, context.getString(R.string.table_reset), onClick = { hiddenColumns = emptySet() }, enabled = hiddenColumns.isNotEmpty())
                }
            }
            return@SubNavigation
        }
        if (page == "font") {
            ChoicePage(context.getString(R.string.table_font_choice), fontSizes.mapIndexed { i, size -> i.toString() to size }, fontSizeIndex.toString(), back) {
                fontSizeIndex = it.toInt(); back()
            }
            return@SubNavigation
        }
        if (page == "display") {
            ScreenList(pageTitle = context.getString(R.string.table_display_options), onBack = back) { spec ->
                item { SettingsSwitchWidget(spec, context.getString(R.string.table_freeze), freezeFirst, { freezeFirst = it }) }
                item { SettingsSwitchWidget(spec, context.getString(R.string.table_zebra), zebra, { zebra = it }) }
                item {
                    SettingsJumpPageWidget(spec, context.getString(R.string.tools_table_font_label, fontSizes[fontSizeIndex]), onClick = { open("font") }, icon = Icons.Rounded.FormatSize)
                }
                item {
                    SettingsSwitchWidget(spec, context.getString(R.string.table_wide), landscape, { landscape = it }, secondaryLabel = context.getString(R.string.table_wide_explain))
                }
            }
            return@SubNavigation
        }
        if (page == "export") {
            val formats = listOf(
                R.string.table_copy_markdown to "Markdown", R.string.table_copy_csv to "CSV", R.string.table_copy_tsv to "TSV",
            )
            ScreenList(pageTitle = context.getString(R.string.table_export_options), onBack = back) { spec ->
                item {
                    SettingsJumpPageWidget(
                        spec, context.getString(R.string.tools_copy_header),
                        onClick = { copy(cells(header, " | "), context.getString(R.string.tools_header_copied)) },
                        icon = Icons.Rounded.ContentCopy,
                    )
                }
                lazySegmentedColumn(formats, { it.second }) { (label, format) ->
                    SettingsJumpPageWidget(spec, context.getString(label), onClick = { copyTable(format) }, icon = Icons.Rounded.ContentCopy)
                }
            }
            return@SubNavigation
        }
        val actions = buildList {
            if (rows.isNotEmpty()) {
                add(IconAction(Icons.Rounded.Search, context.getString(R.string.tools_table_search)) { open("tableSearch") })
                if (query.isNotEmpty()) add(IconAction(Icons.Rounded.ClearAll, context.getString(R.string.clear_list_search)) { query = "" })
                add(IconAction(Icons.Rounded.FilterList, context.getString(R.string.table_column_filter)) { open("columns") })
                add(IconAction(Icons.Rounded.TableRows, context.getString(R.string.table_display_options)) { open("display") })
                add(IconAction(Icons.Rounded.ContentCopy, context.getString(R.string.table_export_options)) { open("export") })
            }
        }
        val title = if (topicId == 0L) context.getString(R.string.markdown_table_title, rows.size)
            else context.getString(R.string.tools_table_title)
        OperationList(
            menuKey = "table-$topicId", pageTitle = if (query.isEmpty()) title else "$title · $query",
            onBack = onBack, actions = actions, listState = listState,
            descriptions = if (query.isEmpty()) emptyMap() else mapOf(context.getString(R.string.tools_table_search) to query),
        ) { spec ->
            when {
                rows.isEmpty() -> item { EmptyState(spec, Icons.Rounded.TableRows, context.getString(R.string.tools_table_empty)) }
                query.isNotEmpty() && dataRows.isEmpty() -> item {
                    EmptyState(spec, Icons.Rounded.Search, context.getString(R.string.tools_table_no_match), context.getString(R.string.table_no_data_hint))
                }
                else -> {
                    if (query.isNotBlank()) item(key = "matches") {
                        Text(context.getString(R.string.tools_table_match, dataRows.size, rows.size - 1), style = MaterialTheme.typography.labelSmall)
                    }
                    val pinned = freezeFirst && visibleColumnIndices.size > 1
                    val moving = if (pinned) visibleColumnIndices.drop(1) else visibleColumnIndices
                    items(displayed.size, key = { "row-$it" }) { index ->
                        val row = displayed[index]
                        val cell: @Composable (Int, Boolean) -> Unit = { column, fixed ->
                            val value = row.getOrElse(column) { "" }
                            val tint = when {
                                index == 0 -> scheme.secondaryContainer
                                fixed -> scheme.tertiaryContainer
                                zebra && index % 2 == 0 -> scheme.surfaceContainer
                                else -> scheme.surfaceContainerHigh
                            }
                            Text(
                                value,
                                style = if (index == 0) cellTextStyle.copy(fontWeight = FontWeight.Bold) else cellTextStyle,
                                color = when {
                                    index == 0 -> scheme.onSecondaryContainer
                                    fixed -> scheme.onTertiaryContainer
                                    else -> scheme.onSurface
                                },
                                modifier = Modifier.width(if (fixed) frozenWidth else colWidth)
                                    .heightIn(min = cellHeight).clip(MaterialTheme.shapes.small).background(tint)
                                    .combinedClickable(
                                        onClickLabel = context.getString(R.string.table_copy_cell),
                                        onClick = { copy(value, context.getString(R.string.tools_table_cell_copied)) },
                                        onLongClickLabel = context.getString(R.string.tools_table_copy_row),
                                        onLongClick = { copy(cells(row, " | "), context.getString(R.string.tools_table_row_copied)) },
                                    ).padding(4.dp),
                            )
                        }
                        // Visible rows share column widths and a horizontal scroll position.
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (pinned) cell(visibleColumnIndices.first(), true)
                            Row(Modifier.weight(1f).horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                moving.forEach { column -> cell(column, false) }
                            }
                        }
                    }
                }
            }
        }
    }
}
