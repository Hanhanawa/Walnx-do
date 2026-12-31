package com.hanhanawa.walnxdo.ui.screen.topic

import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import com.hanhanawa.walnxdo.data.TopicExport
import com.hanhanawa.walnxdo.data.exportTopic
import kotlinx.coroutines.launch
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.NotificationLevel
import com.hanhanawa.walnxdo.model.TopicDetail
import com.hanhanawa.walnxdo.model.plainText
import com.hanhanawa.walnxdo.ui.state.rememberTopicPostView
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.DialogIcon
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.LongPressMenuButton
import com.hanhanawa.walnxdo.ui.component.LongPressMenuPage
import com.hanhanawa.walnxdo.ui.component.NoticeDialog
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.TopicCategoryTag
import com.hanhanawa.walnxdo.ui.component.UserAvatar
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.rememberDialogExit
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.data.TopicLink
import com.hanhanawa.walnxdo.data.sharePlainText
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

private fun notificationLevelLabel(context: Context, level: NotificationLevel?): String = context.getString(
    when (level) {
        NotificationLevel.Normal -> R.string.tools_normal
        NotificationLevel.Tracking -> R.string.tools_tracking
        NotificationLevel.Watching -> R.string.tools_watching
        NotificationLevel.Muted -> R.string.tools_muted
        null -> R.string.tools_notify_unknown
    },
)

private fun notificationLevelDescription(context: Context, level: NotificationLevel): String = context.getString(
    when (level) {
        NotificationLevel.Normal -> R.string.tools_normal_desc
        NotificationLevel.Tracking -> R.string.tools_tracking_desc
        NotificationLevel.Watching -> R.string.tools_watching_desc
        NotificationLevel.Muted -> R.string.tools_muted_desc
    },
)

@Composable
fun PostActionsScreen(
    topicId: Long,
    postId: Long,
    onEditTopic: () -> Unit,
    onEditPost: () -> Unit,
    onBack: () -> Unit,
) {
    val writer = LocalForumActions.current
    val context = rememberAppContext()
    val detail = rememberTopicPostView(topicId)?.detail
        ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    val isTopic = postId == 0L
    val post = detail.posts.firstOrNull { if (isTopic) it.floor == 1 else it.id == postId }
    if (!isTopic && post == null) return LoadFailurePage(R.string.failure_post_not_found, onBack)
    val canEdit = writer.writable && post?.canEdit == true && (!isTopic || detail.canEdit)
    val existingNote = LocalForumStore.bookmarkedTopics[topicId]
    val notifyLevel = LocalForumStore.subscribedTopics[topicId] ?: detail.notificationLevel
    val contact = LocalForumStore.topicContacts[topicId]
    val candidates = LocalForumStore.users.filterNot { it.isCurrentUser }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var export by rememberSaveable(topicId) { mutableStateOf(TopicExport.Markdown) }
    val destination = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val uri = result.data?.data
        scope.launch {
            val saved = uri != null && context.contentResolver.exportTopic(uri, detail, export)
            dialog = when {
                !saved -> "export_failed"
                export == TopicExport.Markdown -> "exported_markdown"
                export == TopicExport.Text -> "exported_text"
                else -> "exported_json"
            }
        }
    }
    val bookmarkInput = rememberSaveable(topicId, saver = TextFieldState.Saver) { TextFieldState(existingNote.orEmpty()) }
    SubNavigation { page, open, back ->
        if (page == "contact") {
            ChoicePage(
                title = context.getString(R.string.tools_select_contact),
                iconContent = { UserAvatar(it) },
                choices = candidates.map { user ->
                    val level = user.trustLevel?.let { context.getString(R.string.user_trust_level, it) }
                    user.username to listOfNotNull(user.displayName, level, user.title.takeIf { it.isNotBlank() }).joinToString(" · ")
                },
                selected = contact.orEmpty(),
                onBack = back,
                onChoose = { selected ->
                    LocalForumStore.topicContacts[topicId] = selected
                    back()
                    dialog = "contactSaved"
                },
            )
            return@SubNavigation
        }
        if (page == "notifications") {
            ChoicePage(
                title = context.getString(R.string.tools_notify_levels_title),
                choices = NotificationLevel.entries.map { it.name to notificationLevelDescription(context, it) },
                selected = notifyLevel?.name.orEmpty(),
                onBack = back,
                onChoose = { selected ->
                    writer.subscribe(topicId, NotificationLevel.valueOf(selected)) {
                        back()
                        dialog = "notify"
                    }
                },
            )
            return@SubNavigation
        }
        if (page == "export") {
            ChoicePage(
                title = context.getString(R.string.tools_export_title),
                choices = listOf(
                    TopicExport.Markdown.name to context.getString(R.string.tools_export_md),
                    TopicExport.Text.name to context.getString(R.string.tools_export_text),
                    TopicExport.Json.name to context.getString(R.string.tools_export_json),
                ),
                selected = export.name,
                onBack = back,
                onChoose = { format ->
                    export = TopicExport.valueOf(format)
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = export.mime
                        putExtra(Intent.EXTRA_TITLE, "topic-$topicId.${export.extension}")
                    }
                    try {
                        destination.launch(intent)
                        back()
                    } catch (_: ActivityNotFoundException) {
                        dialog = "export_failed"
                    }
                },
            )
            return@SubNavigation
        }

        ScreenList(pageTitle = context.getString(if (isTopic) R.string.tools_topic_actions else R.string.tools_post_actions), onBack = onBack) { spec ->
            if (canEdit) {
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Edit,
                        label = context.getString(if (isTopic) R.string.tools_edit_topic else R.string.tools_edit_post),
                        secondaryText = context.getString(if (isTopic) R.string.tools_edit_topic_desc else R.string.tools_edit_post_desc),
                        onClick = if (isTopic) onEditTopic else onEditPost,
                    )
                }
            }
            if (writer.writable && isTopic && existingNote != null) {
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
                if (writer.writable) item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = if (notifyLevel == NotificationLevel.Muted) Icons.Rounded.NotificationsOff else Icons.Rounded.NotificationsActive,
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
                        onClick = { dialog = "shareImage" },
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
                if (writer.writable) item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Person.takeIf { contact == null },
                        iconContent = if (contact != null) ({ UserAvatar(contact) }) else null,
                        label = if (contact == null) context.getString(R.string.tools_select_contact) else context.getString(R.string.tools_contact_label, contact),
                        secondaryText = context.getString(R.string.tools_select_contact_desc),
                        enabled = candidates.isNotEmpty(),
                        onClick = { open("contact") },
                    )
                }
                if (writer.writable) item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.MarkEmailUnread,
                        label = context.getString(R.string.tools_mark_unread),
                        secondaryText = context.getString(R.string.tools_mark_unread_desc),
                        onClick = {
                            writer.unread(topicId) {
                                LocalForumStore.readLaterTopics[topicId] = context.getString(R.string.tools_read_later_note)
                                dialog = "unread"
                            }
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
                        writer.recordReading(topicId, mapOf(post.floor to 0L)) {
                            LocalForumStore.lastReadPost[topicId] = post.id
                            dialog = "readPos"
                        }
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
            "contactSaved" -> context.getString(R.string.tools_contact_saved)
            "export_failed" -> context.getString(R.string.tools_export_failed)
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
                icon = Icons.Rounded.Edit,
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
                            writer.topicBookmark(topicId, bookmarkInput.text.toString(), exit.confirm)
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
    val anonymous = AppPreferences.anonymousShare
    val link = TopicLink(detail.id)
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
                if (anonymous) {
                    Text(link.url, style = MaterialTheme.typography.bodySmall, color = scheme.primary)
                    return@Column
                }
                TopicCategoryTag(detail.category, detail.categoryId)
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
        confirmLabel = context.getString(R.string.tools_share_link),
        onConfirm = {
            context.sharePlainText(link.shareText(detail.title, anonymous))
            onDismiss()
        },
    )
}
