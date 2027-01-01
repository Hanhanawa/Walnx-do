package com.hanhanawa.walnxdo.ui.screen.topic

import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import com.hanhanawa.walnxdo.ui.component.pageRetry
import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import com.hanhanawa.walnxdo.ui.state.message
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.ConfirmDialog
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SectionHeader
import com.hanhanawa.walnxdo.ui.component.UserAvatar
import com.hanhanawa.walnxdo.ui.component.WearHtmlContent

private fun simpleDiff(oldBody: String, newBody: String, sameLabel: String): List<Pair<String, String>> {
    val oldLines = oldBody.lines()
    val newLines = newBody.lines()
    if (oldLines == newLines) return listOf(" " to sameLabel)
    val limit = minOf(oldLines.size, newLines.size)
    var start = 0
    while (start < limit && oldLines[start] == newLines[start]) start++
    var suffix = 0
    while (suffix < limit - start && oldLines[oldLines.lastIndex - suffix] == newLines[newLines.lastIndex - suffix]) suffix++
    return buildList {
        for (index in start until oldLines.size - suffix) add("-" to oldLines[index])
        for (index in start until newLines.size - suffix) add("+" to newLines[index])
    }
}

@Composable
fun TopicRevisionScreen(
    postId: Long,
    currentBody: String,
    onBack: () -> Unit,
    onRestore: (String) -> Unit,
) {
    val title = stringResource(R.string.revision_title)
    val actions = LocalForumActions.current
    val request = remember(actions, postId) { actions.revisions(postId) }
    LaunchedEffect(request) { request.open() }
    val revisions = LocalForumStore.revisions[postId].orEmpty()
    if (request.showLoadFailure(onBack, revisions.isNotEmpty())) return
    if (request.pageLoading(revisions.isNotEmpty())) return ScreenList(isLoading = true, onBack = onBack) {}
    if (revisions.isEmpty()) {
        ScreenList(pageTitle = title, onBack = onBack) { spec ->
            item { EmptyState(spec, Icons.Rounded.History, stringResource(R.string.profile_empty_item, title)) }
        }
        return
    }
    val sameLabel = stringResource(R.string.revision_same)
    var selectedId by rememberSaveable { mutableStateOf(revisions.first().id) }
    var compareId by rememberSaveable { mutableStateOf(revisions.getOrNull(1)?.id) }
    var showRestoreConfirm by rememberSaveable { mutableStateOf(false) }
    val selected = revisions.firstOrNull { it.id == selectedId } ?: revisions.first()
    val compare = revisions.firstOrNull { it.id == compareId && it.id != selected.id }
        ?: revisions.firstOrNull { it.id != selected.id }

    ScreenList(
        pageTitle = title, onBack = onBack,
        onEndReached = request.onNextPage,
        endIndex = revisions.size + 1, // Page title and section header precede the revisions.
    ) { spec ->
        item { SectionHeader(spec, stringResource(R.string.revision_list_header, revisions.size)) }
        items(revisions, key = { "revision-${it.id}" }) { revision ->
            val active = revision.id == selected.id
            ActionButton(
                transformationSpec = spec,
                icon = when {
                    revision.author.isNotBlank() -> null
                    active -> Icons.Rounded.CheckCircle
                    else -> Icons.Rounded.History
                },
                iconContent = if (revision.author.isNotBlank()) ({ UserAvatar(revision.author) }) else null,
                label = revision.label.ifBlank { stringResource(R.string.revision_content_badge, revision.id) },
                secondaryText = listOf(revision.author, revision.time).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null },
                colors = if (active) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
                onClick = { selectedId = revision.id },
            )
        }
        pageRetry(spec, request)
        item {
            InfoCard(
                transformationSpec = spec,
                modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Badge(
                    text = stringResource(R.string.revision_content_badge, selected.id),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                if (selected.label.isNotBlank()) AutoMarqueeText(
                    text = selected.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                WearHtmlContent(
                    markdown = selected.body,
                    modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium),
                )
            }
        }
        if (compare != null) {
            item {
                ActionButton(
                    transformationSpec = spec,
                    icon = Icons.AutoMirrored.Rounded.CompareArrows,
                    label = stringResource(R.string.revision_compare, compare.id),
                    secondaryText = stringResource(R.string.revision_compare_desc, selected.id, compare.id),
                    onClick = {
                        val others = revisions.filter { it.id != selected.id }
                        if (others.isNotEmpty()) {
                            val nextIndex = (others.indexOfFirst { it.id == compare.id } + 1) % others.size
                            compareId = others[nextIndex].id
                        }
                    },
                )
            }
            item {
                InfoCard(
                    transformationSpec = spec,
                    modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Badge(
                        text = stringResource(R.string.revision_diff_badge, selected.id, compare.id),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    val diff = remember(compare.body, selected.body, sameLabel) {
                        simpleDiff(compare.body, selected.body, sameLabel)
                    }
                    diff.forEach { (prefix, line) ->
                        val color = when (prefix) {
                            "+" -> MaterialTheme.colorScheme.onPrimaryContainer
                            "-" -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(
                            text = "$prefix $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = color,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(
                                    when (prefix) {
                                        "+" -> MaterialTheme.colorScheme.primaryContainer
                                        "-" -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                )
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
        item {
            ActionButton(
                transformationSpec = spec,
                icon = Icons.Rounded.Restore,
                label = stringResource(R.string.revision_restore),
                secondaryText = stringResource(R.string.revision_restore_desc, selected.id),
                colors = ButtonDefaults.buttonColors(),
                enabled = selected.body != currentBody,
                onClick = { showRestoreConfirm = true },
            )
        }
    }

    ConfirmDialog(
        visible = showRestoreConfirm,
        title = stringResource(R.string.revision_confirm_title),
        message = stringResource(R.string.revision_confirm_message, selected.id),
        icon = Icons.Rounded.Restore,
        onDismiss = { showRestoreConfirm = false },
        onConfirm = {
            showRestoreConfirm = false
            onRestore(selected.body)
        },
    )
}
