package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight

data class DialogAction(
    val icon: ImageVector,
    val label: String,
    val secondaryText: String? = null,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val dismissOnAction: Boolean = true,
    val onClick: () -> Unit,
)

@Composable
fun LongPressMenuPage(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: ImageVector = Icons.Rounded.MoreHoriz,
    content: TransformingLazyColumnScope.(TransformationSpec) -> Unit,
) {
    val spec = rememberListTransformationSpec()
    AlertDialog(
        visible = true,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        transformationSpec = spec,
        verticalArrangement = DialogVerticalArrangement,
        contentPadding = { dialogStackPadding(it) },
        icon = { DialogIcon(icon) },
        title = { AutoMarqueeText(title, maxLines = 2) },
        text = message?.takeIf { it.isNotBlank() }?.let { { AutoMarqueeText(it, maxLines = 2) } },
    ) {
        content(spec)
    }
}

@Composable
fun TransformingLazyColumnItemScope.LongPressMenuButton(
    transformationSpec: TransformationSpec,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryText: String? = null,
    destructive: Boolean = false,
    enabled: Boolean = true,
) {
    val round = LocalConfiguration.current.isScreenRound
    Button(
        enabled = enabled,
        onClick = onClick,
        modifier = modifier.fillMaxWidth().then(
            if (round) Modifier.transformedHeight(this, transformationSpec) else Modifier,
        ),
        transformation = if (round) SurfaceTransformation(transformationSpec) else null,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
            )
        },
        secondaryLabel = secondaryText?.takeIf { it.isNotBlank() }?.let { text ->
            { AutoMarqueeText(text, maxLines = 1, style = ChipText.subtitle) }
        },
        colors = if (destructive) {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                secondaryContentColor = MaterialTheme.colorScheme.onErrorContainer,
                iconColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        } else {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                secondaryContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                iconColor = MaterialTheme.colorScheme.onSurface,
            )
        },
    ) {
        AutoMarqueeText(label, style = ChipText.title)
    }
}

@Composable
fun ActionMenu(
    visible: Boolean,
    title: String,
    actions: List<DialogAction>,
    onDismiss: () -> Unit,
    showSecondaryText: Boolean = false,
    quickActions: (@Composable (afterClose: (() -> Unit) -> Unit) -> Unit)? = null,
) {
    if (!visible) return
    val exit = key(visible) {
        rememberDialogExit(onDismissRequest = onDismiss, onConfirm = onDismiss)
    }
    LongPressMenuPage(
        title = title,
        onDismissRequest = exit.cancel,
        modifier = exit.modifier,
    ) { spec ->
        if (quickActions != null) {
            item(key = "quick-actions") { quickActions(exit.afterClose) }
        }
        actions.forEachIndexed { index, action ->
            item(key = "action-$index-${action.label}") {
                LongPressMenuButton(
                    transformationSpec = spec,
                    icon = action.icon,
                    label = action.label,
                    secondaryText = action.secondaryText.takeIf { showSecondaryText },
                    modifier = if (!showSecondaryText && !action.secondaryText.isNullOrBlank()) {
                        // Keep the description available to screen readers.
                        Modifier.semantics { onClick(label = action.secondaryText, action = null) }
                    } else Modifier,
                    destructive = action.destructive,
                    enabled = action.enabled && !exit.isClosing(),
                    onClick = {
                        if (action.dismissOnAction) exit.afterClose(action.onClick)
                        else if (!exit.isClosing()) action.onClick()
                    },
                )
            }
        }
    }
}
