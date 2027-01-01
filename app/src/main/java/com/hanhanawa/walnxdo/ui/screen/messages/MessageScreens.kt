package com.hanhanawa.walnxdo.ui.screen.messages

import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Unarchive
import com.hanhanawa.walnxdo.model.ChatWindow
import com.hanhanawa.walnxdo.model.TopicSummary
import com.hanhanawa.walnxdo.ui.state.isVisible
import com.hanhanawa.walnxdo.data.forum.ChatMatch
import com.hanhanawa.walnxdo.ui.component.DialogIcon
import com.hanhanawa.walnxdo.ui.component.NoticeDialog
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import com.hanhanawa.walnxdo.ui.component.settings.SettingsTextFieldWidget
import androidx.compose.material.icons.rounded.Email
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.forum.TopicList
import com.hanhanawa.walnxdo.model.ChatMessage
import com.hanhanawa.walnxdo.model.Conversation
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.ActionMenu
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.ChipText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.Chip
import com.hanhanawa.walnxdo.ui.component.ChipEmphasis
import com.hanhanawa.walnxdo.ui.component.DialogAction
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.OperationsHintRegistry
import com.hanhanawa.walnxdo.ui.component.OperationsHost
import com.hanhanawa.walnxdo.ui.component.OperationsMenuPanel
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SearchPage
import com.hanhanawa.walnxdo.ui.component.UserAvatar
import com.hanhanawa.walnxdo.ui.component.FeedChip
import com.hanhanawa.walnxdo.ui.component.PostExcerpt
import com.hanhanawa.walnxdo.ui.component.pageRetry
import com.hanhanawa.walnxdo.ui.component.WearAvatar
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.SearchHistoryState

@Composable
internal fun MessagesScreen(
    mode: String = "dm",
    channels: ForumRequest?,
    directory: ForumRequest?,
    mailbox: (TopicList) -> ForumRequest?,
    onOpenTopic: (Long) -> Unit,
    conversations: MutableList<Conversation> = LocalForumStore.conversations,
    onOpenThread: (Long) -> Unit,
    search: (String) -> ForumRequest?,
    onOpenWindow: (ChatWindow) -> Unit,
    onStartChat: (String) -> Unit = {},
    onBack: (() -> Unit)? = null,
    hintRegistry: OperationsHintRegistry? = null,
    hintKey: Any? = null,
    hintActive: Boolean = true,
) {
    val context = rememberAppContext()
    val writer = LocalForumActions.current
    val isChat = mode == "chat"
    var query by rememberSaveable(mode) { mutableStateOf("") }
    var box by rememberSaveable(mode) { mutableIntStateOf(0) } // Inbox, sent, archived.
    var operationsMenuOpen by rememberSaveable(mode) { mutableStateOf(false) }
    val searchHistory = remember(mode) { SearchHistoryState() }
    val listState = rememberTransformingLazyColumnState()
    val scope = rememberCoroutineScope()
    val boxLabels = listOf(
        context.getString(R.string.msg_inbox),
        context.getString(R.string.msg_sent),
        context.getString(R.string.msg_archived),
    )
    val currentUsername = LocalForumStore.currentUsername
    var selectedRecipients by remember(mode) { mutableStateOf(setOf<String>()) }
    val pickUsers = LocalForumStore.users.filterNot { it.isCurrentUser }
    val chosen = pickUsers.filter { it.username in selectedRecipients }
    val trimmedQuery = query.trim()
    val folder = when (box) {
        1 -> TopicList.Sent
        2 -> TopicList.Archive
        else -> TopicList.Inbox
    }
    var selectedLetter by remember(folder) { mutableStateOf<TopicSummary?>(null) }
    val messageSearch = trimmedQuery.takeIf { it.isNotEmpty() && isChat }?.let(search)
    val hits = messageSearch?.let { LocalForumStore.chatSearches[null to trimmedQuery] }.orEmpty()
    LaunchedEffect(messageSearch) { messageSearch?.reload() }
    val mail = if (isChat) null else mailbox(folder)
    LaunchedEffect(mail) { mail?.open() }
    val letters = LocalForumStore.mailboxes[folder].orEmpty().filter {
        !isChat && it.isVisible() &&
            (it.title.contains(trimmedQuery, true) || it.author.contains(trimmedQuery, true) || it.excerpt.contains(trimmedQuery, true))
    }
    val isArchived = { id: Long -> LocalForumStore.archivedConversations[id] == true }
    val conversationsInMode = conversations.filter { it.isGroup == isChat }
    val allVisible = conversationsInMode.filter { conversation ->
        trimmedQuery.isEmpty() ||
            conversation.title.contains(trimmedQuery, true) ||
            conversation.lastMessage.contains(trimmedQuery, true) ||
            conversation.messages.any { it.matchesSearch(trimmedQuery) }
    }
    val filtered = if (isChat) {
        allVisible
    } else {
        when (box) {
            1 -> allVisible.filter { conversation -> conversation.messages.any { it.fromMe } && !isArchived(conversation.id) }
            2 -> allVisible.filter { conversation -> isArchived(conversation.id) }
            else -> allVisible.filter { conversation -> !isArchived(conversation.id) }
        }
    }
    val unreadTotal = conversationsInMode.filterNot { isArchived(it.id) }.sumOf {
        if (LocalForumStore.mutedConversations[it.id] == true) 0 else it.unread
    } + LocalForumStore.mailboxes[TopicList.Inbox].orEmpty().count { it.unread }
    SubNavigation { page, open, back ->
        if (page == "search") {
            SearchPage(
                title = context.getString(if (isChat) R.string.msg_search_channel else R.string.msg_search_dm),
                history = searchHistory,
                initialQuery = query,
                onBack = back,
                onSearch = { value ->
                    query = value
                    back()
                },
            )
            return@SubNavigation
        }
        if (page == "letter") {
            var title by rememberSaveable { mutableStateOf("") }
            var body by rememberSaveable { mutableStateOf("") }
            ScreenList(
                pageTitle = stringResource(R.string.forum_new_letter),
                onBack = back,
                confirmLabel = stringResource(R.string.msg_send),
                confirmIcon = Icons.AutoMirrored.Rounded.Send,
                confirmEnabled = chosen.isNotEmpty() && title.isNotBlank() && body.isNotBlank() && !writer.sending,
                onConfirm = {
                    writer.privateMessage(chosen.map { it.username }, title.trim(), body.trim()) { id ->
                        selectedRecipients = emptySet()
                        back()
                        back()
                        mail?.reload()
                        if (id != null) onOpenTopic(id)
                    }
                },
            ) { spec ->
                item { AutoMarqueeText(chosen.joinToString(", ") { "@${it.username}" }) }
                item { SettingsTextFieldWidget(spec, stringResource(R.string.composer_title), title, { title = it }, icon = Icons.Rounded.Title) }
                item { SettingsTextFieldWidget(spec, stringResource(R.string.forum_message_body), body, { body = it }, icon = Icons.Rounded.Email, multiline = true) }
            }
            return@SubNavigation
        }
        if (page == "recipients") {
            ScreenList(pageTitle = context.getString(R.string.msg_new_conversation), onBack = back) { spec ->
                if (currentUsername == null) {
                    item { EmptyState(spec, Icons.Rounded.Person, stringResource(R.string.home_logged_out)) }
                    return@ScreenList
                }
                if (pickUsers.isEmpty()) {
                    item { EmptyState(spec, Icons.Rounded.Person, stringResource(R.string.msg_no_contacts)) }
                    return@ScreenList
                }
                items(pickUsers, key = { "pick-user-${it.username}" }) { user ->
                    val checked = user.username in selectedRecipients
                    ActionButton(
                        transformationSpec = spec,
                        iconContent = { UserAvatar(user.username) },
                        label = if (checked) "✓ ${user.displayName}" else user.displayName,
                        secondaryText = listOf("@${user.username}", user.title).filter { it.isNotBlank() }.joinToString(" · "),
                        colors = if (checked) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
                        onClick = {
                            selectedRecipients = if (checked) selectedRecipients - user.username else selectedRecipients + user.username
                        },
                    )
                }
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Email,
                        label = stringResource(R.string.forum_new_letter),
                        enabled = chosen.isNotEmpty(),
                        onClick = { open("letter") },
                    )
                }
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        label = context.getString(R.string.msg_create_conversation, chosen.size),
                        secondaryText = context.getString(if (chosen.size > 1) R.string.msg_group_chat else R.string.msg_dm),
                        enabled = chosen.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(),
                        onClick = {
                            if (chosen.size == 1) {
                                selectedRecipients = emptySet()
                                back()
                                onStartChat(chosen.first().username)
                                return@ActionButton
                            }
                            writer.direct(chosen.map { it.username }) { id ->
                                selectedRecipients = emptySet()
                                back()
                                onOpenThread(id)
                            }
                        },
                    )
                }
            }
            return@SubNavigation
        }

        if (page == "channels") {
            LaunchedEffect(directory) { directory?.reload() }
            var selectedChannel by remember { mutableStateOf<Conversation?>(null) }
            val available = LocalForumStore.availableChannels.filter { channel ->
                conversations.none { c -> c.id == channel.id } &&
                    (trimmedQuery.isEmpty() ||
                        channel.title.contains(trimmedQuery, true) ||
                        channel.lastMessage.contains(trimmedQuery, true) ||
                        channel.messages.any { it.text.contains(trimmedQuery, true) })
            }
            if (directory.showLoadFailure(back, available.isNotEmpty())) return@SubNavigation
            ScreenList(
                pageTitle = context.getString(R.string.msg_browse_channels, available.size), onBack = back,
                isLoading = directory?.pageLoading(available.isNotEmpty()) == true,
                isRefreshing = directory?.refreshing == true,
                onEndReached = directory?.onNextPage,
            ) { spec ->
                if (currentUsername == null) {
                    item { EmptyState(spec, Icons.Rounded.Person, stringResource(R.string.home_logged_out)) }
                    return@ScreenList
                }
                if (available.isEmpty() && directory?.showEmpty != false) {
                    item {
                        EmptyState(
                            spec,
                            Icons.AutoMirrored.Rounded.Chat,
                            if (trimmedQuery.isEmpty()) context.getString(R.string.msg_no_channels) else context.getString(R.string.msg_no_matching_channels),
                        )
                    }
                }
                items(available, key = { "available-channel-${it.id}" }) { channel ->
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        label = channel.title,
                        secondaryText = channel.description.ifBlank { channel.lastMessage }.ifBlank { null },
                        onClick = { selectedChannel = channel },
                    )
                }
                pageRetry(spec, directory)
            }
            selectedChannel?.let { channel ->
                val canJoin = writer.writable && channel.permissions.canJoin
                val description = channel.description.ifBlank { channel.lastMessage }
                val summary = listOfNotNull(
                    description.takeIf { it.isNotBlank() },
                    channel.memberCount?.let { context.getString(R.string.msg_channel_members_count, it) },
                ).joinToString("\n")
                NoticeDialog(
                    visible = true,
                    title = { Text(if (canJoin) context.getString(R.string.msg_confirm_join, channel.title) else channel.title) },
                    text = if (summary.isEmpty()) null else ({ Text(summary) }),
                    confirmLabel = if (canJoin) context.getString(R.string.msg_join_channel) else null,
                    icon = { DialogIcon(if (canJoin) Icons.Rounded.PersonAdd else Icons.AutoMirrored.Rounded.Chat) },
                    onDismissRequest = { selectedChannel = null },
                    onConfirm = {
                        selectedChannel = null
                        if (canJoin) writer.joinChannel(channel.id) {
                            back()
                            onOpenThread(channel.id)
                        }
                    },
                )
            }
            return@SubNavigation
        }

        val emptyBox = filtered.isEmpty() && letters.isEmpty() && hits.isEmpty()
        if (showLoadFailure(onBack, messageSearch, mail, channels, hasContent = !emptyBox)) return@SubNavigation
        val mainListContent: @Composable () -> Unit = {
            val title = context.getString(if (isChat) R.string.msg_channels_title else R.string.msg_dm)
            ScreenList(
                pageTitle = title,
                listState = listState,
                onBack = onBack,
                onOpenPanel = { operationsMenuOpen = true },
                panelLabel = stringResource(if (isChat) R.string.msg_channel_actions else R.string.msg_dm_actions),
                hasOperationsPanel = true,
                isLoading = channels?.pageLoading(!emptyBox) == true ||
                    mail?.pageLoading(!emptyBox) == true || messageSearch?.pageLoading(!emptyBox) == true,
                isRefreshing = channels?.refreshing == true || mail?.refreshing == true || messageSearch?.refreshing == true,
                onEndReached = (messageSearch ?: mail)?.onNextPage,
            ) { spec ->
                if (emptyBox && channels?.showEmpty != false && mail?.showEmpty != false && messageSearch?.showEmpty != false) {
                    val empty = when (trimmedQuery.isEmpty()) {
                        true -> context.getString(R.string.profile_empty_item, title)
                        false -> context.getString(if (isChat) R.string.msg_no_matching_channels else R.string.msg_no_matching_conversation)
                    }
                    item { EmptyState(spec, Icons.AutoMirrored.Rounded.Chat, empty) }
                }
                items(letters, key = { "mail-${it.id}" }) { topic ->
                    FeedChip(
                        label = topic.author,
                        author = topic.author,
                        authorId = topic.authorId,
                        transformationSpec = spec,
                        unread = topic.unread,
                        openLabel = context.getString(R.string.msg_open_conversation),
                        onClick = { onOpenTopic(topic.id) },
                        onLongClick = if (!writer.writable || folder == TopicList.Sent) null else ({ selectedLetter = topic }),
                    ) {
                        PostExcerpt(topic.id, 1, topic.excerpt, topic.title, Modifier.weight(1f))
                    }
                }
                items(filtered, key = { "conversation-${it.id}" }) { conversation ->
                    ConversationBar(
                        conversation = conversation,
                        spec = spec,
                        onClick = { onOpenThread(conversation.id) },
                    )
                }
                chatSearchItems(spec, hits, messageSearch, onOpenWindow)
                pageRetry(spec, mail)
            }
        }
        OperationsHost(
            menuKey = if (isChat) "channel-operations" else "direct-message-operations",
            menuOpen = operationsMenuOpen,
            menuActive = operationsMenuOpen,
            hintRegistry = hintRegistry,
            hintKey = hintKey ?: if (isChat) "channel-operations" else "direct-message-operations",
            hintActive = hintActive,
            menuContent = { onClosing ->
                if (isChat) {
                    ChannelOperationsPanel(
                        onRefresh = { (messageSearch ?: channels)?.refresh() },
                        trimmedQuery = trimmedQuery,
                        onClosing = onClosing,
                        onClose = { operationsMenuOpen = false },
                        onSearch = { open("search") },
                        onBrowse = { open("channels") },
                    )
                } else {
                    DirectMessageOperationsPanel(
                        query = trimmedQuery,
                        box = boxLabels[box],
                        unreadCount = unreadTotal,
                        onClosing = onClosing,
                        onClose = { operationsMenuOpen = false },
                        onSearch = { open("search") },
                        onCreate = { open("recipients") },
                        onCycleBox = { box = (box + 1) % boxLabels.size },
                        onRefresh = {
                            mail?.refresh()
                            channels?.refresh()
                        },
                    )
                }
            },
        ) {
            mainListContent()
        }
        selectedLetter?.let { topic ->
            val archive = folder == TopicList.Inbox
            ActionMenu(
                visible = true,
                title = stringResource(R.string.msg_conversation_actions),
                onDismiss = { selectedLetter = null },
                actions = listOf(
                    DialogAction(
                        if (archive) Icons.Rounded.Archive else Icons.Rounded.Unarchive,
                        stringResource(if (archive) R.string.msg_archive_dm else R.string.msg_move_to_inbox),
                    ) { writer.moveLetter(topic, archive) },
                ),
            )
        }
    }
}

internal fun TransformingLazyColumnScope.chatSearchItems(
    spec: TransformationSpec,
    matches: List<ChatMatch>,
    request: ForumRequest?,
    onOpen: (ChatWindow) -> Unit,
) {
    if (request == null) return
    items(matches, key = { "match-${it.window.channelId}-${it.message.id}" }) { match ->
        val message = match.message
        val label = listOfNotNull(match.title.takeIf { it.isNotBlank() }, message.senderUsername)
        ActionButton(
            spec, label = label.joinToString(" · ").ifBlank { message.time },
            iconContent = message.senderUsername?.let { name ->
                { UserAvatar(name, userId = message.sender?.id) }
            },
            secondaryText = message.text.ifBlank { message.attachmentLabel ?: message.time },
            onClick = { onOpen(match.window) },
        )
    }
    pageRetry(spec, request)
}

@Composable
private fun ChannelOperationsPanel(
    onRefresh: () -> Unit,
    trimmedQuery: String,
    onClosing: () -> Unit,
    onClose: () -> Unit,
    onSearch: () -> Unit,
    onBrowse: () -> Unit,
) {
    val context = rememberAppContext()
    val searchLabel = context.getString(R.string.msg_search_channels_action)
    val browseLabel = context.getString(R.string.msg_browse_channels_action)
    val actions = listOf(
        IconAction(Icons.Rounded.Search, searchLabel, onSearch),
        IconAction(Icons.AutoMirrored.Rounded.Chat, browseLabel, onBrowse),
        IconAction(Icons.Rounded.Refresh, context.getString(R.string.ops_refresh), onRefresh),
    )
    val descriptions = mapOf(
        searchLabel to if (trimmedQuery.isNotBlank()) context.getString(R.string.msg_current_search, trimmedQuery) else context.getString(R.string.msg_search_channel_desc),
        browseLabel to context.getString(R.string.msg_browse_channels_desc),
    )
    OperationsMenuPanel(
        title = context.getString(R.string.msg_channel_actions),
        actions = actions,
        descriptions = descriptions,
        onClose = onClose,
        onClosing = onClosing,
    )
}

@Composable
private fun DirectMessageOperationsPanel(
    query: String,
    box: String,
    unreadCount: Int,
    onClosing: () -> Unit,
    onClose: () -> Unit,
    onSearch: () -> Unit,
    onCreate: () -> Unit,
    onCycleBox: () -> Unit,
    onRefresh: () -> Unit,
) {
    val context = rememberAppContext()
    val searchLabel = context.getString(R.string.msg_search_contacts)
    val createLabel = context.getString(R.string.msg_new_dm_group)
    val boxLabel = context.getString(R.string.msg_switch_box)
    val actions = listOfNotNull(
        IconAction(Icons.Rounded.Search, searchLabel, onSearch),
        IconAction(Icons.Rounded.PersonAdd, createLabel, onCreate).takeIf { LocalForumActions.current.writable },
        IconAction(Icons.Rounded.FilterAlt, boxLabel, onCycleBox),
        IconAction(Icons.Rounded.Refresh, context.getString(R.string.ops_refresh), onRefresh),
    )
    OperationsMenuPanel(
        title = context.getString(R.string.msg_dm_actions),
        actions = actions,
        descriptions = mapOf(
            searchLabel to if (query.isBlank()) context.getString(R.string.msg_open_search_desc) else context.getString(R.string.msg_current_search, query),
            createLabel to context.getString(R.string.msg_new_dm_desc),
            boxLabel to context.getString(R.string.msg_box_status, box, unreadCount),
        ),
        onClose = onClose,
        onClosing = onClosing,
    )
}

@Composable
internal fun ConversationAvatar(conversation: Conversation, size: Dp = 36.dp) {
    val peer = conversation.peerUsername
    if (peer != null) return UserAvatar(peer, size = size)
    WearAvatar(
        name = conversation.avatar,
        allowRemote = false,
        size = size,
        description = stringResource(R.string.msg_avatar_of, conversation.title),
    )
}

@Composable
private fun androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope.ConversationBar(
    conversation: Conversation,
    spec: androidx.wear.compose.material3.lazy.TransformationSpec,
    onClick: () -> Unit,
) {
    val context = rememberAppContext()
    val scheme = MaterialTheme.colorScheme
    val unread = conversation.unread > 0
    val preview = if (conversation.peerTyping) context.getString(R.string.msg_other_typing) else conversation.lastMessage
    Chip(
        transformationSpec = spec,
        label = conversation.peerUsername ?: conversation.title,
        emphasis = ChipEmphasis.MEDIUM,
        marqueeHeadline = true,
        modifier = Modifier
            .fillMaxWidth()
            .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding)
            .combinedClickable(
                role = Role.Button,
                onClickLabel = context.getString(R.string.msg_open_conversation),
                onClick = onClick,
            ),
        leadingContent = {
            Box {
                ConversationAvatar(conversation)
                if (unread) {
                    val description = stringResource(R.string.msg_unread_count, conversation.unread)
                    Badge(
                        text = if (conversation.unread > 99) stringResource(R.string.msg_unread_overflow) else conversation.unread.toString(),
                        modifier = Modifier.align(Alignment.TopEnd)
                            .offset(x = 3.dp, y = (-3).dp)
                            .widthIn(min = 16.dp)
                            .clearAndSetSemantics { contentDescription = description },
                        containerColor = scheme.error,
                        contentColor = scheme.onError,
                        style = MaterialTheme.typography.bodyExtraSmall,
                        verticalPadding = 2.dp,
                    )
                }
            }
        },
        secondaryLabelContent = {
            AutoMarqueeText(
                text = preview,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                style = ChipText.subtitle,
                color = if (conversation.peerTyping) scheme.primary else scheme.onSurfaceVariant,
            )
        },
    )
}

private fun ChatMessage.matchesSearch(query: String) =
    text.contains(query, true) || quotedContent.contains(query, true) || senderUsername?.contains(query, true) == true
