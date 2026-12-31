package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.LinearProgressIndicator
import androidx.wear.compose.material3.LinearProgressIndicatorDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.PollResultVisibility
import com.hanhanawa.walnxdo.model.TopicPoll
import com.hanhanawa.walnxdo.ui.state.LocalForumActions
import kotlin.math.roundToInt

internal val LocalPostPolls = compositionLocalOf<List<TopicPoll>> { emptyList() }

@Composable
internal fun TransformingLazyColumnItemScope.PollCard(
    poll: TopicPoll,
    spec: TransformationSpec,
    onOpenTopic: () -> Unit,
    onTopicActions: () -> Unit,
) {
    InfoCard(
        transformationSpec = spec,
        modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding)
            .clip(CardDefaults.shape)
            .combinedClickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.profile_view_vote_topic),
                onClick = onOpenTopic,
                onLongClickLabel = stringResource(R.string.tools_topic_actions),
                onLongClick = onTopicActions,
            ),
    ) {
        PollContent(poll)
    }
}

@Composable
internal fun PollContent(poll: TopicPoll, modifier: Modifier = Modifier) {
    val writer = LocalForumActions.current
    val topic = LocalForumStore.topicDetails[poll.topicId]
    val canVote = writer.writable && !poll.closed && topic?.canReply == true && !topic.archived
    val enabled = canVote && !writer.voting(poll)
    val confirm = poll.multiple || poll.ranked
    var pending by rememberSaveable(poll.key, poll.selected) { mutableStateOf(poll.selected) }
    val selected = if (confirm) pending else poll.selected
    val changed = selected != poll.selected && (poll.ranked || selected.toSet() != poll.selected.toSet())
    val scheme = MaterialTheme.colorScheme
    val total = poll.total
    val label = when {
        poll.closed -> stringResource(R.string.topic_poll_closed)
        poll.ranked -> stringResource(R.string.topic_poll_ranked)
        poll.rating -> stringResource(R.string.topic_poll_rating)
        poll.multiple && poll.minChoices == poll.maxChoices -> stringResource(R.string.topic_poll_exact, poll.maxChoices)
        poll.multiple && poll.minChoices > 1 -> stringResource(R.string.topic_poll_range, poll.minChoices, poll.maxChoices)
        poll.multiple -> stringResource(R.string.topic_poll_multi, poll.maxChoices)
        else -> stringResource(R.string.topic_poll_vote)
    }
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.Poll, contentDescription = null, tint = scheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = scheme.primary)
        }
        if (poll.question.isNotBlank()) {
            Text(
                text = poll.question,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
            )
        }
        for (option in poll.options) {
            val index = selected.indexOf(option.id)
            val checked = index >= 0
            val fraction = when {
                total == null || option.votes == null -> null
                total == 0 -> 0f
                else -> option.votes.toFloat() / total
            }
            val color = if (checked) scheme.onSecondaryContainer else scheme.onSurface
            val toggle = when {
                !canVote -> Modifier
                else -> Modifier.clickable(
                    enabled = enabled && (!poll.multiple || checked || selected.size < poll.maxChoices),
                    role = if (confirm) Role.Checkbox else Role.RadioButton,
                    onClickLabel = stringResource(R.string.topic_poll_vote_for, option.label),
                ) {
                    when {
                        !confirm -> writer.votePoll(poll, if (checked) emptyList() else listOf(option.id))
                        checked -> pending = selected - option.id
                        else -> pending = selected + option.id
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(if (checked) scheme.secondaryContainer else scheme.surfaceContainerHigh)
                    .semantics { this.selected = checked }
                    .then(toggle)
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (checked) {
                        Text(
                            text = if (poll.ranked) (index + 1).toString() else "✓",
                            style = MaterialTheme.typography.labelMedium,
                            color = color,
                        )
                    }
                    Text(
                        text = option.label,
                        modifier = Modifier.weight(1f),
                        color = color,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (fraction != null) {
                        Text(
                            text = "${(fraction * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = color,
                        )
                    }
                }
                if (fraction != null) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth(),
                        strokeWidth = LinearProgressIndicatorDefaults.StrokeWidthSmall,
                    )
                }
            }
        }
        if (confirm && canVote) {
            val retract = selected.isEmpty() && poll.selected.isNotEmpty()
            CompactChipButton(
                label = stringResource(if (retract) R.string.topic_poll_retract else R.string.topic_poll_submit),
                modifier = Modifier.fillMaxWidth(),
                emphasis = ChipEmphasis.HIGH,
                enabled = enabled && changed && (retract || poll.ranked || selected.size in poll.minChoices..poll.maxChoices),
                onClick = { writer.votePoll(poll, selected) },
            )
        }
        val caption = when {
            total != null -> stringResource(R.string.topic_poll_total, total)
            poll.ranked && poll.selected.isNotEmpty() -> stringResource(R.string.topic_poll_voted)
            poll.resultVisibility == PollResultVisibility.AfterVote -> stringResource(R.string.topic_poll_hidden_vote)
            poll.resultVisibility == PollResultVisibility.AfterClose -> stringResource(R.string.topic_poll_hidden_close)
            else -> null
        }
        if (caption != null) Text(caption, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        if (!poll.closed && poll.deadline != null) {
            Text(
                stringResource(R.string.topic_poll_deadline, poll.deadline),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}
