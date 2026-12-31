package com.hanhanawa.walnxdo.ui.screen.messages

import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import com.hanhanawa.walnxdo.data.forum.PickedAttachment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.LocalScreenIsActive
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.ActionButton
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
import com.hanhanawa.walnxdo.ui.component.rememberSystemDocumentPicker
import com.hanhanawa.walnxdo.ui.component.rememberSystemImagePicker

internal class ChatEditor(
    val initialText: String = "",
    val quotedMessageId: Long? = null,
    val messageId: Long? = null,
) : java.io.Serializable {
    // An exiting editor and its replacement can coexist.
    val sessionId = android.os.SystemClock.elapsedRealtimeNanos()
}

@Composable
internal fun ChatInputDialog(
    initialText: String,
    titleText: String,
    editing: Boolean,
    quotedMessageId: Long?,
    onBack: () -> Unit,
    onSend: (String, PickedAttachment?, Long?) -> Unit,
) {
    val input = rememberSaveable(initialText, saver = TextFieldState.Saver) { TextFieldState(initialText) }
    var attachment by remember { mutableStateOf<PickedAttachment?>(null) }
    val selectedAttachment = attachment?.name
    var preview by remember { mutableStateOf(false) }
    var showFormatDialog by remember { mutableStateOf(false) }
    val context = rememberAppContext()
    val focusRequester = remember { FocusRequester() }
    // Preserve edits to quoted text.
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
        attachment = PickedAttachment(context, uri, title)
        preview = false
    }
    val pickAttachment = rememberSystemDocumentPicker { uri ->
        attachment = PickedAttachment(context, uri, queryDisplayName(context, uri))
        preview = false
    }
    val sent = LocalForumActions.current.sending
    val submit = {
        val value = input.draftText.trim()
        if (active && !sent && (value.isNotEmpty() || attachment != null)) {
            val body = if (quoteTarget == null) value else input.draftText.replaceFirst(initialText, "").trim()
            onSend(body, attachment, quoteTarget)
        }
    }
    // Focus needs a laid-out destination.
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
        confirmLabel = stringResource(if (editing) R.string.msg_save else R.string.msg_send),
        confirmIcon = if (editing) Icons.Rounded.Save else Icons.AutoMirrored.Rounded.Send,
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
            onOpenImage = pickImage.takeUnless { editing },
            onOpenAttachment = pickAttachment.takeUnless { editing },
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

    MarkdownFormatDialog(
        visible = showFormatDialog,
        onDismiss = { showFormatDialog = false },
        onInsert = { snippet ->
            input.appendMarkdownBlock(snippet)
            preview = false
        },
    )
}
