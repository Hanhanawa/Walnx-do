package com.hanhanawa.walnxdo.ui.state

import com.hanhanawa.walnxdo.model.ForumNotification
import com.hanhanawa.walnxdo.model.NotificationType

internal enum class SystemNotificationLevel(val key: String) {
    All("all"),
    Mentions("mentions"),
    Direct("direct"),
    Silent("silent");

    fun accepts(type: NotificationType): Boolean = when (this) {
        All -> true
        Mentions -> when (type) {
            NotificationType.Reply, NotificationType.Mention, NotificationType.Quote,
            NotificationType.ChatMention, NotificationType.GroupMention -> true
            else -> false
        }
        Direct -> type == NotificationType.PrivateMessage
        Silent -> false
    }
}

// Scoped to one verified session. Advance past read and filtered entries as well as delivered ones.
internal class NotificationTracker {
    private var newestId: Long? = null
    val initialized get() = newestId != null

    fun advance(items: List<ForumNotification>, level: SystemNotificationLevel): Boolean {
        val previous = newestId
        newestId = maxOf(previous ?: 0L, items.maxOfOrNull { it.id } ?: 0L)
        if (previous == null) return false
        return items.any { it.unread && it.id > previous && level.accepts(it.type) }
    }
}
