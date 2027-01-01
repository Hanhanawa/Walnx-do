package com.hanhanawa.walnxdo.ui.screen.topic

import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.PersonAdd
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.key
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.ui.component.ActionMenu
import com.hanhanawa.walnxdo.ui.component.DialogAction
import com.hanhanawa.walnxdo.ui.component.LongPressMenuButton
import com.hanhanawa.walnxdo.ui.component.LongPressMenuPage
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.rememberDialogExit
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.data.copyText

@Composable
internal fun PostActionsDialog(
    post: TopicPost,
    onDismiss: () -> Unit,
    onMore: (Long) -> Unit,
    onDeleteRequest: (TopicPost) -> Unit,
    onFeedback: (String) -> Unit,
    onAuthorBlocked: (() -> Unit)? = null,
    topicId: Long = 0L,
    topicTitle: String = "",
) {
    val context = rememberAppContext()
    val writer = LocalForumActions.current
    val isOwn = LocalForumStore.owns(post)
    val blocked = AppPreferences.isBlockedUser(post.author)
    val isMainFloor = post.floor == 1
    val floorBookmark = if (isMainFloor) null else LocalForumStore.postBookmark(topicId, post.id)
    var menuVisible by remember(post.id) { mutableStateOf(true) }
    var showNoteEditor by remember(post.id) { mutableStateOf(false) }
    val noteInput = rememberSaveable(post.id, saver = TextFieldState.Saver) { TextFieldState() }
    if (showNoteEditor) {
        val exit = rememberDialogExit(
            onDismissRequest = { showNoteEditor = false },
            onConfirm = onDismiss,
        )
        LongPressMenuPage(
            icon = Icons.Rounded.Bookmark,
            title = context.getString(R.string.topic_floor_bookmark_title),
            message = context.getString(R.string.topic_floor_author, post.floor, post.author),
            onDismissRequest = exit.cancel,
            modifier = exit.modifier,
        ) { spec ->
            item(key = "note-input") {
                BasicTextField(
                    state = noteInput,
                    inputTransformation = InputTransformation.maxLengthTrim(80),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(8.dp),
                    decorator = { field ->
                        if (noteInput.text.isEmpty()) {
                            Text(context.getString(R.string.topic_note_placeholder), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        field()
                    },
                )
            }
            item(key = "note-save") {
                LongPressMenuButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.Bookmark,
                    label = context.getString(R.string.topic_save),
                    enabled = !writer.sending && !exit.isClosing(),
                    onClick = {
                        writer.saveFloor(topicId, post, topicTitle, noteInput.text.toString()) {
                            exit.confirm()
                            onFeedback(context.getString(R.string.topic_floor_bookmarked, post.floor))
                        }
                    },
                )
            }
        }
        return
    }
    if (!menuVisible) {
        LaunchedEffect(post.id) { onDismiss() }
        return
    }
    val actions = buildList {
        add(
            DialogAction(Icons.Rounded.ContentCopy, context.getString(R.string.topic_copy_body), context.getString(R.string.topic_copy_body_desc)) {
                onFeedback(context.copyText(post.markdown, context.getString(R.string.topic_body_copied)))
            },
        )
        if (writer.writable && !isMainFloor && floorBookmark == null) {
            add(
                DialogAction(
                    Icons.Rounded.BookmarkBorder,
                    context.getString(R.string.topic_bookmark_floor),
                    context.getString(R.string.topic_bookmark_floor_desc, post.floor),
                ) {
                    noteInput.setTextAndPlaceCursorAtEnd("")
                    showNoteEditor = true
                },
            )
        } else if (writer.writable && floorBookmark != null) {
            add(
                DialogAction(
                    Icons.Rounded.Edit,
                    context.getString(R.string.topic_edit_note),
                    if (floorBookmark.note.isBlank()) context.getString(R.string.topic_note_empty)
                    else context.getString(R.string.topic_note_current, floorBookmark.note),
                ) {
                    noteInput.setTextAndPlaceCursorAtEnd(floorBookmark.note)
                    showNoteEditor = true
                },
            )
            add(
                DialogAction(
                    Icons.Rounded.BookmarkRemove,
                    context.getString(R.string.topic_unbookmark_floor),
                    context.getString(R.string.topic_unbookmark_floor_desc, post.floor),
                    destructive = true,
                ) {
                    writer.removeFloor(topicId, post.id) {
                        onFeedback(context.getString(R.string.topic_unbookmark_floor_feedback))
                    }
                },
            )
        }
        if (writer.writable && isOwn == true && post.canDelete) {
            add(
                DialogAction(
                    Icons.Rounded.Delete,
                    context.getString(R.string.topic_delete_post),
                    context.getString(R.string.topic_delete_desc),
                    destructive = true,
                ) {
                    onDeleteRequest(post)
                },
            )
        } else if (writer.writable && isOwn == false && writer.postFlags(post).isNotEmpty()) {
            add(
                DialogAction(
                    Icons.Rounded.Gavel,
                    context.getString(if (LocalForumStore.reportedPosts.containsKey(post.id)) R.string.topic_post_reply_report else R.string.topic_post_report),
                    context.getString(R.string.topic_post_report_desc),
                ) {
                    writer.flagPost(post) {
                        LocalForumStore.reportedPosts[post.id] = context.getString(R.string.topic_reported_state)
                        onFeedback(context.getString(R.string.topic_post_reported_feedback))
                    }
                },
            )
        }
        if ((isOwn == false || !writer.writable && isOwn == null) && post.author.isNotBlank()) {
            add(
                DialogAction(
                    if (blocked) Icons.Rounded.PersonAdd else Icons.Rounded.Block,
                    context.getString(if (blocked) R.string.topic_post_unblock_user else R.string.topic_post_block_user, post.author),
                    context.getString(if (writer.writable && !blocked) R.string.forum_ignore_year else R.string.topic_post_block_desc),
                    destructive = !blocked,
                ) {
                    writer.block(post.author, !blocked) {
                        when {
                            blocked -> onFeedback(context.getString(R.string.topic_post_unblocked_feedback, post.author))
                            onAuthorBlocked != null -> onAuthorBlocked()
                            else -> onFeedback(context.getString(R.string.topic_post_blocked_feedback, post.author))
                        }
                    }
                },
            )
        }
        add(
            DialogAction(
                Icons.Rounded.MoreHoriz,
                context.getString(R.string.topic_post_more),
                context.getString(R.string.topic_post_more_desc),
            ) {
                onMore(post.id)
            },
        )
    }
    ActionMenu(
        visible = true,
        title = context.getString(R.string.topic_post_actions),
        onDismiss = { menuVisible = false },
        actions = actions,
    )
}

// Answer voting
@Composable
internal fun AnswerVoteDialog(
    post: TopicPost,
    score: Int,
    myVote: Int,
    onVote: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = rememberAppContext()
    val scheme = MaterialTheme.colorScheme
    val scoreLabel = if (score > 0) "+$score" else score.toString()
    val voteLabel = context.getString(
        when (myVote) {
            1 -> R.string.topic_answer_upvoted
            -1 -> R.string.topic_answer_downvoted
            else -> R.string.topic_answer_no_vote
        },
    )
    val exit = rememberDialogExit(onDismissRequest = onDismiss, onConfirm = onDismiss)
    LongPressMenuPage(
        icon = Icons.Rounded.ThumbUp,
        title = context.getString(R.string.topic_answer_vote),
        message = context.getString(R.string.topic_answer_author_floor, post.author, post.floor),
        onDismissRequest = exit.cancel,
        modifier = exit.modifier,
    ) { spec ->
        item(key = "answer-vote-score") {
            Text(
                text = context.getString(R.string.topic_answer_score, scoreLabel, voteLabel),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        item(key = "answer-vote-up") {
            LongPressMenuButton(
                transformationSpec = spec,
                icon = if (myVote == 1) Icons.Rounded.Check else Icons.Rounded.ThumbUp,
                label = context.getString(if (myVote == 1) R.string.topic_answer_upvoted_cancel else R.string.topic_answer_upvote),
                enabled = !exit.isClosing(),
                onClick = { exit.afterClose { onVote(1) } },
            )
        }
        item(key = "answer-vote-down") {
            LongPressMenuButton(
                transformationSpec = spec,
                icon = if (myVote == -1) Icons.Rounded.Check else Icons.Rounded.ThumbDown,
                label = context.getString(if (myVote == -1) R.string.topic_answer_downvoted_cancel else R.string.topic_answer_downvote),
                enabled = !exit.isClosing(),
                onClick = { exit.afterClose { onVote(-1) } },
            )
        }
    }
}

@Composable
internal fun QuickReplyDialog(
    sending: Boolean,
    onDismiss: () -> Unit,
    onSend: (String, () -> Unit) -> Unit,
) {
    val context = rememberAppContext()
    val replyState = rememberSaveable(saver = TextFieldState.Saver) { TextFieldState() }
    val scheme = MaterialTheme.colorScheme
    val exit = rememberDialogExit(onDismissRequest = onDismiss, onConfirm = onDismiss)
    LongPressMenuPage(
        icon = Icons.AutoMirrored.Rounded.Reply,
        title = context.getString(R.string.topic_quick_reply),
        onDismissRequest = exit.cancel,
        modifier = exit.modifier,
    ) { spec ->
        item(key = "quick-reply-input") {
            BasicTextField(
                state = replyState,
                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 4),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(scheme.surfaceContainer)
                    .padding(10.dp),
                decorator = { field ->
                    if (replyState.text.isEmpty()) {
                        Text(
                            text = context.getString(R.string.composer_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    field()
                },
            )
        }
        item(key = "quick-reply-send") {
            LongPressMenuButton(
                transformationSpec = spec,
                icon = Icons.AutoMirrored.Rounded.Send,
                label = context.getString(R.string.reply_editor_send),
                enabled = replyState.text.isNotBlank() && !sending && !exit.isClosing(),
                onClick = { onSend(replyState.text.toString().trim(), exit.confirm) },
            )
        }
    }
}
