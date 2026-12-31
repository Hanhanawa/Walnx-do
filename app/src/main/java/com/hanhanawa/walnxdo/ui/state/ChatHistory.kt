package com.hanhanawa.walnxdo.ui.state

import android.content.Context
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.ChatMessage
import com.hanhanawa.walnxdo.model.ChatWindow

internal fun LocalForumStore.chatMessages(window: ChatWindow): List<ChatMessage> {
    if (!window.isChannel) return chatWindows[window].orEmpty()
    return conversations.firstOrNull { it.id == window.channelId }?.messages.orEmpty()
}

// A poll can finish after an edit, send or deletion. Keep changes made since the request began.
internal fun mergeChatPage(
    atRequest: List<ChatMessage>,
    current: List<ChatMessage>,
    incoming: List<ChatMessage>,
    append: Boolean,
    overlap: Boolean,
): List<ChatMessage> {
    val page = when {
        append && incoming.isEmpty() -> atRequest
        append && (atRequest.isEmpty() || incoming.last().id < atRequest.first().id) -> incoming + atRequest
        append -> buildList(incoming.size + atRequest.size) {
            var index = 0
            for (message in incoming) {
                while (index < atRequest.size && atRequest[index].id < message.id) add(atRequest[index++])
                if (atRequest.getOrNull(index)?.id == message.id) index++
                add(message)
            }
            addAll(atRequest.subList(index, atRequest.size))
        }
        overlap -> {
            val start = atRequest.binarySearchBy(incoming.first().id) { it.id }
            if (atRequest.subList(start, atRequest.size) == incoming) return current
            atRequest.subList(0, start) + incoming
        }
        else -> incoming
    }
    if (atRequest === current) return page

    val original = atRequest.associateBy { it.id }
    val result = page.associateByTo(sortedMapOf()) { it.id }
    val removed = original.keys.toMutableSet()
    for (message in current) {
        removed.remove(message.id)
        val previous = original[message.id]
        if (previous == null) result.putIfAbsent(message.id, message)
        if (previous != null && previous != message) result[message.id] = message
    }
    removed.forEach(result::remove)
    return result.values.toList()
}

internal fun LocalForumStore.publishChat(
    window: ChatWindow,
    messages: List<ChatMessage>,
    context: Context? = null,
) {
    if (!window.isChannel) {
        chatWindows[window] = messages
        return
    }
    val index = conversations.indexOfFirst { it.id == window.channelId }
    val channel = conversations.getOrNull(index) ?: return
    val last = messages.lastOrNull()
    val preview = when {
        context == null -> last?.text ?: channel.lastMessage
        last == null -> ""
        last == channel.messages.lastOrNull() -> channel.lastMessage
        else -> {
            val content = when {
                last.recalled -> context.getString(if (last.fromMe) R.string.msg_persist_recalled_me else R.string.msg_persist_recalled_other)
                last.text.isNotBlank() -> last.text
                else -> last.attachmentLabel ?: last.quotedContent
            }
            last.senderUsername?.let { context.getString(R.string.profile_field_value, it, content) } ?: content
        }
    }
    conversations[index] = channel.copy(
        messages = messages,
        lastMessage = preview,
        time = last?.time ?: if (context == null) channel.time else "",
    )
}

internal fun LocalForumStore.updateChatMessage(
    window: ChatWindow,
    id: Long,
    context: Context,
    update: (ChatMessage) -> ChatMessage,
): ChatMessage? {
    val latest = chatMessages(window)
    val index = latest.indexOfFirst { it.id == id }
    val previous = latest.getOrNull(index) ?: return null
    val changed = update(previous)
    if (previous != changed) publishChat(window, latest.toMutableList().apply { set(index, changed) }, context)
    return previous
}

internal fun LocalForumStore.addSentMessage(window: ChatWindow, message: ChatMessage, context: Context) {
    val latest = chatMessages(window)
    val position = latest.binarySearchBy(message.id) { it.id }
    // A poll may already have delivered the server's full representation.
    if (position >= 0) return
    publishChat(window, latest.toMutableList().apply { add(-position - 1, message) }, context)
}

internal fun LocalForumStore.removeChatMessages(window: ChatWindow, ids: Set<Long>, context: Context) {
    publishChat(window, chatMessages(window).filterNot { it.id in ids }, context)
}

internal fun LocalForumStore.applyChatPins(channelId: Long, pinned: List<ChatMessage>) {
    channelPins[channelId] = pinned
    val ids = pinned.mapTo(mutableSetOf()) { it.id }
    fun List<ChatMessage>.withPins(): List<ChatMessage> {
        if (ids.isEmpty() && none { it.pinned }) return this
        return map { message ->
            val pin = !message.recalled && message.id in ids
            if (pin == message.pinned) message else message.copy(pinned = pin)
        }
    }
    for (window in chatWindows.keys.filter { it.channelId == channelId }) {
        chatWindows[window] = chatWindows.getValue(window).withPins()
    }
    val index = conversations.indexOfFirst { it.channelId == channelId }
    val channel = conversations.getOrNull(index) ?: return
    conversations[index] = channel.copy(pinCount = pinned.size, messages = channel.messages.withPins())
}
