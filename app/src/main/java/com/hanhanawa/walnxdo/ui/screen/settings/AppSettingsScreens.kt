package com.hanhanawa.walnxdo.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Update
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.ButtonDefaults
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.update.AppUpdate
import com.hanhanawa.walnxdo.data.update.UpdateChannel
import com.hanhanawa.walnxdo.data.update.UpdateCheck
import com.hanhanawa.walnxdo.data.update.UpdateDownload
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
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
