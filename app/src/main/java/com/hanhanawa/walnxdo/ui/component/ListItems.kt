package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonColors
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight

// Author: Hanhan_awa

@Composable
fun TransformingLazyColumnItemScope.PageHeader(
    transformationSpec: TransformationSpec,
    title: String,
) {
    if (LocalTimeOptions.current.mode == "title") {
        Box(Modifier.fillMaxWidth())
        return
    }
    val defaults = ListHeaderDefaults.ContentPadding
    ListHeader(
        modifier = Modifier.fillMaxWidth()
            .transformedHeight(this, transformationSpec)
            .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
        transformation = SurfaceTransformation(transformationSpec),
        contentPadding = PaddingValues(
            top = defaults.calculateTopPadding(),
            bottom = defaults.calculateBottomPadding(),
        ),
    ) {
        AutoMarqueeText(title, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
fun TransformingLazyColumnItemScope.SectionHeader(
    transformationSpec: TransformationSpec,
    title: String,
    modifier: Modifier = Modifier,
) {
    RefreshItem(transformationSpec) {
        ListSubHeader(
            modifier = Modifier.fillMaxWidth(),
            transformation = SurfaceTransformation(transformationSpec),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AutoMarqueeText(title, modifier.fillMaxWidth(), maxLines = 2, textAlign = TextAlign.Center)
            }
        }
    }
}

fun Modifier.compactRow(compact: Boolean): Modifier = if (compact) heightIn(min = 48.dp) else this

@Composable
fun TransformingLazyColumnItemScope.ActionButton(
    transformationSpec: TransformationSpec,
    icon: ImageVector? = null,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    secondaryText: String? = null,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    compact: Boolean = false,
    largeIcon: Boolean = false,
    isLoading: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    iconContent: (@Composable BoxScope.() -> Unit)? = null,
) {
    RefreshItem(transformationSpec, Modifier.minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)) {
        ActionButton(
            icon, label, onClick,
            enabled = enabled,
            secondaryText = secondaryText,
            colors = colors,
            compact = compact,
            largeIcon = largeIcon,
            isLoading = isLoading,
            onLongClick = onLongClick,
            onLongClickLabel = onLongClickLabel,
            iconContent = iconContent,
            transformation = SurfaceTransformation(transformationSpec),
        )
    }
}

@Composable
fun ActionButton(
    icon: ImageVector?,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    secondaryText: String? = null,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(),
    compact: Boolean = false,
    largeIcon: Boolean = false,
    isLoading: Boolean = false,
    transformation: SurfaceTransformation? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    iconContent: (@Composable BoxScope.() -> Unit)? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        onLongClick = onLongClick,
        onLongClickLabel = onLongClickLabel,
        modifier = modifier.fillMaxWidth().compactRow(compact),
        transformation = transformation,
        colors = colors,
        contentPadding = if (largeIcon) ButtonDefaults.ButtonWithLargeIconContentPadding else ButtonDefaults.ContentPadding,
        icon = iconContent ?: icon?.let {
            {
                if (isLoading) {
                    LoadingIndicator(Modifier.size(ButtonDefaults.IconSize))
                } else {
                    Icon(
                        it,
                        contentDescription = null,
                        modifier = Modifier.size(if (largeIcon) ButtonDefaults.LargeIconSize else ButtonDefaults.IconSize),
                    )
                }
            }
        },
        secondaryLabel = secondaryText?.let { text -> { AutoMarqueeText(text, maxLines = 2) } },
    ) { AutoMarqueeText(label) }
}

@Composable
fun BarLabel(
    modifier: Modifier = Modifier,
    containerColor: Color,
    shape: Shape = ButtonDefaults.shape,
    horizontalPadding: Dp = 4.dp,
    verticalPadding: Dp = 0.dp,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = contentAlignment,
        content = content,
    )
}

@Composable
fun Badge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.tertiary,
    contentColor: Color = MaterialTheme.colorScheme.onTertiary,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.labelSmall,
    horizontalPadding: Dp = 4.dp,
    verticalPadding: Dp = 0.dp,
    shape: Shape = ButtonDefaults.shape,
) {
    BarLabel(
        modifier = modifier,
        containerColor = containerColor,
        shape = shape,
        horizontalPadding = horizontalPadding,
        verticalPadding = verticalPadding,
    ) {
        AutoMarqueeText(text, color = contentColor, style = style, textAlign = TextAlign.Center)
    }
}

@Composable
fun CountBadge(
    count: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    AutoMarqueeText(
        text = count.toString(),
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
        textAlign = TextAlign.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    )
}

@Composable
fun TransformingLazyColumnItemScope.EmptyState(
    transformationSpec: TransformationSpec,
    icon: ImageVector,
    text: String,
    hint: String? = null,
) {
    ScaledItem(
        transformationSpec = transformationSpec,
        content = {
            Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.LargeIconSize))
                Text(
                    text,
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                if (hint != null) {
                    Text(
                        hint,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 8.dp, end = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        },
    )
}

fun TransformingLazyColumnScope.groupGap(key: Any) {
    item(key = key, contentType = "wear-group-gap") { Box(Modifier) }
}

@Composable
fun TransformingLazyColumnItemScope.ScaledItem(
    modifier: Modifier = Modifier,
    transformationSpec: TransformationSpec,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = Modifier.graphicsLayer {
            with(transformationSpec) { applyContainerTransformation(scrollProgress) }
        }.then(modifier.fillMaxWidth().transformedHeight(this, transformationSpec)).graphicsLayer {
            with(transformationSpec) { applyContentTransformation(scrollProgress) }
        },
        content = content,
    )
}
