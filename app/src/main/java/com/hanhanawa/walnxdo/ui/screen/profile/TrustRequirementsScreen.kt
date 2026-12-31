package com.hanhanawa.walnxdo.ui.screen.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ProgressIndicatorDefaults
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.forum.ForumFailure
import com.hanhanawa.walnxdo.data.forum.activityRequirements
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.ChipText
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.showLoadFailure
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import com.hanhanawa.walnxdo.ui.state.LocalForumSections
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import com.hanhanawa.walnxdo.ui.state.message
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.ui.res.pluralStringResource
import com.hanhanawa.walnxdo.data.forum.ConnectCard
import com.hanhanawa.walnxdo.data.forum.ConnectField
import com.hanhanawa.walnxdo.data.forum.ConnectRow
import com.hanhanawa.walnxdo.ui.component.BarLabel
import com.hanhanawa.walnxdo.ui.component.Chip

@Composable
internal fun TrustRequirementsScreen(request: ForumRequest?, onBack: (() -> Unit)?) {
    val account = LocalForumStore.currentUser
    val sections = LocalForumSections.current
    val card = sections.trustCard.takeIf { request != null && account?.id == sections.accountId }
    val failure = request?.load?.failure
    if (failure != null) {
        val reason = when (failure) {
            ForumFailure.SignInRequired -> R.string.trust_connect_sign_in
            ForumFailure.VerificationRequired -> R.string.trust_connect_verification
            ForumFailure.Forbidden -> R.string.trust_connect_denied
            ForumFailure.UnexpectedContent -> R.string.trust_connect_missing
            else -> failure.message
        }
        return LoadFailurePage(reason, onBack, request::retry)
    }
    val reference = card?.empty == true
    val username = account?.username?.takeIf { reference }
    val activity = username?.let(sections::summary)
    val stats = username?.let { sections.summaries[it]?.stats }
    if (activity.showLoadFailure(onBack, hasContent = stats != null)) return
    val title = when {
        card == null -> stringResource(R.string.profile_trust_title)
        reference -> stringResource(R.string.user_trust_level, card.level) + " · " + stringResource(R.string.profile_trust_reference)
        card.level == 2 -> stringResource(R.string.trust_upgrade)
        card.level == 3 -> stringResource(R.string.trust_keep)
        card.level == 4 -> stringResource(R.string.profile_trust_highest)
        else -> stringResource(R.string.profile_trust_title)
    }
    val rows = remember(card, stats) {
        when {
            card == null -> emptyList()
            card.empty -> activityRequirements(card.level, stats)
            else -> card.rows
        }
    }
    ScreenList(
        pageTitle = title,
        onBack = onBack,
        isLoading = request?.pageLoading() == true || activity?.pageLoading(stats != null) == true,
        isRefreshing = request?.refreshing == true || activity?.refreshing == true,
    ) { spec ->
        if (account == null) {
            item { EmptyState(spec, Icons.Rounded.VerifiedUser, stringResource(R.string.forum_sign_in_required)) }
            return@ScreenList
        }
        if (card == null) {
            item { EmptyState(spec, Icons.Rounded.VerifiedUser, stringResource(R.string.profile_trust_unknown)) }
        }
        if (card != null && !reference) {
            item(key = "connect-header") { ScaledItem(transformationSpec = spec) { ConnectHeader(card) } }
        }
        itemsIndexed(rows, key = { index, row -> "connect-${row.field}-$index" }) { _, row ->
            ConnectRequirement(spec, row, reference)
        }
        if (card != null) item(key = "connect-source") {
            ScaledItem(transformationSpec = spec) {
                Text(
                    stringResource(if (reference) R.string.profile_trust_reference_hint else R.string.trust_connect_source),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (request != null) item(key = "trust-refresh") {
            ActionButton(
                spec, Icons.Rounded.Refresh, stringResource(R.string.ops_refresh),
                onClick = request::refresh, enabled = !request.load.loading && activity?.load?.loading != true,
            )
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.TrustMetricCard(
    spec: TransformationSpec,
    label: String,
    icon: ImageVector,
    value: String,
    progress: Float?,
    status: String?,
    unmet: Boolean,
    numeric: Boolean,
    amountLength: Int,
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val labelStyle = ChipText.subtitle
    InfoCard(
        spec,
        containerColor = lerp(colors.surfaceContainer, colors.primaryDim, 0.14f),
        contentPadding = PaddingValues(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = if (status == null) 52.dp else 70.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AutoMarqueeText(label, color = colors.onSurface, style = labelStyle)
                BasicText(
                    text = buildAnnotatedString {
                        append(value)
                        if (numeric && amountLength < value.length) {
                            addStyle(SpanStyle(fontSize = 0.75.em, fontWeight = FontWeight.SemiBold), amountLength, value.length)
                        }
                    },
                    style = when {
                        numeric -> type.numeralExtraSmall.copy(color = colors.onSurface, fontWeight = FontWeight.Medium)
                        else -> type.bodyMedium.copy(color = colors.onSurface)
                    },
                    autoSize = if (numeric) TextAutoSize.StepBased(
                        minFontSize = type.bodyExtraSmall.fontSize,
                        maxFontSize = 22.5.sp,
                    ) else null,
                    maxLines = if (numeric) 1 else Int.MAX_VALUE,
                )
                if (status != null) {
                    Badge(
                        text = status,
                        style = labelStyle,
                        containerColor = if (unmet) colors.errorContainer else ChipText.titleColor,
                        contentColor = if (unmet) colors.onErrorContainer else colors.onPrimary,
                        horizontalPadding = 6.dp,
                        verticalPadding = 1.dp,
                    )
                }
            }
            Box(Modifier.size(if (progress == null) 40.dp else 52.dp), contentAlignment = Alignment.Center) {
                if (progress != null) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxSize().progressSemantics(progress),
                        startAngle = 120f,
                        endAngle = 60f,
                        strokeWidth = 8.dp,
                        gapSize = 3.dp,
                        colors = ProgressIndicatorDefaults.colors(
                            indicatorColor = colors.primaryDim,
                            trackColor = colors.primaryDim.copy(alpha = 0.24f),
                        ),
                    )
                }
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.primaryDim)
            }
        }
    }
}

@Composable
private fun ConnectHeader(card: ConnectCard) {
    val theme = MaterialTheme.colorScheme
    val style = MaterialTheme.typography
    val period = card.days?.let { pluralStringResource(R.plurals.trust_connect_period, it, it) }
        ?: stringResource(R.string.trust_connect_no_period)
    val status = card.met?.let { met ->
        stringResource(if (met) R.string.trust_connect_met else R.string.trust_connect_unmet)
    }
    Text(
        text = listOfNotNull(period, status).joinToString(" · "),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
        style = style.bodySmall,
        color = theme.onSurfaceVariant,
    )
}

@Composable
private fun TransformingLazyColumnItemScope.ConnectRequirement(spec: TransformationSpec, row: ConnectRow, reference: Boolean) {
    val (label, icon) = when (row.field) {
        ConnectField.Minutes -> R.string.profile_trust_reading to Icons.Rounded.Schedule
        ConnectField.Replies -> R.string.profile_tab_replies to Icons.AutoMirrored.Rounded.Reply
        ConnectField.Days -> R.string.profile_trust_days to Icons.Rounded.CalendarMonth
        ConnectField.Replied -> R.string.trust_connect_replied to Icons.AutoMirrored.Rounded.Reply
        ConnectField.Topics -> R.string.profile_trust_topics to Icons.Rounded.Visibility
        ConnectField.Posts -> R.string.profile_trust_posts to Icons.AutoMirrored.Rounded.MenuBook
        ConnectField.Given -> R.string.profile_trust_given to Icons.Rounded.ThumbUp
        ConnectField.Received -> R.string.profile_trust_received to Icons.Rounded.Favorite
        ConnectField.ReceivedDays -> R.string.trust_connect_days to Icons.Rounded.EventAvailable
        ConnectField.ReceivedUsers -> R.string.trust_connect_users to Icons.Rounded.Groups
        ConnectField.Flagged -> R.string.trust_connect_flagged to Icons.Rounded.Flag
        ConnectField.Flaggers -> R.string.trust_connect_flaggers to Icons.Rounded.People
        ConnectField.Silenced -> R.string.trust_connect_silenced to Icons.Rounded.NotificationsOff
        ConnectField.Suspended -> R.string.trust_connect_suspended to Icons.Rounded.PersonOff
        ConnectField.Quota -> R.string.trust_connect_quota to Icons.Rounded.Gavel
        ConnectField.Veto -> R.string.trust_connect_veto to Icons.Rounded.Block
    }
    val title = stringResource(label)
    val current = row.current
    val target = row.target
    if (reference) {
        val count = current?.toString() ?: stringResource(R.string.profile_trust_unavailable)
        val summary = when {
            row.field.restriction -> stringResource(R.string.trust_connect_limit, count, target.toString())
            row.field == ConnectField.Minutes -> stringResource(R.string.profile_trust_minutes, count, target.toString())
            else -> stringResource(R.string.profile_trust_values, count, target.toString())
        }
        Chip(
            transformationSpec = spec,
            label = title,
            secondaryLabel = summary,
            leadingContent = {
                BarLabel(
                    modifier = Modifier.size(36.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(icon, contentDescription = null, tint = ChipText.titleColor)
                }
            },
        )
        return
    }
    val status = when {
        row.met == true -> stringResource(R.string.trust_connect_met)
        !row.field.restriction && current != null && target != null && current < target ->
            stringResource(R.string.profile_trust_remaining, (target - current).toString())
        row.met == false -> stringResource(R.string.trust_connect_unmet)
        else -> null
    }
    val missing = stringResource(R.string.tools_notify_unknown)
    val amount = current?.toString() ?: missing
    val value = when {
        row.field.restriction -> stringResource(R.string.trust_connect_limit, amount, target?.toString() ?: missing)
        target == null -> amount
        else -> stringResource(R.string.profile_trust_values, amount, target.toString())
    }
    TrustMetricCard(
        spec,
        title,
        icon,
        value = value,
        progress = row.progress,
        status = status,
        unmet = row.met == false && row.field.restriction,
        numeric = current != null && !row.field.restriction,
        amountLength = amount.length,
    )
}
