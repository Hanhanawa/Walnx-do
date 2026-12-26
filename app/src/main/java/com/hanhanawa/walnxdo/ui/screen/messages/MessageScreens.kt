package com.hanhanawa.walnxdo.ui.screen.messages

import android.content.Context
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.ChatMessage
import com.hanhanawa.walnxdo.model.ChatNotifyLevel
import com.hanhanawa.walnxdo.model.Conversation
import com.hanhanawa.walnxdo.model.reactionUserCount
import com.hanhanawa.walnxdo.model.toggleReactionInGroups
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.ActionMenu
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.ChatQuickReactions
import com.hanhanawa.walnxdo.ui.component.Chip
import com.hanhanawa.walnxdo.ui.component.ChipEmphasis
import com.hanhanawa.walnxdo.ui.component.CompactChipButton
import com.hanhanawa.walnxdo.ui.component.ComposeCircleAction
import com.hanhanawa.walnxdo.ui.component.ComposeCircleActionStyle
import com.hanhanawa.walnxdo.ui.component.ComposeFloatingActionBar
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.CountBadge
import com.hanhanawa.walnxdo.ui.component.DialogAction
import com.hanhanawa.walnxdo.ui.component.DialogIcon
import com.hanhanawa.walnxdo.ui.component.EditorTargetHeader
import com.hanhanawa.walnxdo.ui.component.EmojiReactionPicker
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.HorizontalDivider
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.LongPressMenuButton
import com.hanhanawa.walnxdo.ui.component.LongPressMenuPage
import com.hanhanawa.walnxdo.ui.component.MarkdownFormatDialog
import com.hanhanawa.walnxdo.ui.component.NoticeDialog
import com.hanhanawa.walnxdo.ui.component.OperationList
import com.hanhanawa.walnxdo.ui.component.OperationsHintRegistry
import com.hanhanawa.walnxdo.ui.component.OperationsHost
import com.hanhanawa.walnxdo.ui.component.OperationsMenuPanel
import com.hanhanawa.walnxdo.ui.component.ReactionUsersDialog
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.ScreenListDefaults
import com.hanhanawa.walnxdo.ui.component.ScrollIndicator
import com.hanhanawa.walnxdo.ui.component.SearchPage
import com.hanhanawa.walnxdo.ui.component.SelectionActionButton
import com.hanhanawa.walnxdo.ui.component.SelectionCountHeader
import com.hanhanawa.walnxdo.ui.component.SelectionToggleRow
import com.hanhanawa.walnxdo.ui.component.UserAvatar
import com.hanhanawa.walnxdo.ui.component.WearAvatar
import com.hanhanawa.walnxdo.ui.component.composeEditorPanel
import com.hanhanawa.walnxdo.ui.component.currentViewportSize
import com.hanhanawa.walnxdo.ui.component.draftText
import com.hanhanawa.walnxdo.ui.component.queryDisplayName
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.rememberDialogExit
import com.hanhanawa.walnxdo.ui.component.rememberEditorBack
import com.hanhanawa.walnxdo.ui.component.rememberEditorListState
import com.hanhanawa.walnxdo.ui.component.rememberFloatingBarGeometry
import com.hanhanawa.walnxdo.ui.component.rememberListTransformationSpec
import com.hanhanawa.walnxdo.ui.component.rememberSystemDocumentPicker
import com.hanhanawa.walnxdo.ui.component.rememberSystemImagePicker
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.navigation.PageBackHandler
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import kotlinx.coroutines.launch

private fun chatNotifyLevelLabel(context: Context, level: String): String = context.getString(
    when (level) {
        ChatNotifyLevel.Mentions -> R.string.msg_mentions_only
        ChatNotifyLevel.Muted -> R.string.msg_mute
        else -> R.string.msg_all_notifications
    }
)

@Composable
fun MessagesScreen(
    mode: String = "dm",
    conversations: MutableList<Conversation> = LocalForumStore.conversations,
    onOpenThread: (Long) -> Unit,
    onStartChat: (String) -> Unit = {},
    onBack: (() -> Unit)? = null,
    hintRegistry: OperationsHintRegistry? = null,
    hintKey: Any? = null,
    hintActive: Boolean = true,
) {
    val context = rememberAppContext()
    val isChat = mode == "chat"
    var query by rememberSaveable(mode) { mutableStateOf("") }
    var box by rememberSaveable(mode) { mutableIntStateOf(0) } // Inbox, sent, archived.
    var operationsMenuOpen by rememberSaveable(mode) { mutableStateOf(false) }
    val searchHistory = remember(mode) { mutableStateListOf<String>() }
    val listState = rememberTransformingLazyColumnState()
    val scope = rememberCoroutineScope()
    val boxLabels = listOf(
        context.getString(R.string.msg_inbox),
        context.getString(R.string.msg_sent),
        context.getString(R.string.msg_archived),
    )
    val currentUsername = LocalForumStore.currentUsername
    val pickUsers = LocalForumStore.users.filterNot { it.isCurrentUser }
    val trimmedQuery = query.trim()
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
    val unreadTotal = conversationsInMode.filterNot { isArchived(it.id) }.sumOf { if (LocalForumStore.mutedConversations[it.id] == true) 0 else it.unread }
    SubNavigation { page, open, back ->
        if (page == "search") {
            SearchPage(
                title = context.getString(if (isChat) R.string.msg_search_channel else R.string.msg_search_dm),
                history = searchHistory,
                initialQuery = query,
                onBack = back,
                onSearch = { value ->
                    query = value
                    searchHistory.remove(value)
                    if (value.isNotBlank()) searchHistory.add(0, value)
                    back()
                },
                onRemoveHistory = { searchHistory.remove(it) },
            )
            return@SubNavigation
        }
        if (page == "recipients") {
            var selectedRecipients by remember(mode) { mutableStateOf(setOf<String>()) }
            val chosen = pickUsers.filter { it.username in selectedRecipients }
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
                        iconContent = if (AppPreferences.showAvatars) ({ UserAvatar(user.username) }) else null,
                        label = if (checked) "✓ ${user.displayName}" else user.displayName,
                        secondaryText = "@${user.username} · ${user.title}",
                        colors = if (checked) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
                        onClick = {
                            selectedRecipients = if (checked) selectedRecipients - user.username else selectedRecipients + user.username
                        },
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
                            selectedRecipients = emptySet()
                            back()
                            if (chosen.size == 1) {
                                onStartChat(chosen.first().username)
                                return@ActionButton
                            }
                            val nextId = LocalForumStore.nextConversationId(conversations)
                            val title = chosen.joinToString("、") { it.displayName }
                            val newConversation = Conversation(
                                id = nextId,
                                title = title,
                                avatar = title.take(1).uppercase(),
                                lastMessage = "",
                                time = "",
                                isGroup = true,
                                messages = emptyList(),
                            )
                            conversations.add(newConversation)
                            LocalForumStore.conversationMembers[nextId] = chosen.map { it.username } + currentUsername
                            onOpenThread(nextId)
                        },
                    )
                }
            }
            return@SubNavigation
        }

        if (page == "channels") {
            val available = LocalForumStore.availableChannels.filter { channel ->
                LocalForumStore.joinedChannels[channel.id] != true &&
                    conversations.none { c -> c.id == channel.id } &&
                    (trimmedQuery.isEmpty() ||
                        channel.title.contains(trimmedQuery, true) ||
                        channel.lastMessage.contains(trimmedQuery, true) ||
                        channel.messages.any { it.text.contains(trimmedQuery, true) })
            }
            ScreenList(pageTitle = context.getString(R.string.msg_browse_channels, available.size), onBack = back) { spec ->
                if (currentUsername == null) {
                    item { EmptyState(spec, Icons.Rounded.Person, stringResource(R.string.home_logged_out)) }
                    return@ScreenList
                }
                if (available.isEmpty()) {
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
                        secondaryText = channel.lastMessage,
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        onClick = {
                            if (conversations.none { it.id == channel.id }) {
                                conversations.add(channel)
                            }
                            LocalForumStore.joinedChannels[channel.id] = true
                            val members = LocalForumStore.conversationMembers[channel.id].orEmpty()
                            if (currentUsername !in members) {
                                LocalForumStore.conversationMembers[channel.id] = members + currentUsername
                            }
                            back()
                            onOpenThread(channel.id)
                        },
                    )
                }
            }
            return@SubNavigation
        }

        val mainListContent: @Composable () -> Unit = {
            val title = context.getString(if (isChat) R.string.msg_channels_title else R.string.msg_dm)
            ScreenList(
                pageTitle = title,
                listState = listState,
                onBack = onBack,
                onOpenPanel = { operationsMenuOpen = true },
                panelLabel = stringResource(if (isChat) R.string.msg_channel_actions else R.string.msg_dm_actions),
                hasOperationsPanel = true,
            ) { spec ->
                if (filtered.isEmpty()) {
                    val empty = when (trimmedQuery.isEmpty()) {
                        true -> context.getString(R.string.profile_empty_item, title)
                        false -> context.getString(if (isChat) R.string.msg_no_matching_channels else R.string.msg_no_matching_conversation)
                    }
                    item { EmptyState(spec, Icons.AutoMirrored.Rounded.Chat, empty) }
                }
                items(filtered, key = { "conversation-${it.id}" }) { conversation ->
                    ConversationBar(
                        conversation = conversation,
                        spec = spec,
                        onClick = { onOpenThread(conversation.id) },
                    )
                }
            }
        }
        val availableCount = LocalForumStore.availableChannels.count { channel ->
            LocalForumStore.joinedChannels[channel.id] != true && conversations.none { it.id == channel.id }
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
                        availableCount = availableCount,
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
                    )
                }
            },
        ) {
            mainListContent()
        }
    }
}

@Composable
private fun ChannelOperationsPanel(
    availableCount: Int,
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
        IconAction(Icons.Rounded.PersonAdd, browseLabel, onBrowse),
    )
    val descriptions = mapOf(
        searchLabel to if (trimmedQuery.isNotBlank()) context.getString(R.string.msg_current_search, trimmedQuery) else context.getString(R.string.msg_search_channel_desc),
        browseLabel to context.getString(R.string.msg_browse_channels_desc, availableCount),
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
) {
    val context = rememberAppContext()
    val searchLabel = context.getString(R.string.msg_search_contacts)
    val createLabel = context.getString(R.string.msg_new_dm_group)
    val boxLabel = context.getString(R.string.msg_switch_box)
    val actions = listOf(
        IconAction(Icons.Rounded.Search, searchLabel, onSearch),
        IconAction(Icons.Rounded.PersonAdd, createLabel, onCreate),
        IconAction(Icons.Rounded.FilterAlt, boxLabel, onCycleBox),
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
private fun ConversationAvatar(conversation: Conversation) {
    val peer = conversation.peerUsername
    if (peer != null) return UserAvatar(peer)
    WearAvatar(
        name = conversation.avatar,
        size = 36.dp,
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
        label = conversation.title,
        emphasis = ChipEmphasis.MEDIUM,
        marqueeHeadline = true,
        secondaryLabelStyle = MaterialTheme.typography.labelSmall,
        modifier = Modifier
            .fillMaxWidth()
            .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding)
            .combinedClickable(
                role = Role.Button,
                onClickLabel = context.getString(R.string.msg_open_conversation),
                onClick = onClick,
            ),
        leadingContent = if (AppPreferences.showAvatars) ({ ConversationAvatar(conversation) }) else null,
        secondaryLabelContent = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AutoMarqueeText(
                    text = preview,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (conversation.peerTyping) scheme.primary else scheme.onSurfaceVariant,
                )
                if (conversation.isGroup) {
                    Badge(
                        text = context.getString(R.string.msg_group_chat),
                        containerColor = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurfaceVariant,
                    )
                }
                if (unread) {
                    CountBadge(
                        count = conversation.unread,
                        containerColor = scheme.error,
                        contentColor = scheme.onError,
                    )
                }
            }
        },
    )
}

private enum class ChatScrollRequest(val animate: Boolean) {
    Initial(false), Latest(true), EnterSelection(true), ExitSelection(false)
}

private fun ChatMessage.matchesSearch(query: String) =
    text.contains(query, true) || quotedContent.contains(query, true) || senderUsername?.contains(query, true) == true

// In reverse layout, offsets start at the bottom above the action bar.
private fun TransformingLazyColumnState.chatBottomGap(): Int? {
    val layout = layoutInfo
    val first = layout.visibleItems.firstOrNull { it.index == 0 } ?: return null
    return (layout.beforeContentPadding - first.offset).coerceAtLeast(0)
}

private suspend fun TransformingLazyColumnState.scrollToChatBottom(animate: Boolean) {
    if (chatBottomGap() == null) {
        if (animate) animateScrollToItem(0) else scrollToItem(0)
        // Wait for the centered item to be measured before aligning its bottom edge.
        withFrameNanos { }
    }
    val gap = chatBottomGap() ?: return
    if (gap > 0) {
        if (animate) animateScrollBy(-gap.toFloat()) else scrollBy(-gap.toFloat())
    }
    withFrameNanos { }
    // Clamp the last few pixels left by rounding.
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
        else -> DateUtils.formatDateTime(context, timestampMillis, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NO_YEAR)
    }
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        AutoMarqueeText(
            text = label,
            modifier = Modifier.background(scheme.surfaceContainerLow, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
            color = scheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun ChatTitle(title: String, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val presses = remember { MutableInteractionSource() }
    val pressed by presses.collectIsPressedAsState()
    val reduced = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) 0.93f else 1f,
        animationSpec = if (reduced) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "chat-title",
    )
    val round = LocalConfiguration.current.isScreenRound
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier.fillMaxWidth().background(
            Brush.verticalGradient(
                0f to scheme.background,
                0.65f to scheme.background.copy(alpha = 0.95f),
                1f to scheme.background.copy(alpha = 0f),
            ),
        ),
        contentAlignment = Alignment.TopCenter,
    ) {
        AutoMarqueeText(
            text = title,
            modifier = Modifier
                .widthIn(max = currentViewportSize().width * if (round) 0.76f else 1f)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clickable(presses, indication = null, role = Role.Button, onClick = onOpen)
                .padding(horizontal = 24.dp, vertical = 17.dp),
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onBackground,
        )
    }
}

@Composable
fun ChatScreen(
    threadId: Long,
    conversations: MutableList<Conversation> = LocalForumStore.conversations,
    onBack: (() -> Unit)? = null,
    onOpenUser: (String) -> Unit = {},
) {
    val conversation = conversations.firstOrNull { it.id == threadId }
    if (conversation == null) {
        LoadFailurePage(
            reasonRes = R.string.failure_chat_not_found,
            onBack = onBack,
        )
        return
    }
    val context = rememberAppContext()
    val messages = remember(threadId, conversation.messages) { conversation.messages.toMutableStateList() }
    var searchQuery by rememberSaveable(threadId) { mutableStateOf("") }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var editor by rememberSaveable(threadId) { mutableStateOf(ChatEditor()) }
    var showRename by rememberSaveable(threadId) { mutableStateOf(false) }
    val threadSearchHistory = remember(threadId) { mutableStateListOf<String>() }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var renameDraft by rememberSaveable(threadId) { mutableStateOf(conversation.title) }
    var nextId by remember(threadId) { mutableLongStateOf((conversation.messages.maxOfOrNull { it.id } ?: 0L) + 1L) }
    var selectionMode by rememberSaveable(threadId) { mutableStateOf(false) }
    var showBatchMenu by remember(threadId) { mutableStateOf(false) }
    val selectedIds = rememberSaveable(threadId) { mutableStateListOf<Long>() }
    var reactionTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var reactionUsersMessageId by remember { mutableStateOf<Long?>(null) }
    var reactionUsersInitialEmoji by remember { mutableStateOf<String?>(null) }
    val currentUsername = LocalForumStore.currentUsername
    var unreadDividerCount by rememberSaveable(threadId) { mutableIntStateOf(conversation.unread) }
    // Keep the unread marker at its original position for this visit.
    LaunchedEffect(threadId) {
        val index = conversations.indexOfFirst { it.id == threadId }
        if (index >= 0 && conversations[index].unread > 0) {
            conversations[index] = conversations[index].copy(unread = 0)
        }
    }
    val listState = rememberTransformingLazyColumnState()
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    // Index zero is the newest message or the selection bar.
    val atChatBottom by remember(listState) {
        derivedStateOf {
            listState.layoutInfo.totalItemsCount > 0 && !listState.canScrollBackward
        }
    }
    // Keep the bottom inset stable as the toolbar animates.
    val barGeometry = rememberFloatingBarGeometry()
    val pinnedMessage = messages.lastOrNull { it.pinned && !it.recalled }
    val actionGap = if (pinnedMessage != null) 3.dp else 6.dp
    val actionInset = with(LocalDensity.current) {
        if (selectionMode) barGeometry.bottomPx.toDp() else barGeometry.occupiedPx.toDp() + actionGap
    }
    var scrollingToLatest by remember(threadId) { mutableStateOf(false) }
    val showChatActions = !selectionMode && (atChatBottom || scrollingToLatest)
    var scrollRequest by rememberSaveable(threadId) { mutableStateOf<ChatScrollRequest?>(ChatScrollRequest.Initial) }
    val settlePx = with(LocalDensity.current) { 4.dp.roundToPx() }
    // Ignore the previous scroll direction until a new gesture begins.
    LaunchedEffect(listState, selectionMode, settlePx) {
        if (selectionMode) return@LaunchedEffect
        snapshotFlow { if (listState.isScrollInProgress) listState.lastScrolledBackward else null }
            .collect { backward ->
                if (backward != null) {
                    scrollingToLatest = backward
                } else if (scrollingToLatest && scrollRequest == null && listState.canScrollBackward &&
                    (listState.chatBottomGap() ?: Int.MAX_VALUE) <= settlePx
                ) {
                    // Snap only when returning to the latest message.
                    launch { listState.scrollToChatBottom(animate = false) }
                }
            }
    }
    val selectionBarVisible by remember(listState) {
        derivedStateOf { listState.layoutInfo.visibleItems.any { it.key == "chat-selection-bar" } }
    }
    val query = searchQuery.trim()
    val visibleMessages = messages
        .filter { it.matchesSearch(query) }
        .asReversed()
    val configuration = LocalConfiguration.current
    var newestId by remember(threadId) { mutableStateOf(messages.lastOrNull()?.id) }
    LaunchedEffect(messages.lastOrNull()?.id) {
        val newest = messages.lastOrNull()
        val previous = newestId
        newestId = newest?.id
        if (newest == null || newest.id == previous) return@LaunchedEffect
        nextId = maxOf(nextId, newest.id + 1)
        if (selectionMode || query.isNotEmpty() || scrollRequest != null) return@LaunchedEffect
        if (previous != null && messages.none { it.id == previous }) return@LaunchedEffect
        if (listState.anchorItemIndex <= 1) scrollRequest = ChatScrollRequest.Latest
    }

    fun persistMessages(updated: List<ChatMessage>) {
        val index = conversations.indexOfFirst { it.id == threadId }
        if (index >= 0) {
            val latest = updated.lastOrNull()
            val preview = latest?.let { message ->
                val content = when {
                    message.recalled -> if (message.fromMe) context.getString(R.string.msg_persist_recalled_me) else context.getString(R.string.msg_persist_recalled_other)
                    message.text.isNotBlank() -> message.text
                    else -> message.attachmentLabel ?: message.quotedContent
                }
                message.senderUsername?.let { context.getString(R.string.profile_field_value, it, content) } ?: content
            }
            conversations[index] = conversations[index].copy(
                messages = updated,
                lastMessage = preview.orEmpty(),
                time = latest?.time.orEmpty(),
            )
        }
    }
    fun toggleMessageReaction(messageId: Long, emoji: String) {
        if (currentUsername == null) return
        val index = messages.indexOfFirst { it.id == messageId }
        if (index >= 0) {
            val previous = messages[index].reactions
            if (previous.none { it.emoji == emoji && it.containsUser(currentUsername) }) {
                LocalForumStore.recentChatReactions = (listOf(emoji) + LocalForumStore.recentChatReactions).distinct().take(12)
            }
            messages[index] = messages[index].copy(
                reactions = toggleReactionInGroups(previous, emoji, currentUsername),
            )
            persistMessages(messages.toList())
        }
    }
    fun toggleSelection(id: Long) {
        if (selectedIds.contains(id)) selectedIds.remove(id) else selectedIds.add(id)
    }
    fun startSelection(id: Long? = null) {
        selectedIds.clear()
        if (id != null) selectedIds.add(id)
        // Preserve the current anchor when selecting older messages.
        scrollRequest = if (atChatBottom) ChatScrollRequest.EnterSelection else null
        scrollingToLatest = false
        selectionMode = true
    }
    fun finishSelection(message: String? = null) {
        // Check the position before removing the selection bar.
        val keepBottom = atChatBottom || scrollRequest == ChatScrollRequest.EnterSelection
        scrollRequest = if (keepBottom) ChatScrollRequest.ExitSelection else null
        selectionMode = false
        selectedIds.clear()
        if (message != null) feedback = message
    }

    // Keep the typing and pinned-message hints together above the newest bubble.
    fun TransformingLazyColumnScope.chatNotices() {
        val typing = conversation.peerTyping && searchQuery.isBlank()
        val pinned = pinnedMessage
        if (pinned == null && !typing) return
        item(key = "chat-notices") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                if (pinned != null) {
                    val author = if (pinned.fromMe) context.getString(R.string.msg_me) else pinned.senderUsername ?: conversation.title
                    val title = context.getString(R.string.msg_pinned_title, author)
                    val preview = pinned.text.ifBlank { pinned.attachmentLabel.orEmpty() }
                    InfoCard(
                        transformationSpec = rememberChatSpec(),
                        transformed = false,
                        modifier = Modifier.fillMaxWidth(if (configuration.isScreenRound) 0.63f else 0.94f),
                        shape = ButtonDefaults.shape,
                        containerColor = scheme.tertiaryContainer,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = scheme.onTertiaryContainer,
                                modifier = Modifier.size(12.dp),
                            )
                            Column(Modifier.weight(1f)) {
                                AutoMarqueeText(
                                    text = if (typing) "$title · $preview" else title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onTertiaryContainer,
                                )
                                if (!typing) {
                                    AutoMarqueeText(
                                        text = preview,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onTertiaryContainer,
                                    )
                                }
                            }
                            CompactChipButton(
                                label = context.getString(R.string.msg_unpin),
                                onClick = {
                                    val index = messages.indexOfFirst { it.id == pinned.id }
                                    if (index >= 0) {
                                        messages[index] = messages[index].copy(pinned = false)
                                        persistMessages(messages.toList())
                                    }
                                },
                                enabled = !selectionMode,
                                height = 32.dp,
                                horizontalPadding = 6.dp,
                                modifier = Modifier.widthIn(min = 48.dp),
                            )
                        }
                    }
                }
                if (typing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(if (configuration.isScreenRound) 0.72f else 0.90f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp)
                        AutoMarqueeText(
                            text = context.getString(R.string.msg_typing_with_title, conversation.title),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.primary,
                        )
                    }
                }
            }
        }
    }

    val members = LocalForumStore.conversationMembers[threadId].orEmpty()
    val muted = LocalForumStore.mutedConversations[threadId] == true
    val level = LocalForumStore.conversationNotifyLevel[threadId] ?: ChatNotifyLevel.All
    val levelLabel = chatNotifyLevelLabel(context, level)
    val archived = LocalForumStore.archivedConversations[threadId] == true
    val detailTitle = context.getString(if (conversation.isGroup) R.string.msg_channel_details else R.string.msg_conversation_details)

    SubNavigation { page, open, back ->
        if (page == "search") {
            SearchPage(
                title = context.getString(if (conversation.isGroup) R.string.msg_search_channel_messages else R.string.msg_search_chat_history),
                history = threadSearchHistory,
                initialQuery = searchQuery,
                onBack = back,
                onSearch = { value ->
                    searchQuery = value
                    threadSearchHistory.remove(value)
                    if (value.isNotBlank()) threadSearchHistory.add(0, value)
                    back()
                },
                onRemoveHistory = { threadSearchHistory.remove(it) },
            )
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
                confirmLabel = context.getString(if (editing) R.string.msg_save else R.string.msg_send),
                quotedMessageId = session.quotedMessageId,
                allowAttachment = !editing,
                onBack = back,
            ) { content, attachment, quoteId ->
                val editId = session.messageId
                if (editId != null) {
                    val index = messages.indexOfFirst { it.id == editId }
                    if (index >= 0) {
                        messages[index] = messages[index].copy(text = content, edited = true)
                        persistMessages(messages.toList())
                    }
                    feedback = context.getString(R.string.msg_edited_local)
                } else {
                    val now = System.currentTimeMillis()
                    val quoted = quoteId?.let { id -> messages.firstOrNull { it.id == id } }
                    messages.add(
                        ChatMessage(
                            id = nextId++,
                            fromMe = true,
                            text = content,
                            time = DateFormat.format("HH:mm", now).toString(),
                            timestampMillis = now,
                            quotedContent = quoted?.let { it.text.ifBlank { it.attachmentLabel.orEmpty() } }.orEmpty(),
                            quotedSender = when {
                                quoted == null -> ""
                                quoted.fromMe -> context.getString(R.string.msg_me)
                                else -> quoted.senderUsername ?: conversation.title
                            },
                            attachmentKind = attachment?.let { "file" },
                            attachmentLabel = attachment,
                        ),
                    )
                    unreadDividerCount = 0
                    persistMessages(messages.toList())
                    if (attachment != null) feedback = context.getString(R.string.msg_attachment_sent)
                    scrollRequest = ChatScrollRequest.Latest
                }
                back()
            }
            return@SubNavigation
        }
        if (page == "addMember") {
            val candidates = LocalForumStore.users.filter { !it.isCurrentUser && it.username !in members }
            ChoicePage(
                title = context.getString(R.string.msg_add_channel_member),
                iconContent = if (AppPreferences.showAvatars) ({ UserAvatar(it) }) else null,
                choices = candidates.map { it.username to context.getString(R.string.msg_add_member_choice, it.displayName, it.title) },
                selected = "",
                onBack = back,
                onChoose = { username ->
                    LocalForumStore.conversationMembers[threadId] = members + username
                    back()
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
                    LocalForumStore.conversationNotifyLevel[threadId] = selected
                    back()
                },
            )
        } else if (page == "members") {
            var removeMember by remember(threadId) { mutableStateOf<String?>(null) }
            OperationList(
                menuKey = "members-$threadId",
                pageTitle = context.getString(R.string.msg_members_title, members.size),
                onBack = back,
                actions = listOf(
                    IconAction(
                        Icons.Rounded.PersonAdd, context.getString(R.string.msg_add_channel_member),
                        onClick = { open("addMember") },
                        enabled = LocalForumStore.users.any { !it.isCurrentUser && it.username !in members },
                    ),
                ),
            ) { spec ->
                if (members.isEmpty()) {
                    item {
                        EmptyState(spec, Icons.Rounded.Groups, stringResource(R.string.profile_empty_item, stringResource(R.string.msg_channel_members)))
                    }
                }
                items(members, key = { "member-$it" }) { username ->
                    val displayName = LocalForumStore.users.firstOrNull { it.username == username }?.displayName ?: username
                    val mine = username.equals(currentUsername, ignoreCase = true)
                    ActionButton(
                        transformationSpec = spec,
                        iconContent = if (AppPreferences.showAvatars) ({ UserAvatar(username) }) else null,
                        label = if (displayName == username) username else "$displayName · @$username",
                        secondaryText = if (mine) context.getString(R.string.msg_current_account) else null,
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        onClick = { onOpenUser(username) },
                        onLongClickLabel = if (mine) null else context.getString(R.string.member_remove),
                        onLongClick = if (mine) null else ({ removeMember = username }),
                    )
                }
            }
            removeMember?.let { username ->
                ConfirmDialog(
                    visible = true,
                    title = context.getString(R.string.member_remove),
                    message = context.getString(R.string.member_remove_confirm, username),
                    destructive = true,
                    onDismiss = { removeMember = null },
                    onConfirm = {
                        if (!username.equals(currentUsername, true) && username in members) {
                            LocalForumStore.conversationMembers[threadId] = members - username
                            feedback = context.getString(R.string.msg_member_removed, username)
                        }
                        removeMember = null
                    },
                )
            }
        } else if (page == "details") {
            ScreenList(
                pageTitle = detailTitle,
                onBack = back,
            ) { spec ->
                item {
                    InfoCard(
                        transformationSpec = spec,
                        modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (AppPreferences.showAvatars) ConversationAvatar(conversation)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                AutoMarqueeText(
                                    text = conversation.title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (conversation.isGroup) {
                                    Badge(text = context.getString(R.string.msg_group_chat))
                                }
                            }
                        }
                        Text(
                            text = if (conversation.isGroup) context.getString(R.string.msg_channel_members_count, members.size) else context.getString(R.string.msg_dm_conversation),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = context.getString(R.string.msg_dnd_state, context.getString(if (muted) R.string.tools_switch_on else R.string.tools_switch_off), levelLabel),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            // Wait for the new layout before aligning the bottom edge.
            PageBackHandler(enabled = selectionMode) { finishSelection() }
            LaunchedEffect(scrollRequest, selectionMode) {
                val request = scrollRequest ?: return@LaunchedEffect
                try {
                    withFrameNanos { }
                    listState.scrollToChatBottom(animate = request.animate && !reduceMotion)
                } finally {
                    // A cancelled animation must not clear a newer request.
                    if (scrollRequest == request) scrollRequest = null
                }
            }
            val chatSpec = rememberChatSpec()
            val swipeBack = !AppPreferences.disableSwipeBack
            val active = LocalScreenIsActive.current
            val openDetails = { open("details") }
            Box(
                Modifier.fillMaxSize().pointerInput(active, selectionMode, swipeBack) {
                    if (!active || selectionMode) return@pointerInput
                    var distance = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { distance = 0f },
                        onHorizontalDrag = { _, dx -> distance += dx },
                        onDragEnd = {
                            when {
                                distance < -45f -> openDetails()
                                distance > 35f && swipeBack -> onBack?.invoke()
                            }
                        },
                    )
                },
            ) {
                ScreenScaffold(
                    scrollState = listState,
                    modifier = Modifier.fillMaxSize(),
                    timeText = {},
                    scrollIndicator = { if (!LocalScrollCaptureInProgress.current) ScrollIndicator(listState) },
                ) { scaffoldPadding ->
                    TransformingLazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        reverseLayout = true,
                        contentPadding = PaddingValues(
                            top = maxOf(scaffoldPadding.calculateTopPadding(), 44.dp),
                            bottom = maxOf(scaffoldPadding.calculateBottomPadding(), actionInset),
                        ),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        if (selectionMode) {
                            item(key = "chat-selection-bar") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    SelectionCountHeader(text = context.getString(R.string.msg_selected_count, selectedIds.size, visibleMessages.size))
                                    SelectionToggleRow(
                                        allSelected = visibleMessages.isNotEmpty() && selectedIds.size == visibleMessages.size,
                                        enabled = visibleMessages.isNotEmpty(),
                                        onToggleAll = {
                                            if (selectedIds.size == visibleMessages.size) {
                                                selectedIds.clear()
                                            } else {
                                                selectedIds.clear()
                                                selectedIds.addAll(visibleMessages.map { it.id })
                                            }
                                        },
                                        onCancel = { finishSelection() },
                                    )
                                    if (selectedIds.isNotEmpty()) {
                                        SelectionActionButton(
                                            label = context.getString(R.string.msg_batch_action, selectedIds.size),
                                            onClick = { showBatchMenu = true },
                                        )
                                    }
                                }
                            }
                            item(key = "chat-selection-top-spacer") { Spacer(Modifier.height(12.dp)) }
                        }
                        if (visibleMessages.isEmpty()) {
                            item(key = "empty-chat") {
                                EmptyState(
                                    chatSpec, Icons.AutoMirrored.Rounded.Chat,
                                    context.getString(if (searchQuery.isBlank()) R.string.msg_empty_chat else R.string.msg_no_matching_messages),
                                )
                            }
                            chatNotices()
                        }
                        visibleMessages.forEachIndexed { index, message ->
                            item(key = "message-${message.id}") {
                                val newer = visibleMessages.getOrNull(index - 1)
                                val continues = newer != null && !newer.fromMe && newer.senderUsername == message.senderUsername &&
                                    newer.timestampMillis != null && message.timestampMillis != null &&
                                    newer.timestampMillis - message.timestampMillis in 0 until 2 * DateUtils.MINUTE_IN_MILLIS
                                ScaledItem(transformationSpec = chatSpec) {
                                    ChatBubble(
                                        message = message,
                                        sender = if (message.fromMe) currentUsername
                                            else message.senderUsername ?: conversation.peerUsername,
                                        isGroupChat = conversation.isGroup,
                                        showAvatar = !continues,
                                        selectionMode = selectionMode,
                                        selected = message.id in selectedIds,
                                        onClick = {
                                            if (selectionMode) toggleSelection(message.id) else selectedMessage = message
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
                            val older = visibleMessages.getOrNull(index + 1)?.timestampMillis
                            if (stamp != null && (older == null || stamp - older > 10 * DateUtils.MINUTE_IN_MILLIS)) {
                                item(key = "chat-date-${message.id}") { ChatDate(stamp) }
                            }
                            if (index == 0) chatNotices()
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
                        if (visibleMessages.size >= 15 && query.isBlank()) {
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
                if (!selectionMode) {
                    ChatTitle(conversation.title, openDetails, Modifier.align(Alignment.TopCenter))
                }
                // Selection controls
                ComposeFloatingActionBar(
                    visible = showChatActions,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    geometry = barGeometry,
                    hiddenContentVisible = selectionMode && !selectionBarVisible,
                    hiddenContent = { settled ->
                        CompactChipButton(
                            label = context.getString(R.string.msg_cancel_selection, selectedIds.size, visibleMessages.size),
                            onClick = { if (settled && selectionMode) finishSelection() },
                            horizontalPadding = 12.dp,
                            reserveTouchTarget = true,
                        )
                    },
                    actions = listOf(
                        if (atChatBottom) {
                            ComposeCircleAction(
                                icon = Icons.Rounded.Check,
                                label = context.getString(R.string.msg_multi_select),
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
                        ),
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

        if (showMoreMenu) {
            ActionMenu(
                visible = true,
                title = context.getString(if (conversation.isGroup) R.string.msg_channel_actions else R.string.msg_conversation_actions),
                showSecondaryText = true,
                onDismiss = { showMoreMenu = false },
                actions = buildList {
                    add(
                        DialogAction(
                            icon = Icons.Rounded.Info,
                            label = detailTitle,
                            secondaryText = context.getString(R.string.msg_view_overview, context.getString(if (conversation.isGroup) R.string.msg_channel_word else R.string.msg_conversation_word)),
                        ) { open("details") },
                    )
                    add(
                        DialogAction(
                            icon = Icons.Rounded.Edit,
                            label = context.getString(R.string.msg_rename_prefix, context.getString(if (conversation.isGroup) R.string.msg_channel_word else R.string.msg_conversation_word)),
                            secondaryText = conversation.title,
                        ) {
                            renameDraft = conversation.title
                            showRename = true
                        },
                    )
                    if (conversation.isGroup) {
                        add(
                            DialogAction(
                                icon = Icons.Rounded.Groups,
                                label = context.getString(R.string.msg_channel_members),
                                secondaryText = context.getString(R.string.msg_member_summary, members.size),
                            ) { open("members") },
                        )
                    }
                    add(
                        DialogAction(
                            icon = Icons.Rounded.Notifications,
                            label = context.getString(R.string.msg_dnd_toggle, context.getString(if (muted) R.string.tools_switch_on else R.string.tools_switch_off)),
                            secondaryText = context.getString(R.string.msg_dnd_desc),
                        ) { LocalForumStore.mutedConversations[threadId] = !muted },
                    )
                    add(
                        DialogAction(
                            icon = Icons.Rounded.Notifications,
                            label = context.getString(R.string.msg_notify_level_value, levelLabel),
                            secondaryText = context.getString(R.string.msg_notify_level_desc),
                        ) { open("notify") },
                    )
                    add(
                        DialogAction(
                            icon = Icons.Rounded.Search,
                            label = context.getString(if (conversation.isGroup) R.string.msg_search_in_channel else R.string.msg_search_in_conversation),
                            secondaryText = context.getString(R.string.msg_search_in_desc, context.getString(if (conversation.isGroup) R.string.msg_channel_in_word else R.string.msg_conversation_in_word)),
                        ) {
                            open("search")
                        },
                    )
                    add(
                        DialogAction(
                            icon = Icons.Rounded.Gavel,
                            label = context.getString(R.string.msg_report_chat),
                            secondaryText = context.getString(R.string.msg_report_current, context.getString(if (conversation.isGroup) R.string.msg_channel_word else R.string.msg_conversation_word)),
                        ) { feedback = context.getString(R.string.msg_report_submitted) },
                    )
                    if (conversation.isGroup) {
                        add(
                            DialogAction(
                                icon = Icons.Rounded.Delete,
                                label = context.getString(R.string.msg_leave_channel),
                                secondaryText = context.getString(R.string.msg_leave_desc),
                                destructive = true,
                            ) { showLeaveConfirm = true },
                        )
                    } else {
                        add(
                            DialogAction(
                                icon = Icons.Rounded.Check,
                                label = context.getString(if (archived) R.string.msg_move_to_inbox else R.string.msg_archive_dm),
                                secondaryText = context.getString(R.string.msg_archive_desc),
                            ) { LocalForumStore.archivedConversations[threadId] = !archived },
                        )
                    }
                },
            )
        }

        if (showRename) {
            ChatRenameDialog(
                isGroup = conversation.isGroup,
                initialText = renameDraft.ifBlank { conversation.title },
                onDismiss = { showRename = false },
                onConfirm = { newTitle ->
                    val index = conversations.indexOfFirst { it.id == threadId }
                    if (index >= 0) {
                        conversations[index] = conversations[index].copy(title = newTitle)
                    }
                    renameDraft = newTitle
                    showRename = false
                    feedback = context.getString(R.string.msg_renamed_local)
                },
            )
        }

        if (showLeaveConfirm) {
            NoticeDialog(
                visible = true,
                onDismissRequest = { showLeaveConfirm = false },
                icon = { DialogIcon(Icons.Rounded.Delete) },
                title = { Text(context.getString(R.string.msg_leave_channel)) },
                text = { Text(context.getString(R.string.msg_leave_confirm_desc)) },
                confirmLabel = context.getString(R.string.msg_exit),
                onConfirm = {
                    showLeaveConfirm = false
                    conversations.removeAll { it.id == threadId }
                    LocalForumStore.joinedChannels.remove(threadId)
                    if (onBack != null) onBack() else feedback = context.getString(R.string.msg_left_channel)
                },
            )
        }

        if (showBatchMenu) {
            val selectedCount = selectedIds.size
            ActionMenu(
                visible = true,
                title = context.getString(R.string.msg_batch_operations),
                showSecondaryText = true,
                onDismiss = { showBatchMenu = false },
                actions = listOf(
                    DialogAction(
                        icon = Icons.Rounded.ContentCopy,
                        label = context.getString(R.string.msg_copy_messages),
                        secondaryText = context.getString(R.string.msg_copy_selected_desc, selectedCount),
                    ) {
                        showBatchMenu = false
                        finishSelection(context.getString(R.string.msg_copied_messages, selectedCount))
                    },
                    DialogAction(
                        icon = Icons.Rounded.PushPin,
                        label = context.getString(R.string.msg_pin_messages),
                        secondaryText = context.getString(R.string.msg_pin_selected_desc, selectedCount),
                    ) {
                        messages.replaceAll { message -> if (message.id in selectedIds) message.copy(pinned = true) else message }
                        persistMessages(messages.toList())
                        showBatchMenu = false
                        finishSelection(context.getString(R.string.msg_pinned_messages, selectedCount))
                    },
                    DialogAction(
                        icon = Icons.Rounded.Delete,
                        label = context.getString(R.string.msg_delete_messages),
                        secondaryText = context.getString(R.string.msg_delete_selected_desc, selectedCount),
                        destructive = true,
                    ) {
                        val count = selectedIds.size
                        messages.removeAll { it.id in selectedIds }
                        persistMessages(messages.toList())
                        showBatchMenu = false
                        finishSelection(context.getString(R.string.msg_deleted_messages, count))
                    },
                ),
            )
        }

        selectedMessage?.let { message ->
            ActionMenu(
                visible = true,
                title = context.getString(if (message.failed) R.string.msg_failed_message_actions else R.string.msg_message_actions),
                onDismiss = { selectedMessage = null },
                quickActions = if (message.failed || message.recalled) null else ({ afterClose ->
                    ChatQuickReactions(
                        recent = LocalForumStore.recentChatReactions,
                        groups = message.reactions,
                        onSelect = { emoji -> afterClose { toggleMessageReaction(message.id, emoji) } },
                        onMore = { afterClose { reactionTarget = message } },
                    )
                }),
                actions = buildList {
                    if (message.failed) {
                        add(DialogAction(Icons.Rounded.Refresh, context.getString(R.string.msg_resend), context.getString(R.string.msg_resend_desc)) {
                            val index = messages.indexOfFirst { it.id == message.id }
                            if (index >= 0) {
                                val now = System.currentTimeMillis()
                                messages[index] = messages[index].copy(
                                    failed = false,
                                    timestampMillis = now,
                                    time = DateFormat.format("HH:mm", now).toString(),
                                )
                                persistMessages(messages.toList())
                                unreadDividerCount = 0
                            }
                            feedback = context.getString(R.string.msg_resent)
                        })
                        add(DialogAction(Icons.Rounded.Delete, context.getString(R.string.msg_discard_failed), context.getString(R.string.msg_discard_failed_desc), destructive = true) {
                            messages.removeAll { it.id == message.id }
                            persistMessages(messages.toList())
                            feedback = context.getString(R.string.msg_discard_done)
                        })
                        add(DialogAction(Icons.Rounded.ContentCopy, context.getString(R.string.msg_copy)) {
                            feedback = context.getString(R.string.msg_copied_local)
                        })
                    } else if (message.recalled) {
                        add(DialogAction(Icons.Rounded.Delete, context.getString(R.string.msg_delete_recall), context.getString(R.string.msg_delete_recall_desc), destructive = true) {
                            messages.removeAll { it.id == message.id }
                            persistMessages(messages.toList())
                        })
                    } else {
                        add(DialogAction(Icons.Rounded.ContentCopy, context.getString(R.string.msg_copy)) {
                            feedback = context.getString(R.string.msg_copied_local)
                        })
                        add(DialogAction(Icons.Rounded.FormatQuote, context.getString(R.string.msg_quote)) {
                            val excerpt = message.text.ifBlank { message.attachmentLabel.orEmpty() }
                            startEditor(ChatEditor(initialText = "> ${excerpt}\n", quotedMessageId = message.id))
                        })
                        add(DialogAction(Icons.Rounded.Edit, context.getString(R.string.msg_edit_message), context.getString(R.string.msg_edit_desc)) {
                            startEditor(ChatEditor(initialText = message.text, messageId = message.id))
                        })
                        add(DialogAction(Icons.Rounded.Refresh, context.getString(R.string.msg_recall), context.getString(R.string.msg_recall_desc)) {
                            val index = messages.indexOfFirst { it.id == message.id }
                            if (index >= 0) {
                                messages[index] = messages[index].copy(recalled = true, pinned = false, reactions = emptyList())
                                persistMessages(messages.toList())
                            }
                            feedback = context.getString(R.string.msg_recalled_local)
                        })
                        add(DialogAction(
                            Icons.Rounded.PushPin,
                            if (message.pinned) context.getString(R.string.msg_unpin) else context.getString(R.string.msg_pin),
                            context.getString(R.string.msg_pin_desc),
                        ) {
                            val index = messages.indexOfFirst { it.id == message.id }
                            if (index >= 0) {
                                messages[index] = messages[index].copy(pinned = !message.pinned)
                                persistMessages(messages.toList())
                            }
                        })
                        val messageReactionTotal = reactionUserCount(message.reactions)
                        if (messageReactionTotal > 0) {
                            add(DialogAction(
                                Icons.Rounded.EmojiEmotions,
                                context.getString(R.string.msg_view_reactions, messageReactionTotal),
                                context.getString(R.string.msg_view_reactions_desc),
                            ) {
                                reactionUsersInitialEmoji = null
                                reactionUsersMessageId = message.id
                            })
                        }
                        add(DialogAction(Icons.Rounded.Gavel, context.getString(R.string.msg_report)) {
                            feedback = context.getString(R.string.msg_report_submitted)
                        })
                        add(DialogAction(Icons.Rounded.Delete, context.getString(R.string.msg_delete), destructive = true) {
                            messages.removeAll { it.id == message.id }
                            persistMessages(messages.toList())
                            feedback = context.getString(R.string.msg_deleted_local)
                        })
                    }
                },
            )
        }
        reactionTarget?.let { message ->
            val current = messages.firstOrNull { it.id == message.id } ?: message
            val myEmojis = current.reactions
                .filter { it.containsUser(currentUsername) }
                .map { it.emoji }
                .toSet()
            EmojiReactionPicker(
                highlightedEmojis = myEmojis,
                onEmojiSelected = { emoji ->
                    toggleMessageReaction(current.id, emoji)
                    reactionTarget = null
                },
                onDismiss = { reactionTarget = null },
            )
        }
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
        LaunchedEffect(feedback) {
            feedback?.let { message ->
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                feedback = null
            }
        }
    }
}

@Composable
private fun rememberChatSpec() = rememberListTransformationSpec()

// Keep the previous editor's target until its exit animation ends.
private class ChatEditor(
    val initialText: String = "",
    val quotedMessageId: Long? = null,
    val messageId: Long? = null,
) : java.io.Serializable {
    // Restore drafts by session without reusing an exiting editor.
    val sessionId = android.os.SystemClock.elapsedRealtimeNanos()
}

@Composable
private fun ChatInputDialog(
    initialText: String,
    titleText: String,
    confirmLabel: String,
    quotedMessageId: Long?,
    allowAttachment: Boolean,
    onBack: () -> Unit,
    onSend: (String, String?, Long?) -> Unit,
) {
    val input = rememberSaveable(initialText, saver = TextFieldState.Saver) { TextFieldState(initialText) }
    var attachment by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedAttachment = attachment
    var preview by remember { mutableStateOf(false) }
    var showFormatDialog by remember { mutableStateOf(false) }
    val context = rememberAppContext()
    val focusRequester = remember { FocusRequester() }
    // Remove only the untouched quote, not the user's edits.
    var quoteTarget by rememberSaveable(quotedMessageId) { mutableStateOf(quotedMessageId) }
    val quotedTextRemoved = quoteTarget != null && initialText !in input.text
    LaunchedEffect(quotedTextRemoved) {
        if (quotedTextRemoved) quoteTarget = null
    }
    val inputIndex = if (quoteTarget == null) 0 else 1
    val scrollState = rememberEditorListState(preview, inputIndex)
    val active = LocalScreenIsActive.current
    val pickImage = rememberSystemImagePicker { uri ->
        val title = queryDisplayName(context, uri, context.getString(R.string.msg_picked_image))
        val markdown = "![$title]($uri)"
        if (input.draftText.isNotEmpty() && !input.draftText.endsWith("\n")) input.draftText += "\n"
        input.draftText += markdown
        preview = false
    }
    val pickAttachment = rememberSystemDocumentPicker { uri ->
        attachment = queryDisplayName(context, uri)
        preview = false
    }
    var sent by remember { mutableStateOf(false) }
    val submit = {
        val value = input.draftText.trim()
        if (active && !sent && (value.isNotEmpty() || attachment != null)) {
            sent = true
            val body = if (quoteTarget == null) value else input.draftText.replaceFirst(initialText, "").trim()
            onSend(body, attachment, quoteTarget)
        }
    }
    // Wait for navigation and layout before requesting focus.
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        withFrameNanos { }
        if (!preview && selectedAttachment == null &&
            scrollState.layoutInfo.visibleItems.any { it.key == "compose-input" }
        ) {
            focusRequester.requestFocus()
        }
    }
    val reduced = LocalReduceMotion.current
    LaunchedEffect(selectedAttachment) {
        if (selectedAttachment != null && !preview) {
            withFrameNanos { }
            if (reduced) scrollState.scrollToItem(inputIndex + 1) else scrollState.animateScrollToItem(inputIndex + 1)
        }
    }

    rememberEditorBack(
        preview = preview,
        dirty = input.draftText != initialText || attachment != null || quoteTarget != quotedMessageId,
        onEdit = { preview = false },
        onExit = onBack,
    )
    ScreenList(
        modifier = Modifier.imePadding(),
        listState = scrollState,
        subPageTitle = titleText,
        onConfirm = submit,
        confirmLabel = confirmLabel,
        confirmEnabled = !sent && (input.draftText.isNotBlank() || attachment != null),
        itemSpacing = ScreenListDefaults.FormItemSpacing,
    ) { spec ->
        quoteTarget?.let { messageId ->
            item(key = "chat-quote-$messageId") {
                ScaledItem(transformationSpec = spec) {
                    EditorTargetHeader(
                        icon = Icons.Rounded.FormatQuote,
                        label = stringResource(R.string.editor_quote_target, messageId),
                        clearLabel = stringResource(R.string.editor_clear_quote),
                        onClear = {
                            quoteTarget = null
                            input.draftText = input.draftText.replaceFirst(initialText, "")
                            if (input.draftText.isBlank()) preview = false
                        },
                    )
                }
            }
        }
        composeEditorPanel(
            transformationSpec = spec,
            input = input,
            preview = preview,
            onTogglePreview = { preview = !preview },
            onSend = submit,
            title = titleText,
            placeholder = context.getString(R.string.msg_input_message),
            focusRequester = focusRequester,
            onInsertQuote = {
                input.draftText = if (input.draftText.isEmpty()) "> " else "${input.draftText}\n> "
                preview = false
            },
            onOpenImage = { pickImage() },
            onOpenAttachment = pickAttachment.takeIf { allowAttachment },
            pendingAttachment = if (selectedAttachment != null) {
                {
                    ActionButton(
                        icon = Icons.Rounded.Delete,
                        label = stringResource(R.string.msg_remove_pending_attachment),
                        secondaryText = selectedAttachment,
                        onClick = { attachment = null },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else null,
            onOpenFormat = { showFormatDialog = true },
        )
    }

    if (showFormatDialog) {
        MarkdownFormatDialog(
            visible = true,
            onDismiss = { showFormatDialog = false },
            onInsert = { snippet ->
                showFormatDialog = false
                if (input.draftText.isNotEmpty() && !input.draftText.endsWith("\n")) input.draftText += "\n"
                input.draftText += snippet
                if (!snippet.endsWith("\n")) input.draftText += "\n"
                preview = false
            },
        )
    }
}

@Composable
private fun ChatRenameDialog(
    isGroup: Boolean,
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val rename = rememberSaveable(initialText, saver = TextFieldState.Saver) { TextFieldState(initialText) }
    val focusRequester = remember { FocusRequester() }
    val context = rememberAppContext()
    val scheme = MaterialTheme.colorScheme
    var requestInitialFocus by remember { mutableStateOf(true) }

    val exit = rememberDialogExit(
        onDismissRequest = onDismiss,
        onConfirm = {
            val value = rename.text.toString().trim()
            if (value.isNotEmpty()) onConfirm(value)
        },
    )
    LongPressMenuPage(
        title = context.getString(R.string.msg_rename_prefix, context.getString(if (isGroup) R.string.msg_channel_word else R.string.msg_conversation_word)),
        onDismissRequest = exit.cancel,
        modifier = exit.modifier,
    ) { spec ->
        item(key = "chat-rename-input") {
            LaunchedEffect(focusRequester) {
                if (!requestInitialFocus) return@LaunchedEffect
                withFrameNanos { }
                if (!exit.isClosing()) {
                    requestInitialFocus = false
                    focusRequester.requestFocus()
                }
            }
            BasicTextField(
                state = rename,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = { if (rename.text.isNotBlank()) exit.confirm() },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .clip(MaterialTheme.shapes.medium)
                    .background(scheme.surfaceContainer)
                    .border(1.dp, scheme.outlineVariant, MaterialTheme.shapes.medium)
                    .padding(10.dp),
                decorator = { field ->
                    Box {
                        if (rename.text.isEmpty()) {
                            Text(
                                text = context.getString(if (isGroup) R.string.msg_input_channel_name else R.string.msg_input_conversation_name),
                                color = scheme.outline,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        field()
                    }
                },
            )
        }
        item(key = "chat-rename-save") {
            LongPressMenuButton(
                transformationSpec = spec,
                icon = Icons.Rounded.Check,
                label = context.getString(R.string.msg_save),
                enabled = rename.text.isNotBlank(),
                onClick = exit.confirm,
            )
        }
    }
}
