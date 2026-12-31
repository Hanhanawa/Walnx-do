package com.hanhanawa.walnxdo.ui.component

import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.navigation.LegacyBackOwner

// Return false from closeBeforeAction to keep the panel open for a nested choice.
@Composable
fun OperationsMenuPanel(
    actions: List<IconAction>,
    onClose: () -> Unit,
    onClosing: () -> Unit = {},
    title: String,
    descriptions: Map<String, String> = emptyMap(),
    closeBeforeAction: (IconAction) -> Boolean = { true },
    onBack: (() -> Unit)? = null,
    closeRequested: Boolean = false,
    showEdgeButton: Boolean = false,
) {
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var closing by remember { mutableStateOf(false) }
    var backRequested by remember { mutableStateOf(false) }
    val active = LocalScreenIsActive.current
    fun requested() = backRequested || pendingAction != null || closeRequested
    LegacyBackOwner(active)
    OperationsBackHandler(enabled = active, blockRightSwipe = true) {
        if (!closing && !requested()) backRequested = true
    }
    val listState = rememberTransformingLazyColumnState(
        initialAnchorItemIndex = actions.lastIndex.coerceAtLeast(0),
    )

    ScreenList(
        subPageTitle = title,
        onBack = onBack,
        showEdgeButton = showEdgeButton,
        onClosePanel = {
            val action = pendingAction
            pendingAction = null
            onClose()
            action?.invoke()
        },
        onPanelClosing = {
            closing = true
            onClosing()
        },
        closePanelRequested = requested(),
        listState = listState,
    ) { spec: TransformationSpec ->
        lazySegmentedColumn(actions, { it.label }) { action ->
            SettingsJumpPageWidget(
                spec = spec,
                title = action.label,
                onClick = {
                    if (!closing && !requested()) {
                        if (closeBeforeAction(action)) pendingAction = action.onClick else action.onClick()
                    }
                },
                icon = action.icon,
                enabled = action.enabled && !requested() && !closing,
                description = descriptions[action.label],
                colors = if (action.destructive) ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    secondaryContentColor = MaterialTheme.colorScheme.onErrorContainer,
                    iconColor = MaterialTheme.colorScheme.onErrorContainer,
                ) else ButtonDefaults.filledTonalButtonColors(),
            )
        }
    }
}

@Composable
internal fun OperationList(
    menuKey: String,
    pageTitle: String,
    onBack: (() -> Unit)?,
    actions: List<IconAction>,
    descriptions: Map<String, String> = emptyMap(),
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
    menuTitle: String? = null,
    onPanelOpening: () -> Unit = {},
    itemSpacing: Dp = ScreenListDefaults.ItemSpacing,
    isLoading: Boolean = false,
    isRefreshing: Boolean = false,
    onEndReached: (() -> Unit)? = null,
    endIndex: Int? = null,
    content: TransformingLazyColumnScope.(TransformationSpec) -> Unit,
) {
    if (actions.isEmpty()) {
        ScreenList(
            pageTitle = pageTitle, onBack = onBack, listState = listState, itemSpacing = itemSpacing,
            isLoading = isLoading, isRefreshing = isRefreshing,
            onEndReached = onEndReached, endIndex = endIndex, content = content,
        )
        return
    }
    var open by remember(menuKey) { mutableStateOf(false) }
    val title = menuTitle ?: stringResource(R.string.list_operations_title, pageTitle.substringBefore(" · "))
    OperationsHost(
        menuKey = menuKey,
        menuOpen = open,
        menuActive = open,
        showHint = true,
        menuContent = { closing ->
            OperationsMenuPanel(
                title = title,
                actions = actions,
                descriptions = descriptions,
                onClosing = closing,
                onClose = { open = false },
            )
        },
    ) {
        ScreenList(
            pageTitle = pageTitle,
            listState = listState,
            onBack = onBack,
            isLoading = isLoading,
            isRefreshing = isRefreshing,
            onEndReached = onEndReached,
            endIndex = endIndex,
            itemSpacing = itemSpacing,
            hasOperationsPanel = true,
            panelLabel = title,
            onPanelOpening = onPanelOpening,
            onOpenPanel = { open = true },
            content = content,
        )
    }
}
