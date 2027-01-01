package com.hanhanawa.walnxdo.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.platform.LocalFocusManager
import androidx.wear.compose.foundation.LocalScreenIsActive
import android.util.DisplayMetrics
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.touchTargetAwareSize
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.navigation.PageBackHandler

enum class ComposeCircleActionStyle { Tonal, Primary, Default }

data class ComposeCircleAction(
    val icon: ImageVector,
    val label: String,
    val style: ComposeCircleActionStyle = ComposeCircleActionStyle.Tonal,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

@Composable
internal fun rememberFloatingBarGeometry(): FloatingBarGeometry {
    val size = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val round = configuration.isScreenRound
    val deviceDensity = configuration.densityDpi.toFloat() / DisplayMetrics.DENSITY_DEFAULT
    val inset = WindowInsets.safeDrawing.getBottom(density)
    return remember(size, density.density, deviceDensity, round, inset) {
        floatingBarGeometry(size.width, size.height, density.density, deviceDensity, round, inset)
    }
}

@Composable
internal fun ComposeFloatingActionBar(
    visible: Boolean,
    actions: List<ComposeCircleAction>,
    modifier: Modifier = Modifier,
    geometry: FloatingBarGeometry = rememberFloatingBarGeometry(),
    hiddenContentVisible: Boolean = true,
    hiddenContent: (@Composable (settled: Boolean) -> Unit)? = null,
) {
    val barDensity = Density(geometry.density, LocalDensity.current.fontScale)
    val slideDistance = with(barDensity) { 16.dp.roundToPx() }
    val reduceMotion = LocalReduceMotion.current
    val active = LocalScreenIsActive.current
    val visibility = remember { MutableTransitionState(visible) }
    val alternate = remember { MutableTransitionState(false) }
    // The buttons and the pill share a touch area. Only one can be active.
    visibility.targetState = visible && alternate.isIdle && !alternate.currentState
    alternate.targetState = hiddenContent != null && hiddenContentVisible && !visible &&
        visibility.isIdle && !visibility.currentState
    val enter = slideInVertically(
        animationSpec = if (reduceMotion) snap() else tween(220),
        initialOffsetY = { it + slideDistance },
    ) + fadeIn(animationSpec = if (reduceMotion) snap() else tween(180)) +
        scaleIn(animationSpec = if (reduceMotion) snap() else tween(220), initialScale = 0.72f)
    val exit = slideOutVertically(
        animationSpec = if (reduceMotion) snap() else tween(160),
        targetOffsetY = { it + slideDistance },
    ) + fadeOut(animationSpec = if (reduceMotion) snap() else tween(160)) +
        scaleOut(animationSpec = if (reduceMotion) snap() else tween(160), targetScale = 0.72f)
    CompositionLocalProvider(LocalDensity provides barDensity) {
        val barModifier = modifier.padding(bottom = with(barDensity) { geometry.bottomPx.toDp() })
        val pillWidth = with(barDensity) { geometry.pillWidthPx.toDp() }
        if (hiddenContent != null) {
            AnimatedVisibility(alternate, barModifier.widthIn(max = pillWidth), enter, exit) {
                hiddenContent(active && alternate.isIdle && alternate.currentState && alternate.targetState)
            }
        }
        AnimatedVisibility(visibility, barModifier, enter, exit) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(with(barDensity) { geometry.gapPx.toDp() }),
            ) {
                val buttonSize = with(barDensity) { geometry.buttonPx.toDp() }
                val iconSize = IconButtonDefaults.iconSizeFor(buttonSize)
                val touchSize = with(barDensity) { geometry.touchPx.toDp() }
                actions.forEach { action ->
                    Box(Modifier.size(touchSize), contentAlignment = Alignment.Center) {
                        FloatingActionButton(action, buttonSize, iconSize, enabled = active && visible && visibility.targetState)
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingActionButton(action: ComposeCircleAction, buttonSize: Dp, iconSize: Dp, enabled: Boolean) {
    // Disable taps during exit without changing the button colors.
    val click: () -> Unit = { if (enabled) action.onClick() }
    val buttonModifier = Modifier.touchTargetAwareSize(buttonSize)
    val shape = IconButtonDefaults.animatedShapes()
    val content: @Composable BoxScope.() -> Unit = {
        Icon(action.icon, contentDescription = action.label, modifier = Modifier.size(iconSize))
    }
    when (action.style) {
        ComposeCircleActionStyle.Tonal -> FilledTonalIconButton(
            onClick = click, enabled = action.enabled, modifier = buttonModifier, shapes = shape, content = content,
        )
        ComposeCircleActionStyle.Primary -> FilledIconButton(
            onClick = click, enabled = action.enabled, modifier = buttonModifier, shapes = shape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            content = content,
        )
        ComposeCircleActionStyle.Default -> FilledIconButton(
            onClick = click, enabled = action.enabled, modifier = buttonModifier, shapes = shape, content = content,
        )
    }
}

@Composable
internal fun ReadingReturnChip(label: String, onClick: () -> Unit) {
    CompactChipButton(
        label = stringResource(R.string.return_to_reading_position, label),
        onClick = onClick,
        horizontalPadding = 12.dp,
        emphasis = ChipEmphasis.HIGH,
        reserveTouchTarget = true,
    )
}

// Removing the quote keeps the reply target.
@Composable
internal fun EditorTargetHeader(
    icon: ImageVector,
    label: String,
    clearLabel: String,
    onClear: () -> Unit,
    clearIcon: ImageVector = Icons.Rounded.Close,
    summary: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ButtonDefaults.shape)
            .background(scheme.surfaceContainer)
            .padding(horizontal = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = scheme.primary,
            )
            AutoMarqueeText(
                text = label,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                color = scheme.primary,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            )
            IconButton(onClick = onClear, modifier = Modifier.touchTargetAwareSize(48.dp)) {
                Icon(imageVector = clearIcon, contentDescription = clearLabel, modifier = Modifier.size(20.dp))
            }
        }
        summary?.invoke()
    }
}

// Align tall previews to the top of the visible list.
@Composable
internal fun rememberEditorListState(preview: Boolean, inputIndex: Int = 0): TransformingLazyColumnState {
    val state = rememberTransformingLazyColumnState()
    val reduced = LocalReduceMotion.current
    LaunchedEffect(preview, inputIndex) {
        if (!preview) return@LaunchedEffect
        withFrameNanos { }
        if (state.layoutInfo.visibleItems.none { it.index == inputIndex }) {
            if (reduced) state.scrollToItem(inputIndex, 0) else state.animateScrollToItem(inputIndex)
            withFrameNanos { }
        }
        val layout = state.layoutInfo
        val item = layout.visibleItems.firstOrNull { it.index == inputIndex } ?: return@LaunchedEffect
        val delta = (item.offset - layout.beforeContentPadding).toFloat()
        if (reduced) state.scrollBy(delta) else state.animateScrollBy(delta, tween(180))
    }
    return state
}

@Composable
internal fun rememberEditorBack(
    preview: Boolean,
    dirty: Boolean,
    onEdit: () -> Unit,
    onExit: () -> Unit,
): () -> Unit {
    var confirmDiscard by remember { mutableStateOf(false) }
    val back: () -> Unit = {
        when {
            preview -> onEdit()
            dirty -> confirmDiscard = true
            else -> onExit()
        }
    }
    PageBackHandler(preview || dirty, back)
    ConfirmDialog(
        visible = confirmDiscard,
        title = stringResource(R.string.editor_discard_title),
        message = stringResource(R.string.editor_discard_message),
        destructive = true,
        onDismiss = { confirmDiscard = false },
        onConfirm = {
            confirmDiscard = false
            onExit()
        },
    )
    return back
}

@Composable
internal fun editorHeight(preferred: Dp): Dp {
    val density = LocalDensity.current
    val ime = WindowInsets.ime.getBottom(density)
    val available = currentViewportSize().height - with(density) { ime.toDp() }
    val minimum = with(density) {
        MaterialTheme.typography.titleMedium.lineHeight.toDp() +
            MaterialTheme.typography.bodyMedium.lineHeight.toDp() + 30.dp
    }
    return minOf(preferred * density.fontScale.coerceAtLeast(1f), available * 0.7f).coerceAtLeast(minimum)
}

internal var TextFieldState.draftText: String
    get() = text.toString()
    set(value) = setTextAndPlaceCursorAtEnd(value)

internal fun TextFieldState.appendMarkdownBlock(snippet: String) = edit {
    if (length > 0 && originalText.last() != '\n') append('\n')
    append(snippet)
    if (!snippet.endsWith('\n')) append('\n')
    placeCursorAtEnd()
}

fun TransformingLazyColumnScope.composeEditorPanel(
    transformationSpec: TransformationSpec,
    input: TextFieldState,
    preview: Boolean,
    onTogglePreview: () -> Unit,
    onSend: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    title: String? = null,
    placeholder: String? = null,
    inputHeight: Dp = 104.dp,
    focusRequester: FocusRequester? = null,
    onInsertQuote: (() -> Unit)? = null,
    onOpenImage: (() -> Unit)? = null,
    imageLabel: String? = null,
    imageIcon: ImageVector = Icons.Rounded.AddPhotoAlternate,
    onOpenAttachment: (() -> Unit)? = null,
    attachmentLabel: String? = null,
    onOpenFormat: (() -> Unit)? = null,
    onPaste: (() -> Unit)? = null,
    onInsertNewline: (() -> Unit)? = null,
    onClearText: (() -> Unit)? = null,
    pendingAttachment: (@Composable () -> Unit)? = null,
) {
    // Limit only the editor height. The list scrolls the preview.
    val panelModifier = modifier.fillMaxWidth()
    item(key = "compose-input") {
        ScaledItem(transformationSpec = transformationSpec) {
            val reduced = LocalReduceMotion.current
            val focus = LocalFocusManager.current
            LaunchedEffect(preview) { if (preview) focus.clearFocus() }
            AnimatedContent(
                targetState = preview,
                transitionSpec = {
                    if (reduced) (EnterTransition.None togetherWith ExitTransition.None).using(null)
                    else (fadeIn(tween(140, delayMillis = 40)) togetherWith fadeOut(tween(100)))
                        .using(SizeTransform { _, _ -> tween(180) })
                },
                contentAlignment = Alignment.TopCenter,
                label = "editor-preview",
            ) { showingPreview ->
                ComposeInputCard(
                    input = input,
                    preview = showingPreview,
                    onSend = onSend?.takeUnless { preview },
                    title = title ?: stringResource(R.string.composer_default_title),
                    placeholder = placeholder ?: stringResource(R.string.composer_placeholder),
                    focusRequester = focusRequester,
                    modifier = if (showingPreview) panelModifier else panelModifier.height(editorHeight(inputHeight)),
                )
            }
        }
    }
    if (pendingAttachment != null) {
        item(key = "compose-attachment") {
            ScaledItem(transformationSpec = transformationSpec) { pendingAttachment() }
        }
    }
    editorActions(
        spec = transformationSpec,
        preview = preview,
        onTogglePreview = onTogglePreview,
        onInsertQuote = onInsertQuote,
        onOpenImage = onOpenImage,
        imageLabel = imageLabel,
        imageIcon = imageIcon,
        onOpenAttachment = onOpenAttachment,
        attachmentLabel = attachmentLabel,
        onOpenFormat = onOpenFormat,
        onPaste = onPaste,
        onInsertNewline = onInsertNewline,
        onClearText = onClearText,
    )
}

@Composable
internal fun TransformingLazyColumnItemScope.EditorActionRow(
    spec: TransformationSpec,
    vararg buttons: IconAction?,
) {
    val actions = buttons.filterNotNull()
    val stacked = actions.size == 3
    val gap = ScreenListDefaults.FormItemSpacing
    ScaledItem(
        transformationSpec = spec,
        modifier = Modifier.minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val height = if (stacked) (maxWidth - gap * 2) / 3 else ButtonDefaults.Height
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                actions.forEach { action ->
                    FilledTonalButton(
                        onClick = action.onClick,
                        enabled = action.enabled,
                        modifier = Modifier.weight(1f).heightIn(min = height),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = if (actions.size == 1) ButtonDefaults.ContentPadding else PaddingValues(4.dp),
                        colors = if (action.primary) ButtonDefaults.filledVariantButtonColors() else ButtonDefaults.filledTonalButtonColors(),
                    ) {
                        if (stacked) {
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(action.icon, null, Modifier.size(20.dp))
                                AutoMarqueeText(action.label, style = MaterialTheme.typography.labelSmall)
                            }
                            return@FilledTonalButton
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(action.icon, null, Modifier.size(18.dp))
                            AutoMarqueeText(
                                text = action.label,
                                modifier = Modifier.weight(1f, fill = false),
                                style = if (actions.size == 1) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun TransformingLazyColumnScope.editorActions(
    spec: TransformationSpec,
    preview: Boolean,
    onTogglePreview: () -> Unit,
    onOpenImage: (() -> Unit)?,
    onOpenAttachment: (() -> Unit)?,
    attachmentLabel: String?,
    onOpenFormat: (() -> Unit)?,
    onInsertQuote: (() -> Unit)? = null,
    imageLabel: String? = null,
    imageIcon: ImageVector = Icons.Rounded.AddPhotoAlternate,
    onPaste: (() -> Unit)? = null,
    onInsertNewline: (() -> Unit)? = null,
    onClearText: (() -> Unit)? = null,
) {
    item(key = "editor-tools") {
        EditorActionRow(
            spec,
            onInsertQuote?.let { IconAction(Icons.Rounded.FormatQuote, stringResource(R.string.editor_quote), it) }
                ?: onOpenFormat?.let { IconAction(Icons.Rounded.FormatSize, stringResource(R.string.composer_format), it) },
            IconAction(
                icon = if (preview) Icons.Rounded.Edit else Icons.Rounded.Visibility,
                label = stringResource(if (preview) R.string.editor_edit else R.string.editor_preview),
                onClick = onTogglePreview,
                primary = true,
            ),
            onOpenImage?.let { IconAction(imageIcon, imageLabel ?: stringResource(R.string.media_image), it) },
        )
    }
    fun clipboardRow() {
        if (onPaste == null && onInsertNewline == null) return
        item(key = "editor-paste-newline") {
            EditorActionRow(
                spec,
                onPaste?.let { IconAction(Icons.Rounded.ContentPaste, stringResource(R.string.editor_paste), it) },
                onInsertNewline?.let { IconAction(Icons.AutoMirrored.Rounded.KeyboardReturn, stringResource(R.string.editor_newline), it) },
            )
        }
    }
    if (onOpenAttachment != null) {
        item(key = "editor-attachment") {
            val label = attachmentLabel ?: stringResource(R.string.media_attachment)
            EditorActionRow(spec, IconAction(Icons.Rounded.AttachFile, label, onOpenAttachment))
        }
        clipboardRow()
    }
    if (onInsertQuote != null && onOpenFormat != null) {
        item(key = "editor-format") {
            EditorActionRow(spec, IconAction(Icons.Rounded.FormatSize, stringResource(R.string.composer_format), onOpenFormat))
        }
    }
    if (onOpenAttachment == null) clipboardRow()
    if (onClearText != null) {
        item(key = "editor-clear") {
            EditorActionRow(spec, IconAction(Icons.Rounded.DeleteSweep, stringResource(R.string.action_clear), onClearText))
        }
    }
}

@Composable
fun ComposeInputCard(
    input: TextFieldState,
    preview: Boolean,
    modifier: Modifier = Modifier,
    onSend: (() -> Unit)? = null,
    title: String? = null,
    placeholder: String? = null,
    focusRequester: FocusRequester? = null,
    singleLine: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val resolvedTitle = title ?: stringResource(R.string.composer_default_title)
    val resolvedPlaceholder = placeholder ?: stringResource(R.string.composer_placeholder)
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(scheme.surfaceContainer),
    ) {
        Column(
            modifier = (if (preview) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
                .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AutoMarqueeText(
                    text = if (preview) stringResource(R.string.editor_preview) else resolvedTitle,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                )
            }
            Spacer(Modifier.height(6.dp))
            if (preview) {
                val emptyPreviewText = stringResource(R.string.editor_preview_empty)
                WearHtmlContent(
                    markdown = input.draftText.ifBlank { emptyPreviewText },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                BasicTextField(
                    state = input,
                    lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .then(
                            if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier,
                        ),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
                    cursorBrush = SolidColor(scheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = when {
                        singleLine -> ImeAction.Next
                        onSend != null -> ImeAction.Send
                        else -> ImeAction.Default
                    }),
                    onKeyboardAction = { defaultAction -> (onSend ?: defaultAction)() },
                    decorator = { innerField ->
                        Box(Modifier.fillMaxSize()) {
                            if (input.text.isEmpty()) {
                                AutoMarqueeText(
                                    text = resolvedPlaceholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                            innerField()
                        }
                    },
                )
            }
        }
    }
}
