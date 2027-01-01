package com.hanhanawa.walnxdo.ui.component

import androidx.wear.compose.foundation.lazy.TransformingLazyColumnFirstLayoutItemProvider
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnFirstLayoutItemProvider.ItemEdge
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnFirstLayoutItemProvider.ItemInfo
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ProgressIndicatorDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScreenScaffoldDefaults
import androidx.wear.compose.material3.lazy.ResponsiveTransformationSpec
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.TransformationVariableSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import kotlinx.coroutines.launch

// Author: Hanhan_awa

object ScreenListDefaults {
    val ItemSpacing = 4.dp
    val FormItemSpacing = 6.dp
}

@Composable
internal fun currentViewportSize(): DpSize {
    val pixels = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { DpSize(pixels.width.toDp(), pixels.height.toDp()) }
}

const val RoundContentWidthFraction = 0.76f
const val SquareContentWidthFraction = 0.86f

@Composable
fun screenContentWidthFraction(): Float =
    if (LocalConfiguration.current.isScreenRound) RoundContentWidthFraction else SquareContentWidthFraction

@Composable
fun screenContentWidth(): Dp =
    currentViewportSize().width * screenContentWidthFraction()

val LocalListFocus = compositionLocalOf<FocusRequester?> { null }
internal val LocalScreenListState = compositionLocalOf<TransformingLazyColumnState?> { null }

// Anchor the card's bottom edge while its content collapses.
internal class PostResizeAnchor(private val state: TransformingLazyColumnState) :
    TransformingLazyColumnFirstLayoutItemProvider {
    private var held: ItemInfo? = null
    private var once = false

    fun start(key: String, animated: Boolean) {
        val item = state.layoutInfo.visibleItems.firstOrNull { it.key == key } ?: return
        held = ItemInfo(
            index = item.index, key = item.key, itemEdge = ItemEdge.End,
            offset = item.offset + item.transformedHeight,
        )
        once = !animated
    }

    fun release(key: String) {
        if (held?.key == key) held = null
    }

    override fun getFirstLayoutItem(centerItem: ItemInfo): ItemInfo {
        val anchor = held ?: return centerItem
        if (state.isScrollInProgress || state.layoutInfo.visibleItems.none { it.key == anchor.key }) {
            held = null
            return centerItem
        }
        if (once) held = null
        return anchor
    }
}

internal val LocalPostResize = compositionLocalOf<PostResizeAnchor?> { null }

val LocalPanelDismissals = compositionLocalOf { 0 }

val LocalPanelHosted = compositionLocalOf { false }

val LocalPanelPull = compositionLocalOf { mutableFloatStateOf(0f) }

@Composable
fun ScreenList(
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    isRefreshing: Boolean = false,
    isBusy: Boolean = false,
    onBack: (() -> Unit)? = null,
    onConfirm: (() -> Unit)? = null,
    confirmLabel: String? = null,
    confirmIcon: ImageVector = Icons.Rounded.Check,
    confirmEnabled: Boolean = true,
    backToTop: Boolean = false,
    showEdgeButton: Boolean = true,
    onOpenPanel: (() -> Unit)? = null,
    hasOperationsPanel: Boolean = false,
    onClosePanel: (() -> Unit)? = null,
    closePanelOnPullDown: Boolean = false,
    onPanelOpening: (() -> Unit)? = null,
    onPanelClosing: (() -> Unit)? = null,
    closePanelRequested: Boolean = false,
    panelLabel: String? = null,
    itemSpacing: Dp = ScreenListDefaults.ItemSpacing,
    topContentPadding: Dp = 0.dp,
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
    timeText: (@Composable () -> Unit)? = null,
    pageTitle: String? = null,
    contentModifier: Modifier = Modifier,
    subPageTitle: String? = null,
    listContentPadding: ((PaddingValues) -> PaddingValues)? = null,
    edgeButtonSpacing: Dp = ScreenScaffoldDefaults.EdgeButtonSpacing,
    onEndReached: (() -> Unit)? = null,
    endIndex: Int? = null,
    content: TransformingLazyColumnScope.(TransformationSpec) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val hint = LocalHintState.current
    val hintPageActive = LocalHintPageActive.current
    val hintOwner = remember { Any() }
    val hintAmount = animatedHintAmount(hint?.visible == true && hintPageActive && !LocalPanelHosted.current)
    val timeOffset = Modifier.offset { IntOffset(0, (7.dp * hintAmount.value).roundToPx()) }
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val flingBehavior = ScrollableDefaults.flingBehavior()
    val behavior = RotaryScrollableDefaults.behavior(listState, flingBehavior)
    val rotaryBehavior = remember(listState, flingBehavior, density, configuration) { behavior }
    val transformationSpec = rememberListTransformationSpec()
    val pullOffset = remember { mutableFloatStateOf(0f) }
    val pullProgress = remember { mutableFloatStateOf(0f) }
    val reduceMotion = LocalReduceMotion.current
    val screenActive = LocalScreenIsActive.current
    AwaitPageResource(isLoading && screenActive, page = true)
    val awaitingContent = LocalPageLoad.current?.waiting == true
    val panelHosted = LocalPanelHosted.current
    var viewportHeight by remember { mutableFloatStateOf(1f) }
    var openingPanel by remember { mutableStateOf(false) }
    var closingPanel by remember { mutableStateOf(false) }
    var draggingPanel by remember { mutableStateOf(false) }
    val threshold = with(LocalDensity.current) { 48.dp.toPx() }
    val closeDirection = if (closePanelOnPullDown) 1f else -1f
    val currentOnClosePanel by rememberUpdatedState(onClosePanel)
    val closeProgress by animateFloatAsState(
        if (closingPanel) 1f else (closeDirection * pullProgress.floatValue * threshold / viewportHeight).coerceIn(0f, 1f),
        animationSpec = if (reduceMotion || draggingPanel || (closeDirection * pullProgress.floatValue > 0f && !closingPanel)) {
            snap()
        } else {
            MaterialTheme.motionScheme.fastSpatialSpec()
        },
    )
    LaunchedEffect(closingPanel, closeProgress, screenActive) {
        if (closingPanel && closeProgress == 1f && screenActive) currentOnClosePanel?.invoke()
    }
    val panelDismissals = LocalPanelDismissals.current
    var lastDismissal by remember { mutableIntStateOf(panelDismissals) }
    val panelWasDismissed = lastDismissal != panelDismissals
    val panelProgress = panelReveal(
        pullPixels = pullProgress.floatValue * threshold,
        height = viewportHeight,
        opening = openingPanel,
        dragging = draggingPanel,
        hosted = panelHosted,
        dismissed = panelWasDismissed,
        active = screenActive,
        onOpen = { onOpenPanel?.invoke() },
    )
    val panelPull = LocalPanelPull.current
    val revealProgress = when {
        panelWasDismissed && !panelHosted -> 0f
        panelHosted && hasOperationsPanel -> panelPull.floatValue
        else -> panelProgress
    }.coerceAtLeast(0f)
    val pageRecess = revealProgress.coerceIn(0f, 1.2f)
    val pageScale = 1f - 0.12f * pageRecess.coerceIn(0f, 1.2f)
    val closingPull = 1f - closeProgress

    LaunchedEffect(panelDismissals) {
        if (panelWasDismissed) {
            lastDismissal = panelDismissals
            openingPanel = false
            pullOffset.floatValue = 0f
            pullProgress.floatValue = 0f
        }
    }

    SideEffect {
        if (hasOperationsPanel && screenActive && !panelHosted) {
            panelPull.floatValue = pageRecess.coerceIn(0f, 1f)
        } else if (onClosePanel != null && screenActive && panelHosted) {
            panelPull.floatValue = closingPull
        }
    }

    DisposableEffect(hint, hintOwner) { onDispose { hint?.clear(hintOwner) } }
    LaunchedEffect(closePanelRequested, screenActive) {
        if (closePanelRequested && screenActive && onClosePanel != null) {
            onPanelClosing?.invoke()
            closingPanel = true
        }
    }

    LaunchedEffect(screenActive, panelHosted) {
        if (!screenActive && onClosePanel != null) {
            closingPanel = false
            draggingPanel = false
            pullOffset.floatValue = 0f
            pullProgress.floatValue = 0f
        }
        if (!screenActive && !panelHosted) {
            openingPanel = false
            pullOffset.floatValue = 0f
            pullProgress.floatValue = 0f
        }
    }
    val topTolerance = with(density) { 2.dp.roundToPx() }
    val atTop = remember(listState, topTolerance) {
        derivedStateOf { listState.layoutInfo.totalItemsCount == 0 || listState.isAtListStart(topTolerance) }
    }.value
    SideEffect {
        hint?.publish(
            hintOwner,
            available = onOpenPanel != null && hasOperationsPanel && onClosePanel == null,
            atTop = atTop,
            busy = isLoading || isBusy || closingPanel || closePanelRequested,
            active = hintPageActive && screenActive && !panelHosted,
            title = subPageTitle ?: pageTitle,
        )
    }
    val animatedOffset by animateFloatAsState(
        pullOffset.floatValue,
        animationSpec = if (reduceMotion || pullOffset.floatValue != 0f) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
    )
    val currentPanelPull = { if (onClosePanel != null) closeDirection * closeProgress * viewportHeight else panelProgress * viewportHeight }
    val gestureModifier = Modifier.refreshGesture(
        listState,
        pullOffset,
        pullProgress,
        enabled = screenActive && (!panelHosted || onClosePanel != null) && !isBusy && !closingPanel && !closePanelRequested,
        closePanelOnPullDown = closePanelOnPullDown,
        onOpenPanel = onOpenPanel?.let { open ->
            {
                if (!hasOperationsPanel) {
                    open()
                } else {
                    if (!draggingPanel) onPanelOpening?.invoke()
                    openingPanel = true
                }
            }
        },
        onClosePanel = if (onClosePanel != null) {
            {
                onPanelClosing?.invoke()
                closingPanel = true
            }
        } else {
            null
        },
        panelLabel = panelLabel,
        currentPanelPull = currentPanelPull,
        onPullStart = {
            if (hasOperationsPanel && !panelHosted) onPanelOpening?.invoke()
            openingPanel = false
            closingPanel = false
            draggingPanel = true
        },
        onPullEnd = { draggingPanel = false },
    )
    val hasFooterButton = !isLoading && showEdgeButton && onClosePanel == null && (onBack != null || onConfirm != null || backToTop)
    val footerEnabled = when {
        onConfirm != null -> confirmEnabled
        backToTop -> listState.canScrollBackward
        else -> true
    }
    val footerIcon = when {
        onConfirm != null -> confirmIcon
        backToTop -> Icons.Rounded.VerticalAlignTop
        else -> Icons.AutoMirrored.Rounded.ArrowBack
    }
    val footerDescription = stringResource(
        when {
            onConfirm != null -> R.string.confirm
            backToTop -> R.string.scroll_to_top
            else -> R.string.back
        },
    )
    val scrollToTop: () -> Unit = {
        scope.launch {
            if (reduceMotion) listState.scrollToItem(0) else listState.animateScrollToItem(0)
        }
    }
    val onFooterClick: () -> Unit = when {
        onConfirm != null -> onConfirm
        backToTop -> scrollToTop
        else -> onBack ?: {}
    }
    val screenTimeText: @Composable () -> Unit = {
        val title = subPageTitle ?: pageTitle
        Box(contentAlignment = Alignment.TopCenter) {
            Box(timeOffset) {
                when {
                    timeText != null -> timeText()
                    title != null -> TimeText(title)
                    else -> TimeText()
                }
            }
            // Keep the hit target in the same scroll-away layer as the clock.
            if (timeText == null && LocalTimeOptions.current.mode != "hidden" && AppPreferences.tapStatusToTop &&
                screenActive && (!panelHosted || onClosePanel != null) && !atTop && !isLoading
            ) {
                TimeTextTapTarget(
                    modifier = Modifier.scrollable(listState, Orientation.Vertical, reverseDirection = true),
                    onClick = scrollToTop,
                )
            }
        }
    }
    val listContent: @Composable (PaddingValues) -> Unit = { scaffoldPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val timeSpace = if (LocalTimeOptions.current.mode == "hidden") {
            0.dp
        } else {
            with(LocalDensity.current) { MaterialTheme.typography.labelMedium.lineHeight.toDp() } +
                if (LocalConfiguration.current.isScreenRound) 20.dp else 12.dp
        }
        val contentPadding = listContentPadding?.invoke(scaffoldPadding) ?: PaddingValues(
            start = scaffoldPadding.calculateStartPadding(layoutDirection),
            end = scaffoldPadding.calculateEndPadding(layoutDirection),
            top = maxOf(scaffoldPadding.calculateTopPadding(), timeSpace) + topContentPadding,
            bottom = maxOf(
                scaffoldPadding.calculateBottomPadding(),
                if (onClosePanel != null) 24.dp else 0.dp,
            ),
        )
        if (isLoading) {
            if (!awaitingContent) CenteredLoading()
        } else {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    translationY = if (panelHosted && onClosePanel != null) {
                        0f
                    } else if (!hasOperationsPanel || pullProgress.floatValue < 0f) {
                        animatedOffset
                    } else {
                        0f
                    }
                },
            ) {
                val listFocus = remember { FocusRequester() }
                val resizeAnchor = remember(listState) { PostResizeAnchor(listState) }
                CompositionLocalProvider(
                    LocalListFocus provides listFocus,
                    LocalScreenListState provides listState,
                    LocalPostResize provides resizeAnchor,
                ) {
                    TransformingLazyColumn(
                        modifier = Modifier.fillMaxSize().clipToBounds().focusRequester(listFocus).then(contentModifier),
                        state = listState,
                        firstLayoutItemProvider = resizeAnchor,
                        contentPadding = contentPadding,
                        verticalArrangement = Arrangement.spacedBy(itemSpacing, Alignment.Top),
                        flingBehavior = ScrollableDefaults.flingBehavior(),
                        rotaryScrollableBehavior = rotaryBehavior,
                    ) {
                        if (pageTitle != null) {
                            item(contentType = "page-header") { PageHeader(transformationSpec, pageTitle) }
                        }
                        content(transformationSpec)
                        if (!configuration.isScreenRound && hasFooterButton) {
                            item(contentType = "page-footer") {
                                PageFooterButton(
                                    onClick = onFooterClick,
                                    enabled = footerEnabled,
                                    icon = footerIcon,
                                    contentDescription = if (onConfirm != null) confirmLabel ?: footerDescription else footerDescription,
                                    label = confirmLabel.takeIf { onConfirm != null },
                                )
                            }
                        }
                    }
                }
                RefreshIndicator(isRefreshing, contentPadding.calculateTopPadding() + 8.dp)
            }
        }
    }
    val pageModifier = Modifier.graphicsLayer {
        translationY = if (onClosePanel != null) closeDirection * closeProgress * viewportHeight else 0f
        if (hasOperationsPanel) {
            scaleX = pageScale
            scaleY = pageScale
        }
    }
    // The clock and round edge button can scroll the same list.
    Box(
        modifier.fillMaxSize().then(gestureModifier)
            .paginate(
                listState, onEndReached.takeUnless { isLoading || awaitingContent || isBusy }, endIndex,
                squareFooter = !configuration.isScreenRound && hasFooterButton,
            )
            .onSizeChanged { viewportHeight = it.height.toFloat().coerceAtLeast(1f) },
    ) {
        if (configuration.isScreenRound && hasFooterButton) {
            ScreenScaffold(
                scrollState = listState,
                edgeButtonSpacing = edgeButtonSpacing,
                modifier = pageModifier,
                timeText = screenTimeText,
                scrollIndicator = { if (!LocalScrollCaptureInProgress.current) ScrollIndicator(listState) },
                edgeButton = {
                    EdgeButton(
                        enabled = footerEnabled,
                        onClick = onFooterClick,
                        buttonSize = if (onConfirm != null && confirmLabel != null) EdgeButtonSize.Medium else EdgeButtonSize.Small,
                        modifier = Modifier.scrollable(
                            listState,
                            orientation = Orientation.Vertical,
                            reverseDirection = true,
                            overscrollEffect = rememberOverscrollEffect(),
                        ),
                    ) {
                        if (onConfirm != null && confirmLabel != null) {
                            AutoMarqueeText(confirmLabel)
                        } else {
                            Icon(footerIcon, contentDescription = footerDescription)
                        }
                    }
                },
            ) { listContent(it) }
        } else {
            ScreenScaffold(
                scrollState = listState,
                modifier = pageModifier,
                timeText = screenTimeText,
                scrollIndicator = { if (!isLoading && !LocalScrollCaptureInProgress.current) ScrollIndicator(listState) },
            ) { listContent(it) }
        }
    }
}

@Composable
internal fun BoxScope.RefreshIndicator(visible: Boolean, topPadding: Dp) {
    if (!LocalScreenIsActive.current || LocalPanelHosted.current) return
    val reduceMotion = LocalReduceMotion.current
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
    )
    if (!visible && progress <= 0.01f) return
    val description = stringResource(R.string.wear_loading)
    val density = LocalDensity.current
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = topPadding)
            .size(36.dp)
            .graphicsLayer {
                alpha = progress.coerceIn(0f, 1f)
                val scale = 0.7f + 0.3f * progress
                scaleX = scale
                scaleY = scale
                translationY = with(density) { -12.dp.toPx() * (1f - progress) }
            }
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
            .clearAndSetSemantics {
                if (visible) {
                    contentDescription = description
                    progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            strokeWidth = 2.5.dp,
            colors = ProgressIndicatorDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.primary,
                trackColor = Color.Transparent,
            ),
        )
    }
}

@Composable
fun rememberListTransformationSpec(): TransformationSpec = if (LocalConfiguration.current.isScreenRound) {
    rememberTransformationSpec()
} else {
    rememberTransformationSpec(
        ResponsiveTransformationSpec.smallScreen(
            containerAlpha = TransformationVariableSpec(1f),
            contentAlpha = TransformationVariableSpec(1f),
            scale = TransformationVariableSpec(1f),
        ),
        ResponsiveTransformationSpec.largeScreen(
            containerAlpha = TransformationVariableSpec(1f),
            contentAlpha = TransformationVariableSpec(1f),
            scale = TransformationVariableSpec(1f),
        ),
    )
}
