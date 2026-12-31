package com.hanhanawa.walnxdo.ui.navigation

import com.hanhanawa.walnxdo.model.ChatWindow
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable
    data object Home : AppRoute

    @Serializable
    data object ReadingMenu : AppRoute

    @Serializable
    data object CommunityMenu : AppRoute

    @Serializable
    data object NotificationCenter : AppRoute

    @Serializable
    data class NotificationCategory(val category: String) : AppRoute

    @Serializable
    data object Notifications : AppRoute

    @Serializable
    data object Settings : AppRoute

    @Serializable
    data class SubPage(val name: String) : AppRoute

    @Serializable
    data object AppUpdate : AppRoute

    @Serializable
    data object UpdateChangelog : AppRoute

    @Serializable
    data object UpdateDownload : AppRoute

    @Serializable
    data object ContentFilter : AppRoute

    @Serializable
    data class ProfilePreference(val key: String) : AppRoute

    @Serializable
    data object ThemeSettings : AppRoute

    @Serializable
    data object ThemePalette : AppRoute

    @Serializable
    data object ThemeColorSpec : AppRoute

    @Serializable
    data object ThemeCustomColor : AppRoute

    @Serializable
    data object DisplayTouch : AppRoute

    @Serializable
    data object GeneralSettings : AppRoute

    @Serializable
    data object DataStorage : AppRoute

    @Serializable
    data object CrashReport : AppRoute

    @Serializable
    data object AccountSecurity : AppRoute

    @Serializable
    data object Login : AppRoute

    @Serializable
    data class Browser(val url: String, val verification: Boolean = false) : AppRoute

    @Serializable
    data object About : AppRoute

    @Serializable
    data object AboutLicenses : AppRoute

    @Serializable
    data class AboutLicenseDetail(val index: Int) : AppRoute

    @Serializable
    data object Operations : AppRoute

    @Serializable
    data object HomeCategories : AppRoute

    @Serializable
    data object HomeFilter : AppRoute

    @Serializable
    data object ReadLater : AppRoute

    @Serializable
    data object Search : AppRoute

    @Serializable
    data class SearchResults(val query: String) : AppRoute

    @Serializable
    data class Topic(
        val id: Long,
        val filterMode: String = "all",
        val search: String? = null,
        val postId: Long? = null,
        val headingIndex: Int? = null,
        val floor: Int? = null,
    ) : AppRoute

    @Serializable
    data class TopicReader(
        val topicId: Long,
        val postId: Long,
        val block: Int = -1,
        val fraction: Float = 0f,
    ) : AppRoute

    @Serializable
    data class MermaidViewer(val topicId: Long) : AppRoute

    @Serializable
    data class ReplyEditor(
        val topicId: Long,
        val replyTo: String? = null,
        val initialAction: String? = null,
        val targetPostId: Long? = null,
        val initialQuote: String? = null,
        val draftKey: String? = null,
    ) : AppRoute

    @Serializable
    data class CreateTopic(val draftKey: String = "new") : AppRoute

    @Serializable
    data class EditPendingRevision(val draftKey: String) : AppRoute

    @Serializable
    data class EditTopic(val topicId: Long) : AppRoute

    @Serializable
    data class EditPost(val topicId: Long, val postId: Long) : AppRoute

    @Serializable
    data class TopicTools(
        val topicId: Long,
        val currentPostId: Long? = null,
        val filterMode: String = "all",
        val search: String = "",
    ) : AppRoute

    @Serializable
    data class TopicTimeline(
        val topicId: Long,
        val currentPostId: Long?,
        val filterMode: String,
        val search: String,
    ) : AppRoute

    @Serializable
    data class PostActions(val topicId: Long, val postId: Long = 0L) : AppRoute

    @Serializable
    data class CodeViewer(val topicId: Long) : AppRoute

    @Serializable
    data class TableViewer(val topicId: Long) : AppRoute

    @Serializable
    data class UserProfile(val username: String) : AppRoute

    @Serializable
    data class UserList(val username: String, val kind: String) : AppRoute

    @Serializable
    data class PersonalList(val kind: String) : AppRoute

    @Serializable
    data class Utility(val kind: String) : AppRoute

    @Serializable
    data class Messages(val mode: String) : AppRoute

    @Serializable
    data class Chat(val window: ChatWindow) : AppRoute {
        constructor(channelId: Long) : this(ChatWindow(channelId))
    }
}
