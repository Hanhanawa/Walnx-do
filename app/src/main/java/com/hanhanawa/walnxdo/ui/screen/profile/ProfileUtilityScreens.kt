package com.hanhanawa.walnxdo.ui.screen.profile

import android.text.format.DateUtils
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import androidx.wear.compose.material3.CardDefaults
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.LinearProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.LocalProfileData
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.DraftTarget
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.DialogIcon
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.PostContentCard
import com.hanhanawa.walnxdo.ui.component.NoticeDialog
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.UserAvatar

@Composable
fun GroupsScreen(onBack: (() -> Unit)? = null) = SubNavigation { page, open, back ->
    val context = rememberAppContext()
    var memberDialog by rememberSaveable { mutableStateOf<String?>(null) }
    var permissionDetail by rememberSaveable { mutableStateOf<String?>(null) }
    val groups = LocalProfileData.groups
    val group = groups.firstOrNull { it.name == page }

    if (group != null) {
        ScreenList(pageTitle = group.name, onBack = back) { spec ->
            item {
                InfoCard(
                    transformationSpec = spec,
                    modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Badge(
                        text = group.role,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    AutoMarqueeText(
                        text = group.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = group.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.profile_groups_members_count, group.memberCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (group.permissions.isNotEmpty()) {
                item(key = "group-permissions-header") { SectionHeader(spec, stringResource(R.string.profile_groups_permissions_header, group.permissions.size)) }
            }
            items(group.permissions, key = { "permission-${it.first}" }) { (permissionTitle, permissionDetailText) ->
                ActionButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.VerifiedUser,
                    label = permissionTitle,
                    secondaryText = permissionDetailText,
                    onClick = { permissionDetail = permissionTitle + "|" + permissionDetailText },
                )
            }
            if (group.members.isNotEmpty()) {
                item { SectionHeader(spec, stringResource(R.string.profile_groups_member_list)) }
            }
            items(group.members, key = { "member-${it.username}" }) { member ->
                ActionButton(
                    transformationSpec = spec,
                    iconContent = if (AppPreferences.showAvatars) ({ UserAvatar(member.username) }) else null,
                    label = member.displayName,
                    secondaryText = "@${member.username} · ${member.title}",
                    onClick = { memberDialog = context.getString(R.string.profile_groups_member_dialog_fmt, member.username, member.title, member.trustLevel) },
                )
            }
        }
    } else {
        val title = stringResource(R.string.profile_groups_title)
        ScreenList(pageTitle = title, onBack = onBack) { spec ->
            if (groups.isEmpty()) {
                item { EmptyState(spec, Icons.Rounded.Groups, stringResource(R.string.profile_empty_item, title)) }
            }
            items(groups, key = { "group-${it.name}" }) { item ->
                ActionButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.Groups,
                    label = item.name,
                    secondaryText = stringResource(R.string.profile_group_member_count_short, item.role, item.memberCount),
                    onClick = { open(item.name) },
                )
            }
        }
    }
    if (memberDialog != null) {
        NoticeDialog(
            visible = true,
            onDismissRequest = { memberDialog = null },
            icon = { DialogIcon(Icons.Rounded.People) },
            title = { Text(stringResource(R.string.profile_groups_members_dialog_title)) },
            text = { Text(memberDialog.orEmpty()) },
            confirmLabel = stringResource(R.string.common_got_it),
            onConfirm = { memberDialog = null },
        )
    }
    permissionDetail?.let { detail ->
        val title = detail.substringBefore("|")
        val description = detail.substringAfter("|")
        NoticeDialog(
            visible = true,
            onDismissRequest = { permissionDetail = null },
            icon = { DialogIcon(Icons.Rounded.VerifiedUser) },
            title = { Text(title) },
            text = { Text(description) },
            confirmLabel = stringResource(R.string.common_got_it),
            onConfirm = { permissionDetail = null },
        )
    }
}

@Composable
fun PendingReviewScreen(onEditPending: (String) -> Unit, onBack: (() -> Unit)? = null) = SubNavigation { page, open, back ->
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    val item = remember(page) { LocalProfileData.pending.firstOrNull { it.draft.key == page } }
    val context = rememberAppContext()
    fun LocalProfileData.PendingEntry.time() = DateUtils.formatDateTime(
        context, submittedAt, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME,
    )
    fun LocalProfileData.PendingEntry.type() = context.getString(
        when (draft.target) {
            DraftTarget.Topic -> R.string.profile_tab_topics
            DraftTarget.Revision -> R.string.profile_draft_revision
            is DraftTarget.Reply -> R.string.profile_draft_reply
        },
    )

    if (item != null) {
        ScreenList(pageTitle = stringResource(R.string.profile_pending_detail_title), onBack = back) { spec ->
            item {
                PostContentCard(transformationSpec = spec) {
                    Badge(text = item.type(), containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                    AutoMarqueeText(text = item.draft.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(text = item.draft.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = stringResource(R.string.profile_pending_submitted, item.time()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            item {
                ActionButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.Edit,
                    label = stringResource(R.string.profile_pending_withdraw_edit),
                    secondaryText = stringResource(R.string.profile_pending_withdraw_edit_desc),
                    onClick = { dialog = "withdraw_edit" },
                )
            }
            item {
                ActionButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.Delete,
                    label = stringResource(R.string.profile_pending_withdraw),
                    secondaryText = stringResource(R.string.profile_pending_withdraw_desc),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    onClick = { dialog = "withdraw" },
                )
            }
        }
    } else {
        ScreenList(pageTitle = stringResource(R.string.profile_pending_title), onBack = onBack) { spec ->
            if (LocalProfileData.pending.isEmpty()) {
                item { EmptyState(spec, Icons.Rounded.Check, stringResource(R.string.profile_pending_empty)) }
            }
            items(LocalProfileData.pending, key = { it.draft.key }) { entry ->
                ActionButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.PendingActions,
                    label = entry.draft.title,
                    secondaryText = "${entry.type()} · ${entry.time()}",
                    onClick = { open(entry.draft.key) },
                )
            }
        }
    }
    if (dialog != null && item != null) {
        val withdrawEdit = dialog == "withdraw_edit"
        NoticeDialog(
            visible = true,
            onDismissRequest = { dialog = null },
            icon = { DialogIcon(if (withdrawEdit) Icons.Rounded.Edit else Icons.Rounded.Delete) },
            title = { Text(stringResource(if (withdrawEdit) R.string.profile_pending_withdraw_edit else R.string.profile_pending_withdraw)) },
            text = {
                Text(stringResource(if (withdrawEdit) R.string.profile_pending_restore_edit_confirm else R.string.profile_pending_delete_confirm, item.draft.title))
            },
            confirmLabel = stringResource(R.string.profile_pending_confirm_withdraw),
            showDismissButton = true,
            onConfirm = {
                dialog = null
                if (withdrawEdit) {
                    val key = LocalProfileData.withdrawForEdit(item)
                    back()
                    onEditPending(key)
                    return@NoticeDialog
                }
                LocalProfileData.pending.remove(item)
                back()
            },
        )
    }
}

@Composable
fun TrustRequirementsScreen(onBack: (() -> Unit)? = null) {
    val requirements = LocalProfileData.trustRequirements
    val title = stringResource(R.string.profile_trust_title)
    val account = LocalForumStore.currentUser
    ScreenList(pageTitle = title, onBack = onBack) { spec ->
        if (account != null) {
            item {
                InfoCard(transformationSpec = spec) {
                    Text(stringResource(R.string.user_trust_level, account.trustLevel))
                }
            }
        }
        if (account == null && requirements.isEmpty()) {
            item { EmptyState(spec, Icons.Rounded.VerifiedUser, stringResource(R.string.profile_empty_item, title)) }
        }
        items(requirements, key = { it.label }) { req ->
            InfoCard(
                transformationSpec = spec,
                modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(req.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("${(req.progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                LinearProgressIndicator(progress = { req.progress }, modifier = Modifier.fillMaxWidth())
                Text(req.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
