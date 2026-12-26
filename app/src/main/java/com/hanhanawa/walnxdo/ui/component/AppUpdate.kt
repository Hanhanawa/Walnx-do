package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CheckboxButton
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.transformedHeight
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.update.AppUpdate
import com.hanhanawa.walnxdo.data.update.UpdateChannel

// Adapted from BakaSU Wear's ManagerUpdateDialog.
// Author: Hanhan_awa
@Composable
internal fun AppUpdateDialog(
    update: AppUpdate,
    alternative: AppUpdate?,
    onSelect: (AppUpdate) -> Unit,
    skipVersion: Boolean,
    onSkipChange: (Boolean) -> Unit,
    onChangelog: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val exit = rememberDialogExit(onDismiss, onConfirm)
    val spec = rememberListTransformationSpec()
    val title = when {
        skipVersion -> R.string.update_skip_title
        update.channel == UpdateChannel.Stable -> R.string.update_download_stable
        else -> R.string.update_download_beta
    }
    AlertDialog(
        visible = true,
        onDismissRequest = exit.cancel,
        modifier = exit.modifier,
        transformationSpec = spec,
        verticalArrangement = DialogVerticalArrangement,
        contentPadding = dialogContentPadding(),
        icon = { DialogIcon(Icons.Rounded.SystemUpdateAlt) },
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(R.string.update_details, update.name, update.code, update.abi)) },
        confirmButton = { AlertDialogDefaults.ConfirmButton(onClick = exit.confirm) },
        dismissButton = { AlertDialogDefaults.DismissButton(onClick = exit.cancel) },
    ) {
        if (update.changelog.isNotBlank()) {
            item {
                ActionButton(
                    spec, Icons.AutoMirrored.Rounded.Article, stringResource(R.string.update_changelog),
                    onClick = onChangelog, enabled = !exit.isClosing(),
                )
            }
        }
        if (alternative != null) {
            item {
                val stable = alternative.channel == UpdateChannel.Stable
                ActionButton(
                    spec, Icons.Rounded.SystemUpdateAlt,
                    stringResource(if (stable) R.string.update_view_stable else R.string.update_view_beta),
                    onClick = { onSelect(alternative) }, enabled = !exit.isClosing(),
                    secondaryText = stringResource(R.string.app_version, alternative.name, alternative.code),
                )
            }
        }
        item {
            CheckboxButton(
                checked = skipVersion,
                onCheckedChange = onSkipChange,
                label = { AutoMarqueeText(stringResource(R.string.update_skip)) },
                enabled = !exit.isClosing(),
                modifier = Modifier.transformedHeight(this, spec).fillMaxWidth()
                    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                transformation = SurfaceTransformation(spec),
            )
        }
    }
}
