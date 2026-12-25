package com.hanhanawa.walnxdo.ui.screen.profile

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.People
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.hanhanawa.walnxdo.ui.component.UserFeedChip
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.items
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.LocalProfileData
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.ProfileBadgeCard
import com.hanhanawa.walnxdo.ui.component.ScreenList

@Composable
fun UserListScreen(
    username: String,
    kind: String,
    onOpenUser: (String) -> Unit = {},
    onBack: (() -> Unit)? = null,
) {
    val user = LocalForumStore.users.firstOrNull { it.username.equals(username, true) }
    if (user == null) {
        LoadFailurePage(
            reasonRes = R.string.failure_user_not_found,
            onBack = onBack,
        )
        return
    }
    val title = stringResource(
        when (kind) {
            "followers" -> R.string.profile_list_followers
            "following" -> R.string.profile_list_following
            else -> R.string.profile_badges_title
        },
    )
    ScreenList(pageTitle = "$title · @${user.username}", onBack = onBack, itemSpacing = 8.dp) { spec ->
        if (kind != "followers" && kind != "following") {
            val badges = LocalProfileData.badges[user.username].orEmpty()
            if (badges.isEmpty()) {
                item { EmptyState(spec, Icons.Rounded.MilitaryTech, stringResource(R.string.profile_empty_item, title)) }
            }
            items(badges, key = { "badge-${it.first}" }) { (name, description) ->
                ProfileBadgeCard(spec, name, description)
            }
            return@ScreenList
        }
        val users = LocalForumStore.users.filter { candidate ->
            if (kind == "following") {
                return@filter user.isCurrentUser && LocalForumStore.followingUsers[candidate.username] == true
            }
            candidate.isCurrentUser && LocalForumStore.followingUsers[user.username] == true
        }
        if (users.isEmpty()) {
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
    onEditPending: (String) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    when (kind) {
        "groups" -> GroupsScreen(onBack = onBack)
        "pending" -> PendingReviewScreen(onEditPending, onBack)
        "trust" -> TrustRequirementsScreen(onBack = onBack)
    }
}
