package com.hanhanawa.walnxdo.ui.screen.profile

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.ForumUser
import com.hanhanawa.walnxdo.model.LocalProfileData
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.model.groupBoostsByContent
import com.hanhanawa.walnxdo.model.homeTopics
import com.hanhanawa.walnxdo.model.isLikedBy
import com.hanhanawa.walnxdo.model.reactionsBy
import com.hanhanawa.walnxdo.model.rememberTopicPostView
import com.hanhanawa.walnxdo.ui.component.ActionMenu
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.Chip
import com.hanhanawa.walnxdo.ui.component.CompactChipButton
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.DialogAction
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.OperationList
import com.hanhanawa.walnxdo.ui.component.OperationsHintRegistry
import com.hanhanawa.walnxdo.ui.component.OperationsHost
import com.hanhanawa.walnxdo.ui.component.OperationsMenuPanel
import com.hanhanawa.walnxdo.ui.component.PollCard
import com.hanhanawa.walnxdo.ui.component.FeedChip
import com.hanhanawa.walnxdo.ui.component.postMetadataStyle
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SearchPage
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.UserFeedChip
import com.hanhanawa.walnxdo.ui.component.ProfilePollChip
import com.hanhanawa.walnxdo.ui.component.ProfilePostChip
import com.hanhanawa.walnxdo.ui.component.snapshot
import com.hanhanawa.walnxdo.ui.component.topicFeedItems
import com.hanhanawa.walnxdo.ui.component.TopicLongPressDialog
import com.hanhanawa.walnxdo.ui.component.TopicSummaryBar
import com.hanhanawa.walnxdo.ui.component.WearAvatar
import com.hanhanawa.walnxdo.ui.component.WearHorizontalPager
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.rememberSystemImagePicker
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsTextFieldWidget
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.DraftTarget
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.LocalPostBookmark
import com.hanhanawa.walnxdo.ui.state.LocalProfileOverride

private enum class BookmarkFilter(@StringRes val labelRes: Int) {
    All(R.string.profile_bookmark_all), Recent(R.string.profile_bookmark_recent), Archived(R.string.profile_bookmark_archived);

    fun accepts(archived: Boolean, savedAt: Long) = when (this) {
        All -> true
        Recent -> !archived && LocalForumStore.isRecentBookmark(savedAt)
        Archived -> archived
    }
}

private fun visibleTopics() = homeTopics().filterNot {
    it.id in LocalForumStore.deletedTopics || AppPreferences.isTopicFiltered(it.title, it.author, it.excerpt)
}

private fun savedTopics(filter: BookmarkFilter) = visibleTopics().filter {
    it.id in LocalForumStore.bookmarkedTopics && filter.accepts(
        LocalForumStore.isTopicBookmarkArchived(it.id), LocalForumStore.bookmarkTime(it.id),
    )
}.sortedByDescending { LocalForumStore.bookmarkTime(it.id) }

private fun savedFloors(filter: BookmarkFilter) = LocalForumStore.bookmarkedPosts.values
    .filter { filter.accepts(it.archived, it.bookmarkedAt) }
    .sortedByDescending { it.bookmarkedAt }

private fun startOfWeek(): Long = java.util.Calendar.getInstance().apply {
    firstDayOfWeek = java.util.Calendar.MONDAY
    set(java.util.Calendar.DAY_OF_WEEK, firstDayOfWeek)
    set(java.util.Calendar.HOUR_OF_DAY, 0)
    set(java.util.Calendar.MINUTE, 0)
    set(java.util.Calendar.SECOND, 0)
    set(java.util.Calendar.MILLISECOND, 0)
}.timeInMillis

@Composable
private fun TransformingLazyColumnItemScope.FloorBookmarkCard(
    spec: TransformationSpec,
    bookmark: LocalPostBookmark,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
) {
    val context = rememberAppContext()
    FeedChip(
        label = LocalForumStore.editedTitles[bookmark.topicId]
            ?: bookmark.topicTitle.ifBlank { context.getString(R.string.profile_topic_id_fallback, bookmark.topicId) },
        author = bookmark.author,
        transformationSpec = spec,
        openLabel = context.getString(R.string.profile_open_reply),
        actionsLabel = context.getString(R.string.tools_post_actions),
        onClick = onClick,
        onLongClick = onLongClick,
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            AutoMarqueeText(
                text = context.getString(R.string.topic_floor_author, bookmark.floor, bookmark.author),
                style = MaterialTheme.typography.postMetadataStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (bookmark.note.isNotBlank()) {
                Text(
                    text = context.getString(R.string.profile_note, bookmark.note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

internal fun profileTopics(user: ForumUser, query: String): List<TopicSummary> {
    val authored = visibleTopics().filter { it.author.equals(user.username, ignoreCase = true) }
    if (!user.isCurrentUser) return authored

    val term = query.trim()
    return authored.map { topic ->
        topic.copy(title = LocalForumStore.editedTitles[topic.id] ?: topic.title)
    }.filter { it.title.contains(term, true) || it.author.contains(term, true) }
}

private enum class ProfileTab(@StringRes val title: Int) {
    Summary(R.string.profile_tab_summary),
    Activity(R.string.profile_tab_activity),
    Topics(R.string.profile_tab_topics),
    Replies(R.string.profile_tab_replies),
    Likes(R.string.profile_tab_likes),
    Reactions(R.string.profile_tab_reactions),
    Boosts(R.string.profile_tab_boosts),
    Votes(R.string.profile_tab_votes),
}

private data class ProfileEntry(
    val topic: TopicSummary,
    val post: TopicPost,
    val reactions: List<String> = emptyList(),
    val boost: String? = null,
)

@Composable
fun UserProfileScreen(
    username: String,
    onOpenTopic: (Long) -> Unit,
    onOpenTopicPost: (Long, Long) -> Unit = { topicId, _ -> onOpenTopic(topicId) },
    localReplies: Map<Long, List<TopicPost>> = emptyMap(),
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
    val context = rememberAppContext()
    var profileMenuOpen by rememberSaveable(username) { mutableStateOf(false) }
    var topicQuery by rememberSaveable(username) { mutableStateOf("") }
    val topicSearchHistory = remember(username) { mutableStateListOf<String>() }
    var showTopicResults by rememberSaveable(username) { mutableStateOf(false) }
    SubNavigation { page, open, back ->
    val user = LocalForumStore.users.firstOrNull { it.username.equals(username, ignoreCase = true) }
    if (user == null) {
        LoadFailurePage(
            reasonRes = R.string.failure_user_not_found,
            onBack = onBack,
        )
        return@SubNavigation
    }
    val isSelf = user.isCurrentUser && AppPreferences.loggedIn
    val pinnedTopicIds = LocalProfileData.pinnedTopics[user.username].orEmpty()
    val featuredTopicIds = LocalProfileData.featuredTopics[user.username].orEmpty()
    val sortedAuthored = profileTopics(user, topicQuery).sortedWith(
        compareByDescending<TopicSummary> { it.id in pinnedTopicIds }
            .thenByDescending { it.id in featuredTopicIds },
    )
    var longPressedProfileTopic by remember { mutableStateOf<TopicSummary?>(null) }
    var expandedPollId by rememberSaveable(user.username) { mutableStateOf<Long?>(null) }

    val profileOverride = LocalForumStore.profileOverrides[user.username]
    val effectiveDisplayName = profileOverride?.displayName?.takeIf { it.isNotBlank() } ?: user.displayName
    val effectiveBio = profileOverride?.bio?.takeIf { it.isNotBlank() } ?: user.bio
    val effectiveTitle = profileOverride?.title?.takeIf { it.isNotBlank() } ?: user.title
    val effectiveLocation = profileOverride?.location.orEmpty()
    val effectiveWebsite = profileOverride?.website.orEmpty()
    val avatarPaletteKey = user.username
    val avatarImageKey = LocalForumStore.profileAvatarImages[user.username]

    val following = LocalForumStore.followingUsers[user.username] == true
    val views = visibleTopics().mapNotNull { topic ->
        val view = rememberTopicPostView(topic.id, localReplies[topic.id].orEmpty()) ?: return@mapNotNull null
        val current = if (topic.title == view.detail.title) topic else topic.copy(title = view.detail.title)
        current to view
    }
    val posts = views.flatMap { (topic, view) -> view.detail.posts.map { ProfileEntry(topic, it) } }
    val authored = posts.filter { it.post.author.equals(user.username, ignoreCase = true) }
    val myReactions = LocalForumStore.postReactions.takeIf { isSelf }
    val liked = posts.filter { it.post.isLikedBy(user.username, myReactions?.get(it.post.id)) }
    val reacted = posts.mapNotNull { entry ->
        val emojis = entry.post.reactionsBy(user.username, myReactions?.get(entry.post.id))
        if (emojis.isEmpty()) return@mapNotNull null
        entry.copy(reactions = emojis)
    }

    if (page == "edit") {
        var editDisplayName by rememberSaveable(user.username, effectiveDisplayName) { mutableStateOf(effectiveDisplayName) }
        var editBio by rememberSaveable(user.username, effectiveBio) { mutableStateOf(effectiveBio) }
        var editTitle by rememberSaveable(user.username, effectiveTitle) { mutableStateOf(effectiveTitle) }
        var editLocation by rememberSaveable(user.username, effectiveLocation) { mutableStateOf(effectiveLocation) }
        var editWebsite by rememberSaveable(user.username, effectiveWebsite) { mutableStateOf(effectiveWebsite) }
        var editAvatarImage by rememberSaveable(user.username, avatarImageKey) {
            mutableStateOf(avatarImageKey.orEmpty())
        }
        val pickAvatar = rememberSystemImagePicker { uri -> editAvatarImage = uri.toString() }
        val saveProfile = {
            LocalForumStore.profileOverrides[user.username] = LocalProfileOverride(
                displayName = editDisplayName.trim(),
                bio = editBio.trim(),
                title = editTitle.trim(),
                location = editLocation.trim(),
                website = editWebsite.trim(),
            )
            if (editAvatarImage.isBlank()) {
                LocalForumStore.profileAvatarImages.remove(user.username)
            } else {
                LocalForumStore.profileAvatarImages[user.username] = editAvatarImage
            }
            back()
        }
        ScreenList(
            pageTitle = context.getString(R.string.profile_edit_title),
            onBack = back,
            onConfirm = saveProfile,
            confirmLabel = context.getString(R.string.composer_save),
        ) { spec ->
            item(key = "edit-profile-avatar") {
                SettingsJumpPageWidget(
                    spec = spec,
                    title = context.getString(R.string.profile_avatar),
                    description = context.getString(
                        if (editAvatarImage.isBlank()) R.string.profile_avatar_initial else R.string.profile_avatar_custom,
                    ),
                    iconContent = {
                        WearAvatar(
                            name = effectiveDisplayName,
                            size = 36.dp,
                            description = context.getString(R.string.profile_avatar_preview),
                            paletteKey = avatarPaletteKey,
                            imageKey = editAvatarImage.takeIf { it.isNotBlank() },
                        )
                    },
                    onClick = pickAvatar,
                )
            }
            val emptyField = context.getString(R.string.profile_field_empty)
            val editProfileFields = listOf(
                "nickname" to context.getString(R.string.profile_field_nickname),
                "title" to context.getString(R.string.profile_field_title),
                "bio" to context.getString(R.string.profile_field_bio),
                "location" to context.getString(R.string.profile_field_location),
                "website" to context.getString(R.string.profile_field_website),
            )
            lazySegmentedColumn(editProfileFields, { it.second }) { (fieldKey, fieldLabel) ->
                when (fieldKey) {
                    "nickname" -> SettingsTextFieldWidget(
                        spec = spec,
                        title = fieldLabel,
                        placeholder = emptyField,
                        value = editDisplayName,
                        onValueChange = { editDisplayName = it.take(24) },
                        icon = Icons.Rounded.Person,
                    )
                    "title" -> SettingsTextFieldWidget(
                        spec = spec,
                        title = fieldLabel,
                        placeholder = emptyField,
                        value = editTitle,
                        onValueChange = { editTitle = it.take(36) },
                        icon = Icons.Rounded.Badge,
                    )
                    "bio" -> SettingsTextFieldWidget(
                        spec = spec,
                        title = fieldLabel,
                        placeholder = emptyField,
                        value = editBio,
                        onValueChange = { editBio = it.take(140) },
                        icon = Icons.Rounded.Info,
                        multiline = true,
                    )
                    "location" -> SettingsTextFieldWidget(
                        spec = spec,
                        title = fieldLabel,
                        placeholder = emptyField,
                        value = editLocation,
                        onValueChange = { editLocation = it.take(40) },
                        icon = Icons.Rounded.LocationOn,
                    )
                    else -> SettingsTextFieldWidget(
                        spec = spec,
                        title = fieldLabel,
                        placeholder = emptyField,
                        value = editWebsite,
                        onValueChange = { editWebsite = it.take(120) },
                        icon = Icons.Rounded.Link,
                    )
                }
            }
        }
        return@SubNavigation
    }

    val pagerState = rememberPagerState(pageCount = { ProfileTab.entries.size })
    val accountActions = listOf(
        IconAction(Icons.Rounded.Edit, context.getString(R.string.profile_edit_title)) { open("edit") },
        IconAction(Icons.Rounded.Shield, context.getString(R.string.profile_security)) { onOpenPreference("security") },
    )
    val preferenceActions = listOf(
        IconAction(Icons.Rounded.Notifications, context.getString(R.string.pref_section_notifications)) { onOpenPreference("notifications") },
        IconAction(Icons.Rounded.Email, context.getString(R.string.pref_section_emails)) { onOpenPreference("emails") },
        IconAction(Icons.Rounded.Bookmark, context.getString(R.string.pref_section_tracking)) { onOpenPreference("tracking") },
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
                topicSearchHistory.remove(value)
                if (value.isNotBlank()) topicSearchHistory.add(0, value)
                back()
            },
            onRemoveHistory = { topicSearchHistory.remove(it) },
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
        WearHorizontalPager(pagerState, ProfileTab.entries) { tab ->
            val listState = rememberTransformingLazyColumnState()
            val pageTitle = context.getString(tab.title)
            Box(Modifier.fillMaxSize()) {
                if (tab == ProfileTab.Summary) {
                    UserSpaceBackground(listState, effectiveDisplayName, avatarPaletteKey, avatarImageKey)
                }
                ScreenList(
                    listState = listState,
                    pageTitle = pageTitle.takeUnless { tab == ProfileTab.Summary },
                    subPageTitle = if (tab == ProfileTab.Summary) effectiveDisplayName else pageTitle,
                    onBack = onBack,
                    onOpenPanel = if (isSelf) ({ profileMenuOpen = true }) else null,
                    panelLabel = stringResource(R.string.profile_actions_title),
                    hasOperationsPanel = isSelf,
                ) { spec ->
                    when (tab) {
                        ProfileTab.Summary -> {
                            item(key = "user-space-header") {
                                ScaledItem(transformationSpec = spec) {
                                    UserSpaceHeader(
                                        user = user,
                                        displayName = effectiveDisplayName,
                                        avatarImageKey = avatarImageKey,
                                        reactionCount = reacted.sumOf { it.reactions.size },
                                        bio = effectiveBio,
                                        location = effectiveLocation,
                                        website = effectiveWebsite,
                                        isSelf = isSelf,
                                        isFollowing = following,
                                        onOpenFollowers = { onOpenUserList(user.username, "followers") },
                                        onOpenFollowing = { onOpenUserList(user.username, "following") },
                                        onToggleFollow = { LocalForumStore.followingUsers[user.username] = !following },
                                        onOpenMessages = onOpenMessages,
                                    )
                                }
                            }
                            profileSummaryItems(
                                spec = spec,
                                user = user,
                                authored = authored,
                                liked = liked,
                                repliedTo = views.flatMap { (_, view) ->
                                    view.replies.filter { it.author.equals(user.username, true) }
                                        .mapNotNull { view.parentOf(it)?.author }
                                },
                                featured = views.filter { (topic, view) ->
                                    topic.id in featuredTopicIds && view.detail.posts.any { it.floor == 1 }
                                }.map { it.first },
                                onOpenTopic = onOpenTopic,
                                onOpenTopicPost = onOpenTopicPost,
                                onLongClick = { longPressedProfileTopic = it },
                                onOpenUser = onOpenUser,
                                onSearchCategory = onSearchCategory,
                                onOpenBadges = { onOpenUserList(user.username, "badges") },
                            )
                        }
                        ProfileTab.Topics -> {
                            if (sortedAuthored.isEmpty()) {
                                val message = when {
                                    isSelf && topicQuery.isNotBlank() -> context.getString(R.string.profile_no_matching_topics)
                                    else -> context.getString(R.string.profile_empty_item, pageTitle)
                                }
                                item { EmptyState(spec, Icons.AutoMirrored.Rounded.Article, message) }
                            }
                            topicFeedItems(
                                topics = sortedAuthored,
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
                            val votedIds = LocalProfileData.votedTopicIds[user.username].orEmpty()
                            val voted = views.map { it.first }.filter { it.id in votedIds }
                            val polls = views.mapNotNull { (topic, view) ->
                                val poll = view.detail.poll ?: return@mapNotNull null
                                if (!isSelf) return@mapNotNull null
                                if (topic.author != user.username && !poll.snapshot(topic.id).hasVoted) return@mapNotNull null
                                topic to poll
                            }
                            if (polls.isEmpty() && voted.isEmpty()) {
                                item { EmptyState(spec, Icons.Rounded.ThumbUp, context.getString(R.string.profile_no_votes)) }
                            }
                            polls.forEach { (topic, poll) ->
                                val expanded = expandedPollId == topic.id
                                item(key = "user-poll-${topic.id}") {
                                    ProfilePollChip(
                                        topic = topic,
                                        poll = poll,
                                        transformationSpec = spec,
                                        expanded = expanded,
                                        onToggle = { expandedPollId = if (expanded) null else topic.id },
                                        onLongClick = { longPressedProfileTopic = topic },
                                    )
                                }
                                if (expanded) {
                                    item(key = "user-poll-options-${topic.id}") {
                                        PollCard(
                                            topicId = topic.id,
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
                            val entries = when (tab) {
                                ProfileTab.Activity -> authored
                                ProfileTab.Replies -> authored.filter { it.post.floor != 1 }
                                ProfileTab.Likes -> liked
                                ProfileTab.Reactions -> reacted
                                ProfileTab.Boosts -> posts.flatMap { entry ->
                                    groupBoostsByContent(LocalForumStore.boostsFor(entry.post))
                                        .filter { group -> group.users.any { it.equals(user.username, true) } }
                                        .map { entry.copy(boost = it.content) }
                                }
                            }
                            if (entries.isEmpty()) {
                                val message = when (tab) {
                                    ProfileTab.Likes -> context.getString(R.string.profile_no_liked_entries)
                                    ProfileTab.Replies -> context.getString(R.string.profile_no_replies)
                                    else -> context.getString(R.string.profile_empty_item, pageTitle)
                                }
                                item { EmptyState(spec, Icons.Rounded.ChatBubble, message) }
                            }
                            items(entries, key = { "${tab.name}-${it.topic.id}-${it.post.id}-${it.boost.orEmpty()}" }) { entry ->
                                val topic = entry.topic
                                if (tab == ProfileTab.Activity && entry.post.floor == 1) {
                                    TopicSummaryBar(
                                        topic, spec,
                                        onClick = { onOpenTopic(topic.id) },
                                        onLongClick = { longPressedProfileTopic = topic },
                                    )
                                    return@items
                                }
                                ProfilePostChip(
                                    topic = topic,
                                    post = entry.post,
                                    transformationSpec = spec,
                                    likedBy = user.username.takeIf { tab == ProfileTab.Likes },
                                    reactions = entry.reactions,
                                    boost = entry.boost,
                                    onClick = { onOpenTopicPost(topic.id, entry.post.id) },
                                    onLongClick = { longPressedProfileTopic = topic },
                                )
                            }
                        }
                    }
                    item(key = "user-space-bottom-spacer-${tab.name}") {
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
    longPressedProfileTopic?.let { topic ->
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
    authored: List<ProfileEntry>,
    liked: List<ProfileEntry>,
    repliedTo: List<String>,
    featured: List<TopicSummary>,
    onOpenTopic: (Long) -> Unit,
    onOpenTopicPost: (Long, Long) -> Unit,
    onLongClick: (TopicSummary) -> Unit,
    onOpenUser: (String) -> Unit,
    onSearchCategory: (String) -> Unit,
    onOpenBadges: () -> Unit,
) {
    fun heading(@StringRes title: Int) {
        item(key = "summary-title-$title") { SectionHeader(spec, stringResource(title)) }
    }

    if (featured.isNotEmpty()) {
        heading(R.string.profile_featured_topics)
        topicFeedItems(featured, spec, onOpenTopic, onLongClick, key = { "summary-featured-${it.id}" })
    }
    val currentUsername = LocalForumStore.currentUsername
    val localReactions = LocalForumStore.postReactions
    fun likes(post: TopicPost): Int {
        if (currentUsername != null && post.isLikedBy(currentUsername, localReactions[post.id])) return post.likeCount + 1
        return post.likeCount
    }
    val ranked = authored.sortedByDescending { likes(it.post) }
    val topics = ranked.filter { it.post.floor == 1 }.take(3)
    val replies = ranked.filter { it.post.floor != 1 }.take(3)
    if (topics.isNotEmpty()) {
        heading(R.string.profile_top_topics)
        items(topics, key = { "summary-topic-${it.topic.id}" }) { (topic, post) ->
            TopicSummaryBar(
                topic = topic,
                transformationSpec = spec,
                note = likes(post).takeIf { it > 0 }?.let { stringResource(R.string.profile_summary_likes, it) },
                onClick = { onOpenTopic(topic.id) },
                onLongClick = { onLongClick(topic) },
            )
        }
    }
    if (replies.isNotEmpty()) {
        heading(R.string.profile_top_replies)
        items(replies, key = { "summary-reply-${it.post.id}" }) { (topic, post) ->
            ProfilePostChip(
                topic = topic,
                post = post,
                transformationSpec = spec,
                likeCount = likes(post),
                onClick = { onOpenTopicPost(topic.id, post.id) },
                onLongClick = { onLongClick(topic) },
            )
        }
    }
    // Count links in the author's own posts, not backlinks.
    val links = authored.flatMap { entry ->
        entry.post.relatedLinks.filter { it.url in entry.post.markdown }.map { entry to it }
    }.sortedByDescending { it.second.clicks }.distinctBy { it.second.url }.take(3)
    if (links.isNotEmpty()) {
        heading(R.string.profile_top_links)
        items(links, key = { "summary-link-${it.second.url}" }) { (entry, link) ->
            Chip(
                spec, link.title.ifBlank { link.url },
                icon = Icons.Rounded.Link,
                secondaryLabel = when {
                    link.clicks > 0 -> stringResource(R.string.profile_summary_link, link.clicks, entry.topic.title)
                    else -> entry.topic.title
                },
                onClick = { onOpenTopicPost(entry.topic.id, entry.post.id) },
            )
        }
    }

    val users = LocalForumStore.users.associateBy { it.username }
    fun interactions(@StringRes title: Int, names: List<String>) {
        val top = names.filter { it != user.username && it in users }
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(3)
        if (top.isEmpty()) return
        heading(title)
        items(top, key = { "summary-$title-${it.key}" }) { (name, count) ->
            UserFeedChip(
                transformationSpec = spec,
                username = name,
                displayName = users.getValue(name).displayName,
                description = stringResource(R.string.profile_summary_interactions, count),
                onClick = { onOpenUser(name) },
            )
        }
    }
    interactions(R.string.profile_most_replied_to, repliedTo)
    val receivedFrom = authored.flatMap { entry ->
        users.keys.filter { name -> entry.post.isLikedBy(name, localReactions[entry.post.id]) }
    }
    interactions(
        if (user.isCurrentUser) R.string.profile_most_liked_by else R.string.profile_most_liked_by_user,
        receivedFrom,
    )
    interactions(R.string.profile_most_liked, liked.map { it.post.author })

    val categories = authored.groupBy { it.topic.category }.entries.sortedByDescending { it.value.size }.take(3)
    if (categories.isNotEmpty()) {
        heading(R.string.profile_top_categories)
        items(categories, key = { "summary-category-${it.key}" }) { (category, entries) ->
            val count = entries.count { it.post.floor == 1 }
            Chip(
                spec, category,
                icon = Icons.Rounded.Category,
                secondaryLabel = stringResource(R.string.profile_summary_category, count, entries.size - count),
                onClick = { onSearchCategory(category) },
            )
        }
    }
    val badges = LocalProfileData.badges[user.username].orEmpty()
    if (badges.isNotEmpty()) {
        heading(R.string.profile_top_badges)
        items(badges.take(3), key = { "summary-badge-${it.first}" }) { (title) ->
            Chip(spec, title, icon = Icons.Rounded.MilitaryTech, onClick = onOpenBadges)
        }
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
        IconAction(Icons.Rounded.Notifications, context.getString(R.string.profile_preferences_section), onOpenPreferences),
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
    val pinnedIds = LocalProfileData.pinnedTopics[username].orEmpty()
    val featuredIds = LocalProfileData.featuredTopics[username].orEmpty()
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
                LocalProfileData.pinnedTopics[username] = if (pinned) pinnedIds - topic.id else pinnedIds + topic.id
            },
            DialogAction(
                icon = Icons.Rounded.Star,
                label = context.getString(if (featured) R.string.profile_cancel_featured else R.string.profile_set_featured),
                secondaryText = context.getString(R.string.profile_featured_desc),
            ) {
                LocalProfileData.featuredTopics[username] = if (featured) featuredIds - topic.id else featuredIds + topic.id
            },
            DialogAction(
                icon = if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.Bookmark,
                label = context.getString(if (bookmarked) R.string.profile_unbookmark else R.string.profile_add_bookmark),
                secondaryText = context.getString(R.string.profile_bookmark_desc),
            ) {
                if (bookmarked) LocalForumStore.removeTopicBookmark(topic.id)
                else LocalForumStore.saveTopicBookmark(topic.id)
            },
        ),
    )
}

// Both scroll distance and fade range are in pixels.
private const val ProfileFadeDistancePx = 200f

@Composable
private fun UserSpaceBackground(
    listState: TransformingLazyColumnState,
    displayName: String,
    avatarPaletteKey: String,
    avatarImageKey: String?,
) {
    val background = MaterialTheme.colorScheme.background
    val gradient = remember(background) {
        Brush.verticalGradient(listOf(Color.Transparent, background))
    }
    Box(Modifier.fillMaxSize().clearAndSetSemantics {}) {
        WearAvatar(
            name = displayName,
            paletteKey = avatarPaletteKey,
            imageKey = avatarImageKey,
            shape = RectangleShape,
            modifier = Modifier.fillMaxSize().blur(48.dp).graphicsLayer { alpha = 0.6f },
        )
        Spacer(Modifier.fillMaxSize().background(gradient))
        Spacer(
            Modifier.fillMaxSize()
                .graphicsLayer {
                    val header = listState.layoutInfo.visibleItems.firstOrNull { it.key == "user-space-header" }
                    alpha = if (header == null) 1f else {
                        (-header.offset.toFloat() / ProfileFadeDistancePx).coerceIn(0f, 1f)
                    }
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }
                .background(background),
        )
    }
}

@Composable
private fun UserSpaceHeader(
    user: ForumUser,
    displayName: String,
    avatarImageKey: String?,
    reactionCount: Int,
    bio: String,
    location: String,
    website: String,
    isSelf: Boolean,
    isFollowing: Boolean,
    onOpenFollowers: () -> Unit,
    onOpenFollowing: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenMessages: () -> Unit,
) {
    val context = rememberAppContext()
    var bioExpanded by rememberSaveable(user.username) { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WearAvatar(
            name = displayName,
            size = 76.dp,
            paletteKey = user.username,
            imageKey = avatarImageKey,
            description = context.getString(R.string.profile_avatar_of, displayName),
        )
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            AutoMarqueeText(
                text = displayName,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(4.dp))
            Badge(
                text = context.getString(R.string.user_trust_level, user.trustLevel),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        if (bio.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            AutoMarqueeText(
                text = bio,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = if (bioExpanded) Int.MAX_VALUE else 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.Button,
                        onClickLabel = context.getString(if (bioExpanded) R.string.profile_collapse_bio else R.string.profile_expand_bio),
                    ) { bioExpanded = !bioExpanded }
                    .padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(2.dp))
        } else {
            Spacer(Modifier.height(4.dp))
        }
        val metaLine = listOf(location, website).filter { it.isNotBlank() }.joinToString(" · ")
        if (metaLine.isNotBlank()) {
            AutoMarqueeText(
                text = metaLine,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val counts = listOf(
                Triple(R.string.profile_followers, user.followers, onOpenFollowers),
                Triple(R.string.profile_following, user.following, onOpenFollowing),
            )
            counts.forEach { (label, value, open) ->
                Box(
                    modifier = Modifier.weight(1f).clip(MaterialTheme.shapes.small)
                        .clickable(
                            role = Role.Button, onClick = open,
                            onClickLabel = context.getString(
                                if (label == R.string.profile_followers) R.string.profile_view_followers else R.string.profile_view_following,
                            ),
                        ).heightIn(min = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AutoMarqueeText(
                        text = context.getString(label, formatStatValue(value)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        val stats = listOf(
            context.getString(R.string.profile_stats_likes, formatStatValue(user.likesCount)),
            context.getString(R.string.profile_stats_visits, user.daysVisited),
            context.getString(R.string.profile_stats_topics, formatStatValue(user.topicsCount)),
            context.getString(R.string.profile_stats_reactions, formatStatValue(reactionCount)),
        )
        BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
            val style = MaterialTheme.typography.bodySmall.copy(textAlign = TextAlign.Center)
            val measurer = rememberTextMeasurer()
            val rows = remember(stats, constraints.maxWidth, style, measurer) {
                buildList<String> {
                    for (stat in stats) {
                        val line = lastOrNull()?.let { "$it · $stat" }
                        if (line != null && measurer.measure(line, style, softWrap = false).size.width <= constraints.maxWidth) {
                            this[lastIndex] = line
                            continue
                        }
                        add(stat)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                rows.forEach { line ->
                    AutoMarqueeText(
                        text = line,
                        modifier = Modifier.fillMaxWidth(),
                        style = style,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        if (!isSelf && AppPreferences.loggedIn) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CompactChipButton(
                    label = context.getString(if (isFollowing) R.string.profile_following_state else R.string.profile_follow),
                    onClick = onToggleFollow, modifier = Modifier.weight(1f), height = 32.dp,
                )
                CompactChipButton(
                    label = context.getString(R.string.profile_send_pm),
                    onClick = onOpenMessages, modifier = Modifier.weight(1f), height = 32.dp,
                )
            }
        }
    }
}

private fun formatStatValue(value: Int): String = when {
    value >= 1000 -> "${value / 1000}.${(value % 1000) / 100}k"
    else -> value.toString()
}

enum class PersonalListKind(@StringRes val titleRes: Int) {
    Bookmarks(R.string.home_menu_bookmarks),
    Drafts(R.string.home_menu_drafts),
    History(R.string.home_menu_history),
    Following(R.string.home_menu_following),
}

@Composable
fun PersonalContentScreen(
    kind: String,
    onOpenTopic: (Long) -> Unit,
    onOpenTopicPost: (Long, Long) -> Unit = { topicId, _ -> onOpenTopic(topicId) },
    onOpenDraft: (String) -> Unit = {},
    localReplies: Map<Long, List<TopicPost>> = emptyMap(),
    onBack: (() -> Unit)? = null,
) {
    val context = rememberAppContext()
    val type = PersonalListKind.entries.firstOrNull { it.name == kind } ?: PersonalListKind.Bookmarks
    val typeTitle = context.getString(type.titleRes)
    val filterLabels = when (type) {
        PersonalListKind.Bookmarks -> BookmarkFilter.entries.map { context.getString(it.labelRes) }
        PersonalListKind.History -> listOf(
            context.getString(R.string.profile_history_all),
            context.getString(R.string.profile_history_week),
            context.getString(R.string.profile_history_earlier),
        )
        PersonalListKind.Following -> listOf(
            context.getString(R.string.profile_following_all),
            context.getString(R.string.profile_following_topics),
            context.getString(R.string.profile_following_replies),
        )
        else -> listOf(context.getString(R.string.profile_all))
    }
    var filterIndex by rememberSaveable(type.name) { mutableIntStateOf(0) }
    var query by rememberSaveable(type.name) { mutableStateOf("") }
    val choices = filterLabels.mapIndexed { index, label -> index.toString() to label }
    val personalSearchHistory = remember(type) { mutableStateListOf<String>() }
    var confirmClear by rememberSaveable(type.name) { mutableStateOf(false) }
    val listState = rememberTransformingLazyColumnState()
    val history = LocalForumStore.browsingHistory
    val weekStart = remember { startOfWeek() }
    val followed = LocalForumStore.followingUsers.filterValues { it }.keys
    val visible = visibleTopics()
    var selectedFloor by remember(type) { mutableStateOf<LocalPostBookmark?>(null) }
    val replies = if (type == PersonalListKind.Following && filterIndex != 1) {
        visible.flatMap { topic ->
            val view = rememberTopicPostView(topic.id, localReplies[topic.id].orEmpty())
            view?.replies.orEmpty().filter { it.author in followed }.map { topic to it }
        }
    } else emptyList()
    var longPressedTopic by remember(type) { mutableStateOf<TopicSummary?>(null) }
    var longPressedDraftId by remember(type) { mutableStateOf<String?>(null) }
    val drafts = LocalForumStore.drafts

    val topics = when (type) {
        PersonalListKind.Bookmarks -> savedTopics(BookmarkFilter.entries[filterIndex])
        PersonalListKind.Drafts -> emptyList()
        PersonalListKind.History -> visible.filter { topic ->
            val visited = history[topic.id] ?: return@filter false
            when (filterIndex) {
                1 -> visited >= weekStart
                2 -> visited < weekStart
                else -> true
            }
        }.sortedByDescending { history[it.id] }
        PersonalListKind.Following -> visible.filter { filterIndex != 2 && it.author in followed }
    }.filter {
        query.isBlank() || it.title.contains(query.trim(), true) || it.author.contains(query.trim(), true) ||
            (type == PersonalListKind.Bookmarks && LocalForumStore.bookmarkedTopics[it.id].orEmpty().contains(query.trim(), true))
    }
    val floorBookmarks = if (type == PersonalListKind.Bookmarks) {
        val visibleIds = visible.associate { topic ->
            val view = rememberTopicPostView(topic.id, localReplies[topic.id].orEmpty())
            topic.id to view?.detail?.posts.orEmpty().map { it.id }.toSet()
        }
        savedFloors(BookmarkFilter.entries[filterIndex])
            .filter { it.postId in visibleIds[it.topicId].orEmpty() }
            .filter { bm ->
                query.isBlank() ||
                    bm.topicTitle.contains(query.trim(), true) ||
                    bm.author.contains(query.trim(), true) ||
                    bm.note.contains(query.trim(), true)
            }
    } else {
        emptyList()
    }

    val canSearch = type == PersonalListKind.Bookmarks || type == PersonalListKind.History
    val searchTitle = context.getString(if (type == PersonalListKind.History) R.string.profile_search_history else R.string.profile_search_bookmarks)
    val filterTitle = context.getString(when (type) {
        PersonalListKind.History -> R.string.profile_time_range
        PersonalListKind.Following -> R.string.following_filter
        else -> R.string.bookmark_filter
    })
    val filtered = query.isNotEmpty() || filterIndex != 0
    val heading = listOfNotNull(typeTitle, filterLabels[filterIndex].takeIf { filterIndex != 0 }, query.takeIf { it.isNotEmpty() }).joinToString(" · ")
    ConfirmDialog(
        visible = confirmClear,
        title = context.getString(R.string.profile_clear_history),
        message = context.getString(R.string.history_clear_confirmation),
        destructive = true,
        onDismiss = { confirmClear = false },
        onConfirm = {
            history.clear()
            filterIndex = 0
            query = ""
            confirmClear = false
        },
    )
    SubNavigation { page, open, back ->
        if (page == "search") {
            SearchPage(
                title = searchTitle,
                history = personalSearchHistory,
                initialQuery = query,
                onBack = back,
                onSearch = { value ->
                    query = value
                    personalSearchHistory.remove(value)
                    if (value.isNotBlank()) personalSearchHistory.add(0, value)
                    back()
                },
                onRemoveHistory = { personalSearchHistory.remove(it) },
            )
            return@SubNavigation
        }
        if (page == "contentFilter") {
            ChoicePage(filterTitle, choices, filterIndex.toString(), back) { filterIndex = it.toInt(); back() }
            return@SubNavigation
        }
        val actions = buildList {
            if (canSearch) add(IconAction(Icons.Rounded.Search, searchTitle) { open("search") })
            if (filterLabels.size > 1) {
                add(IconAction(Icons.Rounded.FilterList, filterTitle) { open("contentFilter") })
            }
            if (canSearch) {
                add(IconAction(
                    Icons.Rounded.ClearAll, context.getString(R.string.clear_list_filters),
                    onClick = { filterIndex = 0; query = "" }, enabled = filtered,
                ))
            }
            if (type == PersonalListKind.History) {
                add(IconAction(
                    Icons.Rounded.Delete, context.getString(R.string.profile_clear_history),
                    onClick = { confirmClear = true }, enabled = history.isNotEmpty(), destructive = true,
                ))
            }
        }
        OperationList(
            menuKey = "personal-${type.name}",
            pageTitle = heading,
            onBack = onBack,
            listState = listState,
            actions = actions,
            descriptions = buildMap {
                put(filterTitle, filterLabels[filterIndex])
                if (query.isNotBlank()) put(searchTitle, query)
            },
        ) { spec ->
            if (type == PersonalListKind.Drafts) {
                if (drafts.isEmpty()) {
                    item { EmptyState(spec, Icons.Rounded.Drafts, context.getString(R.string.profile_no_drafts)) }
                } else {
                    items(drafts, key = { "draft-item-${it.key}" }) { draft ->
                        InfoCard(
                            transformationSpec = spec,
                            modifier = Modifier
                                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding)
                                .clip(CardDefaults.shape)
                                .combinedClickable(
                                    role = Role.Button,
                                    onClickLabel = context.getString(R.string.profile_edit_draft),
                                    onLongClickLabel = context.getString(R.string.profile_draft_actions),
                                    onClick = { onOpenDraft(draft.key) },
                                    onLongClick = { longPressedDraftId = draft.key },
                                ),
                        ) {
                            Badge(
                                text = when (draft.target) {
                                    DraftTarget.Topic -> context.getString(R.string.profile_draft_local)
                                    DraftTarget.Revision -> context.getString(R.string.profile_draft_revision)
                                    is DraftTarget.Reply -> context.getString(R.string.profile_draft_reply)
                                },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = draft.title.ifBlank { context.getString(R.string.profile_untitled_topic) },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            AutoMarqueeText(
                                text = draft.body,
                                maxLines = 2,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (type != PersonalListKind.Drafts) {
                if (topics.isEmpty() && floorBookmarks.isEmpty() && replies.isEmpty()) {
                    item {
                        EmptyState(
                            transformationSpec = spec,
                            icon = when (type) {
                                PersonalListKind.Bookmarks -> Icons.Rounded.Bookmark
                                PersonalListKind.History -> Icons.Rounded.History
                                PersonalListKind.Following -> Icons.Rounded.People
                            },
                            text = if (filtered) context.getString(R.string.list_filter_empty) else context.getString(
                                R.string.profile_empty_item, typeTitle.removePrefix(context.getString(R.string.home_menu_bookmarks).take(2)),
                            ),
                            hint = if (filtered) context.getString(R.string.list_filter_empty_hint) else null,
                        )
                    }
                } else {
                    items(topics, key = { "${type.name}-${it.id}" }) { topic ->
                        TopicSummaryBar(
                            topic = topic,
                            transformationSpec = spec,
                            onClick = { onOpenTopic(topic.id) },
                            onLongClick = { longPressedTopic = topic },
                            note = if (type == PersonalListKind.Bookmarks) LocalForumStore.bookmarkedTopics[topic.id]?.takeIf { it.isNotBlank() } else null,
                        )
                    }
                }
                if (type == PersonalListKind.Bookmarks && floorBookmarks.isNotEmpty()) {
                    item(key = "personal-floor-bookmarks-title") {
                        Text(
                            text = context.getString(R.string.profile_floor_bookmarks, floorBookmarks.size),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    items(floorBookmarks, key = { "personal-floor-bookmark-${it.topicId}-${it.postId}" }) { bm ->
                        FloorBookmarkCard(spec, bm, onLongClick = { selectedFloor = bm }) { onOpenTopicPost(bm.topicId, bm.postId) }
                    }
                }
            }
            items(replies, key = { (topic, post) -> "following-${topic.id}-${post.id}" }) { (topic, post) ->
                ProfilePostChip(
                    topic = topic,
                    post = post,
                    transformationSpec = spec,
                    onClick = { onOpenTopicPost(topic.id, post.id) },
                    onLongClick = { longPressedTopic = topic },
                )
            }
        }
    }
    longPressedTopic?.let { topic ->
        TopicLongPressDialog(
            topic = topic,
            onDismiss = { longPressedTopic = null },
        )
    }
    selectedFloor?.let { bm ->
        ActionMenu(
            visible = true, title = context.getString(R.string.tools_post_actions), onDismiss = { selectedFloor = null },
            actions = listOf(
                DialogAction(
                    icon = if (bm.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    label = context.getString(if (bm.archived) R.string.bookmark_restore else R.string.bookmark_archive),
                ) { LocalForumStore.setPostBookmarkArchived(bm.topicId, bm.postId, !bm.archived) },
                DialogAction(Icons.Rounded.Bookmark, context.getString(R.string.topic_bookmark_remove)) {
                    LocalForumStore.removePostBookmark(bm.topicId, bm.postId)
                },
            ),
        )
    }
    longPressedDraftId?.let { draftId ->
        val index = drafts.indexOfFirst { it.key == draftId }
        if (index >= 0) {
            ActionMenu(
                visible = true,
                title = context.getString(R.string.profile_draft_actions),
                onDismiss = { longPressedDraftId = null },
                actions = listOf(
                    DialogAction(Icons.Rounded.Delete, context.getString(R.string.profile_delete_draft), context.getString(R.string.profile_delete_draft_desc), destructive = true) {
                        drafts.removeAt(index)
                    },
                ),
            )
        }
    }
}
