package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.LocalContentColor
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.ui.state.AppPreferences

// Author: Hanhan_awa

enum class ChipEmphasis { HIGH, MEDIUM, TERTIARY, ERROR }

internal object ChipText {
    val title: TextStyle
        @Composable get() = MaterialTheme.typography.bodyMedium

    val subtitle: TextStyle
        @Composable get() = MaterialTheme.typography.bodySmall

    val titleColor: Color
        @Composable get() {
            val scheme = MaterialTheme.colorScheme
            return remember(scheme) { lerp(scheme.primaryDim, scheme.primary, 0.5f) }
        }
}

@Composable
fun CompactChipButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasis: ChipEmphasis = ChipEmphasis.MEDIUM,
    enabled: Boolean = true,
    height: Dp = 40.dp,
    horizontalPadding: Dp = 1.dp,
    minWidth: Dp = 0.dp,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    reserveTouchTarget: Boolean = true,
    wrapLabel: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val containerColor = when (emphasis) {
        ChipEmphasis.HIGH -> scheme.primary
        ChipEmphasis.MEDIUM -> scheme.secondaryContainer
        ChipEmphasis.TERTIARY -> scheme.tertiaryContainer
        ChipEmphasis.ERROR -> scheme.errorContainer
    }
    val contentColor = when (emphasis) {
        ChipEmphasis.HIGH -> scheme.onPrimary
        ChipEmphasis.MEDIUM -> scheme.onSecondaryContainer
        ChipEmphasis.TERTIARY -> scheme.onTertiaryContainer
        ChipEmphasis.ERROR -> scheme.onErrorContainer
    }
    val interactions = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .combinedClickable(
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            // Reserve the touch area before centering the visible pill.
            .then(
                if (reserveTouchTarget) Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .wrapContentHeight()
                else Modifier,
            )
            .defaultMinSize(minWidth = minWidth)
            .heightIn(min = height)
            .clip(ButtonDefaults.shape)
            .background(if (enabled) containerColor else scheme.surfaceContainerLow)
            .indication(interactions, LocalIndication.current)
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        AutoMarqueeText(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) contentColor else scheme.onSurface.copy(alpha = 0.38f),
            maxLines = if (wrapLabel) Int.MAX_VALUE else 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun CompactPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = ButtonDefaults.shape,
    containerColor: Color,
    contentColor: Color,
    border: BorderStroke? = null,
    visualHeight: Dp = 28.dp,
    touchHeight: Dp = 48.dp,
    horizontalPadding: Dp = 8.dp,
    minWidth: Dp = 0.dp,
    onClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    enabled: Boolean = true,
    reserveTouchTarget: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .combinedClickable(
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = onClickLabel,
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .then(
                if (reserveTouchTarget) {
                    Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = touchHeight)
                        .wrapContentSize(Alignment.Center)
                } else {
                    Modifier
                },
            )
            .defaultMinSize(minWidth = minWidth)
            .heightIn(min = visualHeight)
            .clip(shape)
            .background(if (enabled) containerColor else scheme.surfaceContainerLow)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .indication(interactions, LocalIndication.current)
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) contentColor else scheme.onSurface.copy(alpha = 0.38f),
        ) {
            content()
        }
    }
}

@Composable
fun TransformingLazyColumnItemScope.Chip(
    transformationSpec: TransformationSpec,
    label: String,
    modifier: Modifier = Modifier,
    secondaryLabel: String? = null,
    secondaryLabelBadges: List<String> = emptyList(),
    icon: ImageVector? = null,
    emphasis: ChipEmphasis = ChipEmphasis.MEDIUM,
    headlineBadges: List<String> = emptyList(),
    secondaryLabelStyle: TextStyle? = null,
    marqueeHeadline: Boolean = false,
    headlineColor: Color = Color.Unspecified,
    leadingContent: (@Composable RowScope.() -> Unit)? = null,
    secondaryLabelContent: (@Composable RowScope.() -> Unit)? = null,
    transformed: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val hasSecondaryLabel = secondaryLabel != null || secondaryLabelContent != null || secondaryLabelBadges.isNotEmpty()
    val centered = icon == null && !hasSecondaryLabel
    if (onClick != null) {
        val buttonModifier = modifier.minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
        val content: @Composable () -> Unit = {
            Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                transformation = if (transformed) SurfaceTransformation(transformationSpec) else null,
                colors = when (emphasis) {
                    ChipEmphasis.HIGH -> ButtonDefaults.buttonColors()

                    ChipEmphasis.MEDIUM -> ButtonDefaults.filledTonalButtonColors()

                    ChipEmphasis.TERTIARY -> ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        secondaryContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        iconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )

                    ChipEmphasis.ERROR -> ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        secondaryContentColor = MaterialTheme.colorScheme.onErrorContainer,
                        iconColor = MaterialTheme.colorScheme.onErrorContainer,
                    )
                },
                icon = when {
                    icon != null && leadingContent != null -> {
                        {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(ButtonDefaults.IconSpacing),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                                leadingContent()
                            }
                        }
                    }
                    icon != null -> { { Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize)) } }
                    leadingContent != null -> { { Row(content = leadingContent) } }
                    else -> null
                },
                secondaryLabel = if (secondaryLabelContent != null) {
                    secondaryLabelContent
                } else if (secondaryLabelBadges.isNotEmpty()) {
                    { ChipSecondaryBadges(secondaryLabelBadges, secondaryLabelStyle) }
                } else secondaryLabel?.let { text ->
                    { AutoMarqueeText(text, style = secondaryLabelStyle ?: ChipText.subtitle, maxLines = 2) }
                },
            ) {
                ChipHeadline(label, 1, centered, headlineBadges, contentColor = headlineColor)
            }
        }
        if (transformed) {
            RefreshItem(transformationSpec, buttonModifier, content)
        } else {
            Box(buttonModifier) { content() }
        }
        return
    }

    val scheme = MaterialTheme.colorScheme
    val (container, content, secondaryContent) = when (emphasis) {
        ChipEmphasis.HIGH -> Triple(scheme.primary, scheme.onPrimary, scheme.onPrimary)
        ChipEmphasis.MEDIUM -> Triple(null, scheme.onSurface, scheme.onSurfaceVariant)
        ChipEmphasis.TERTIARY -> Triple(scheme.tertiaryContainer, scheme.onTertiaryContainer, scheme.onTertiaryContainer)
        ChipEmphasis.ERROR -> Triple(scheme.errorContainer, scheme.onErrorContainer, scheme.onErrorContainer)
    }
    InfoCard(
        transformationSpec,
        transformed = transformed,
        modifier = modifier.heightIn(min = ButtonDefaults.Height),
        containerColor = container,
        shape = ButtonDefaults.shape,
        contentPadding = ButtonDefaults.ContentPadding,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (leadingContent != null) {
                leadingContent()
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                ChipHeadline(
                    label,
                    if (hasSecondaryLabel || marqueeHeadline) 1 else 2,
                    centered,
                    headlineBadges,
                    contentColor = headlineColor.takeOrElse { content },
                )
                if (secondaryLabelContent != null) {
                    Row(Modifier.fillMaxWidth()) { secondaryLabelContent() }
                } else if (secondaryLabelBadges.isNotEmpty()) {
                    ChipSecondaryBadges(secondaryLabelBadges, secondaryLabelStyle)
                } else if (secondaryLabel != null) {
                    val style = secondaryLabelStyle ?: ChipText.subtitle
                    AutoMarqueeText(secondaryLabel, color = secondaryContent, style = style, maxLines = 3)
                }
            }
        }
    }
}

@Composable
internal fun ChipSecondaryBadges(
    badges: List<String>,
    style: TextStyle? = null,
    leading: (@Composable (TextStyle) -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val topicTags = leading != null
    ChipHeadline(
        label = "",
        maxLines = 1,
        centered = false,
        badges = badges,
        contentColor = scheme.onSurfaceVariant,
        badgeContainerColor = if (topicTags) scheme.secondaryContainer else scheme.surfaceContainerHigh,
        badgeContentColor = if (topicTags) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
        badgeStyle = style ?: MaterialTheme.typography.postMetadataStyle,
        badgeHorizontalPadding = 3.dp,
        badgeVerticalPadding = if (topicTags) 1.dp else 1.5.dp,
        badgeShape = MaterialTheme.shapes.small,
        leading = leading,
    )
}

@Composable
private fun ChipHeadline(
    label: String,
    maxLines: Int,
    centered: Boolean,
    badges: List<String>,
    contentColor: Color = Color.Unspecified,
    badgeContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    badgeStyle: TextStyle = MaterialTheme.typography.labelSmall,
    badgeHorizontalPadding: Dp = 2.dp,
    badgeVerticalPadding: Dp = 0.dp,
    badgeShape: Shape = ButtonDefaults.shape,
    leading: (@Composable (TextStyle) -> Unit)? = null,
) {
    if (badges.isEmpty() && leading == null) {
        AutoMarqueeText(
            text = label,
            color = contentColor,
            style = ChipText.title,
            maxLines = maxLines,
            modifier = if (centered) Modifier.fillMaxWidth() else Modifier,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        )
        return
    }
    val automatic = AppPreferences.marqueeEnabled && !LocalReduceMotion.current
    val row = Modifier.fillMaxWidth().marqueeViewport(automatic)
    // The category and tags share a single text line. Avoid an intrinsic pass per label.
    val topicTags = leading != null
    val badgeHeight = with(LocalDensity.current) { badgeStyle.lineHeight.toDp() + badgeVerticalPadding * 2 }
    val labels = if (topicTags) {
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .height(badgeHeight)
    } else {
        row
    }
    Row(
        modifier = labels,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (label.isNotEmpty()) {
            Text(label, color = contentColor, style = ChipText.title)
        }
        leading?.invoke(badgeStyle)
        badges.forEach { badge ->
            BarLabel(
                modifier = if (topicTags) Modifier.height(badgeHeight) else Modifier,
                containerColor = badgeContainerColor,
                horizontalPadding = badgeHorizontalPadding,
                verticalPadding = if (topicTags) 0.dp else badgeVerticalPadding,
                shape = badgeShape,
            ) {
                Text(
                    text = badge,
                    color = badgeContentColor,
                    style = badgeStyle,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}
