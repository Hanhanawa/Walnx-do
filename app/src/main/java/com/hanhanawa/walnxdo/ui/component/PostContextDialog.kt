package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.History
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.TopicPost

@Composable
fun ParentPostPreviewDialog(
    post: TopicPost,
    parent: TopicPost?,
    onDismiss: () -> Unit,
    onOpenFloor: (TopicPost) -> Unit,
    onTraceParent: (TopicPost) -> Unit,
    parentFiltered: Boolean = false,
) {
    val exit = rememberDialogExit(onDismissRequest = onDismiss, onConfirm = onDismiss)
    val scheme = MaterialTheme.colorScheme
    LongPressMenuPage(
        icon = Icons.Rounded.History,
        title = stringResource(R.string.post_parent_context),
        onDismissRequest = exit.cancel,
        modifier = exit.modifier,
    ) { spec ->
        item(key = "parent-preview-${post.id}") {
            PostContentCard(transformationSpec = spec) {
                Column(Modifier.fillMaxWidth()) {
                    PostAuthorRow(post)
                    if (post.replyTo != null) {
                        AutoMarqueeText(
                            text = stringResource(R.string.post_reply_to, post.replyTo),
                            modifier = Modifier.padding(bottom = PostCardDefaults.spacing),
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.primary,
                        )
                    }
                    WearHtmlContent(
                        markdown = post.content.ifBlank { stringResource(R.string.post_no_excerpt) },
                        format = post.format,
                        loadPostImages = post.cooked != null,
                        compact = true,
                        insetByCard = true,
                        itemKey = "parent-preview-${post.id}",
                    )
                    PostTime(post.time)
                }
            }
        }
        item(key = "parent-open-floor-${post.id}") {
            LongPressMenuButton(
                transformationSpec = spec,
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                label = stringResource(R.string.post_view_original_floor, post.floor),
                secondaryText = "@${post.author} · ${post.time}",
                onClick = { exit.afterClose { onOpenFloor(post) } },
            )
        }
        if (parent != null) {
            item(key = "parent-trace-${parent.id}") {
                LongPressMenuButton(
                    transformationSpec = spec,
                    icon = Icons.Rounded.History,
                    label = stringResource(R.string.post_trace_parent),
                    secondaryText = stringResource(R.string.post_reply_floor, parent.author, parent.floor),
                    onClick = { onTraceParent(parent) },
                )
            }
        }
        if (parentFiltered) {
            item(key = "parent-filtered-${post.id}") {
                Text(
                    text = stringResource(R.string.post_filtered),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}
