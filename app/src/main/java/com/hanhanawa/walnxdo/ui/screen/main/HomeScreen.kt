package com.hanhanawa.walnxdo.ui.screen.main

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.state.PrefValues
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.pager.rememberPagerState
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.ProfileAccountCard
import com.hanhanawa.walnxdo.ui.component.ProfileMenuCard
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.TopicLongPressDialog
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.ui.component.WearHorizontalPager
import com.hanhanawa.walnxdo.ui.component.topicFeedItems
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.screen.profile.PersonalListKind

private data class ProfileMenuEntry(
    val title: String,
    val icon: ImageVector,
    val onClick: () -> Unit = {},
)

@Composable
internal fun ReadingMenuScreen(
    onOpenPersonalList: (String) -> Unit,
    onOpenReadLater: () -> Unit,
    onBack: () -> Unit,
) {
    val entries = listOf(
        ProfileMenuEntry(stringResource(R.string.home_menu_bookmarks), Icons.Filled.Bookmark) { onOpenPersonalList(PersonalListKind.Bookmarks.name) },
        ProfileMenuEntry(stringResource(R.string.home_menu_drafts), Icons.Filled.Drafts) { onOpenPersonalList(PersonalListKind.Drafts.name) },
        ProfileMenuEntry(stringResource(R.string.home_menu_history), Icons.Filled.History) { onOpenPersonalList(PersonalListKind.History.name) },
        ProfileMenuEntry(stringResource(R.string.home_menu_read_later), Icons.Rounded.WatchLater, onOpenReadLater),
    )
    ProfileMenu(stringResource(R.string.home_section_content), entries, onBack)
}

@Composable
internal fun CommunityMenuScreen(
    onOpenPersonalList: (String) -> Unit,
    onOpenMessages: (String) -> Unit,
    onOpenUtility: (String) -> Unit,
    onBack: () -> Unit,
) {
    val entries = listOf(
        ProfileMenuEntry(stringResource(R.string.home_menu_messages), Icons.Filled.Mail) { onOpenMessages("dm") },
        ProfileMenuEntry(stringResource(R.string.home_menu_chat), Icons.Filled.Forum) { onOpenMessages("chat") },
        ProfileMenuEntry(stringResource(R.string.home_menu_following), Icons.Filled.RssFeed) { onOpenPersonalList(PersonalListKind.Following.name) },
        ProfileMenuEntry(stringResource(R.string.home_menu_groups), Icons.Filled.Groups) { onOpenUtility("groups") },
        ProfileMenuEntry(stringResource(R.string.home_menu_pending), Icons.Filled.VerifiedUser) { onOpenUtility("pending") },
    )
    ProfileMenu(stringResource(R.string.home_section_community), entries, onBack)
}

@Composable
private fun ProfileMenu(title: String, entries: List<ProfileMenuEntry>, onBack: () -> Unit) {
    ScreenList(pageTitle = title, onBack = onBack) { spec ->
        lazySegmentedColumn(entries, { it.title }) { entry ->
            ProfileMenuCard(spec, entry.title, entry.icon, entry.onClick)
        }
    }
}

@Composable
internal fun HomeScreen(
    onOpenTopic: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPanel: (() -> Unit)? = null,
    hasOperationsPanel: Boolean = false,
    isRefreshing: Boolean = false,
    selectedCategory: String? = null,
    onOpenUserProfile: (String) -> Unit = {},
    onOpenReading: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenNotificationCenter: () -> Unit,
    onOpenBadges: (String) -> Unit,
    onOpenTrust: () -> Unit,
    onLogout: () -> Unit,
    onOpenLogin: () -> Unit,
) {
    val pages = remember { homeFeedPages() }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val listStates = pages.associate { page -> page.key to rememberTransformingLazyColumnState() }
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    ConfirmDialog(
        visible = confirmLogout,
        title = stringResource(R.string.profile_logout_confirm),
        message = stringResource(R.string.profile_logout_message),
        icon = Icons.AutoMirrored.Filled.Logout,
        onDismiss = { confirmLogout = false },
        onConfirm = {
            confirmLogout = false
            onLogout()
        },
    )

    WearHorizontalPager(
        pagerState = pagerState,
        pages = pages,
        bottomBar = null,
    ) { page ->
        val state = listStates.getValue(page.key)
        if (page.key == "profile") {
            val account = LocalForumStore.currentUser
            val displayName = account?.let {
                LocalForumStore.profileOverrides[it.username]?.displayName?.takeIf(String::isNotBlank) ?: it.displayName
            }
            val entries = buildList {
                add(ProfileMenuEntry(stringResource(R.string.home_section_content), Icons.Filled.Bookmark, onOpenReading))
                if (account != null) {
                    add(ProfileMenuEntry(stringResource(R.string.home_section_community), Icons.Filled.Forum, onOpenCommunity))
                    val unread = LocalForumStore.notifications.count { it.unread }
                    val notices = when {
                        AppPreferences.notificationShowUnreadCount && unread > 0 -> stringResource(R.string.home_menu_notifications_unread, unread)
                        else -> stringResource(R.string.home_menu_notifications)
                    }
                    add(ProfileMenuEntry(notices, Icons.Filled.Notifications, onOpenNotificationCenter))
                    add(ProfileMenuEntry(stringResource(R.string.profile_badges), Icons.Rounded.MilitaryTech) { onOpenBadges(account.username) })
                    add(ProfileMenuEntry(stringResource(R.string.profile_trust_title), Icons.Rounded.Shield, onOpenTrust))
                }
                add(ProfileMenuEntry(stringResource(R.string.home_menu_settings), Icons.Filled.Settings, onOpenSettings))
                if (account != null) {
                    add(ProfileMenuEntry(stringResource(R.string.profile_logout), Icons.AutoMirrored.Filled.Logout) { confirmLogout = true })
                }
            }
            ScreenList(listState = state, pageTitle = stringResource(page.headerTitleRes), backToTop = true) { spec ->
                item(key = "profile-account") {
                    ProfileAccountCard(
                        transformationSpec = spec,
                        username = displayName ?: stringResource(R.string.home_login),
                        userId = account?.let { "@${it.username}" } ?: stringResource(R.string.home_logged_out),
                        onClick = if (account != null) ({ onOpenUserProfile(account.username) }) else onOpenLogin,
                        avatarText = displayName ?: "?",
                        paletteKey = account?.username ?: "?",
                        imageKey = account?.let { LocalForumStore.profileAvatarImages[it.username] },
                        onClickLabel = if (account != null) stringResource(R.string.home_open_profile) else stringResource(R.string.home_open_login),
                    )
                }
                lazySegmentedColumn(entries, { it.title }) { entry ->
                    ProfileMenuCard(spec, entry.title, entry.icon, entry.onClick)
                }
            }
        } else {
            var longPressedTopic by remember { mutableStateOf<TopicSummary?>(null) }
            val feedSort = AppPreferences.homeFeedSort
            val feedTag = AppPreferences.homeFeedTag
            val visibleTopics by remember(page.topics, selectedCategory, feedSort, feedTag) {
                derivedStateOf {
                    val categoryTopics = if (selectedCategory != null) {
                        page.topics.filter { it.category == selectedCategory }
                    } else {
                        page.topics
                    }
                    val base = if (feedTag.isBlank()) categoryTopics else categoryTopics.filter { feedTag in it.tags }
                    val orderedTopics = when (feedSort) {
                        PrefValues.SortNewReplies -> base.filter { it.replies > 0 }.sortedByDescending { it.replies }
                        PrefValues.SortUnread -> base.filter { it.unread || LocalForumStore.unreadTopics[it.id] == true }
                        else -> base.sortedWith(compareByDescending<TopicSummary> { it.pinned })
                    }
                    orderedTopics.filterNot { topic ->
                        LocalForumStore.deletedTopics.containsKey(topic.id) ||
                            AppPreferences.isTopicFiltered(topic.title, topic.author, topic.excerpt)
                    }
                }
            }
            // Restore the scroll anchor unless the filter or sort changed.
            val criteria = listOf(selectedCategory.orEmpty(), feedSort, feedTag)
            var appliedCriteria by rememberSaveable { mutableStateOf(criteria) }
            LaunchedEffect(criteria) {
                if (criteria != appliedCriteria) {
                    state.scrollToItem(0)
                    appliedCriteria = criteria
                }
            }
            ScreenList(
                listState = state,
                pageTitle = if (selectedCategory != null) selectedCategory else stringResource(page.headerTitleRes),
                onOpenPanel = onOpenPanel,
                panelLabel = stringResource(R.string.ops_home_title),
                hasOperationsPanel = hasOperationsPanel,
                isRefreshing = isRefreshing,
                backToTop = visibleTopics.isNotEmpty(),
            ) { spec ->
                if (visibleTopics.isEmpty()) {
                    item(key = "home-empty") {
                        if (page.topics.isEmpty()) {
                            EmptyState(spec, Icons.Filled.Forum, stringResource(R.string.home_empty_feed))
                            return@item
                        }
                        EmptyState(spec, Icons.Rounded.FilterAlt, stringResource(R.string.home_empty_topics))
                    }
                }
                topicFeedItems(
                    topics = visibleTopics,
                    transformationSpec = spec,
                    onOpenTopic = onOpenTopic,
                    onLongClick = { longPressedTopic = it },
                )
            }
            longPressedTopic?.let { topic ->
                TopicLongPressDialog(
                    topic = topic,
                    onDismiss = { longPressedTopic = null },
                )
            }
        }
    }
}
