package com.hanhanawa.walnxdo.ui.navigation

import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import com.hanhanawa.walnxdo.ui.state.message
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.screen.topic.TopicReaderScreen
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavKey
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.state.rememberTopicPostView
import com.hanhanawa.walnxdo.ui.component.Background
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.screen.topic.CodeViewerScreen
import com.hanhanawa.walnxdo.ui.screen.topic.CreateTopicScreen
import com.hanhanawa.walnxdo.ui.screen.topic.EditPostContent
import com.hanhanawa.walnxdo.ui.screen.topic.EditPostScreen
import com.hanhanawa.walnxdo.ui.screen.topic.EditTopicScreen
import com.hanhanawa.walnxdo.ui.screen.topic.MermaidViewerScreen
import com.hanhanawa.walnxdo.ui.screen.topic.PostActionsScreen
import com.hanhanawa.walnxdo.ui.screen.topic.ReplyEditorScreen
import com.hanhanawa.walnxdo.ui.screen.topic.TableViewerScreen
import com.hanhanawa.walnxdo.ui.screen.topic.TopicScreen
import com.hanhanawa.walnxdo.ui.screen.topic.TopicTimelineScreen
import com.hanhanawa.walnxdo.ui.screen.topic.TopicToolsScreen
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.ForumViewModel
import com.hanhanawa.walnxdo.ui.state.LoadTrigger
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import androidx.navigation3.runtime.EntryProviderScope

internal fun EntryProviderScope<NavKey>.topicEntries(
    navigator: Navigator,
    forum: ForumViewModel,
    topContentRoute: NavKey?,
) {
    val pop = navigator::back
    val actions = forum.actions
    val liveSections = forum.sections
    entry<AppRoute.TopicReader> { route ->
        Background {
            TopicReaderScreen(
                route = route,
                onBack = pop,
                onOpenMermaid = { navigator.open(AppRoute.MermaidViewer(route.topicId)) },
            )
        }
    }
    entry<AppRoute.Topic> { route ->
        Background {
            val resume = remember(route, liveSections, AppPreferences.restoreLastPage) {
                AppPreferences.readingPosition(liveSections.accountId)?.takeIf {
                    it.topicId == route.id && route.postId == null && route.floor == null &&
                        route.headingIndex == null && route.filterMode == "all" && route.search.isNullOrBlank() &&
                        navigator.timelineJump?.first != route
                }
            }
            val requestedPost = route.postId ?: resume?.postId
            LaunchedEffect(route, liveSections, requestedPost) {
                val current = snapshotFlow { forum.topicLoad(route.id) }.first { !it.loading }
                if (!current.verificationOpened) forum.openTopic(route.id, requestedPost, route.floor)
            }
            val targetId = route.postId ?: route.floor?.let { floor ->
                LocalForumStore.topicDetails[route.id]?.posts?.firstOrNull { it.floor == floor }?.id
            }
            TopicScreen(
                topicId = route.id,
                load = forum.topicLoad(route.id, requestedPost),
                resumePosition = resume,
                onRetry = { forum.openTopic(route.id, requestedPost, route.floor, trigger = LoadTrigger.Retry) },
                onLoadMore = { forum.loadMorePosts(route.id, it) },
                filterMode = route.filterMode,
                initialSearch = route.search,
                initialPostId = targetId,
                initialHeadingIndex = route.headingIndex,
                onOpenReader = { id, block, fraction ->
                    navigator.open(AppRoute.TopicReader(route.id, id, block, fraction))
                },
                onOpenFloor = { id, floor -> navigator.open(AppRoute.Topic(id, floor = floor)) },
                reactionRequest = forum.sections::reactionUsers,
                onBack = pop,
                onOpenTopic = { navigator.open(AppRoute.Topic(it)) },
                onOpenReplyEditor = { replyTo, targetPostId ->
                    navigator.open(
                        AppRoute.ReplyEditor(
                            topicId = route.id,
                            replyTo = replyTo,
                            targetPostId = targetPostId,
                        ),
                    )
                },
                onOpenReplyWithAction = { replyTo, action, targetPostId ->
                    navigator.open(
                        AppRoute.ReplyEditor(
                            topicId = route.id,
                            replyTo = replyTo,
                            initialAction = action,
                            targetPostId = targetPostId,
                        ),
                    )
                },
                onOpenReplyWithQuote = { replyTo, quote, targetPostId ->
                    navigator.open(
                        AppRoute.ReplyEditor(
                            topicId = route.id,
                            replyTo = replyTo,
                            initialAction = "quote",
                            targetPostId = targetPostId,
                            initialQuote = quote,
                        ),
                    )
                },
                onOpenPostActions = { postId -> navigator.open(AppRoute.PostActions(route.id, postId)) },
                onOpenTimeline = { postId, filter, search ->
                    navigator.open(AppRoute.TopicTimeline(route.id, postId, filter, search))
                },
                timelinePostId = navigator.timelineJump?.takeIf { it.first == route && topContentRoute == route }?.second,
                onTimelinePostConsumed = navigator::consumeTimelineJump,
                onOpenTools = { postId, filter, search ->
                    navigator.open(AppRoute.TopicTools(route.id, postId, filter, search))
                },
                onOpenMermaidViewer = { navigator.open(AppRoute.MermaidViewer(route.id)) },
                onOpenUser = { username -> navigator.open(AppRoute.UserProfile(username)) },
            )
        }
    }
    entry<AppRoute.ReplyEditor> { route ->
        Background {
            val draft = remember(route, liveSections) { route.draftKey?.let(LocalForumStore::draft) }
            if (route.draftKey != null && draft == null) {
                return@Background LoadFailurePage(R.string.failure_draft_not_found, pop)
            }
            if (route.topicId in LocalForumStore.deletedTopics) {
                return@Background LoadFailurePage(R.string.failure_topic_not_found, pop)
            }
            val view = rememberTopicPostView(route.topicId)
            val floor = draft?.floor
            if (view == null || floor != null && !view.hasFloor(floor) ||
                route.targetPostId != null && route.targetPostId in forum.pendingPostIds(route.topicId)
            ) {
                val load = forum.topicLoad(route.topicId)
                LaunchedEffect(route, liveSections) {
                    // A feed-to-topic load may still own the request when a draft is opened.
                    val ready = snapshotFlow { forum.topicLoad(route.topicId) }.first { !it.loading }
                    if (ready.failure == null || ready.hasMore) forum.openTopic(route.topicId, route.targetPostId, floor)
                }
                if (load.failure != null && !load.hasMore) return@Background LoadFailurePage(load.failure.message, pop) {
                    forum.openTopic(route.topicId, route.targetPostId, floor, trigger = LoadTrigger.Retry)
                }
                return@Background ScreenList(isLoading = true, onBack = pop) {}
            }
            if (view.detail.repliesLocked) {
                val reason = if (view.detail.archived) R.string.failure_topic_archived else R.string.failure_topic_closed
                LoadFailurePage(reasonRes = reason, onBack = pop)
                return@Background
            }
            val targetPost = route.targetPostId?.let { id -> view.detail.posts.firstOrNull { it.id == id } }
                ?: floor?.let { view.detail.posts.firstOrNull { it.floor == floor } }
            if ((route.targetPostId != null || floor != null) && targetPost == null) {
                LoadFailurePage(reasonRes = R.string.failure_post_not_found, onBack = pop)
                return@Background
            }
            ReplyEditorScreen(
                topicId = route.topicId,
                replyTo = route.replyTo,
                initialAction = route.initialAction,
                targetPost = targetPost,
                initialQuote = route.initialQuote,
                draft = draft,
                topicTitle = view.detail.title,
                onBack = pop,
                onPublished = { content, floor, files ->
                    actions.reply(route.topicId, content, floor, files, draft?.remote?.key) {
                        if (navigator.top == route) pop()
                    }
                },
            )
        }
    }
    entry<AppRoute.CreateTopic> { route ->
        Background {
            CreateTopicScreen(
                draftKey = route.draftKey,
                site = forum.site,
                onRetrySite = { forum.loadSite(LoadTrigger.Retry) },
                onSubmit = { draft, category ->
                    actions.createTopic(draft, category) { id ->
                        if (navigator.top == route) {
                            pop()
                            if (id != null) navigator.open(AppRoute.Topic(id))
                        }
                        if (id != null) forum.reload()
                    }
                },
                onBack = pop,
            )
        }
    }
    entry<AppRoute.EditPendingRevision> { route ->
        Background {
            val draft = remember(route, liveSections) { LocalForumStore.draft(route.draftKey) }
            if (draft == null) {
                LoadFailurePage(reasonRes = R.string.failure_draft_not_found, onBack = pop)
                return@Background
            }
            EditPostContent(
                label = draft.title,
                initialBody = draft.body,
                save = { text, files ->
                    actions.saveDraft(draft.copy(body = text, pickedFiles = files), pop)
                },
                onBack = pop,
            )
        }
    }
    entry<AppRoute.EditTopic> { route ->
        Background {
            EditTopicScreen(topicId = route.topicId, onBack = pop)
        }
    }
    entry<AppRoute.EditPost> { route ->
        Background {
            EditPostScreen(topicId = route.topicId, postId = route.postId, onBack = pop)
        }
    }
    entry<AppRoute.TopicTools> { route ->
        Background {
            TopicToolsScreen(
                topicId = route.topicId,
                onOpenTimeline = {
                    // Replace only the tools page so Back restores the original reading position.
                    navigator.replace(
                        route,
                        AppRoute.TopicTimeline(route.topicId, route.currentPostId, route.filterMode, route.search),
                    )
                },
                onOpenMatch = { postId ->
                    navigator.returnToPost(route, route.topicId, postId)
                },
                onOpenCodeViewer = { navigator.open(AppRoute.CodeViewer(route.topicId)) },
                onOpenTableViewer = { navigator.open(AppRoute.TableViewer(route.topicId)) },
                 onBack = pop,
            )
        }
    }
    entry<AppRoute.TopicTimeline> { route ->
        Background {
            TopicTimelineScreen(
                topicId = route.topicId,
                currentPostId = route.currentPostId,
                filterMode = route.filterMode,
                search = route.search,
                stream = forum.topicStream(route.topicId),
                pending = forum.pendingPostIds(route.topicId),
                onLoadPost = { postId -> forum.loadTimelinePost(route.topicId, postId) },
                onBack = pop,
                onSelectPost = { postId ->
                    navigator.returnToPost(route, route.topicId, postId)
                },
            )
        }
    }
    entry<AppRoute.MermaidViewer> { route ->
        Background {
            MermaidViewerScreen(topicId = route.topicId, onBack = pop)
        }
    }
    entry<AppRoute.PostActions> { route ->
        Background {
            PostActionsScreen(
                topicId = route.topicId,
                postId = route.postId,
                onEditTopic = { navigator.open(AppRoute.EditTopic(route.topicId)) },
                onEditPost = { navigator.open(AppRoute.EditPost(route.topicId, route.postId)) },
                onBack = pop,
            )
        }
    }
    entry<AppRoute.CodeViewer> { route ->
        Background { CodeViewerScreen(topicId = route.topicId, onBack = pop) }
    }
    entry<AppRoute.TableViewer> { route ->
        Background { TableViewerScreen(topicId = route.topicId, onBack = pop) }
    }
}
