package com.hanhanawa.walnxdo.ui.screen.main

import androidx.annotation.StringRes
import com.hanhanawa.walnxdo.ui.navigation.PageBackHandler
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.filled.PendingActions
import com.hanhanawa.walnxdo.data.forum.ForumFailure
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.pager.rememberPagerState
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.pageRetry
import com.hanhanawa.walnxdo.ui.component.LoadFailureContent
import com.hanhanawa.walnxdo.ui.component.ProfileAccountCard
import com.hanhanawa.walnxdo.ui.component.ProfileMenuCard
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.TopicLongPressDialog
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.model.ForumCategory
import com.hanhanawa.walnxdo.ui.state.isVisible
import com.hanhanawa.walnxdo.ui.component.WearHorizontalPager
import com.hanhanawa.walnxdo.ui.component.topicFeedItems
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.ForumLoad
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.message
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.screen.profile.PersonalListKind

private enum class HomePage(@StringRes val headerTitleRes: Int) {
    Feed(R.string.tab_home),
    Profile(R.string.tab_profile),
}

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
    val entries = listOfNotNull(
        ProfileMenuEntry(stringResource(R.string.home_menu_bookmarks), Icons.Filled.Bookmark) { onOpenPersonalList(PersonalListKind.Bookmarks.name) }.takeIf { LocalForumStore.currentUser != null },
        ProfileMenuEntry(stringResource(R.string.home_menu_drafts), Icons.Filled.Drafts) { onOpenPersonalList(PersonalListKind.Drafts.name) }.takeIf { LocalForumStore.currentUser != null },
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
        ProfileMenuEntry(stringResource(R.string.home_menu_pending), Icons.Filled.PendingActions) { onOpenUtility("pending") },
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
    feed: ForumLoad,
    onRetry: () -> Unit,
    onDismissFailure: () -> Unit,
    onLoadMore: (ForumLoad) -> Unit,
    selectedCategory: ForumCategory? = null,
    onOpenUserProfile: (String) -> Unit = {},
    onOpenReading: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenNotificationCenter: () -> Unit,
    onOpenBadges: (String) -> Unit,
    onOpenTrust: () -> Unit,
    onLogout: () -> Unit,
    onOpenLogin: () -> Unit,
    onVerifyFeed: (() -> Unit)?,
) {
    val pages = HomePage.entries
    val firstPage = LocalForumStore.topics.isEmpty()
    val loadingFeed = feed.pageLoading(!firstPage)
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val profileSelected = pages[pagerState.currentPage] == HomePage.Profile
    val onFeed = LocalScreenIsActive.current && !profileSelected && !pagerState.isScrollInProgress
    val verify = onFeed && onVerifyFeed != null
    LaunchedEffect(verify, feed) {
        if (verify && feed.canOpenVerification && feed.failure == ForumFailure.VerificationRequired && !feed.verificationOpened) {
            feed.verificationOpened = true
            onVerifyFeed()
        }
    }
    val feedState = rememberTransformingLazyColumnState()
    val profileState = rememberTransformingLazyColumnState()
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    ConfirmDialog(
        visible = confirmLogout,
        title = stringResource(R.string.profile_logout_confirm),
        message = stringResource(R.string.profile_logout_message),
        icon = Icons.AutoMirrored.Filled.Logout,
        destructive = true,
        onDismiss = { confirmLogout = false },
        onConfirm = {
            confirmLogout = false
            onLogout()
        },
    )

    WearHorizontalPager(
        pagerState = pagerState,
        pages = pages,
        showPageIndicator = profileSelected || feed.failure == null || feed.appending,
    ) { page ->
        if (page == HomePage.Profile) {
            val account = LocalForumStore.currentUser
            val displayName = account?.let {
                LocalForumStore.profileOverrides[it.username]?.displayName?.takeIf(String::isNotBlank) ?: it.displayName
            }
            val entries = buildList {
                add(ProfileMenuEntry(stringResource(R.string.home_section_content), Icons.AutoMirrored.Rounded.MenuBook, onOpenReading))
                if (account != null) {
                    add(ProfileMenuEntry(stringResource(R.string.home_section_community), Icons.Filled.Forum, onOpenCommunity))
                    val unread = account.unreadNotifications ?: LocalForumStore.notifications.count { it.unread }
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
            ScreenList(listState = profileState, pageTitle = stringResource(page.headerTitleRes), backToTop = true) { spec ->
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
            val unfiltered = selectedCategory == null && feedTag.isBlank() && feedSort == PrefValues.SortLatest
            val visibleTopics = remember(selectedCategory, feedSort, feedTag) {
                derivedStateOf {
                    val filtered = LocalForumStore.topics.filter { topic ->
                        (selectedCategory == null || topic.categoryId == selectedCategory.id) &&
                            (feedTag.isBlank() || feedTag in topic.tags) &&
                            topic.isVisible()
                    }
                    when (feedSort) {
                        PrefValues.SortNewReplies -> filtered.filter { it.replies > 0 }
                        PrefValues.SortUnread -> filtered.filter { it.unread || LocalForumStore.unreadTopics[it.id] == true }
                        else -> {
                            val (pinned, regular) = filtered.partition { it.pinned }
                            pinned + regular
                        }
                    }
                }
            }.value
            // Restore the scroll anchor unless the filter or sort changed.
            val criteria = listOf(selectedCategory?.id?.toString().orEmpty(), feedSort, feedTag)
            var appliedCriteria by rememberSaveable { mutableStateOf(criteria) }
            LaunchedEffect(criteria) {
                if (criteria != appliedCriteria) {
                    feedState.scrollToItem(0)
                    appliedCriteria = criteria
                }
            }
            if (feed.failure != null && !feed.appending) {
                PageBackHandler(enabled = verify && !firstPage, onBack = onDismissFailure)
                ScreenList(
                    onOpenPanel = onOpenPanel,
                    panelLabel = stringResource(R.string.ops_home_title),
                    hasOperationsPanel = hasOperationsPanel,
                    onConfirm = onRetry,
                    confirmLabel = stringResource(R.string.network_retry),
                    confirmIcon = Icons.Rounded.Refresh,
                ) { spec ->
                    item { LoadFailureContent(spec, reason = stringResource(feed.failure.message)) }
                }
                return@WearHorizontalPager
            }
            ScreenList(
                listState = feedState,
                pageTitle = selectedCategory?.name ?: stringResource(page.headerTitleRes),
                onOpenPanel = onOpenPanel,
                panelLabel = stringResource(R.string.ops_home_title),
                hasOperationsPanel = hasOperationsPanel,
                isLoading = loadingFeed,
                isRefreshing = feed.refreshing,
                onEndReached = if (onFeed) feed.nextPage(onLoadMore) else null,
                backToTop = visibleTopics.isNotEmpty(),
            ) { spec ->
                if (visibleTopics.isEmpty()) {
                    item(key = "home-empty") {
                        if (firstPage && unfiltered) {
                            EmptyState(spec, Icons.Filled.Forum, stringResource(R.string.home_empty_feed))
                            return@item
                        }
                        EmptyState(spec, Icons.Rounded.FilterAlt, stringResource(R.string.home_empty_topics))
                    }
                }
                topicFeedItems(
                    topics = visibleTopics,
                    highlightPinned = true,
                    showCategory = unfiltered,
                    transformationSpec = spec,
                    onOpenTopic = onOpenTopic,
                    onLongClick = { longPressedTopic = it },
                )
                pageRetry(spec, feed, onLoadMore)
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
