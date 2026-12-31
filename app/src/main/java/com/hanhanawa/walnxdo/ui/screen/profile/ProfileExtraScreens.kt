package com.hanhanawa.walnxdo.ui.screen.profile

import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import com.hanhanawa.walnxdo.ui.component.badgeIcon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.People
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.unit.dp
import com.hanhanawa.walnxdo.ui.component.UserFeedChip
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.items
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.Chip
import com.hanhanawa.walnxdo.ui.component.ScreenListDefaults
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.state.ForumRequest

@Composable
internal fun UserListScreen(
    username: String,
    request: ForumRequest,
    kind: String,
    onOpenUser: (String) -> Unit = {},
    onBack: (() -> Unit)? = null,
) {
    if (request.showLoadFailure(onBack)) return
    val isSelf = LocalForumStore.currentUsername.equals(username, ignoreCase = true)
    val title = stringResource(
        when (kind) {
            "followers" -> R.string.profile_list_followers
            "following" -> R.string.profile_list_following
            else -> R.string.profile_badges_title
        },
    )
    ScreenList(
        pageTitle = "$title · @$username",
        onBack = onBack,
        itemSpacing = if (kind == "badges") ScreenListDefaults.ItemSpacing else 8.dp,
        isLoading = request.pageLoading(),
        isRefreshing = request.refreshing,
    ) { spec ->
        if (kind != "followers" && kind != "following") {
            val badges = LocalForumStore.badges[username].orEmpty()
            if (badges.isEmpty() && request.settled) {
                item { EmptyState(spec, Icons.Rounded.MilitaryTech, stringResource(R.string.profile_empty_item, title)) }
            }
            items(badges, key = { "badge-${it.id}" }) { badge ->
                Chip(
                    transformationSpec = spec,
                    label = badge.name,
                    icon = badge.badgeIcon(),
                    secondaryLabel = badge.description.takeIf { it.isNotBlank() },
                )
            }
            return@ScreenList
        }
        val remote = LocalForumStore.relations[username to kind].orEmpty()
        val names = remote.toMutableSet()
        val following = LocalForumStore.followingUsers
        if (kind == "following" && isSelf) {
            following.forEach { (name, enabled) -> if (enabled) names.add(name) else names.remove(name) }
        }
        val current = LocalForumStore.currentUsername
        if (kind == "followers" && current != null && !isSelf) {
            if (following[username] == true) names.add(current)
            if (following[username] == false) names.remove(current)
        }
        val users = names.mapNotNull(LocalForumStore::user)
        if (users.isEmpty() && request.settled) {
            item { EmptyState(spec, Icons.Rounded.People, stringResource(R.string.profile_empty_item, title)) }
        }
        items(users, key = { "$kind-${it.username}" }) { item ->
            val profile = LocalForumStore.profileOverrides[item.username]
            UserFeedChip(
                transformationSpec = spec,
                username = item.username,
                displayName = item.displayName,
                description = (profile?.bio ?: item.bio).ifBlank { "@${item.username}" },
                onClick = { onOpenUser(item.username) },
            )
        }
    }
}

@Composable
internal fun UtilityPageScreen(
    kind: String,
    request: ForumRequest?,
    members: (String) -> ForumRequest,
    onEditPending: (String) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    when (kind) {
        "groups" -> GroupsScreen(request, members, onBack)
        "pending" -> PendingReviewScreen(request, onEditPending, onBack)
        "trust" -> key(LocalForumStore.currentUser?.id) { TrustRequirementsScreen(request, onBack) }
    }
}
