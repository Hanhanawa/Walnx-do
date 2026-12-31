package com.hanhanawa.walnxdo.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf

internal class Navigator(private val stack: NavBackStack<NavKey>) {
    val entries get() = stack.toList()
    val top get() = stack.last()
    var timelineJump by mutableStateOf<Pair<AppRoute.Topic, Long>?>(null)
        private set

    fun open(route: AppRoute) {
        stack.add(route)
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun replace(current: AppRoute, next: AppRoute) {
        if (top == current) stack[stack.lastIndex] = next
    }

    fun openTopicPost(topicId: Long, postId: Long) {
        open(AppRoute.Topic(topicId, postId = postId))
    }

    fun returnToPost(from: AppRoute, topicId: Long, postId: Long) {
        if (top != from) return
        back()
        val topic = top as? AppRoute.Topic ?: return
        if (topic.id == topicId) timelineJump = topic to postId
    }

    fun consumeTimelineJump() {
        timelineJump = null
    }
}
