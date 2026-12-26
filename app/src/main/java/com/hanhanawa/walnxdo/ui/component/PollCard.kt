package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.LinearProgressIndicator
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.PollResultVisibility
import com.hanhanawa.walnxdo.model.TopicPoll
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import kotlin.math.roundToInt

internal class PollSnapshot(
    poll: TopicPoll,
    val selectedId: Long?,
    val selectedIds: List<Long>,
    val ratingValue: Int?,
) {
    private val selectedCount = when {
        poll.rating -> if (ratingValue != null) 1 else 0
        poll.multiple -> selectedIds.size
        selectedId != null -> 1
        else -> 0
    }
    val hasVoted = selectedCount > 0
    val resultsVisible = when (poll.resultVisibility) {
        PollResultVisibility.AfterVote -> hasVoted
        PollResultVisibility.AfterClose -> poll.closed
        else -> true
    }
    val total = poll.options.sumOf { it.votes } + selectedCount
    // Count option votes, not unique voters.
    val visibleTotal = total.takeIf { resultsVisible && !poll.rating }
}

internal fun TopicPoll.snapshot(topicId: Long) = PollSnapshot(
    poll = this,
    selectedId = LocalForumStore.pollVotes[topicId],
    selectedIds = LocalForumStore.pollMultiVotes[topicId].orEmpty(),
    ratingValue = LocalForumStore.pollRatings[topicId],
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TransformingLazyColumnItemScope.PollCard(
    topicId: Long,
    poll: TopicPoll,
    spec: TransformationSpec,
    onOpenTopic: (() -> Unit)? = null,
    onTopicActions: (() -> Unit)? = null,
) {
    val context = rememberAppContext()
    val state = poll.snapshot(topicId)
    val selectedId = state.selectedId
    val selectedIds = state.selectedIds
    val ratingValue = state.ratingValue
    val visibilityMode = poll.resultVisibility
    val scheme = MaterialTheme.colorScheme
    val hasVoted = state.hasVoted
    val resultsVisible = state.resultsVisible
    val total = state.total
    val visibilityLabel = context.getString(
        when (visibilityMode) {
            PollResultVisibility.AfterVote -> R.string.topic_poll_visibility_voted
            PollResultVisibility.AfterClose -> R.string.topic_poll_visibility_closed
            else -> R.string.topic_poll_visibility_always
        },
    )
    InfoCard(
        transformationSpec = spec,
        modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding)
            .then(if (onOpenTopic == null) Modifier else Modifier.clip(CardDefaults.shape).combinedClickable(
                role = Role.Button,
                onClickLabel = context.getString(R.string.profile_view_vote_topic),
                onClick = onOpenTopic,
                onLongClickLabel = context.getString(R.string.tools_topic_actions),
                onLongClick = onTopicActions,
            )),
        containerColor = scheme.surfaceContainerHigh,
        verticalArrangement = Arrangement.spacedBy(PostCardDefaults.spacing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Poll,
                contentDescription = null,
                tint = scheme.primary,
            )
            Badge(
                text = when {
                    poll.rating -> context.getString(R.string.topic_poll_rating)
                    poll.multiple -> context.getString(R.string.topic_poll_multi, poll.maxChoices)
                    else -> context.getString(R.string.topic_poll_vote)
                },
                containerColor = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
            )
        }
        AutoMarqueeText(
            text = poll.question,
            modifier = Modifier.fillMaxWidth(),
            maxLines = 2,
            color = scheme.onSurface,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
        val meta = buildString {
            if (poll.deadline != null) append(context.getString(R.string.topic_poll_deadline, poll.deadline))
            if (poll.closed) append(if (isNotEmpty()) " · " else "").append(context.getString(R.string.topic_poll_closed))
            if (!poll.closed && poll.multiple) {
                append(if (isNotEmpty()) " · " else "").append(context.getString(R.string.topic_poll_choose, poll.maxChoices))
            }
        }
        if (meta.isNotBlank()) {
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
        }
        if (poll.rating) {
            val currentRating = ratingValue ?: 0
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ChipFlowDefaults.HorizontalSpacing, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(ChipFlowDefaults.VerticalSpacing),
            ) {
                (1..5).forEach { score ->
                    CompactChipButton(
                        label = score.toString(),
                        onClick = {
                            if (!poll.closed) LocalForumStore.pollRatings[topicId] = score
                        },
                        reserveTouchTarget = true,
                        emphasis = if (currentRating == score) ChipEmphasis.HIGH else ChipEmphasis.MEDIUM,
                        enabled = !poll.closed,
                    )
                }
            }
            Text(
                text = if (currentRating > 0) context.getString(R.string.topic_poll_my_rating, currentRating) else context.getString(R.string.topic_poll_rate_hint),
                style = MaterialTheme.typography.labelSmall,
                color = if (currentRating > 0) scheme.primary else scheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { if (resultsVisible) currentRating / 5f else 0f },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            poll.options.forEach { option ->
                val votes = option.votes + when {
                    poll.multiple -> if (option.id in selectedIds) 1 else 0
                    else -> if (selectedId == option.id) 1 else 0
                }
                val fraction = if (total > 0) votes.toFloat() / total else 0f
                val percent = (fraction * 100).roundToInt()
                val selected = if (poll.multiple) option.id in selectedIds else selectedId == option.id
                val contentColor = if (selected) scheme.onSecondaryContainer else scheme.onSurface
                val secondaryColor = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(ButtonDefaults.shape)
                        .background(if (selected) scheme.secondaryContainer else scheme.surfaceContainer)
                        .clickable(enabled = !poll.closed, role = Role.Button, onClickLabel = context.getString(R.string.topic_poll_vote_for, option.label)) {
                            if (poll.multiple) {
                                val current = selectedIds
                                if (option.id in current) {
                                    LocalForumStore.pollMultiVotes[topicId] = current - option.id
                                } else if (current.size < poll.maxChoices) {
                                    LocalForumStore.pollMultiVotes[topicId] = current + option.id
                                }
                            } else {
                                LocalForumStore.pollVotes[topicId] = option.id
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AutoMarqueeText(
                            text = if (poll.multiple && selected) "✓ ${option.label}" else option.label,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            color = contentColor,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        AutoMarqueeText(
                            text = when {
                                !resultsVisible && selected -> context.getString(R.string.topic_poll_voted)
                                resultsVisible && selected -> context.getString(R.string.topic_poll_voted_percent, percent)
                                resultsVisible -> "$percent%"
                                selected -> ""
                                else -> context.getString(if (poll.multiple) R.string.topic_poll_select else R.string.topic_poll_vote)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryColor,
                        )
                    }
                    if (resultsVisible) {
                        LinearProgressIndicator(
                            progress = { fraction.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        if (!resultsVisible) {
            Text(
                text = context.getString(if (visibilityMode == PollResultVisibility.AfterVote) R.string.topic_poll_hidden_vote else R.string.topic_poll_hidden_close),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = when {
                    poll.closed -> context.getString(R.string.topic_poll_closed_total, total)
                    hasVoted -> context.getString(R.string.topic_poll_voted_total, total)
                    else -> context.getString(R.string.topic_poll_participate, poll.commentCount)
                },
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = visibilityLabel,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
    }
}