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
        val current = top as? AppRoute
        if (current != null && current.sameDestination(route)) return
        if (route !in stack) {
            stack.add(route)
            return
        }
        val nextId = (stack.maxOfOrNull { (it as? AppRoute)?.routeInstance() ?: 0L } ?: 0L) + 1L
        val unique = route.withRouteInstance(nextId)
        if (unique != null) {
            stack.add(unique)
            return
        }
        val existing = stack.indexOf(route)
        if (existing >= 0) {
            while (stack.lastIndex > existing) stack.removeAt(stack.lastIndex)
        }
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun replace(current: AppRoute, next: AppRoute) {
        if (top != current) return
        val existing = stack.indexOf(next)
        if (existing >= 0 && existing != stack.lastIndex) {
            while (stack.lastIndex > existing) stack.removeAt(stack.lastIndex)
            return
        }
        stack[stack.lastIndex] = next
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
