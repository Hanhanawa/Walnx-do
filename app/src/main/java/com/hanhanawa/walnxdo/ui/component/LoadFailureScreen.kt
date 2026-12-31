package com.hanhanawa.walnxdo.ui.component

import com.hanhanawa.walnxdo.ui.navigation.PageBackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.state.ForumLoad
import com.hanhanawa.walnxdo.ui.state.ForumRequest
import com.hanhanawa.walnxdo.ui.state.message

@Composable
internal fun ForumRequest?.showLoadFailure(onBack: (() -> Unit)?, hasContent: Boolean = false): Boolean {
    if (this == null || load.appending) return false
    val failed = load
    return failed.showLoadFailure(onBack, hasContent) { if (load === failed) retry() }
}

@Composable
internal fun showLoadFailure(onBack: (() -> Unit)?, vararg requests: ForumRequest?, hasContent: Boolean = false): Boolean {
    // A second failure must not cover a page retry already in progress.
    if (requests.any { it?.load?.retrying == true }) return false
    return requests.any { it.showLoadFailure(onBack, hasContent) }
}

@Composable
internal fun ForumLoad.showLoadFailure(onBack: (() -> Unit)?, hasContent: Boolean, onRetry: () -> Unit): Boolean {
    val reason = failure ?: return false
    // Back can still reveal cached rows and unsynced drafts.
    if (hasContent) {
        var dismissed by remember(this) { mutableStateOf(false) }
        if (dismissed) return false
        PageBackHandler(enabled = true) { dismissed = true }
    }
    LoadFailurePage(reason.message, onBack, onRetry)
    return true
}

internal const val PageRetryKey = "page-retry"

internal fun TransformingLazyColumnScope.pageRetry(spec: TransformationSpec, request: ForumRequest?) {
    val load = request?.load ?: return
    pageRetry(spec, load) { if (it === request.load) request.next() }
}

internal fun TransformingLazyColumnScope.pageRetry(spec: TransformationSpec, load: ForumLoad, onRetry: (ForumLoad) -> Unit) {
    val reason = load.appendFailure ?: return
    item(key = PageRetryKey) {
        ActionButton(
            transformationSpec = spec,
            icon = Icons.Rounded.Refresh,
            label = stringResource(R.string.network_retry),
            secondaryText = stringResource(reason.message),
            onClick = { onRetry(load) },
        )
    }
}

@Composable
fun LoadFailureScreen(
    reason: String,
    onBack: (() -> Unit)?,
    onRetry: (() -> Unit)?,
    title: String = stringResource(R.string.load_failed),
) {
    ScreenList(
        onBack = onBack,
        onConfirm = onRetry,
        confirmLabel = stringResource(R.string.network_retry),
        confirmIcon = Icons.Rounded.Refresh,
    ) { spec ->
        item { LoadFailureContent(spec, reason = reason, title = title) }
    }
}

// Adapted from BakaSU Wear LoadFailureScreen.kt.
@Composable
fun TransformingLazyColumnItemScope.LoadFailureContent(
    spec: TransformationSpec,
    reason: String = "",
    title: String = stringResource(R.string.load_failed),
) {
    ScaledItem(transformationSpec = spec, content = {
        Column(
            Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Rounded.Warning, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.error)
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
            if (reason.isNotBlank()) {
                Text(
                    reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    })
}

@Composable
fun LoadFailurePage(
    @StringRes reasonRes: Int,
    onBack: (() -> Unit)?,
    onRetry: (() -> Unit)? = null,
) {
    LoadFailureScreen(stringResource(reasonRes), onBack, onRetry)
}
