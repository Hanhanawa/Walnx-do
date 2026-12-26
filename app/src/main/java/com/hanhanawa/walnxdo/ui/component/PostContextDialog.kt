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
import com.hanhanawa.walnxdo.model.plainText

// Match by author only when the reply has no parent ID.
fun resolveParentPost(post: TopicPost, allPosts: List<TopicPost>): TopicPost? {
    post.parentId?.let { parentId ->
        return allPosts.firstOrNull { it.id == parentId }
    }
    val replyTo = post.replyTo ?: return null
    val candidates = allPosts.filter { it.id != post.id && it.author.equals(replyTo, ignoreCase = true) }
    return candidates.lastOrNull { it.floor < post.floor }
}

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
                    Text(
                        text = post.plainText().ifBlank { stringResource(R.string.post_no_excerpt) },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurface,
                    )
                }
            }
        }
        item(key = "parent-open-floor-${post.id}") {
            LongPressMenuButton(
                transformationSpec = spec,
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                label = stringResource(R.string.post_view_original_floor, post.floor),
                secondaryText = "@${post.author} · ${post.time}",
                onClick = {
                    exit.cancel()
                    onOpenFloor(post)
                },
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