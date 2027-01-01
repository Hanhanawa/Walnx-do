package com.hanhanawa.walnxdo.ui.screen.messages

import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Unarchive
import com.hanhanawa.walnxdo.model.ChatWindow
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import com.hanhanawa.walnxdo.ui.navigation.LocalWebLinks
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.ChatNotifyLevel
import com.hanhanawa.walnxdo.model.Conversation
import com.hanhanawa.walnxdo.ui.component.ActionMenu
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.DialogAction
import com.hanhanawa.walnxdo.ui.component.LongPressMenuButton
import com.hanhanawa.walnxdo.ui.component.LongPressMenuPage
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.rememberDialogExit
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import com.hanhanawa.walnxdo.ui.state.LocalForumStore

internal fun chatNotifyLevelLabel(context: Context, level: String): String = context.getString(
    when (level) {
        ChatNotifyLevel.Mentions -> R.string.msg_mentions_only
        ChatNotifyLevel.Muted -> R.string.msg_mute
        else -> R.string.msg_all_notifications
    }
)

@Composable
internal fun ChatChannelActions(
    window: ChatWindow,
    conversation: Conversation,
    detail: ForumRequest?,
    request: ForumRequest?,
    visible: Boolean,
    open: (String) -> Unit,
    onDismiss: () -> Unit,
    onBack: (() -> Unit)?,
    onFeedback: (String) -> Unit,
) {
    val context = rememberAppContext()
    val writer = LocalForumActions.current
    val links = LocalWebLinks.current
    val channelId = window.channelId
    val permissions = conversation.permissions
    val canWrite = writer.writable && detail?.settled == true
    val conversations = LocalForumStore.conversations
    var showRename by rememberSaveable(channelId) { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var renameDraft by rememberSaveable(channelId) { mutableStateOf(conversation.title) }
    val members = LocalForumStore.conversationMembers[channelId].orEmpty()
    val memberCount = conversation.memberCount ?: members.size
    val muted = LocalForumStore.mutedConversations[channelId] == true
    val level = LocalForumStore.conversationNotifyLevel[channelId] ?: ChatNotifyLevel.All
    val levelLabel = chatNotifyLevelLabel(context, level)
    val archived = LocalForumStore.archivedConversations[channelId] == true

    if (visible) {
        ActionMenu(
            visible = true,
            title = context.getString(if (conversation.isGroup) R.string.msg_channel_actions else R.string.msg_conversation_actions),
            showSecondaryText = true,
            onDismiss = onDismiss,
            actions = buildList {
                add(DialogAction(Icons.Rounded.Refresh, context.getString(R.string.ops_refresh)) {
                    if (window.isChannel) detail?.refresh() else request?.refresh()
                })
                if (canWrite && permissions.canRename) add(
                    DialogAction(
                        icon = Icons.Rounded.Edit,
                        label = context.getString(R.string.msg_rename_prefix, context.getString(if (conversation.isGroup) R.string.msg_channel_word else R.string.msg_conversation_word)),
                        secondaryText = conversation.title,
                    ) {
                        renameDraft = conversation.title
                        showRename = true
                    },
                )
                if (conversation.isGroup) {
                    add(
                        DialogAction(
                            icon = Icons.Rounded.Groups,
                            label = context.getString(R.string.msg_channel_members),
                            secondaryText = context.getString(R.string.msg_channel_members_count, memberCount),
                        ) { open("members") },
                    )
                }
                if (writer.writable) add(
                    DialogAction(
                        icon = if (muted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        label = context.getString(R.string.msg_dnd_toggle, context.getString(if (muted) R.string.tools_switch_on else R.string.tools_switch_off)),
                        secondaryText = context.getString(R.string.msg_dnd_desc),
                    ) {
                        val target = if (muted) ChatNotifyLevel.Mentions else ChatNotifyLevel.Muted
                        writer.channelNotifications(channelId, target) {
                            LocalForumStore.mutedConversations[channelId] = !muted
                            LocalForumStore.conversationNotifyLevel[channelId] = target
                        }
                    },
                )
                if (writer.writable) add(
                    DialogAction(
                        icon = Icons.Rounded.Notifications,
                        label = context.getString(R.string.msg_notify_level_value, levelLabel),
                        secondaryText = context.getString(R.string.msg_notify_level_desc),
                    ) { open("notify") },
                )
                add(
                    DialogAction(
                        icon = Icons.Rounded.Search,
                        label = context.getString(if (conversation.isGroup) R.string.msg_search_in_channel else R.string.msg_search_in_conversation),
                        secondaryText = context.getString(R.string.msg_search_in_desc, context.getString(if (conversation.isGroup) R.string.msg_channel_in_word else R.string.msg_conversation_in_word)),
                    ) {
                        open("search")
                    },
                )
                if (canWrite && permissions.canFlag) add(
                    DialogAction(
                        icon = Icons.Rounded.Gavel,
                        label = context.getString(R.string.msg_report_chat),
                        secondaryText = context.getString(R.string.forum_open_site),
                    ) { links.openUri("https://linux.do/chat/c/-/$channelId") },
                )
                if (conversation.isGroup && writer.writable) {
                    add(
                        DialogAction(
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            label = context.getString(R.string.msg_leave_channel),
                            secondaryText = context.getString(R.string.msg_leave_desc),
                            destructive = true,
                        ) { showLeaveConfirm = true },
                    )
                } else if (!conversation.isGroup) {
                    add(
                        DialogAction(
                            icon = if (archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            label = context.getString(if (archived) R.string.msg_move_to_inbox else R.string.msg_archive_dm),
                            secondaryText = context.getString(R.string.msg_archive_desc),
                        ) { LocalForumStore.archivedConversations[channelId] = !archived },
                    )
                }
            },
        )
    }

    if (showRename) {
        ChatRenameDialog(
            isGroup = conversation.isGroup,
            initialText = renameDraft.ifBlank { conversation.title },
            sending = writer.sending,
            onDismiss = { showRename = false },
            onConfirm = { newTitle, close ->
                writer.renameChannel(channelId, newTitle) {
                    val index = conversations.indexOfFirst { it.id == channelId }
                    if (index >= 0) {
                        conversations[index] = conversations[index].copy(title = newTitle)
                    }
                    renameDraft = newTitle
                    close()
                    onFeedback(context.getString(R.string.msg_renamed_local))
                }
            },
        )
    }

    if (showLeaveConfirm) {
        ConfirmDialog(
            visible = true,
            onDismiss = { showLeaveConfirm = false },
            title = context.getString(R.string.msg_leave_channel),
            message = context.getString(R.string.msg_leave_confirm_desc),
            destructive = true,
            onConfirm = {
                showLeaveConfirm = false
                writer.leaveChannel(channelId) {
                    conversations.removeAll { it.id == channelId }
                    LocalForumStore.channelPins.remove(channelId)
                    LocalForumStore.conversationMembers.remove(channelId)
                    if (onBack != null) onBack() else onFeedback(context.getString(R.string.msg_left_channel))
                }
            },
        )
    }
}

@Composable
private fun ChatRenameDialog(
    isGroup: Boolean,
    initialText: String,
    sending: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, () -> Unit) -> Unit,
) {
    val rename = rememberSaveable(initialText, saver = TextFieldState.Saver) { TextFieldState(initialText) }
    val focusRequester = remember { FocusRequester() }
    val context = rememberAppContext()
    val scheme = MaterialTheme.colorScheme
    var requestInitialFocus by remember { mutableStateOf(true) }

    val exit = rememberDialogExit(
        onDismissRequest = onDismiss,
        onConfirm = onDismiss,
    )
    val submit = {
        val value = rename.text.toString().trim()
        if (value.isNotEmpty() && !sending && !exit.isClosing()) onConfirm(value, exit.confirm)
    }
    LongPressMenuPage(
        icon = Icons.Rounded.Edit,
        title = context.getString(R.string.msg_rename_prefix, context.getString(if (isGroup) R.string.msg_channel_word else R.string.msg_conversation_word)),
        onDismissRequest = exit.cancel,
        modifier = exit.modifier,
    ) { spec ->
        item(key = "chat-rename-input") {
            LaunchedEffect(focusRequester) {
                if (!requestInitialFocus) return@LaunchedEffect
                withFrameNanos { }
                if (!exit.isClosing()) {
                    requestInitialFocus = false
                    focusRequester.requestFocus()
                }
            }
            BasicTextField(
                state = rename,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = { submit() },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .clip(MaterialTheme.shapes.medium)
                    .background(scheme.surfaceContainer)
                    .border(1.dp, scheme.outlineVariant, MaterialTheme.shapes.medium)
                    .padding(10.dp),
                decorator = { field ->
                    Box {
                        if (rename.text.isEmpty()) {
                            Text(
                                text = context.getString(if (isGroup) R.string.msg_input_channel_name else R.string.msg_input_conversation_name),
                                color = scheme.outline,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        field()
                    }
                },
            )
        }
        item(key = "chat-rename-save") {
            LongPressMenuButton(
                transformationSpec = spec,
                icon = Icons.Rounded.Check,
                label = context.getString(R.string.msg_save),
                enabled = rename.text.isNotBlank() && !sending && !exit.isClosing(),
                onClick = submit,
            )
        }
    }
}
