package com.hanhanawa.walnxdo.ui.screen.topic

import kotlin.time.Duration.Companion.seconds
import com.hanhanawa.walnxdo.ui.component.AnimatedPostRows
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.PendingPost
import com.hanhanawa.walnxdo.model.TopicDetail
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.plainText
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.Chip
import com.hanhanawa.walnxdo.ui.component.ChipEmphasis
import com.hanhanawa.walnxdo.ui.component.CompactChipButton
import com.hanhanawa.walnxdo.ui.component.PostAuthorRow
import com.hanhanawa.walnxdo.ui.component.PostTime
import com.hanhanawa.walnxdo.ui.component.postPreviewStyle
import com.hanhanawa.walnxdo.ui.component.PostCardDefaults
import com.hanhanawa.walnxdo.ui.component.PostContentCard
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import kotlinx.coroutines.flow.first

// Topic status
@Composable
internal fun TransformingLazyColumnItemScope.TopicStatusNoticeCard(
    detail: TopicDetail,
    pendingPosts: List<PendingPost>,
    spec: TransformationSpec,
    onOpenPending: () -> Unit,
) {
    val context = rememberAppContext()
    ScaledItem(
        transformationSpec = spec,
        modifier = Modifier.minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PostCardDefaults.spacing)) {
            if (detail.closed) {
                Chip(
                    transformationSpec = spec,
                    label = context.getString(R.string.topic_closed),
                    secondaryLabel = context.getString(R.string.topic_closed_desc),
                    icon = Icons.Rounded.Lock,
                    emphasis = ChipEmphasis.ERROR,
                    transformed = false,
                )
            }
            if (detail.archived) {
                Chip(
                    transformationSpec = spec,
                    label = context.getString(R.string.topic_archived),
                    icon = Icons.Rounded.Archive,
                    transformed = false,
                )
            }
            detail.closeAt?.let { closeAt ->
                Chip(
                    transformationSpec = spec,
                    label = context.getString(R.string.topic_auto_close, closeAt),
                    secondaryLabel = context.getString(R.string.topic_auto_close_desc),
                    icon = Icons.Rounded.Schedule,
                    transformed = false,
                )
            }
            detail.slowModeSeconds?.let { seconds ->
                val label = when {
                    seconds >= 60 -> context.getString(R.string.topic_slow_mode_minutes, seconds / 60)
                    else -> context.getString(R.string.topic_slow_mode_seconds, seconds)
                }
                Chip(
                    transformationSpec = spec,
                    label = label,
                    secondaryLabel = context.getString(R.string.topic_slow_mode_desc),
                    icon = Icons.Rounded.Schedule,
                    transformed = false,
                )
            }
            if (pendingPosts.isNotEmpty()) {
                Chip(
                    transformationSpec = spec,
                    label = context.getString(R.string.topic_pending_count, pendingPosts.size),
                    secondaryLabel = context.getString(R.string.topic_pending_visibility),
                    icon = Icons.Rounded.PendingActions,
                    transformed = false,
                )
                CompactChipButton(
                    label = context.getString(R.string.topic_pending_open, pendingPosts.size),
                    onClick = onOpenPending,
                    modifier = Modifier.fillMaxWidth(),
                    emphasis = ChipEmphasis.MEDIUM,
                    height = 36.dp,
                )
            }
        }
    }
}

// Accepted answers
@Composable
internal fun TransformingLazyColumnItemScope.SolutionSummaryCard(
    answers: List<TopicPost>,
    spec: TransformationSpec,
    onOpenAnswer: (TopicPost) -> Unit,
) {
    val context = rememberAppContext()
    var expanded by rememberSaveable(answers.map { it.id }) { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val first = answers.first()
    PostContentCard(
        transformationSpec = spec,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PostCardDefaults.ActionSpacing),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = scheme.primary,
            )
            AutoMarqueeText(
                text = if (expanded) context.getString(R.string.topic_solution_all, answers.size) else context.getString(R.string.topic_solved),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                color = scheme.primary,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            )
            if (answers.size > 1 && !expanded) {
                Badge(
                    text = context.getString(R.string.topic_answer_count, answers.size),
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                )
            }
        }
        AnimatedPostRows(expanded) { showingAll, interactive ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PostCardDefaults.spacing)) {
                if (!showingAll) {
                    SolutionAnswerPreview(first)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PostCardDefaults.ActionSpacing),
                    ) {
                        CompactChipButton(
                            label = context.getString(R.string.topic_expand),
                            onClick = { expanded = true },
                            modifier = Modifier.weight(1f),
                            enabled = interactive,
                            reserveTouchTarget = true,
                            emphasis = ChipEmphasis.MEDIUM,
                        )
                        CompactChipButton(
                            label = context.getString(R.string.topic_jump_floor_n, first.floor),
                            onClick = { onOpenAnswer(first) },
                            modifier = Modifier.weight(1f),
                            enabled = interactive,
                            reserveTouchTarget = true,
                            emphasis = ChipEmphasis.MEDIUM,
                        )
                    }
                } else {
                    answers.forEach { answer ->
                        Column(verticalArrangement = Arrangement.spacedBy(PostCardDefaults.spacing)) {
                            SolutionAnswerPreview(answer)
                            CompactChipButton(
                                label = context.getString(R.string.topic_jump_floor_n, answer.floor),
                                onClick = { onOpenAnswer(answer) },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = interactive,
                                reserveTouchTarget = true,
                                emphasis = ChipEmphasis.MEDIUM,
                            )
                        }
                    }
                    CompactChipButton(
                        label = context.getString(R.string.topic_collapse),
                        onClick = { expanded = false },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = interactive,
                        reserveTouchTarget = true,
                        emphasis = ChipEmphasis.MEDIUM,
                    )
                }
            }
        }
    }
}

@Composable
private fun SolutionAnswerPreview(answer: TopicPost) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        PostAuthorRow(answer)
        AutoMarqueeText(
            text = answer.plainText().ifBlank { stringResource(R.string.post_no_excerpt) },
            style = postPreviewStyle(),
            color = scheme.onSurfaceVariant,
            maxLines = 3,
        )
        PostTime(answer.time)
    }
}
