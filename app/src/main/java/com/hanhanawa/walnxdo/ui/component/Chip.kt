package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.LocalContentColor
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec

// Author: Hanhan_awa

enum class ChipEmphasis { HIGH, MEDIUM, ERROR }

object ChipFlowDefaults {
    val HorizontalSpacing = 4.dp
    val VerticalSpacing = 2.dp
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
        ChipEmphasis.ERROR -> scheme.errorContainer
    }
    val contentColor = when (emphasis) {
        ChipEmphasis.HIGH -> scheme.onPrimary
        ChipEmphasis.MEDIUM -> scheme.onSecondaryContainer
        ChipEmphasis.ERROR -> scheme.onErrorContainer
    }
    val interactionModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            enabled = enabled,
            role = Role.Button,
            onLongClickLabel = onLongClickLabel,
            onLongClick = onLongClick,
            onClick = onClick,
        )
    } else {
        Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    }
    Box(
        modifier = modifier
            // Reserve the touch area before centering the visible pill.
            .then(
                if (reserveTouchTarget) interactionModifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .wrapContentHeight()
                else Modifier,
            )
            .defaultMinSize(minWidth = minWidth)
            .heightIn(min = height)
            .clip(ButtonDefaults.shape)
            .background(if (enabled) containerColor else scheme.surfaceContainerLow)
            .then(if (reserveTouchTarget) Modifier else interactionModifier)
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
    val interactionModifier = Modifier.combinedClickable(
        enabled = enabled,
        role = Role.Button,
        onClickLabel = onClickLabel,
        onLongClickLabel = onLongClickLabel,
        onLongClick = onLongClick,
        onClick = onClick,
    )
    Row(
        modifier = modifier
            .then(
                if (reserveTouchTarget) {
                    interactionModifier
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
            .then(if (reserveTouchTarget) Modifier else interactionModifier)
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
    leadingContent: (@Composable RowScope.() -> Unit)? = null,
    secondaryLabelContent: (@Composable RowScope.() -> Unit)? = null,
    transformed: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val hasSecondaryLabel = secondaryLabel != null || secondaryLabelContent != null || secondaryLabelBadges.isNotEmpty()
    val centered = icon == null && !hasSecondaryLabel
    if (onClick != null) {
        RefreshItem(transformationSpec, modifier.minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)) {
            Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                transformation = SurfaceTransformation(transformationSpec),
                colors = when (emphasis) {
                    ChipEmphasis.HIGH -> ButtonDefaults.buttonColors()

                    ChipEmphasis.MEDIUM -> ButtonDefaults.filledTonalButtonColors()

                    ChipEmphasis.ERROR -> ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        secondaryContentColor = MaterialTheme.colorScheme.onErrorContainer,
                        iconColor = MaterialTheme.colorScheme.onErrorContainer,
                    )
                },
                icon = icon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize)) } },
                secondaryLabel = if (secondaryLabelContent != null) {
                    secondaryLabelContent
                } else if (secondaryLabelBadges.isNotEmpty()) {
                    { ChipSecondaryBadges(secondaryLabelBadges, secondaryLabelStyle) }
                } else secondaryLabel?.let { text ->
                    { AutoMarqueeText(text, style = secondaryLabelStyle ?: LocalTextStyle.current, maxLines = 2) }
                },
            ) {
                ChipHeadline(label, 1, centered, headlineBadges)
            }
        }
        return
    }

    val scheme = MaterialTheme.colorScheme
    val (container, content, secondaryContent) = when (emphasis) {
        ChipEmphasis.HIGH -> Triple(scheme.primary, scheme.onPrimary, scheme.onPrimary)
        ChipEmphasis.MEDIUM -> Triple(null, scheme.onSurface, scheme.onSurfaceVariant)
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
            Column(Modifier.weight(1f)) {
                ChipHeadline(
                    label,
                    if (hasSecondaryLabel || marqueeHeadline) 1 else 2,
                    centered,
                    headlineBadges,
                    contentColor = content,
                    style = MaterialTheme.typography.labelMedium,
                )
                if (secondaryLabelContent != null) {
                    Row(Modifier.fillMaxWidth()) { secondaryLabelContent() }
                } else if (secondaryLabelBadges.isNotEmpty()) {
                    ChipSecondaryBadges(secondaryLabelBadges, secondaryLabelStyle)
                } else if (secondaryLabel != null) {
                    val style = secondaryLabelStyle ?: MaterialTheme.typography.labelSmall
                    AutoMarqueeText(secondaryLabel, color = secondaryContent, style = style, maxLines = 3)
                }
            }
        }
    }
}

@Composable
internal fun ChipSecondaryBadges(badges: List<String>, style: TextStyle? = null) {
    val scheme = MaterialTheme.colorScheme
    ChipHeadline(
        label = "",
        maxLines = 1,
        centered = false,
        badges = badges,
        contentColor = scheme.onSurfaceVariant,
        badgeContainerColor = scheme.surfaceContainerHigh,
        badgeContentColor = scheme.onSurfaceVariant,
        badgeStyle = style ?: MaterialTheme.typography.postMetadataStyle,
        badgeHorizontalPadding = 4.5.dp,
        badgeVerticalPadding = 1.5.dp,
        badgeShape = MaterialTheme.shapes.small,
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
    style: TextStyle = LocalTextStyle.current,
) {
    if (badges.isEmpty()) {
        AutoMarqueeText(
            text = label,
            color = contentColor,
            style = style,
            maxLines = maxLines,
            modifier = if (centered) Modifier.fillMaxWidth() else Modifier,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        )
        return
    }
    val scroll = if (LocalReduceMotion.current) {
        Modifier.horizontalScroll(rememberScrollState())
    } else Modifier.autoMarquee()
    Row(
        modifier = Modifier.fillMaxWidth().then(scroll),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (label.isNotEmpty()) {
            Text(label, color = contentColor, style = style)
        }
        badges.forEach { badge ->
            Badge(
                badge,
                containerColor = badgeContainerColor,
                contentColor = badgeContentColor,
                style = badgeStyle,
                horizontalPadding = badgeHorizontalPadding,
                verticalPadding = badgeVerticalPadding,
                shape = badgeShape,
            )
        }
    }
}
