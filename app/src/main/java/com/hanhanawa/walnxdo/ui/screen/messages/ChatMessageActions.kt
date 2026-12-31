package com.hanhanawa.walnxdo.ui.screen.messages

import androidx.compose.material.icons.automirrored.rounded.Undo
import com.hanhanawa.walnxdo.model.ChatWindow
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.ChatMessage
import com.hanhanawa.walnxdo.model.Conversation
import com.hanhanawa.walnxdo.model.reactionUserCount
import com.hanhanawa.walnxdo.ui.component.ActionMenu
import com.hanhanawa.walnxdo.ui.component.ChatQuickReactions
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.DialogAction
import com.hanhanawa.walnxdo.ui.component.EmojiReactionPicker
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.chatMessages
import com.hanhanawa.walnxdo.ui.state.updateChatMessage
import com.hanhanawa.walnxdo.ui.state.removeChatMessages
import com.hanhanawa.walnxdo.data.copyText

@Composable
internal fun ChatMessageActions(
    window: ChatWindow,
    conversation: Conversation,
    selectedMessageId: Long?,
    canWrite: Boolean,
    request: ForumRequest?,
    pinsRequest: ForumRequest?,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit,
    onOpenWindow: (ChatWindow) -> Unit,
    startEditor: (ChatEditor) -> Unit,
    toggleMessageReaction: (Long, String) -> Unit,
    setPinned: (ChatMessage, Boolean) -> Unit,
    onViewReactions: (Long) -> Unit,
) {
    val channelId = window.channelId
    val context = rememberAppContext()
    val writer = LocalForumActions.current
    val permissions = conversation.permissions
    val canSend = canWrite && permissions.canSend && window.target == null
    val canPin = canWrite && permissions.canManagePins
    val messages = LocalForumStore.chatMessages(window)
    val currentUsername = LocalForumStore.currentUsername
    var reactionTarget by remember(window) { mutableStateOf<Long?>(null) }
    var recallTarget by remember(channelId) { mutableStateOf<Long?>(null) }
    recallTarget?.let { id ->
        ConfirmDialog(
            visible = true,
            title = context.getString(R.string.msg_recall),
            message = context.getString(R.string.msg_confirm_recall),
            destructive = true,
            onDismiss = { recallTarget = null },
            onConfirm = {
                recallTarget = null
                writer.recall(channelId, id) {
                    val previous = LocalForumStore.updateChatMessage(window, id, context) {
                        it.copy(recalled = true, pinned = false, reactions = emptyList())
                    }
                    if (previous?.pinned == true) pinsRequest?.reload()
                    onFeedback(context.getString(R.string.msg_recalled_local))
                }
            },
        )
    }

    selectedMessageId?.let { id -> messages.firstOrNull { it.id == id } }?.let { message ->
        ActionMenu(
            visible = true,
            title = context.getString(R.string.msg_message_actions),
            onDismiss = onDismiss,
            quickActions = if (!canSend || message.recalled) null else ({ afterClose ->
                ChatQuickReactions(
                    recent = LocalForumStore.recentChatReactions,
                    groups = message.reactions,
                    onSelect = { emoji -> afterClose { toggleMessageReaction(message.id, emoji) } },
                    onMore = { afterClose { reactionTarget = message.id } },
                )
            }),
            actions = buildList {
                if (message.recalled) {
                    add(DialogAction(Icons.Rounded.Delete, context.getString(R.string.msg_delete_recall), context.getString(R.string.msg_delete_recall_desc), destructive = true) {
                        LocalForumStore.removeChatMessages(window, setOf(message.id), context)
                    })
                } else {
                    add(DialogAction(Icons.Rounded.ContentCopy, context.getString(R.string.msg_copy)) {
                        val text = message.text.ifBlank { message.attachmentLabel.orEmpty() }
                        onFeedback(context.copyText(text, context.getString(R.string.msg_copied_local)))
                    })
                    if (window.threadId == null && message.threadId != null) {
                        add(DialogAction(Icons.AutoMirrored.Rounded.Chat, context.getString(R.string.msg_open_thread)) {
                            onOpenWindow(ChatWindow(channelId, message.threadId))
                        })
                    }
                    if (window.isChannel && canSend && permissions.threading && message.threadId == null) {
                        add(DialogAction(Icons.AutoMirrored.Rounded.Chat, context.getString(R.string.msg_create_thread)) {
                            writer.startThread(channelId, message.id) { id ->
                                request?.reload()
                                onOpenWindow(ChatWindow(channelId, id))
                            }
                        })
                    }
                    if (canSend) add(DialogAction(Icons.Rounded.FormatQuote, context.getString(R.string.msg_quote)) {
                        val excerpt = message.text.ifBlank { message.attachmentLabel.orEmpty() }
                        startEditor(ChatEditor(initialText = "> ${excerpt}\n", quotedMessageId = message.id))
                    })
                    if (canSend && message.fromMe) {
                        add(DialogAction(Icons.Rounded.Edit, context.getString(R.string.msg_edit_message), context.getString(R.string.msg_edit_desc)) {
                            startEditor(ChatEditor(initialText = message.raw ?: message.text, messageId = message.id))
                        })
                        if (permissions.canDeleteSelf) add(DialogAction(Icons.AutoMirrored.Rounded.Undo, context.getString(R.string.msg_recall), destructive = true) {
                            recallTarget = message.id
                        })
                    }
                    if (canPin) add(DialogAction(
                        Icons.Rounded.PushPin,
                        if (message.pinned) context.getString(R.string.msg_unpin) else context.getString(R.string.msg_pin),
                        context.getString(R.string.msg_pin_desc),
                    ) { setPinned(message, !message.pinned) })
                    val messageReactionTotal = reactionUserCount(message.reactions)
                    if (messageReactionTotal > 0) {
                        add(DialogAction(
                            Icons.Rounded.EmojiEmotions,
                            context.getString(R.string.msg_view_reactions, messageReactionTotal),
                            context.getString(R.string.msg_view_reactions_desc),
                        ) {
                            onViewReactions(message.id)
                        })
                    }
                    if (canWrite && !message.fromMe && permissions.canFlag && writer.chatFlags(message).isNotEmpty()) {
                        add(DialogAction(Icons.Rounded.Gavel, context.getString(R.string.msg_report)) {
                            writer.flagMessage(channelId, message)
                        })
                    }
                    add(DialogAction(Icons.Rounded.Delete, context.getString(R.string.msg_delete), destructive = true) {
                        LocalForumStore.removeChatMessages(window, setOf(message.id), context)
                        onFeedback(context.getString(R.string.msg_deleted_local))
                    })
                }
            },
        )
    }
    reactionTarget?.let { id -> messages.firstOrNull { it.id == id } }?.let { current ->
        val myEmojis = current.reactions
            .filter { it.containsUser(currentUsername) }
            .map { it.emoji }
            .toSet()
        EmojiReactionPicker(
            highlightedEmojis = myEmojis,
            onEmojiSelected = { emoji ->
                toggleMessageReaction(current.id, emoji)
                reactionTarget = null
            },
            onDismiss = { reactionTarget = null },
        )
    }
}

@Composable
internal fun ChatBatchActions(
    window: ChatWindow,
    visible: Boolean,
    selectedIds: List<Long>,
    canWrite: Boolean,
    conversation: Conversation,
    request: ForumRequest?,
    pinsRequest: ForumRequest?,
    onDismiss: () -> Unit,
    finishSelection: (String) -> Unit,
) {
    val channelId = window.channelId
    val context = rememberAppContext()
    val writer = LocalForumActions.current
    val permissions = conversation.permissions
    val canPin = canWrite && permissions.canManagePins
    var deleteSelection by remember { mutableStateOf<List<Long>?>(null) }
    if (visible) {
        val selected = LocalForumStore.chatMessages(window).filter { it.id in selectedIds }
        val unpinned = selected.filterNot { it.pinned || it.recalled }.map { it.id }
        val canDelete = canWrite && selected.isNotEmpty() && selected.all {
            !it.recalled && (permissions.canDeleteOthers || it.fromMe && permissions.canDeleteSelf)
        }
        ActionMenu(
            visible = true,
            title = context.getString(R.string.msg_batch_operations),
            showSecondaryText = true,
            onDismiss = onDismiss,
            actions = buildList {
                add(DialogAction(
                    icon = Icons.Rounded.ContentCopy,
                    label = context.getString(R.string.msg_copy_messages),
                    secondaryText = context.getString(R.string.msg_copy_selected_desc, selected.size),
                ) {
                    val text = selected.joinToString("\n") { it.text.ifBlank { it.attachmentLabel.orEmpty() } }
                    val success = context.getString(R.string.msg_copied_messages, selected.size)
                    finishSelection(context.copyText(text, success))
                })
                if (canPin && unpinned.isNotEmpty()) add(DialogAction(
                    icon = Icons.Rounded.PushPin,
                    label = context.getString(R.string.msg_pin_messages),
                    secondaryText = context.getString(R.string.msg_pin_selected_desc, unpinned.size),
                ) {
                    writer.pinMessages(channelId, unpinned, {
                        pinsRequest?.reload()
                        request?.reload()
                    }) { finishSelection(context.getString(R.string.msg_pinned_messages, unpinned.size)) }
                })
                if (canDelete) add(DialogAction(
                    icon = Icons.Rounded.Delete,
                    label = context.getString(R.string.msg_delete_messages),
                    secondaryText = context.getString(R.string.msg_delete_selected_desc, selected.size),
                    destructive = true,
                ) { deleteSelection = selected.map { it.id } })
            },
        )
    }
    deleteSelection?.let { ids ->
        ConfirmDialog(
            visible = true,
            title = context.getString(R.string.msg_delete_messages),
            message = context.getString(R.string.msg_confirm_delete_selected, ids.size),
            destructive = true,
            onDismiss = { deleteSelection = null },
            onConfirm = {
                deleteSelection = null
                writer.deleteMessages(channelId, ids) {
                    LocalForumStore.removeChatMessages(window, ids.toSet(), context)
                    request?.reload()
                    pinsRequest?.reload()
                    finishSelection(context.getString(R.string.msg_deleted_messages, ids.size))
                }
            },
        )
    }
}
