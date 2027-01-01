package com.hanhanawa.walnxdo.ui.screen.profile

import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Tune
import com.hanhanawa.walnxdo.ui.state.LocalForumSections
import com.hanhanawa.walnxdo.data.forum.ProfileSummary
import com.hanhanawa.walnxdo.data.forum.SummaryUserDto
import com.hanhanawa.walnxdo.ui.component.badgeIcon
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.forum.TopicList
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.CategoryIcon
import com.hanhanawa.walnxdo.model.ForumEntry
import com.hanhanawa.walnxdo.model.ForumUser
import com.hanhanawa.walnxdo.ui.state.TopicPostView
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.ui.state.isVisible
import com.hanhanawa.walnxdo.model.groupBoostsByContent
import com.hanhanawa.walnxdo.model.isLikedBy
import com.hanhanawa.walnxdo.model.reactionsBy
import com.hanhanawa.walnxdo.ui.state.visibleEntries
import com.hanhanawa.walnxdo.ui.component.ActionMenu
import com.hanhanawa.walnxdo.ui.component.Chip
import com.hanhanawa.walnxdo.ui.component.DialogAction
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.OperationsHintRegistry
import com.hanhanawa.walnxdo.ui.component.OperationsHost
import com.hanhanawa.walnxdo.ui.component.OperationsMenuPanel
import com.hanhanawa.walnxdo.ui.component.PollCard
import com.hanhanawa.walnxdo.ui.component.FeedChip
import com.hanhanawa.walnxdo.ui.component.postMetadataStyle
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.ScreenListDefaults
import com.hanhanawa.walnxdo.ui.component.SearchPage
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.UserFeedChip
import com.hanhanawa.walnxdo.ui.component.ProfilePollChip
import com.hanhanawa.walnxdo.ui.component.PostExcerpt
import com.hanhanawa.walnxdo.ui.component.ProfilePostChip
import com.hanhanawa.walnxdo.ui.component.topicFeedItems
import com.hanhanawa.walnxdo.ui.component.TopicLongPressDialog
import com.hanhanawa.walnxdo.ui.component.TopicSummaryBar
import com.hanhanawa.walnxdo.ui.component.WearHorizontalPager
import com.hanhanawa.walnxdo.ui.component.pageRetry
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.message
import com.hanhanawa.walnxdo.ui.state.SearchHistoryState

internal fun profileTopics(user: ForumUser, query: String, type: TopicList = TopicList.Created): List<TopicSummary> {
    val term = query.trim()
    return LocalForumStore.profileTopicIds[user.username to type].orEmpty().mapNotNull { id ->
        val topic = LocalForumStore.knownTopics[id] ?: return@mapNotNull null
        if (!topic.isVisible()) return@mapNotNull null
        if (user.isCurrentUser && term.isNotEmpty() && !topic.title.contains(term, true) && !topic.author.contains(term, true)) {
            return@mapNotNull null
        }
        topic
    }
}

internal enum class ProfileTab(@StringRes val title: Int, val filter: String = "") {
    Summary(R.string.profile_tab_summary),
    Activity(R.string.profile_tab_activity, "4,5"),
    Topics(R.string.profile_tab_topics),
    Replies(R.string.profile_tab_replies, "5"),
    Likes(R.string.profile_tab_likes, "1"),
    Reactions(R.string.profile_tab_reactions, "reactions"),
    Boosts(R.string.profile_tab_boosts, "boosts"),
    Votes(R.string.profile_tab_votes),
}

@Composable
internal fun UserProfileScreen(
    username: String,
    profile: ForumRequest,
    tabRequest: (String, ProfileTab) -> ForumRequest,
    onOpenTopic: (Long) -> Unit,
    onOpenFloor: (Long, Int) -> Unit,
    onOpenTopicPost: (Long, Long) -> Unit = { topicId, _ -> onOpenTopic(topicId) },
    onOpenMessages: () -> Unit = {},
    onOpenUserList: (String, String) -> Unit = { _, _ -> },
    onOpenUser: (String) -> Unit,
    onSearchCategory: (String) -> Unit,
    onOpenPreference: (String) -> Unit = {},
    onBack: (() -> Unit)? = null,
    hintRegistry: OperationsHintRegistry? = null,
    hintKey: Any? = null,
    hintActive: Boolean = true,
) {
    val writer = LocalForumActions.current
    val context = rememberAppContext()
    var profileMenuOpen by rememberSaveable(username) { mutableStateOf(false) }
    var topicQuery by rememberSaveable(username) { mutableStateOf("") }
    val topicSearchHistory = remember(username) { SearchHistoryState() }
    var showTopicResults by rememberSaveable(username) { mutableStateOf(false) }
    SubNavigation { page, open, back ->
    val user = LocalForumStore.user(username)
    val pagerState = rememberPagerState(pageCount = { ProfileTab.entries.size })
    if (user == null && profile.load.loading) {
        WearHorizontalPager(pagerState, ProfileTab.entries) { tab ->
            ScreenList(
                subPageTitle = if (tab == ProfileTab.Summary) username else stringResource(tab.title),
                isLoading = true,
                onBack = onBack,
            ) {}
        }
        return@SubNavigation
    }
    if (user == null) {
        LoadFailurePage(
            reasonRes = profile.load.failure?.message ?: R.string.failure_user_not_found,
            onBack = onBack,
            onRetry = profile::retry,
        )
        return@SubNavigation
    }
    val summary = LocalForumSections.current.summaries[user.username]
    val isSelf = user.isCurrentUser && AppPreferences.loggedIn
    val pinnedTopicIds = if (isSelf) LocalForumStore.pinnedTopics[user.username].orEmpty() else emptyList()
    val featuredTopicIds = if (isSelf) LocalForumStore.featuredTopics[user.username].orEmpty() else emptyList()
    var longPressedProfileTopic by remember { mutableStateOf<TopicSummary?>(null) }
    var expandedPollId by rememberSaveable(user.username) { mutableStateOf<String?>(null) }

    val profileOverride = LocalForumStore.profileOverrides[user.username]
    val effectiveDisplayName = profileOverride?.displayName?.takeIf { it.isNotBlank() } ?: user.displayName
    val effectiveBio = profileOverride?.bio ?: user.bio
    val effectiveTitle = profileOverride?.title?.takeIf { it.isNotBlank() } ?: user.title
    val effectiveLocation = profileOverride?.location ?: user.location
    val effectiveWebsite = profileOverride?.website ?: user.website
    val avatarPaletteKey = user.username
    val avatarImageKey = LocalForumStore.profileAvatarImages[user.username]

    val following = LocalForumStore.followingUsers[user.username] == true
    val views by remember {
        derivedStateOf {
                LocalForumStore.topicDetails.values.mapNotNull { detail ->
                    if (detail.isPrivateMessage) return@mapNotNull null
                    val topic = LocalForumStore.knownTopics[detail.id]?.takeIf { it.isVisible() } ?: return@mapNotNull null
                val current = if (topic.title == detail.title) topic else topic.copy(title = detail.title)
                current to TopicPostView(detail)
            }
        }
    }
    val posts by remember {
        derivedStateOf {
            views.flatMap { (topic, view) -> view.detail.posts.map { ForumEntry(topic, it) } }
        }
    }
    val authored by remember(user, isSelf) {
        derivedStateOf {
            posts.filter { (_, post) ->
                when {
                    isSelf -> LocalForumStore.owns(post) == true
                    user.id != null && post.userId != null -> user.id == post.userId
                    else -> post.author.equals(user.username, true)
                }
            }
        }
    }

    if (page == "edit") {
        EditProfileScreen(
            user = user,
            effectiveDisplayName = effectiveDisplayName,
            effectiveTitle = effectiveTitle,
            sourceBio = profileOverride?.bio ?: user.bioRaw ?: effectiveBio,
            effectiveLocation = effectiveLocation,
            effectiveWebsite = effectiveWebsite,
            avatarImageKey = avatarImageKey,
            back = back,
        )
        return@SubNavigation
    }

    val activeTab = ProfileTab.entries[pagerState.currentPage]
    val request = tabRequest(user.username, activeTab)
    val tabActive = hintActive && page == "root" && LocalScreenIsActive.current && !pagerState.isScrollInProgress && !profileMenuOpen
    LaunchedEffect(request, profile.settled, tabActive) {
        if (tabActive && (activeTab != ProfileTab.Summary || profile.settled)) request.open()
    }
    val accountActions = listOfNotNull(
        IconAction(Icons.Rounded.Edit, context.getString(R.string.profile_edit_title)) { open("edit") }.takeIf { writer.writable },
        IconAction(Icons.Rounded.Shield, context.getString(R.string.profile_security)) { onOpenPreference("security") },
    )
    val preferenceActions = listOf(
        IconAction(Icons.Rounded.Notifications, context.getString(R.string.pref_section_notifications)) { onOpenPreference("notifications") },
        IconAction(Icons.Rounded.Email, context.getString(R.string.pref_section_emails)) { onOpenPreference("emails") },
        IconAction(Icons.Rounded.TrackChanges, context.getString(R.string.pref_section_tracking)) { onOpenPreference("tracking") },
        IconAction(Icons.Rounded.Group, context.getString(R.string.pref_section_users)) { onOpenPreference("users") },
        IconAction(Icons.Rounded.ChatBubble, context.getString(R.string.pref_section_chat)) { onOpenPreference("chat") },
        IconAction(Icons.Rounded.CalendarMonth, context.getString(R.string.pref_section_calendar)) { onOpenPreference("calendar") },
    )
    if (page == "topicsSearch") {
        SearchPage(
            title = context.getString(R.string.profile_search_my_topics),
            history = topicSearchHistory,
            initialQuery = topicQuery,
            onBack = back,
            onSearch = { value ->
                topicQuery = value
                showTopicResults = true
                back()
            },
        )
        return@SubNavigation
    }
    if (page == "account" || page == "preferences") {
        val actions = if (page == "account") accountActions else preferenceActions
        ScreenList(pageTitle = context.getString(if (page == "account") R.string.profile_account_section else R.string.profile_preferences_section), onBack = back) { spec ->
            lazySegmentedColumn(actions, { it.label }) { action ->
                SettingsJumpPageWidget(
                    spec,
                    action.label,
                    onClick = action.onClick,
                    icon = action.icon,
                    enabled = action.enabled,
                )
            }
        }
        return@SubNavigation
    }

    LaunchedEffect(showTopicResults) {
        if (showTopicResults) {
            pagerState.scrollToPage(ProfileTab.Topics.ordinal)
            showTopicResults = false
        }
    }
    OperationsHost(
        menuKey = "user-profile-actions-${user.username}".takeIf { isSelf },
        menuOpen = profileMenuOpen && isSelf,
        menuActive = profileMenuOpen && isSelf,
        hintRegistry = hintRegistry,
        hintKey = hintKey,
        hintActive = hintActive && isSelf,
        menuContent = { onClosing ->
            ProfileActionsPanel(
                onClosing = onClosing,
                onClose = { profileMenuOpen = false },
                onOpenAccount = { open("account") },
                onOpenPreferences = { open("preferences") },
                onOpenTopicSearch = { open("topicsSearch") },
            )
        },
    ) {
        val failed = !request.load.appending && request.load.failure != null ||
            activeTab == ProfileTab.Summary && profile.load.failure != null
        WearHorizontalPager(pagerState, ProfileTab.entries, showPageIndicator = !failed) { tab ->
            val tabPage = tabRequest(user.username, tab)
            val listState = rememberTransformingLazyColumnState()
            val summaryTab = tab == ProfileTab.Summary
            if (showLoadFailure(onBack, profile.takeIf { summaryTab }, tabPage, hasContent = summaryTab)) return@WearHorizontalPager
            val pageTitle = context.getString(tab.title)
            val firstLoad = tabPage.pageLoading() || summaryTab && profile.pageLoading()
            Box(Modifier.fillMaxSize()) {
                if (summaryTab && !firstLoad) {
                    UserSpaceBackground(listState, effectiveDisplayName, avatarPaletteKey, avatarImageKey)
                }
                ScreenList(
                    listState = listState,
                    edgeButtonSpacing = ScreenListDefaults.ItemSpacing,
                    pageTitle = pageTitle.takeUnless { tab == ProfileTab.Summary },
                    subPageTitle = if (tab == ProfileTab.Summary) effectiveDisplayName else pageTitle,
                    onBack = onBack,
                    onOpenPanel = if (isSelf) ({ profileMenuOpen = true }) else null,
                    panelLabel = stringResource(R.string.profile_actions_title),
                    hasOperationsPanel = isSelf,
                    isLoading = firstLoad,
                    isRefreshing = tabPage.refreshing || summaryTab && profile.refreshing,
                    onEndReached = if (tabActive && tab == activeTab) tabPage.onNextPage else null,
                ) { spec ->
                    when (tab) {
                        ProfileTab.Summary -> {
                            item(key = "user-space-header") {
                                ScaledItem(transformationSpec = spec) {
                                    UserSpaceHeader(
                                        user = user,
                                        displayName = effectiveDisplayName,
                                        avatarImageKey = avatarImageKey,
                                        stats = summary?.stats,
                                        bio = effectiveBio,
                                        bioCooked = user.bioCooked.takeIf { profileOverride?.bio.isNullOrBlank() },
                                        location = effectiveLocation,
                                        website = effectiveWebsite,
                                        isSelf = isSelf,
                                        isFollowing = following,
                                        onOpenFollowers = { onOpenUserList(user.username, "followers") },
                                        onOpenFollowing = { onOpenUserList(user.username, "following") },
                                        onToggleFollow = { writer.follow(user.username, !following) },
                                        onOpenMessages = onOpenMessages,
                                    )
                                }
                            }
                            profileSummaryItems(
                                spec = spec,
                                user = user,
                                summary = summary,
                                featured = if (featuredTopicIds.isEmpty()) emptyList() else views.filter { (topic, view) ->
                                    topic.id in featuredTopicIds && view.detail.posts.any { it.floor == 1 }
                                }.map { it.first },
                                onOpenTopic = onOpenTopic,
                                onOpenFloor = onOpenFloor,
                                onLongClick = { longPressedProfileTopic = it },
                                onOpenUser = onOpenUser,
                                onSearchCategory = onSearchCategory,
                                onOpenBadges = { onOpenUserList(user.username, "badges") },
                            )
                        }
                        ProfileTab.Topics -> {
                            val sortedAuthored = profileTopics(user, topicQuery).sortedWith(
                                compareByDescending<TopicSummary> { it.id in pinnedTopicIds }
                                    .thenByDescending { it.id in featuredTopicIds },
                            )
                            if (sortedAuthored.isEmpty() && tabPage.showEmpty) {
                                val message = when {
                                    isSelf && topicQuery.isNotBlank() -> context.getString(R.string.profile_no_matching_topics)
                                    else -> context.getString(R.string.profile_empty_item, pageTitle)
                                }
                                item { EmptyState(spec, Icons.AutoMirrored.Rounded.Article, message) }
                            }
                            topicFeedItems(
                                topics = sortedAuthored,
                                showCategory = topicQuery.isBlank(),
                                transformationSpec = spec,
                                onOpenTopic = onOpenTopic,
                                onLongClick = { longPressedProfileTopic = it },
                                key = { "user-topic-${it.id}" },
                                describeState = { topic ->
                                    buildList {
                                        if (topic.id in pinnedTopicIds) add(context.getString(R.string.profile_pinned))
                                        if (topic.id in featuredTopicIds) add(context.getString(R.string.profile_featured))
                                    }.takeIf { it.isNotEmpty() }?.joinToString(" · ")
                                },
                            )
                        }
                        ProfileTab.Votes -> {
                            val voted = profileTopics(user, "", TopicList.Voted)
                            val polls = views.flatMap { (topic, view) ->
                                if (!isSelf) return@flatMap emptyList()
                                view.detail.posts.flatMap { post ->
                                    post.polls.filter { post.author == user.username || it.selected.isNotEmpty() }.map { topic to it }
                                }
                            }
                            if (polls.isEmpty() && voted.isEmpty() && tabPage.showEmpty) {
                                item { EmptyState(spec, Icons.Rounded.ThumbUp, context.getString(R.string.profile_no_votes)) }
                            }
                            polls.forEach { (topic, poll) ->
                                val expanded = expandedPollId == poll.key
                                item(key = "user-poll-${poll.key}") {
                                    ProfilePollChip(
                                        topic = topic,
                                        poll = poll,
                                        transformationSpec = spec,
                                        expanded = expanded,
                                        onToggle = { expandedPollId = if (expanded) null else poll.key },
                                        onLongClick = { longPressedProfileTopic = topic },
                                    )
                                }
                                if (expanded) {
                                    item(key = "user-poll-options-${poll.key}") {
                                        PollCard(
                                            poll = poll,
                                            spec = spec,
                                            onOpenTopic = { onOpenTopic(topic.id) },
                                            onTopicActions = { longPressedProfileTopic = topic },
                                        )
                                    }
                                }
                            }
                            topicFeedItems(voted, spec, onOpenTopic, onLongClick = { longPressedProfileTopic = it })
                        }
                        ProfileTab.Activity, ProfileTab.Replies, ProfileTab.Likes, ProfileTab.Reactions, ProfileTab.Boosts -> {
                            val myReactions = LocalForumStore.postReactions.takeIf { isSelf }
                            val local = when (tab) {
                                ProfileTab.Activity -> authored
                                ProfileTab.Replies -> authored.filter { it.post.floor != 1 }
                                ProfileTab.Likes -> posts.filter { it.post.isLikedBy(user.username, myReactions?.get(it.post.id), LocalForumStore.currentUsername) }
                                ProfileTab.Reactions -> posts.mapNotNull { entry ->
                                    val emojis = entry.post.reactionsBy(user.username, myReactions?.get(entry.post.id), LocalForumStore.currentUsername)
                                    if (emojis.isEmpty()) return@mapNotNull null
                                    entry.copy(reactions = emojis)
                                }
                                ProfileTab.Boosts -> posts.flatMap { entry ->
                                    groupBoostsByContent(LocalForumStore.boostsFor(entry.post))
                                        .filter { group -> group.users.any { it.equals(user.username, true) } }
                                        .map { entry.copy(boost = it.content) }
                                }
                            }
                            val remote = LocalForumStore.activities[user.username to tab.filter].orEmpty().visibleEntries()
                            val entries = (remote + local).distinctBy { it.post.id to it.boost }
                            if (entries.isEmpty() && tabPage.showEmpty) {
                                val message = when (tab) {
                                    ProfileTab.Likes -> context.getString(R.string.profile_no_liked_entries)
                                    ProfileTab.Replies -> context.getString(R.string.profile_no_replies)
                                    else -> context.getString(R.string.profile_empty_item, pageTitle)
                                }
                                item { EmptyState(spec, Icons.Rounded.ChatBubble, message) }
                            }
                            items(entries, key = { "${tab.name}-${it.topic.id}-${it.post.id}-${it.boost.orEmpty()}" }) { entry ->
                                val topic = entry.topic
                                ProfilePostChip(
                                    topic = topic,
                                    post = entry.post,
                                    transformationSpec = spec,
                                    likedBy = user.username.takeIf { tab == ProfileTab.Likes },
                                    reactions = entry.reactions,
                                    boost = entry.boost,
                                    onClick = {
                                        if (tab == ProfileTab.Activity && entry.post.floor == 1) onOpenTopic(topic.id)
                                        else onOpenTopicPost(topic.id, entry.post.id)
                                    },
                                    onLongClick = { longPressedProfileTopic = topic },
                                )
                            }
                        }
                    }
                    pageRetry(spec, tabPage)
                    if (onBack == null) item(key = "user-space-bottom-spacer-${tab.name}") {
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
    longPressedProfileTopic?.let { topic ->
        if (!isSelf || !writer.writable) {
            TopicLongPressDialog(topic) { longPressedProfileTopic = null }
            return@let
        }
        ProfileTopicActionsDialog(
            topic = topic,
            username = user.username,
            onDismiss = { longPressedProfileTopic = null },
        )
    }
    }
}

private fun TransformingLazyColumnScope.profileSummaryItems(
    spec: TransformationSpec,
    user: ForumUser,
    summary: ProfileSummary?,
    featured: List<TopicSummary>,
    onOpenTopic: (Long) -> Unit,
    onOpenFloor: (Long, Int) -> Unit,
    onLongClick: (TopicSummary) -> Unit,
    onOpenUser: (String) -> Unit,
    onSearchCategory: (String) -> Unit,
    onOpenBadges: () -> Unit,
) {
    fun heading(@StringRes title: Int) {
        item(key = "summary-title-$title") { SectionHeader(spec, stringResource(title)) }
    }

    val siteFeature = user.featuredTopic?.let { feature ->
        val known = LocalForumStore.knownTopics[feature.id]
        val category = LocalForumStore.categories.firstOrNull { it.id == feature.categoryId }?.name
        feature.copy(
            author = feature.author.ifBlank { known?.author.orEmpty() },
            authorId = feature.authorId ?: known?.authorId,
            category = category ?: known?.category.orEmpty(),
            excerpt = feature.excerpt.ifBlank { known?.excerpt.orEmpty() },
        )
    }?.takeIf(TopicSummary::isVisible)
    if (siteFeature != null) {
        heading(R.string.profile_featured_topics)
        topicFeedItems(listOf(siteFeature), spec, onOpenTopic, onLongClick, key = { "site-feature-${it.id}" })
    }
    val localFeatures = featured.filterNot { it.id == siteFeature?.id }
    if (localFeatures.isNotEmpty()) {
        heading(R.string.profile_local_featured_topics)
        topicFeedItems(localFeatures, spec, onOpenTopic, onLongClick, key = { "summary-featured-${it.id}" })
    }
    if (summary == null) return
    val topics = summary.topics.filter(TopicSummary::isVisible)
    if (topics.isNotEmpty()) {
        heading(R.string.profile_top_topics)
        items(topics, key = { "summary-topic-${it.id}" }) { topic ->
            val category = LocalForumStore.categories.firstOrNull { it.id == topic.categoryId }?.name
            TopicSummaryBar(
                topic = topic.copy(category = category ?: topic.category, authorId = user.id),
                transformationSpec = spec,
                note = topic.likes?.let { stringResource(R.string.profile_summary_likes, it) },
                onClick = { onOpenTopic(topic.id) },
                onLongClick = { onLongClick(topic) },
            )
        }
    }
    val replies = summary.replies.filter { it.topic.isVisible() }
    if (replies.isNotEmpty()) {
        heading(R.string.profile_top_replies)
        items(replies, key = { "summary-reply-${it.topic.id}-${it.floor}" }) { reply ->
            val topic = reply.topic
            FeedChip(
                label = user.username,
                author = user.username,
                authorId = user.id,
                transformationSpec = spec,
                openLabel = stringResource(R.string.profile_open_reply),
                onClick = { onOpenFloor(topic.id, reply.floor) },
                onLongClick = { onLongClick(topic) },
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    PostExcerpt(topic.id, reply.floor, "", topic.title)
                    reply.likes?.let { likes ->
                        Text(
                            stringResource(R.string.profile_summary_likes, likes),
                            style = MaterialTheme.typography.postMetadataStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
    val links = summary.links.filter { it.topic.isVisible() }
    if (links.isNotEmpty()) {
        heading(R.string.profile_top_links)
        items(links.size, key = { "summary-link-$it" }) { index ->
            val link = links[index]
            Chip(
                spec, link.title,
                icon = Icons.Rounded.Link,
                secondaryLabel = stringResource(R.string.profile_summary_link, link.clicks, link.topic.title),
                marqueeHeadline = true,
                onClick = { onOpenFloor(link.topic.id, link.floor) },
            )
        }
    }

    fun interactions(@StringRes title: Int, users: List<SummaryUserDto>) {
        if (users.isEmpty()) return
        heading(title)
        items(users, key = { "summary-$title-${it.username}" }) { person ->
            UserFeedChip(
                transformationSpec = spec,
                username = person.username,
                displayName = person.username,
                description = stringResource(R.string.profile_summary_interactions, person.count),
                onClick = { onOpenUser(person.username) },
            )
        }
    }
    val stats = summary.stats
    interactions(R.string.profile_most_replied_to, stats.mostRepliedTo)
    interactions(
        if (user.isCurrentUser) R.string.profile_most_liked_by else R.string.profile_most_liked_by_user,
        stats.mostLikedBy,
    )
    interactions(R.string.profile_most_liked, stats.mostLiked)

    if (stats.categories.isNotEmpty()) {
        heading(R.string.profile_top_categories)
        items(stats.categories, key = { "summary-category-${it.id}" }) { category ->
            ActionButton(
                transformationSpec = spec,
                label = category.name,
                iconContent = { CategoryIcon(category.id) },
                secondaryText = stringResource(R.string.profile_summary_category, category.topicCount, category.postCount),
                onClick = { onSearchCategory(category.name) },
            )
        }
    }
    if (summary.badges.isEmpty()) {
        item { Chip(spec, stringResource(R.string.profile_badges_title), icon = Icons.Rounded.MilitaryTech, onClick = onOpenBadges) }
        return
    }
    heading(R.string.profile_top_badges)
    items(summary.badges, key = { "summary-badge-${it.id}" }) { badge ->
        Chip(spec, badge.name, icon = badge.badgeIcon(), marqueeHeadline = true, onClick = onOpenBadges)
    }
}

@Composable
private fun ProfileActionsPanel(
    onClosing: () -> Unit,
    onClose: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenPreferences: () -> Unit,
    onOpenTopicSearch: () -> Unit,
) {
    val context = rememberAppContext()
    val actions = listOf(
        IconAction(Icons.Rounded.Search, context.getString(R.string.profile_search_my_topics), onOpenTopicSearch),
        IconAction(Icons.Rounded.Person, context.getString(R.string.profile_account_section), onOpenAccount),
        IconAction(Icons.Rounded.Tune, context.getString(R.string.profile_preferences_section), onOpenPreferences),
    )
    OperationsMenuPanel(
        title = context.getString(R.string.profile_actions_title),
        actions = actions,
        onClose = onClose,
        onClosing = onClosing,
    )
}

@Composable
private fun ProfileTopicActionsDialog(
    topic: TopicSummary,
    username: String,
    onDismiss: () -> Unit,
) {
    val context = rememberAppContext()
    val writer = LocalForumActions.current
    val pinnedIds = LocalForumStore.pinnedTopics[username].orEmpty()
    val featuredIds = LocalForumStore.featuredTopics[username].orEmpty()
    val pinned = topic.id in pinnedIds
    val featured = topic.id in featuredIds
    val bookmarked = LocalForumStore.bookmarkedTopics.containsKey(topic.id)
    ActionMenu(
        visible = true,
        title = context.getString(R.string.tools_topic_actions),
        onDismiss = onDismiss,
        actions = listOf(
            DialogAction(
                icon = Icons.Rounded.PushPin,
                label = context.getString(if (pinned) R.string.profile_cancel_pin else R.string.profile_pin),
                secondaryText = context.getString(R.string.profile_pin_desc),
            ) {
                LocalForumStore.pinnedTopics[username] = if (pinned) pinnedIds - topic.id else pinnedIds + topic.id
            },
            DialogAction(
                icon = Icons.Rounded.Star,
                label = context.getString(if (featured) R.string.profile_cancel_featured else R.string.profile_set_featured),
                secondaryText = context.getString(R.string.profile_featured_desc),
            ) {
                LocalForumStore.featuredTopics[username] = if (featured) featuredIds - topic.id else featuredIds + topic.id
            },
            DialogAction(
                icon = if (bookmarked) Icons.Rounded.BookmarkRemove else Icons.Rounded.BookmarkAdd,
                label = context.getString(if (bookmarked) R.string.profile_unbookmark else R.string.profile_add_bookmark),
                secondaryText = context.getString(R.string.profile_bookmark_desc),
            ) {
                writer.topicBookmark(topic.id)
            },
        ),
    )
}
