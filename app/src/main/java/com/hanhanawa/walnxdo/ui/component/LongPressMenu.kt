package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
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
    content: TransformingLazyColumnScope.(TransformationSpec) -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val round = LocalConfiguration.current.isScreenRound
    val transformationSpec = rememberListTransformationSpec()
    val showTime = LocalTimeOptions.current.mode != "hidden"

    Dialog(
        visible = true,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        ScreenScaffold(
            timeText = { if (showTime) TimeText(forceTime = true) },
            scrollState = listState,
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        ) { contentPadding ->
            TransformingLazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize(),
                rotaryScrollableBehavior = RotaryScrollableDefaults.behavior(listState),
            ) {
                item(key = "long-press-menu-header") {
                    ListHeader(
                        modifier = Modifier.fillMaxWidth().then(
                            if (round) Modifier.transformedHeight(this, transformationSpec) else Modifier,
                        ),
                        transformation = if (round) SurfaceTransformation(transformationSpec) else null,
                    ) {
                        AutoMarqueeText(
                            text = title,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                }
                if (!message.isNullOrBlank()) {
                    item(key = "long-press-menu-context") {
                        AutoMarqueeText(
                            text = message,
                            modifier = Modifier.fillMaxWidth().then(
                                if (round) Modifier.transformedHeight(this, transformationSpec) else Modifier,
                            ).padding(horizontal = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                }
                content(transformationSpec)
                item(key = "long-press-menu-bottom-space") { Spacer(Modifier.height(24.dp)) }
            }
        }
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
            { AutoMarqueeText(text, maxLines = 1) }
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
                secondaryContentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.onSurface,
            )
        },
    ) {
        AutoMarqueeText(label)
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
