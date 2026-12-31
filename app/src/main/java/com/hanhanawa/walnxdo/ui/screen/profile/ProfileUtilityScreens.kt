package com.hanhanawa.walnxdo.ui.screen.profile

import com.hanhanawa.walnxdo.ui.component.TopicInfoCard
import com.hanhanawa.walnxdo.ui.component.TopicHeading
import com.hanhanawa.walnxdo.ui.component.TopicSummaryBar
import com.hanhanawa.walnxdo.ui.state.newTopicDraftKey
import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import androidx.wear.compose.material3.CardDefaults
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.People
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.ModuleSwipeActions
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.DocumentFormat
import com.hanhanawa.walnxdo.model.ForumDraft
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.DialogIcon
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.PostAuthorRow
import com.hanhanawa.walnxdo.ui.component.PostContentCard
import com.hanhanawa.walnxdo.ui.component.NoticeDialog
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.UserAvatar
import com.hanhanawa.walnxdo.ui.component.WearHtmlContent
import com.hanhanawa.walnxdo.ui.component.pageRetry

@Composable
internal fun GroupsScreen(
    request: ForumRequest?,
    members: (String) -> ForumRequest,
    onBack: (() -> Unit)?,
) = SubNavigation { page, open, back ->
    val context = rememberAppContext()
    var memberDialog by rememberSaveable { mutableStateOf<String?>(null) }
    val groups = LocalForumStore.groups
    val group = groups.firstOrNull { "group:${it.name}" == page }
    val owner = stringResource(R.string.forum_group_owner)
    val memberLabel = stringResource(R.string.forum_group_member)

    if (group != null) {
        val memberRequest = group.takeIf { it.canSeeMembers }?.let { members(it.name) }
        LaunchedEffect(memberRequest) { memberRequest?.open() }
        if (memberRequest.showLoadFailure(back, group.members.isNotEmpty())) return@SubNavigation
        ScreenList(
            pageTitle = group.name, onBack = back,
            isLoading = memberRequest?.pageLoading(group.members.isNotEmpty()) == true,
            isRefreshing = memberRequest?.refreshing == true,
            onEndReached = memberRequest?.onNextPage,
        ) { spec ->
            item {
                InfoCard(
                    transformationSpec = spec,
                    modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Badge(
                        text = if (group.owner) owner else memberLabel,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    if (group.description.isNotBlank()) {
                        WearHtmlContent(group.description, compact = true, format = DocumentFormat.HTML)
                    }
                    Text(
                        text = stringResource(R.string.profile_groups_members_count, group.memberCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (group.members.isNotEmpty()) {
                item { SectionHeader(spec, stringResource(R.string.profile_groups_member_list)) }
            }
            items(group.members, key = { "member-${it.username}" }) { member ->
                ActionButton(
                    transformationSpec = spec,
                    iconContent = { UserAvatar(member.username) },
                    label = member.displayName,
                    secondaryText = listOf("@${member.username}", member.title).filter { it.isNotBlank() }.joinToString(" · "),
                    onClick = {
                        memberDialog = member.trustLevel?.let {
                            context.getString(R.string.profile_groups_member_dialog_fmt, member.username, member.title, it)
                        } ?: "${member.displayName} · @${member.username}"
                    },
                )
            }
            pageRetry(spec, memberRequest)
        }
    } else {
        if (request.showLoadFailure(onBack, groups.isNotEmpty())) return@SubNavigation
        val title = stringResource(R.string.profile_groups_title)
        ScreenList(
            pageTitle = title, onBack = onBack,
            isLoading = request?.pageLoading(groups.isNotEmpty()) == true,
            isRefreshing = request?.refreshing == true,
            onEndReached = request?.onNextPage,
        ) { spec ->
            if (groups.isEmpty() && request?.showEmpty != false) {
                item { EmptyState(spec, Icons.Rounded.Groups, stringResource(R.string.profile_empty_item, title)) }
            }
            items(groups, key = { "group-${it.name}" }) { item ->
                ActionButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.Groups,
                    label = item.name,
                    secondaryText = stringResource(R.string.profile_group_member_count_short, if (item.owner) owner else memberLabel, item.memberCount),
                    onClick = { open("group:${item.name}") },
                )
            }
            pageRetry(spec, request)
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
}

@Composable
private fun ForumDraft.heading(preview: Boolean): TopicHeading {
    val topic = topicId?.let(LocalForumStore.knownTopics::get)
    val category = categoryId?.let { id -> LocalForumStore.categories.firstOrNull { it.id == id }?.name }
    return TopicHeading(
        title = when {
            title.isNotBlank() -> title
            topic != null -> topic.title
            topicId != null -> stringResource(R.string.profile_topic_id_fallback, topicId)
            !preview && body.isNotBlank() -> body.take(60)
            else -> stringResource(R.string.profile_untitled_topic)
        },
        category = category ?: topic?.category.orEmpty(),
        categoryId = categoryId ?: topic?.categoryId,
        tags = tags.ifEmpty { topic?.tags.orEmpty() },
        author = pendingAuthor?.username.orEmpty(),
        authorId = pendingAuthor?.id,
    )
}

internal fun TransformingLazyColumnScope.forumDraftItems(
    spec: TransformationSpec,
    drafts: List<ForumDraft>,
    open: (String) -> Unit,
    swipeState: TransformingLazyColumnState? = null,
    showCategory: Boolean = true,
) {
    items(drafts, key = { "remote:${it.key}" }) { draft ->
        val type = when {
            draft.isPrivateMessage -> R.string.msg_dm
            draft.isRevision -> R.string.profile_draft_revision
            draft.topicId != null -> R.string.profile_tab_replies
            else -> R.string.profile_tab_topics
        }
        val summary: @Composable () -> Unit = {
            TopicSummaryBar(
                heading = draft.heading(preview = false),
                transformationSpec = spec,
                source = stringResource(type),
                showCategory = showCategory,
                transformed = swipeState == null,
                openLabel = stringResource(R.string.editor_preview),
                onClick = { open("remote:${draft.key}") },
                onLongClick = null,
            )
        }
        if (swipeState == null) return@items summary()
        val writer = LocalForumActions.current
        var confirm by remember(draft) { mutableStateOf(false) }
        val label = stringResource(R.string.profile_delete_draft)
        val remove = IconAction(Icons.Rounded.Delete, label, onClick = { confirm = true }, destructive = true)
        ModuleSwipeActions(spec, swipeState.isScrollInProgress, remove, content = summary)
        ConfirmDialog(
            visible = confirm,
            title = label,
            subject = draft.title.ifBlank { draft.body.take(60) }.ifBlank { stringResource(R.string.profile_untitled_topic) },
            message = stringResource(R.string.draft_delete_cloud),
            destructive = true,
            onDismiss = { confirm = false },
            onConfirm = {
                confirm = false
                writer.deleteDraft(draft) {}
            },
        )
    }
}

@Composable
internal fun ForumDraftPreview(
    draft: ForumDraft,
    back: () -> Unit,
    edit: (String) -> Unit,
    pending: Boolean = false,
) {
    val actions = LocalForumActions.current
    var confirm by rememberSaveable { mutableStateOf(false) }
    var restore by rememberSaveable { mutableStateOf(false) }
    val label = stringResource(if (pending) R.string.profile_pending_withdraw else R.string.profile_delete_draft)
    val info = draft.heading(preview = true)
    ScreenList(
        pageTitle = stringResource(if (pending) R.string.profile_pending_title else R.string.draft_preview),
        onBack = back,
    ) { spec ->
        item {
            TopicInfoCard(
                spec = spec,
                title = info.title,
                category = info.category,
                categoryId = info.categoryId,
                tags = info.tags,
                qaMode = draft.postVoting == true,
            )
        }
        item {
            PostContentCard(spec) {
                draft.pendingAuthor?.let { PostAuthorRow(author = it.username, userId = it.id) }
                WearHtmlContent(draft.body.ifBlank { stringResource(R.string.composer_empty_content) }, insetByCard = true)
            }
        }
        if (!actions.writable) return@ScreenList
        item {
            ActionButton(
                spec, Icons.Rounded.Edit,
                stringResource(if (pending) R.string.profile_pending_withdraw_edit else R.string.profile_edit_draft),
                onClick = {
                    if (!pending) return@ActionButton edit(draft.key)
                    restore = true
                    confirm = true
                },
            )
        }
        item {
            ActionButton(spec, Icons.Rounded.Delete, label, onClick = {
                restore = false
                confirm = true
            })
        }
    }
    ConfirmDialog(
        visible = confirm,
        title = if (restore) stringResource(R.string.profile_pending_withdraw_edit) else label,
        message = when {
            restore -> stringResource(R.string.profile_pending_restore_edit_confirm, info.title)
            pending -> stringResource(R.string.profile_pending_delete_confirm, info.title)
            else -> stringResource(R.string.draft_delete_cloud)
        },
        destructive = true,
        onDismiss = { confirm = false },
        onConfirm = {
            confirm = false
            if (!pending) return@ConfirmDialog actions.deleteDraft(draft, back)
            val id = draft.key.toLong()
            if (!restore) return@ConfirmDialog actions.withdraw(id, back)
            val restored = with(LocalForumStore) { draft.editable(newTopicDraftKey()) }
            actions.saveDraft(restored) {
                actions.withdraw(id) {
                    back()
                    edit(restored.cloudKey)
                }
            }
        },
    )
}

@Composable
internal fun PendingReviewScreen(
    request: ForumRequest?,
    onEditPending: (String) -> Unit,
    onBack: (() -> Unit)?,
) = SubNavigation { page, open, back ->
    val remote = LocalForumStore.serverPending
    remote.firstOrNull { "remote:${it.key}" == page }?.let {
        ForumDraftPreview(it, back, onEditPending, pending = true)
        return@SubNavigation
    }
    if (request.showLoadFailure(onBack, remote.isNotEmpty())) return@SubNavigation
    ScreenList(
        pageTitle = stringResource(R.string.profile_pending_title), onBack = onBack,
        isLoading = request?.pageLoading(remote.isNotEmpty()) == true,
        isRefreshing = request?.refreshing == true,
    ) { spec ->
        if (remote.isEmpty() && request?.settled != false) {
            item { EmptyState(spec, Icons.Rounded.Check, stringResource(R.string.profile_pending_empty)) }
        }
        forumDraftItems(spec, remote, open)
    }
}
