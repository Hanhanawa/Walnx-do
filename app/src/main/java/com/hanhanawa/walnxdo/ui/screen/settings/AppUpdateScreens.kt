package com.hanhanawa.walnxdo.ui.screen.settings

import android.text.format.Formatter.formatFileSize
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Update
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.update.AppUpdate
import com.hanhanawa.walnxdo.data.update.UpdateChannel
import com.hanhanawa.walnxdo.data.update.UpdateCheck
import com.hanhanawa.walnxdo.data.update.UpdateDownload
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.EdgeProgressIndicator
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.LoadFailureScreen
import com.hanhanawa.walnxdo.ui.component.PackageIcon
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.TimeText
import com.hanhanawa.walnxdo.ui.component.WearHtmlContent
import com.hanhanawa.walnxdo.ui.component.appVersionLabel
import com.hanhanawa.walnxdo.ui.component.groupGap
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget

@Composable
private fun checkMessage(result: UpdateCheck?): String? = when (result) {
    UpdateCheck.Checking -> stringResource(R.string.update_checking)
    UpdateCheck.Current -> stringResource(R.string.update_current)
    UpdateCheck.Unavailable -> stringResource(R.string.update_unavailable)
    UpdateCheck.Failed -> stringResource(R.string.update_failed)
    UpdateCheck.RateLimited -> stringResource(R.string.update_rate_limit)
    else -> null
}

@Composable
internal fun AppUpdateScreen(
    result: UpdateCheck?,
    automatic: Boolean,
    betaEnabled: Boolean,
    onCheck: () -> Unit,
    onAutomaticChange: (Boolean) -> Unit,
    onBetaChange: (Boolean) -> Unit,
    download: UpdateDownload?,
    onSelect: (AppUpdate) -> Unit,
    onOpenDownload: () -> Unit,
    onInstall: () -> Unit,
    onBack: () -> Unit,
) {
    val checking = result == UpdateCheck.Checking
    val latest = result as? AppUpdate
    val task = download?.takeIf { it.active || !checking && (latest == null || it.update.code >= latest.code) }
    val update = task?.update ?: latest
    ScreenList(pageTitle = stringResource(R.string.settings_update), onBack = onBack) { spec ->
        item(key = "check-now") {
            val checkLabel = stringResource(R.string.settings_check_now)
            if (update == null) {
                ActionButton(
                    spec, Icons.Rounded.Refresh, checkLabel, onCheck, enabled = !checking, isLoading = checking,
                    secondaryText = checkMessage(result) ?: appVersionLabel(),
                )
                return@item
            }
            val label = when {
                task?.active == true -> R.string.update_downloading
                task?.failure != null -> R.string.update_download_failed
                task?.file != null -> R.string.update_install_action
                update.channel == UpdateChannel.Stable -> R.string.update_stable
                else -> R.string.update_beta
            }
            ActionButton(
                spec, if (task != null) Icons.Rounded.Download else Icons.Rounded.SystemUpdateAlt,
                stringResource(label),
                onClick = {
                    when {
                        task?.file != null -> onInstall()
                        task != null -> onOpenDownload()
                        else -> onSelect(update)
                    }
                },
                secondaryText = stringResource(R.string.app_version, update.name, update.code),
                colors = ButtonDefaults.buttonColors(),
                onLongClick = onCheck.takeUnless { task?.active == true },
                onLongClickLabel = checkLabel,
            )
        }
        groupGap("update-options")
        item(key = "automatic") {
            SettingsSwitchWidget(
                spec, stringResource(R.string.settings_auto_check_update),
                checked = automatic,
                onCheckedChange = onAutomaticChange,
                icon = Icons.Rounded.Update,
            )
        }
        if (automatic) {
            item(key = "beta") {
                SettingsSwitchWidget(
                    spec, stringResource(R.string.update_check_beta),
                    checked = betaEnabled, onCheckedChange = onBetaChange,
                    icon = Icons.Rounded.Science,
                )
            }
        }
    }
}

@Composable
internal fun UpdateChangelogScreen(notes: String?, onBack: () -> Unit) {
    ScreenList(pageTitle = stringResource(R.string.update_changelog), onBack = onBack) { spec ->
        item {
            if (notes.isNullOrBlank()) {
                EmptyState(spec, Icons.AutoMirrored.Rounded.Article, stringResource(R.string.update_no_changelog))
                return@item
            }
            ScaledItem(transformationSpec = spec) { WearHtmlContent(notes, itemKey = "update-notes") }
        }
    }
}

/** Adapted from BakaSU Wear's ModuleDownloadScreen. */
@Composable
internal fun UpdateDownloadScreen(state: UpdateDownload, onBack: () -> Unit, onRetry: () -> Unit) {
    val context = LocalContext.current
    if (state.failure != null) {
        val reason = if (state.failure == R.string.update_download_failed) "" else stringResource(state.failure)
        LoadFailureScreen(reason, onBack, onRetry, title = stringResource(R.string.update_download_failed))
        return
    }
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
                ) {
                    val progressText = state.percent?.let { stringResource(R.string.update_percent, it) }
                        ?: formatFileSize(context, state.downloaded)
                    Text(stringResource(R.string.update_downloading), style = statusStyle, maxLines = 1)
                    Text(progressText, style = titleStyle, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                }
            }
        }
        EdgeProgressIndicator(
            progress = { state.fraction ?: 0f },
            modifier = Modifier.semantics {
                progressBarRangeInfo = state.fraction?.let { ProgressBarRangeInfo(it, 0f..1f) } ?: ProgressBarRangeInfo.Indeterminate
            },
        )
    }
}
