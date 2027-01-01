package com.hanhanawa.walnxdo.ui.screen.topic

import androidx.compose.material.icons.rounded.Save
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.state.LocalDraft
import com.hanhanawa.walnxdo.ui.state.DraftTarget
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import com.hanhanawa.walnxdo.data.forum.PickedAttachment
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.plainText
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.EditorTargetHeader
import com.hanhanawa.walnxdo.ui.component.MarkdownFormatDialog
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.ScreenListDefaults
import com.hanhanawa.walnxdo.ui.component.composeEditorPanel
import com.hanhanawa.walnxdo.ui.component.appendMarkdownBlock
import com.hanhanawa.walnxdo.ui.component.draftText
import com.hanhanawa.walnxdo.ui.component.queryDisplayName
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.rememberEditorBack
import com.hanhanawa.walnxdo.ui.component.rememberEditorListState
import com.hanhanawa.walnxdo.ui.component.rememberSystemImagePicker

@Composable
fun ReplyEditorScreen(
    topicId: Long,
    replyTo: String? = null,
    initialAction: String? = null,
    targetPost: TopicPost? = null,
    initialQuote: String? = null,
    draft: LocalDraft? = null,
    topicTitle: String = "",
    onBack: () -> Unit,
    onPublished: (String, Int?, List<PickedAttachment>) -> Unit,
) {
    val initialText = remember(topicId, initialAction, targetPost?.id, initialQuote) {
        when {
            draft != null -> draft.body
            !initialQuote.isNullOrBlank() -> initialQuote.trim().prependIndent("> ") + "\n\n"
            initialAction == "quote" && targetPost != null -> "> ${targetPost.plainText()}\n\n"
            initialAction == "quote" -> "> "
            else -> ""
        }
    }
    val input = rememberSaveable(topicId, replyTo, targetPost?.id, initialText, saver = TextFieldState.Saver) { TextFieldState(initialText) }
    var targetCleared by rememberSaveable(topicId, targetPost?.id) { mutableStateOf(false) }
    val activeTarget = targetPost?.takeUnless { targetCleared }
    var summaryVisible by rememberSaveable(topicId, targetPost?.id) { mutableStateOf(targetPost != null) }
    var preview by rememberSaveable(topicId, replyTo, initialAction) { mutableStateOf(false) }
    val files = remember(topicId) { draft?.pickedFiles.orEmpty().toMutableList() }
    var showFormatDialog by rememberSaveable { mutableStateOf(false) }
    val context = rememberAppContext()
    val paste = editorPasteAction {
        input.draftText += it
        preview = false
    }
    val pickImage = rememberSystemImagePicker { uri ->
        val title = queryDisplayName(context, uri, context.getString(R.string.reply_editor_selected_image))
        files.add(PickedAttachment(context, uri, title))
        val markdown = "![$title]($uri)"
        if (input.draftText.isNotEmpty() && !input.draftText.endsWith("\n")) input.draftText += "\n"
        input.draftText += markdown
        preview = false
    }

    val scaffoldScrollState = rememberEditorListState(preview, inputIndex = if (activeTarget == null) 0 else 1)
    val actions = LocalForumActions.current
    val floor = activeTarget?.floor ?: draft?.floor?.takeUnless { targetCleared }
    val publish = {
        val content = input.draftText.trim()
        if (content.isNotEmpty()) onPublished(content, floor, files.toList())
    }.takeIf { actions.writable }
    val saveDraft = {
        val reply = draft ?: LocalDraft(
            key = "topic_$topicId",
            title = topicTitle,
            target = DraftTarget.Reply(topicId),
        )
        actions.saveDraft(reply.copy(body = input.draftText, floor = floor, pickedFiles = files.toList()), onBack)
    }
    val canSubmit = input.draftText.isNotBlank() && !actions.sending
    val exit = rememberEditorBack(preview, input.draftText != initialText || targetCleared, { preview = false }, onBack)
    ScreenList(
        modifier = Modifier.imePadding(),
        subPageTitle = stringResource(R.string.reply_editor_title),
        listState = scaffoldScrollState,
        onBack = exit,
        onConfirm = publish,
        confirmLabel = stringResource(R.string.reply_editor_send),
        confirmIcon = Icons.AutoMirrored.Rounded.Send,
        confirmEnabled = canSubmit,
        itemSpacing = ScreenListDefaults.FormItemSpacing,
    ) { spec ->
        if (activeTarget != null) {
            item(key = "reply-target-${activeTarget.id}") {
                ScaledItem(transformationSpec = spec) {
                    EditorTargetHeader(
                        icon = Icons.AutoMirrored.Rounded.Reply,
                        label = stringResource(
                            R.string.editor_reply_target, replyTo ?: activeTarget.author, activeTarget.floor,
                        ),
                        clearIcon = Icons.Rounded.LinkOff,
                        clearLabel = stringResource(R.string.editor_clear_reply),
                        onClear = {
                            targetCleared = true
                            if (draft == null && initialText.isNotEmpty()) input.draftText = input.draftText.replaceFirst(initialText, "")
                            if (input.draftText.isBlank()) preview = false
                        },
                    ) {
                        if (summaryVisible) {
                            ReplyTargetSummary(
                                summary = initialQuote ?: activeTarget.plainText(),
                                onRemoveSummary = { summaryVisible = false },
                            )
                        }
                    }
                }
            }
        }
        composeEditorPanel(
            transformationSpec = spec,
            input = input,
            preview = preview,
            onTogglePreview = { preview = !preview },
            onSend = publish,
            title = context.getString(R.string.composer_default_title),
            placeholder = context.getString(R.string.composer_placeholder),
            onInsertQuote = {
                input.draftText = if (input.draftText.isEmpty()) "> " else "${input.draftText}\n> "
                preview = false
            },
            onOpenImage = pickImage,
            onOpenFormat = { showFormatDialog = true },
            onPaste = paste,
            onInsertNewline = {
                input.draftText += "\n"
                preview = false
            },
            onClearText = {
                input.draftText = ""
                files.clear()
                preview = false
            },
        )
        if (actions.writable) item(key = "save-reply") {
            ActionButton(
                spec, Icons.Rounded.Save, stringResource(R.string.composer_save_draft),
                enabled = canSubmit,
                onClick = saveDraft,
            )
        }
    }

    MarkdownFormatDialog(
        visible = showFormatDialog,
        onDismiss = { showFormatDialog = false },
        onInsert = { snippet ->
            input.appendMarkdownBlock(snippet)
            preview = false
        },
    )
}

@Composable
private fun ReplyTargetSummary(
    summary: String,
    onRemoveSummary: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AutoMarqueeText(
            text = summary.ifBlank { stringResource(R.string.reply_editor_empty_summary) },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            maxLines = 2,
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(scheme.surfaceContainerHigh)
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.reply_editor_remove_summary)) { onRemoveSummary() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.reply_editor_remove_summary),
                modifier = Modifier.size(16.dp),
                tint = scheme.onSurface,
            )
        }
    }
}

@Composable
internal fun editorPasteAction(onPaste: (String) -> Unit): () -> Unit {
    val context = rememberAppContext()
    val clipboard = remember(context) { context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }
    return {
        val pasted = runCatching {
            clipboard.primaryClip?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)?.coerceToText(context)?.toString()
        }.getOrNull().orEmpty()
        when {
            pasted.isEmpty() -> Toast.makeText(context, context.getString(R.string.reply_editor_clipboard_empty), Toast.LENGTH_SHORT).show()
            else -> onPaste(pasted)
        }
    }
}
