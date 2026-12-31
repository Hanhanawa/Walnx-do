package com.hanhanawa.walnxdo.ui.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import com.hanhanawa.walnxdo.data.forum.TopicList
import com.hanhanawa.walnxdo.model.directThread
import com.hanhanawa.walnxdo.ui.component.Background
import com.hanhanawa.walnxdo.ui.component.OperationsHintRegistry
import com.hanhanawa.walnxdo.ui.screen.messages.ChatScreen
import com.hanhanawa.walnxdo.ui.screen.messages.MessagesScreen
import com.hanhanawa.walnxdo.ui.screen.profile.PersonalContentScreen
import com.hanhanawa.walnxdo.ui.screen.profile.UserListScreen
import com.hanhanawa.walnxdo.ui.screen.profile.UserProfileScreen
import com.hanhanawa.walnxdo.ui.screen.profile.PersonalListKind
import com.hanhanawa.walnxdo.ui.screen.profile.ProfileTab
import com.hanhanawa.walnxdo.ui.screen.profile.UtilityPageScreen
import com.hanhanawa.walnxdo.ui.state.DraftTarget
import com.hanhanawa.walnxdo.ui.state.ForumViewModel
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import androidx.navigation3.runtime.EntryProviderScope

internal fun EntryProviderScope<NavKey>.profileAndMessageEntries(
    navigator: Navigator,
    forum: ForumViewModel,
    hintRegistry: OperationsHintRegistry,
    topContentRoute: NavKey?,
) {
    val pop = navigator::back
    val liveSections = forum.sections
    val actions = forum.actions
    val startChat: (String) -> Unit = { username ->
        val existing = LocalForumStore.conversations.directThread(username)
        when (existing) {
            null -> actions.direct(listOf(username)) { navigator.open(AppRoute.Chat(it)) }
            else -> navigator.open(AppRoute.Chat(existing.id))
        }
    }
    val openDraft: (String) -> Unit = open@{ key ->
        val draft = LocalForumStore.draft(key) ?: return@open
        navigator.open(
            when (val target = draft.target) {
                DraftTarget.Topic -> AppRoute.CreateTopic(key)
                DraftTarget.Revision -> AppRoute.EditPendingRevision(key)
                is DraftTarget.Reply -> AppRoute.ReplyEditor(target.topicId, draftKey = key)
            },
        )
    }
    entry<AppRoute.UserProfile> { route ->
        Background {
            val sections = forum.sections
            val profile = sections.profile(route.username)
            LaunchedEffect(profile) { profile.open() }
            UserProfileScreen(
                profile = profile,
                tabRequest = { name, tab ->
                    when (tab) {
                        ProfileTab.Summary -> sections.summary(name)
                        ProfileTab.Topics -> sections.topics(name, TopicList.Created)
                        ProfileTab.Votes -> sections.topics(name, TopicList.Voted)
                        else -> sections.activity(name, tab.filter)
                    }
                },
                username = route.username,
                onOpenTopic = { navigator.open(AppRoute.Topic(it)) },
                onOpenTopicPost = navigator::openTopicPost,
                onOpenFloor = { id, floor -> navigator.open(AppRoute.Topic(id, floor = floor)) },
                onOpenUserList = { username, kind -> navigator.open(AppRoute.UserList(username, kind)) },
                onOpenUser = { navigator.open(AppRoute.UserProfile(it)) },
                onSearchCategory = { navigator.open(AppRoute.SearchResults(it)) },
                onOpenMessages = { startChat(route.username) },
                onOpenPreference = { key ->
                    if (key == "security") {
                        navigator.open(AppRoute.AccountSecurity)
                    } else {
                        navigator.open(AppRoute.ProfilePreference(key))
                    }
                },
                onBack = pop,
                hintRegistry = hintRegistry,
                hintKey = route,
                hintActive = topContentRoute == route,
            )
        }
    }
    entry<AppRoute.UserList> { route ->
        Background {
            val request = forum.sections.userList(route.username, route.kind)
            LaunchedEffect(request) { request.open() }
            UserListScreen(
                request = request,
                username = route.username,
                kind = route.kind,
                onOpenUser = { navigator.open(AppRoute.UserProfile(it)) },
                onBack = pop,
            )
        }
    }
    entry<AppRoute.PersonalList> { route ->
        Background {
            val request = when (route.kind) {
                PersonalListKind.Bookmarks.name -> forum.sections.bookmarks
                PersonalListKind.Drafts.name -> forum.sections.drafts
                PersonalListKind.Following.name -> forum.sections.following
                PersonalListKind.History.name -> forum.sections.history
                else -> null
            }
            var loadedDrafts by rememberSaveable(liveSections.accountId) { mutableStateOf(false) }
            LaunchedEffect(request) {
                if (route.kind == PersonalListKind.Drafts.name && !loadedDrafts) {
                    loadedDrafts = true
                    request?.reload()
                } else {
                    request?.open()
                }
            }
            PersonalContentScreen(
                request = request,
                kind = route.kind,
                onOpenTopic = { navigator.open(AppRoute.Topic(it)) },
                onOpenTopicPost = navigator::openTopicPost,
                onOpenDraft = openDraft,
                onNewDraft = { navigator.open(AppRoute.CreateTopic()) },
                onBack = pop,
            )
        }
    }
    entry<AppRoute.Utility> { route ->
        Background {
            val request = when (route.kind) {
                "groups" -> forum.sections.groups
                "pending" -> forum.sections.pending
                "trust" -> forum.sections.trustRequest
                else -> null
            }
            LaunchedEffect(request) { request?.open() }
            UtilityPageScreen(
                request = request,
                members = forum.sections::members,
                kind = route.kind,
                onEditPending = openDraft,
                onBack = pop,
            )
        }
    }
    entry<AppRoute.Messages> { route ->
        Background {
            val sections = forum.sections
            val channels = sections.channels
            LaunchedEffect(channels) { channels?.reload() }
            MessagesScreen(
                channels = channels,
                directory = sections.directory,
                mailbox = { type -> LocalForumStore.currentUsername?.let { sections.topics(it, type) } },
                onOpenTopic = { navigator.open(AppRoute.Topic(it)) },
                mode = route.mode,
                onOpenThread = { navigator.open(AppRoute.Chat(it)) },
                search = { sections.searchMessages(null, it) },
                onOpenWindow = { navigator.open(AppRoute.Chat(it)) },
                onStartChat = startChat,
                onBack = pop,
                hintRegistry = hintRegistry,
                hintKey = route,
                hintActive = topContentRoute == route,
            )
        }
    }
    entry<AppRoute.Chat> { route ->
        Background {
            val sections = forum.sections
            val window = route.window
            val detail = sections.channel(window.channelId)
            val messages = sections.messages(window)
            LaunchedEffect(detail, messages) {
                if (window.isChannel) detail?.reload() else {
                    detail?.open()
                    messages?.reload()
                }
            }
            ChatScreen(
                detail = detail,
                request = messages,
                memberRequest = sections.channelMembers(window.channelId),
                pinsRequest = sections.channelPins(window.channelId),
                window = window,
                search = { sections.searchMessages(window.channelId, it) },
                onOpenWindow = { navigator.open(AppRoute.Chat(it)) },
                onBack = pop,
                onOpenUser = { username -> navigator.open(AppRoute.UserProfile(username)) },
            )
        }
    }
}
