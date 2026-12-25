package com.hanhanawa.walnxdo.ui.component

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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R

@Composable
fun LoadFailureScreen(
    reason: String,
    onBack: () -> Unit,
    onRetry: () -> Unit,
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
    reasonRes: Int,
    onBack: (() -> Unit)?,
    onRetry: (() -> Unit)? = null,
) {
    var retryToken by remember { mutableIntStateOf(0) }
    key(retryToken) {
        LoadFailureScreen(
            reason = stringResource(reasonRes),
            onBack = onBack ?: {},
            onRetry = {
                onRetry?.invoke()
                retryToken++
            },
        )
    }
}
