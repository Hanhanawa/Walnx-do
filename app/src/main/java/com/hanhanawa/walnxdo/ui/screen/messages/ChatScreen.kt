package com.hanhanawa.walnxdo.ui.screen.messages

import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import com.hanhanawa.walnxdo.model.ChatWindow
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
import com.hanhanawa.walnxdo.ui.component.LoadingIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.ChatMessage
import com.hanhanawa.walnxdo.model.ChatNotifyLevel
import com.hanhanawa.walnxdo.model.Conversation
import com.hanhanawa.walnxdo.model.toggleReactionInGroups
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.Chip
import com.hanhanawa.walnxdo.ui.component.CompactPillButton
import com.hanhanawa.walnxdo.ui.component.TimeText
import com.hanhanawa.walnxdo.ui.component.timeTextSafeTop
import com.hanhanawa.walnxdo.ui.component.ComposeCircleAction
import com.hanhanawa.walnxdo.ui.component.ComposeCircleActionStyle
import com.hanhanawa.walnxdo.ui.component.ComposeFloatingActionBar
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.HorizontalDivider
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.OperationList
import com.hanhanawa.walnxdo.ui.component.ReactionUsersDialog
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.ScrollIndicator
import com.hanhanawa.walnxdo.ui.component.SearchPage
import com.hanhanawa.walnxdo.ui.component.UserAvatar
import com.hanhanawa.walnxdo.ui.component.pageRetry
import com.hanhanawa.walnxdo.ui.component.paginate
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.rememberFloatingBarGeometry
import com.hanhanawa.walnxdo.ui.component.rememberListTransformationSpec
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.navigation.PageBackHandler
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.component.RefreshIndicator
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.hanhanawa.walnxdo.ui.state.chatMessages
import com.hanhanawa.walnxdo.ui.state.addSentMessage
import com.hanhanawa.walnxdo.ui.state.updateChatMessage
import com.hanhanawa.walnxdo.ui.state.SearchHistoryState

private enum class ChatScrollRequest(val animate: Boolean) {
    Initial(false), Latest(true)
}

// In reverse layout, offsets start at the bottom above the action bar.
private fun TransformingLazyColumnState.chatBottomGap(): Int? {
    val layout = layoutInfo
    val first = layout.visibleItems.firstOrNull { it.index == 0 } ?: return null
    return (layout.beforeContentPadding - first.offset).coerceAtLeast(0)
}

private suspend fun TransformingLazyColumnState.scrollToChatBottom(animate: Boolean) {
    if (chatBottomGap() == null) {
        if (animate) animateScrollToItem(0) else scrollToItem(0)
        // Measure the centered item before bottom alignment.
        withFrameNanos { }
    }
    val gap = chatBottomGap() ?: return
    if (gap > 0) {
        if (animate) animateScrollBy(-gap.toFloat()) else scrollBy(-gap.toFloat())
    }
    withFrameNanos { }
    // Correct rounding after the next layout.
    if (canScrollBackward && !isScrollInProgress) {
        val remaining = chatBottomGap() ?: return
        scrollBy(-remaining.toFloat() - 1f)
    }
}

@Composable
private fun ChatDate(timestampMillis: Long) {
    val context = rememberAppContext()
    val label = when {
        DateUtils.isToday(timestampMillis) -> stringResource(R.string.msg_today)
        DateUtils.isToday(java.util.Calendar.getInstance().run {
            timeInMillis = timestampMillis
            add(java.util.Calendar.DAY_OF_MONTH, 1)
            timeInMillis
        }) -> stringResource(R.string.msg_yesterday)
        else -> DateUtils.formatDateTime(context, timestampMillis, DateUtils.FORMAT_SHOW_DATE)
    }
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        AutoMarqueeText(
            text = label,
            modifier = Modifier.background(scheme.surfaceContainerLow, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
            color = scheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun ChatTitle(
    conversation: Conversation,
    visible: Boolean,
    selectionLabel: String?,
    detailTitle: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val round = LocalConfiguration.current.isScreenRound
    val bounds = modifier.fillMaxWidth(if (round) 0.68f else 0.9f).wrapContentWidth()
    if (selectionLabel != null) {
        Badge(
            text = selectionLabel,
            modifier = bounds.padding(top = 10.dp),
            containerColor = scheme.primaryContainer,
            contentColor = scheme.onPrimaryContainer,
            horizontalPadding = 10.dp,
            verticalPadding = 5.dp,
        )
        return
    }
    val reduceMotion = LocalReduceMotion.current
    AnimatedVisibility(
        visible = visible,
        modifier = bounds,
        enter = when (reduceMotion) {
            true -> EnterTransition.None
            false -> slideInVertically(tween(220)) { -it } + fadeIn(tween(180))
        },
        exit = when (reduceMotion) {
            true -> ExitTransition.None
            false -> slideOutVertically(tween(160)) { -it } + fadeOut(tween(160))
        },
    ) {
        CompactPillButton(
            onClick = onOpen,
            onClickLabel = detailTitle,
            containerColor = scheme.secondaryContainer.copy(alpha = 0.88f),
            contentColor = scheme.onSecondaryContainer,
            horizontalPadding = 4.dp,
        ) {
            ConversationAvatar(conversation, size = 20.dp)
            AutoMarqueeText(
                text = conversation.peerUsername ?: conversation.title,
                modifier = Modifier.weight(1f, fill = false).padding(horizontal = 6.dp),
                style = MaterialTheme.typography.bodyExtraSmall,
                fontWeight = FontWeight.Bold,
                expandWhenReduced = false,
            )
        }
    }
}

@Composable
internal fun ChatScreen(
    detail: ForumRequest?,
    request: ForumRequest?,
    memberRequest: ForumRequest?,
    pinsRequest: ForumRequest?,
    window: ChatWindow,
    search: (String) -> ForumRequest?,
    onOpenWindow: (ChatWindow) -> Unit,
    onBack: (() -> Unit)? = null,
    onOpenUser: (String) -> Unit = {},
) {
    val channelId = window.channelId
    val conversations = LocalForumStore.conversations
    val conversation = conversations.firstOrNull { it.id == channelId }
    val messages = LocalForumStore.chatMessages(window)
    val refreshing = detail?.refreshing == true || request?.refreshing == true
    if (conversation == null && detail?.load?.loading == true) {
        ScreenList(isLoading = true, onBack = onBack) {}
        return
    }
    if (conversation == null) {
        if (detail.showLoadFailure(onBack)) return
        LoadFailurePage(R.string.failure_chat_not_found, onBack, detail?.let { it::retry })
        return
    }
    val context = rememberAppContext()
    val writer = LocalForumActions.current
    val permissions = conversation.permissions
    val canWrite = writer.writable && detail?.settled == true
    val canSend = canWrite && permissions.canSend && window.target == null
    val canPin = canWrite && permissions.canManagePins
    var searchQuery by rememberSaveable(channelId) { mutableStateOf("") }
    var selectedMessageId by remember(window) { mutableStateOf<Long?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var editor by rememberSaveable(channelId) { mutableStateOf(ChatEditor()) }
    val threadSearchHistory = remember(channelId) { SearchHistoryState() }
    var showMoreMenu by remember { mutableStateOf(false) }
    var selectionMode by rememberSaveable(channelId) { mutableStateOf(false) }
    var showBatchMenu by remember(channelId) { mutableStateOf(false) }
    val selectedIds = rememberSaveable(channelId) { mutableStateListOf<Long>() }
    var reactionUsersMessageId by remember { mutableStateOf<Long?>(null) }
    var reactionUsersInitialEmoji by remember { mutableStateOf<String?>(null) }
    val currentUsername = LocalForumStore.currentUsername
    var unreadDividerCount by rememberSaveable(channelId) { mutableIntStateOf(if (window.isChannel) conversation.unread else 0) }
    var lastRead by remember(window) { mutableStateOf<Long?>(null) }
    LaunchedEffect(window, request?.settled, messages.lastOrNull()?.id) {
        if (request?.settled != true || window.target != null) return@LaunchedEffect
        if (window.isChannel && conversation.unread == 0) return@LaunchedEffect
        val last = messages.lastOrNull() ?: return@LaunchedEffect
        if (last.id == lastRead) return@LaunchedEffect
        writer.readChannel(channelId, last.id, window.threadId) {
            lastRead = last.id
            if (!window.isChannel) return@readChannel
            val index = conversations.indexOfFirst { it.id == channelId }
            val current = conversations.getOrNull(index) ?: return@readChannel
            if (current.messages.lastOrNull()?.id == last.id) conversations[index] = current.copy(unread = 0)
        }
    }
    val listState = rememberTransformingLazyColumnState()
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val atChatBottom by remember(listState) {
        derivedStateOf {
            listState.layoutInfo.totalItemsCount > 0 && !listState.canScrollBackward
        }
    }
    val barGeometry = rememberFloatingBarGeometry()
    val actionInset = with(LocalDensity.current) { barGeometry.occupiedPx.toDp() + 2.dp }
    var scrollingToLatest by remember(channelId) { mutableStateOf(false) }
    var showTitle by remember(window) { mutableStateOf(true) }
    val showChatActions = selectionMode || atChatBottom || scrollingToLatest
    var scrollRequest by rememberSaveable(channelId) { mutableStateOf<ChatScrollRequest?>(ChatScrollRequest.Initial) }
    val settlePx = with(LocalDensity.current) { 4.dp.roundToPx() }
    // Rotary ticks and the transition to a fling can briefly report an idle list.
    LaunchedEffect(listState, window) {
        snapshotFlow { !listState.isScrollInProgress || !scrollingToLatest }.collectLatest { visible ->
            delay(100.milliseconds)
            showTitle = visible
        }
    }
    // Positioning the list on entry or after a new message isn't a change of direction.
    LaunchedEffect(listState, selectionMode, settlePx) {
        if (selectionMode) return@LaunchedEffect
        snapshotFlow {
            if (scrollRequest != null || !listState.isScrollInProgress) return@snapshotFlow null
            listState.lastScrolledBackward
        }.collect { backward ->
            if (backward != null) {
                scrollingToLatest = backward
                return@collect
            }
            if (scrollingToLatest && scrollRequest == null && listState.canScrollBackward &&
                (listState.chatBottomGap() ?: Int.MAX_VALUE) <= settlePx
            ) {
                launch { listState.scrollToChatBottom(animate = false) }
            }
        }
    }
    val query = searchQuery.trim()
    val visibleMessages = window.target?.let { target ->
        messages.asReversed().dropWhile { it.id > target }
    } ?: messages.asReversed()
    LaunchedEffect(messages) {
        if (selectionMode) selectedIds.retainAll(visibleMessages.map { it.id }.toSet())
    }
    val configuration = LocalConfiguration.current
    // A new message can shift the anchor.
    val followLatest = atChatBottom
    var newestId by remember(window) { mutableStateOf(messages.lastOrNull()?.id) }
    LaunchedEffect(messages.lastOrNull()?.id) {
        val newest = messages.lastOrNull()
        val previous = newestId
        newestId = newest?.id
        if (newest == null || newest.id == previous) return@LaunchedEffect
        if (selectionMode || query.isNotEmpty() || scrollRequest != null) return@LaunchedEffect
        if (previous != null && messages.none { it.id == previous }) return@LaunchedEffect
        if (followLatest) scrollRequest = ChatScrollRequest.Latest
    }

    fun toggleMessageReaction(messageId: Long, emoji: String) {
        if (!canSend || currentUsername == null) return
        val previous = messages.firstOrNull { it.id == messageId }?.reactions ?: return
        val remove = previous.any { it.emoji == emoji && it.containsUser(currentUsername) }
        writer.chatReaction(channelId, messageId, emoji, remove) {
            LocalForumStore.updateChatMessage(window, messageId, context) { current ->
                if (current.recalled) return@updateChatMessage current
                if (!remove) {
                    LocalForumStore.recentChatReactions = (listOf(emoji) + LocalForumStore.recentChatReactions).distinct().take(12)
                }
                val mine = current.reactions.any { it.emoji == emoji && it.containsUser(currentUsername) }
                if (mine != remove) return@updateChatMessage current
                current.copy(reactions = toggleReactionInGroups(current.reactions, emoji, currentUsername))
            }
        }
    }
    fun setPinned(message: ChatMessage, pinned: Boolean) {
        writer.pin(channelId, message.id, pinned) {
            LocalForumStore.updateChatMessage(window, message.id, context) { it.copy(pinned = pinned && !it.recalled) }
            pinsRequest?.reload()
        }
    }

    fun toggleSelection(id: Long) {
        if (selectedIds.contains(id)) selectedIds.remove(id) else selectedIds.add(id)
    }
    fun startSelection(id: Long? = null) {
        selectedIds.clear()
        if (id != null) selectedIds.add(id)
        scrollRequest = null
        scrollingToLatest = false
        selectionMode = true
    }
    fun finishSelection(message: String? = null) {
        selectionMode = false
        selectedIds.clear()
        if (message != null) feedback = message
    }

    fun TransformingLazyColumnScope.typingNotice() {
        if (!conversation.peerTyping || searchQuery.isNotBlank()) return
        item(key = "chat-typing") {
            Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier.fillMaxWidth(if (configuration.isScreenRound) 0.72f else 0.90f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LoadingIndicator()
                    AutoMarqueeText(
                        text = context.getString(R.string.msg_typing_with_title, conversation.title),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.primary,
                    )
                }
            }
        }
    }

    val members = LocalForumStore.conversationMembers[channelId].orEmpty()
    val memberCount = conversation.memberCount ?: members.size
    val muted = LocalForumStore.mutedConversations[channelId] == true
    val level = LocalForumStore.conversationNotifyLevel[channelId] ?: ChatNotifyLevel.All
    val levelLabel = chatNotifyLevelLabel(context, level)
    val detailTitle = context.getString(if (conversation.isGroup) R.string.msg_channel_details else R.string.msg_conversation_details)

    LaunchedEffect(feedback) {
        feedback?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            feedback = null
        }
    }

    SubNavigation { page, open, back ->
        if (page == "search") {
            SearchPage(
                title = context.getString(if (conversation.isGroup) R.string.msg_search_channel_messages else R.string.msg_search_chat_history),
                history = threadSearchHistory,
                initialQuery = searchQuery,
                onBack = back,
                onSearch = { value ->
                    searchQuery = value
                    back()
                    if (value.trim().isNotEmpty()) open("search-results")
                },
            )
            return@SubNavigation
        }
        if (page == "search-results" && query.isNotEmpty()) {
            val results = search(query)
            val matches = LocalForumStore.chatSearches[channelId to query].orEmpty()
            LaunchedEffect(results) { results?.reload() }
            val close = {
                searchQuery = ""
                back()
            }
            if (results.showLoadFailure(close)) return@SubNavigation
            ScreenList(
                pageTitle = query, onBack = close,
                isLoading = results?.pageLoading(matches.isNotEmpty()) == true,
                isRefreshing = results?.refreshing == true,
                onEndReached = results?.onNextPage,
            ) { spec ->
                if (matches.isEmpty() && results?.showEmpty == true) {
                    item { EmptyState(spec, Icons.AutoMirrored.Rounded.Chat, stringResource(R.string.msg_no_matching_messages)) }
                }
                chatSearchItems(spec, matches, results, onOpenWindow)
            }
            return@SubNavigation
        }
        fun startEditor(session: ChatEditor) {
            editor = session
            open("editor-${session.sessionId}")
        }
        if (page.startsWith("editor-")) {
            val session = remember { editor }
            val editing = session.messageId != null
            ChatInputDialog(
                initialText = session.initialText,
                titleText = when {
                    editing -> context.getString(R.string.msg_edit_message)
                    conversation.isGroup -> context.getString(R.string.msg_channel_prefix, conversation.title)
                    else -> context.getString(R.string.msg_dm_prefix, conversation.title)
                },
                editing = editing,
                quotedMessageId = session.quotedMessageId,
                onBack = back,
            ) { content, attachment, quoteId ->
                val editId = session.messageId
                writer.send(channelId, content, quoteId, editId, attachment, window.threadId) { messageId ->
                    if (editId != null) {
                        val previous = LocalForumStore.updateChatMessage(window, editId, context) {
                            it.copy(text = content, raw = content, cooked = null, plainText = true, edited = true)
                        }
                        if (previous?.pinned == true) pinsRequest?.reload()
                        feedback = context.getString(R.string.msg_edited_local)
                    } else {
                        val now = System.currentTimeMillis()
                        val quoted = quoteId?.let { id -> LocalForumStore.chatMessages(window).firstOrNull { it.id == id } }
                        LocalForumStore.addSentMessage(
                            window,
                            ChatMessage(
                                id = messageId,
                                threadId = window.threadId,
                                fromMe = true,
                                text = content,
                                time = DateFormat.format("yyyy-MM-dd HH:mm", now).toString(),
                                timestampMillis = now,
                                quotedContent = quoted?.let { it.text.ifBlank { it.attachmentLabel.orEmpty() } }.orEmpty(),
                                quotedSender = when {
                                    quoted == null -> ""
                                    quoted.fromMe -> context.getString(R.string.msg_me)
                                    else -> quoted.senderUsername ?: conversation.title
                                },
                                attachmentKind = attachment?.let { "file" },
                                attachmentLabel = attachment?.name,
                            ),
                            context,
                        )
                        unreadDividerCount = 0
                        if (attachment != null) feedback = context.getString(R.string.msg_attachment_sent)
                        scrollRequest = ChatScrollRequest.Latest
                    }
                    back()
                }
            }
            return@SubNavigation
        }
        if (page == "addMember") {
            val candidates = LocalForumStore.users.filter { !it.isCurrentUser && it.username !in members }
            ChoicePage(
                title = context.getString(R.string.msg_add_channel_member),
                iconContent = { UserAvatar(it) },
                choices = candidates.map { it.username to context.getString(R.string.msg_add_member_choice, it.displayName, it.title) },
                selected = "",
                onBack = back,
                onChoose = { username ->
                    writer.addMember(channelId, username) {
                        detail?.reload()
                        back()
                    }
                },
            )
        } else if (page == "notify") {
            ChoicePage(
                title = context.getString(R.string.msg_notify_level),
                choices = listOf(
                    ChatNotifyLevel.All to context.getString(R.string.msg_all_notifications),
                    ChatNotifyLevel.Mentions to context.getString(R.string.msg_mentions_only),
                    ChatNotifyLevel.Muted to context.getString(R.string.msg_mute),
                ),
                selected = level,
                onBack = back,
                onChoose = { selected ->
                    writer.channelNotifications(channelId, selected) {
                        LocalForumStore.conversationNotifyLevel[channelId] = selected
                        LocalForumStore.mutedConversations[channelId] = selected == ChatNotifyLevel.Muted
                        back()
                    }
                },
            )
        } else if (page == "members") {
            LaunchedEffect(memberRequest) { memberRequest?.reload() }
            if (memberRequest.showLoadFailure(back, members.isNotEmpty())) return@SubNavigation
            var removeMember by remember(channelId) { mutableStateOf<String?>(null) }
            OperationList(
                menuKey = "members-$channelId",
                pageTitle = context.getString(R.string.msg_members_title, memberCount),
                isLoading = memberRequest?.pageLoading(members.isNotEmpty()) == true,
                isRefreshing = memberRequest?.refreshing == true,
                onEndReached = memberRequest?.onNextPage,
                onBack = back,
                actions = listOfNotNull(
                    IconAction(
                        Icons.Rounded.PersonAdd, context.getString(R.string.msg_add_channel_member),
                        onClick = { open("addMember") },
                        enabled = LocalForumStore.users.any { !it.isCurrentUser && it.username !in members },
                    ).takeIf { canWrite && permissions.canAddMembers },
                ),
            ) { spec ->
                if (members.isEmpty() && memberRequest?.showEmpty == true) {
                    item {
                        EmptyState(spec, Icons.Rounded.Groups, stringResource(R.string.profile_empty_item, stringResource(R.string.msg_channel_members)))
                    }
                }
                items(members, key = { "member-$it" }) { username ->
                    val displayName = LocalForumStore.user(username)?.displayName ?: username
                    val mine = username.equals(currentUsername, ignoreCase = true)
                    val canRemove = !mine && canWrite && permissions.canRemoveMembers
                    ActionButton(
                        transformationSpec = spec,
                        iconContent = { UserAvatar(username) },
                        label = if (displayName == username) username else "$displayName · @$username",
                        secondaryText = if (mine) context.getString(R.string.msg_current_account) else null,
                        onClick = { onOpenUser(username) },
                        onLongClickLabel = if (canRemove) context.getString(R.string.member_remove) else null,
                        onLongClick = if (canRemove) ({ removeMember = username }) else null,
                    )
                }
                pageRetry(spec, memberRequest)
            }
            removeMember?.let { username ->
                ConfirmDialog(
                    visible = true,
                    title = context.getString(R.string.member_remove),
                    message = context.getString(R.string.member_remove_confirm, username),
                    destructive = true,
                    onDismiss = { removeMember = null },
                    onConfirm = {
                        writer.removeMember(channelId, username) {
                            memberRequest?.reload()
                            detail?.reload()
                            feedback = context.getString(R.string.msg_member_removed, username)
                        }
                        removeMember = null
                    },
                )
            }
        } else if (page == "details") {
            val peer = conversation.peerUsername
            val name = peer?.let { username ->
                LocalForumStore.profileOverrides[username]?.displayName?.takeIf { it.isNotBlank() }
                    ?: LocalForumStore.user(username)?.displayName?.takeUnless { it.equals(username, true) }
            } ?: conversation.title
            val subtitle = when {
                conversation.isGroup -> context.getString(R.string.msg_channel_id, channelId)
                peer != null && !peer.equals(name.removePrefix("@"), true) -> "@$peer"
                else -> null
            }
            val pins = LocalForumStore.channelPins[channelId] ?: messages.filter { it.pinned && !it.recalled }
            val pinList = pinsRequest.takeUnless { conversation.pinCount == 0 }
            LaunchedEffect(pinList) { pinList?.open() }
            var unpin by remember(channelId) { mutableStateOf<ChatMessage?>(null) }
            ScreenList(
                subPageTitle = detailTitle,
                topContentPadding = if (configuration.isScreenRound) 6.dp else 2.dp,
                onBack = back,
                isLoading = pinList?.pageLoading(pins.isNotEmpty()) == true,
                isRefreshing = pinList?.refreshing == true,
            ) { spec ->
                item {
                    ScaledItem(transformationSpec = spec) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp).padding(bottom = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            ConversationAvatar(conversation, size = 60.dp)
                            AutoMarqueeText(
                                text = name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            if (subtitle != null) {
                                AutoMarqueeText(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Search,
                        label = context.getString(R.string.msg_search_chat_history),
                        secondaryText = context.getString(if (conversation.isGroup) R.string.msg_current_channel_only else R.string.msg_current_dm_only),
                        onClick = { open("search") },
                    )
                }
                if (conversation.description.isNotBlank()) {
                    item {
                        InfoCard(
                            transformationSpec = spec,
                            modifier = Modifier.heightIn(min = ButtonDefaults.Height),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = ButtonDefaults.ContentPadding,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = conversation.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(pins, key = { it.id }) { message ->
                    val author = if (message.fromMe) context.getString(R.string.msg_me) else message.senderUsername ?: conversation.title
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.PushPin,
                        label = context.getString(R.string.msg_pinned_title, author),
                        secondaryText = message.text.ifBlank { message.attachmentLabel ?: message.time },
                        onClick = { onOpenWindow(ChatWindow(channelId, message.threadId, message.id)) },
                        onLongClickLabel = if (canPin) context.getString(R.string.msg_unpin) else null,
                        onLongClick = if (canPin) ({ unpin = message }) else null,
                    )
                }
                if (pinList?.load?.failure != null) item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.PushPin,
                        label = context.getString(R.string.msg_pins),
                        secondaryText = context.getString(R.string.network_retry),
                        onClick = pinList::retry,
                    )
                }
                if (conversation.isGroup) item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Groups,
                        label = context.getString(R.string.msg_channel_members_count, memberCount),
                        onClick = { open("members") },
                    )
                }
                item {
                    Chip(
                        transformationSpec = spec,
                        icon = Icons.Rounded.DoNotDisturbOn,
                        label = context.getString(R.string.msg_dnd),
                        secondaryLabel = context.getString(if (muted) R.string.tools_switch_on else R.string.tools_switch_off),
                    )
                }
                item {
                    Chip(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Notifications,
                        label = context.getString(R.string.msg_notify_level),
                        secondaryLabel = levelLabel,
                    )
                }
            }
            unpin?.takeIf { canPin }?.let { message ->
                ConfirmDialog(
                    visible = true,
                    title = context.getString(R.string.msg_unpin),
                    message = message.text.ifBlank { message.attachmentLabel ?: message.time },
                    icon = Icons.Rounded.PushPin,
                    onDismiss = { unpin = null },
                    onConfirm = {
                        setPinned(message, false)
                        unpin = null
                    },
                )
            }
        } else {
            if (showLoadFailure(onBack, detail, request, hasContent = messages.isNotEmpty())) return@SubNavigation
            if (detail?.pageLoading(messages.isNotEmpty()) == true || request?.pageLoading(messages.isNotEmpty()) == true) {
                ScreenList(isLoading = true, onBack = onBack) {}
                return@SubNavigation
            }
            PageBackHandler(enabled = selectionMode) { finishSelection() }
            LaunchedEffect(scrollRequest, selectionMode) {
                val request = scrollRequest ?: return@LaunchedEffect
                try {
                    withFrameNanos { }
                    listState.scrollToChatBottom(animate = request.animate && !reduceMotion)
                } finally {
                    // Cancellation must preserve newer requests.
                    if (scrollRequest == request) scrollRequest = null
                }
            }
            val chatSpec = rememberListTransformationSpec()
            val swipeBack = !AppPreferences.disableSwipeBack
            val active = LocalScreenIsActive.current
            // The 48 dp touch target extends above the visible pill.
            val minTitleTop = when (configuration.isScreenRound) {
                true -> 12.dp
                false -> 0.dp
            }
            val titleTop = maxOf(minTitleTop, timeTextSafeTop() - 8.dp)
            val chatTop = titleTop + 48.dp
            Box(
                Modifier.fillMaxSize().pointerInput(active, selectionMode, swipeBack) {
                    if (!active || selectionMode) return@pointerInput
                    var distance = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { distance = 0f },
                        onHorizontalDrag = { _, dx -> distance += dx },
                        onDragEnd = {
                            if (swipeBack && distance > 35f) onBack?.invoke()
                        },
                    )
                },
            ) {
                ScreenScaffold(
                    scrollState = listState,
                    modifier = Modifier.fillMaxSize(),
                    timeText = {
                        val page = when {
                            window.threadId != null -> R.string.msg_thread
                            conversation.isGroup -> R.string.msg_channels_title
                            else -> R.string.msg_dm
                        }
                        TimeText(stringResource(page))
                    },
                    scrollIndicator = { if (!LocalScrollCaptureInProgress.current) ScrollIndicator(listState) },
                ) { scaffoldPadding ->
                    val layoutDirection = LocalLayoutDirection.current
                    TransformingLazyColumn(
                        modifier = Modifier.fillMaxSize()
                            .paginate(listState, request?.onNextPage, reverseLayout = true),
                        state = listState,
                        reverseLayout = true,
                        contentPadding = PaddingValues(
                            start = scaffoldPadding.calculateStartPadding(layoutDirection),
                            end = scaffoldPadding.calculateEndPadding(layoutDirection),
                            top = maxOf(scaffoldPadding.calculateTopPadding(), chatTop),
                            bottom = maxOf(scaffoldPadding.calculateBottomPadding(), actionInset),
                        ),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        if (visibleMessages.isEmpty() && request?.showEmpty != false) {
                            typingNotice()
                            item(key = "empty-chat") {
                                EmptyState(
                                    chatSpec, Icons.AutoMirrored.Rounded.Chat,
                                    context.getString(if (searchQuery.isBlank()) R.string.msg_empty_chat else R.string.msg_no_matching_messages),
                                )
                            }
                        } else if (visibleMessages.isNotEmpty()) {
                            typingNotice()
                        }
                        visibleMessages.forEachIndexed { index, message ->
                            item(key = "message-${message.id}") {
                                val newer = visibleMessages.getOrNull(index - 1)
                                val continues = newer != null && !newer.fromMe && newer.senderUsername == message.senderUsername &&
                                    newer.timestampMillis != null && message.timestampMillis != null &&
                                    newer.timestampMillis - message.timestampMillis in 0 until 2 * DateUtils.MINUTE_IN_MILLIS
                                ScaledItem(
                                    transformationSpec = chatSpec,
                                    modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                                ) {
                                    ChatBubble(
                                        message = message,
                                        sender = if (message.fromMe) currentUsername
                                            else message.senderUsername ?: conversation.peerUsername,
                                        isGroupChat = conversation.isGroup,
                                        showAvatar = !continues,
                                        selectionMode = selectionMode,
                                        selected = message.id in selectedIds,
                                        onClick = {
                                            if (selectionMode) toggleSelection(message.id) else selectedMessageId = message.id
                                        },
                                        onLongClick = {
                                            if (selectionMode) {
                                                toggleSelection(message.id)
                                            } else {
                                                startSelection(message.id)
                                            }
                                        },
                                        onReactionClick = { emoji -> toggleMessageReaction(message.id, emoji) },
                                        onReactionLongClick = { emoji ->
                                            reactionUsersInitialEmoji = emoji
                                            reactionUsersMessageId = message.id
                                        },
                                    )
                                }
                            }
                            val stamp = message.timestampMillis
                            val older = visibleMessages.getOrNull(index + 1)
                            val showDate = older?.timestampMillis == null || message.date != older.date ||
                                (stamp != null && stamp - older.timestampMillis > 10 * DateUtils.MINUTE_IN_MILLIS)
                            if (stamp != null && showDate) {
                                item(key = "chat-date-${message.id}") { ChatDate(stamp) }
                            }
                            if (searchQuery.isBlank() && unreadDividerCount > 0 && index == unreadDividerCount - 1) {
                                item(key = "chat-unread-divider") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        HorizontalDivider(Modifier.weight(1f), color = scheme.outlineVariant)
                                        Text(
                                            text = context.getString(R.string.msg_unread_divider),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.primary,
                                        )
                                        HorizontalDivider(Modifier.weight(1f), color = scheme.outlineVariant)
                                    }
                                }
                            }
                        }
                        pageRetry(chatSpec, request)
                        if (visibleMessages.size >= 15 && query.isBlank() && request?.settled != false && request?.load?.hasMore != true) {
                            item(key = "chat-start") {
                                Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                    AutoMarqueeText(
                                        text = stringResource(R.string.msg_history_start),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                ChatTitle(
                    conversation = conversation,
                    visible = showTitle,
                    selectionLabel = if (selectionMode) {
                        stringResource(R.string.msg_selected_count, selectedIds.size, visibleMessages.size)
                    } else null,
                    detailTitle = detailTitle,
                    onOpen = { open("details") },
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = titleTop),
                )
                RefreshIndicator(refreshing, chatTop)

                if (selectionMode) {
                    Box(
                        Modifier.align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(actionInset + 10.dp)
                            .background(
                                Brush.verticalGradient(
                                    0f to scheme.background.copy(alpha = 0f),
                                    0.3f to scheme.background,
                                    1f to scheme.background,
                                ),
                            ),
                    )
                }
                val allSelected = visibleMessages.isNotEmpty() && selectedIds.size == visibleMessages.size
                ComposeFloatingActionBar(
                    visible = showChatActions,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    geometry = barGeometry,
                    actions = if (selectionMode) listOf(
                        ComposeCircleAction(
                            icon = Icons.Rounded.Close,
                            label = stringResource(R.string.action_cancel),
                            onClick = { finishSelection() },
                        ),
                        ComposeCircleAction(
                            icon = if (allSelected) Icons.Rounded.Deselect else Icons.Rounded.SelectAll,
                            label = stringResource(if (allSelected) R.string.action_select_none else R.string.action_select_all),
                            style = ComposeCircleActionStyle.Primary,
                            enabled = visibleMessages.isNotEmpty(),
                            onClick = {
                                selectedIds.clear()
                                if (!allSelected) selectedIds.addAll(visibleMessages.map { it.id })
                            },
                        ),
                        ComposeCircleAction(
                            icon = Icons.Rounded.MoreHoriz,
                            label = stringResource(R.string.msg_batch_action, selectedIds.size),
                            style = ComposeCircleActionStyle.Default,
                            enabled = selectedIds.isNotEmpty(),
                            onClick = { showBatchMenu = true },
                        ),
                    ) else listOfNotNull(
                        if (window.target != null) {
                            ComposeCircleAction(
                                icon = Icons.Rounded.VerticalAlignBottom,
                                label = stringResource(R.string.scroll_to_latest),
                                onClick = { onOpenWindow(window.copy(target = null)) },
                            )
                        } else if (atChatBottom) {
                            ComposeCircleAction(
                                icon = Icons.Rounded.Check,
                                label = context.getString(R.string.msg_multi_select),
                                enabled = visibleMessages.isNotEmpty(),
                                onClick = { startSelection() },
                            )
                        } else {
                            ComposeCircleAction(
                                icon = Icons.Rounded.VerticalAlignBottom,
                                label = stringResource(R.string.scroll_to_latest),
                                onClick = {
                                    if (!selectionMode && listState.canScrollBackward && scrollRequest == null) {
                                        scrollRequest = ChatScrollRequest.Latest
                                    }
                                },
                            )
                        },
                        ComposeCircleAction(
                            icon = Icons.Rounded.Edit,
                            label = context.getString(if (conversation.isGroup) R.string.msg_write_message else R.string.msg_write_dm),
                            style = ComposeCircleActionStyle.Primary,
                            onClick = { startEditor(ChatEditor()) },
                        ).takeIf { canSend },
                        ComposeCircleAction(
                            icon = Icons.Rounded.MoreHoriz,
                            label = context.getString(R.string.msg_more),
                            style = ComposeCircleActionStyle.Default,
                            onClick = { showMoreMenu = true },
                        ),
                    ),
                )
            }
        }
        if (page != "root") return@SubNavigation

        ChatChannelActions(
            window = window, conversation = conversation, detail = detail, request = request,
            visible = showMoreMenu, open = open, onDismiss = { showMoreMenu = false },
            onBack = onBack, onFeedback = { feedback = it },
        )
        ChatBatchActions(
            window = window, visible = showBatchMenu, selectedIds = selectedIds, canWrite = canWrite,
            conversation = conversation, request = request, pinsRequest = pinsRequest,
            onDismiss = { showBatchMenu = false }, finishSelection = ::finishSelection,
        )
        ChatMessageActions(
            window = window, conversation = conversation, selectedMessageId = selectedMessageId, canWrite = canWrite,
            request = request, pinsRequest = pinsRequest, onDismiss = { selectedMessageId = null },
            onFeedback = { feedback = it }, onOpenWindow = onOpenWindow, startEditor = ::startEditor,
            toggleMessageReaction = ::toggleMessageReaction, setPinned = ::setPinned,
            onViewReactions = { id ->
                reactionUsersInitialEmoji = null
                reactionUsersMessageId = id
            },
        )
        reactionUsersMessageId?.let { targetId ->
            val targetMessage = messages.firstOrNull { it.id == targetId }
            if (targetMessage != null) {
                ReactionUsersDialog(
                    groups = targetMessage.reactions,
                    initialEmoji = reactionUsersInitialEmoji,
                    onDismiss = {
                        reactionUsersMessageId = null
                        reactionUsersInitialEmoji = null
                    },
                    onOpenUser = { username ->
                        reactionUsersMessageId = null
                        reactionUsersInitialEmoji = null
                        onOpenUser(username)
                    },
                )
            }
        }
    }
}
