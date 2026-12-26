package com.hanhanawa.walnxdo.ui.component

import android.text.format.Formatter.formatFileSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.update.UpdateDownload

/** Adapted from BakaSU Wear's ModuleDownloadScreen. */
@Composable
internal fun ModuleDownloadScreen(state: UpdateDownload, onRetry: () -> Unit) {
    val context = LocalContext.current
    val failed = state.failure != null
    val reduceMotion = LocalReduceMotion.current
    val failedProgress = remember { Animatable(0f) }
    LaunchedEffect(failed, reduceMotion) {
        if (!failed) return@LaunchedEffect
        failedProgress.snapTo(state.fraction ?: 0f)
        failedProgress.animateTo(1f, if (reduceMotion) snap() else tween(200))
    }
    val failureTitle = stringResource(R.string.update_download_failed)
    val titleStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
    val statusStyle = MaterialTheme.typography.bodyMedium
    val statusHeight = with(LocalDensity.current) { statusStyle.lineHeight.toDp() + titleStyle.lineHeight.toDp() + 2.dp }
    Box(Modifier.fillMaxSize()) {
        ScreenScaffold(contentPadding = PaddingValues(0.dp), timeText = { TimeText(forceTime = true) }, overscrollEffect = null) {
            Column(
                modifier = Modifier.fillMaxSize().wrapContentHeight().fillMaxHeight(0.78f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                BoxWithConstraints(Modifier.weight(1f, fill = false)) {
                    PackageIcon(context.packageName, null, Modifier.size(minOf(maxWidth * 0.32f, maxHeight)))
                }
                AutoMarqueeText(
                    stringResource(R.string.app_name),
                    modifier = Modifier.fillMaxWidth(0.72f),
                    style = titleStyle,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
                Column(
                    modifier = Modifier.fillMaxWidth(0.72f).heightIn(min = statusHeight),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) status@{
                    if (state.failure != null) {
                        Text(
                            stringResource(R.string.update_retry, stringResource(state.failure)),
                            modifier = Modifier.fillMaxWidth().clickable(
                                onClickLabel = stringResource(R.string.network_retry), onClick = onRetry,
                            ),
                            style = statusStyle,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        return@status
                    }
                    val progressText = state.percent?.let { stringResource(R.string.update_percent, it) }
                        ?: formatFileSize(context, state.downloaded)
                    Text(stringResource(R.string.update_downloading), style = statusStyle, maxLines = 1)
                    Text(progressText, style = titleStyle, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                }
            }
        }
        EdgeProgressIndicator(
            progress = { if (failed) failedProgress.value else state.fraction ?: 0f },
            modifier = Modifier.semantics {
                if (failed) {
                    contentDescription = failureTitle
                    return@semantics
                }
                progressBarRangeInfo = state.fraction?.let { ProgressBarRangeInfo(it, 0f..1f) } ?: ProgressBarRangeInfo.Indeterminate
            },
            indicatorColor = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
    }
}
