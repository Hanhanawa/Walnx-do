package com.hanhanawa.walnxdo.ui.component

import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.settings.SettingsTextFieldWidget
import com.hanhanawa.walnxdo.ui.state.LocalForumActions

@Composable
internal fun ErrorDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    confirmLabel: String? = null,
    onConfirm: () -> Unit = onDismiss,
) {
    NoticeDialog(
        visible = true,
        onDismissRequest = onDismiss,
        icon = { DialogIcon(Icons.Rounded.Error, tint = MaterialTheme.colorScheme.error) },
        title = { Text(title) },
        text = { Text(message) },
        confirmLabel = confirmLabel,
        onConfirm = onConfirm,
    )
}

@Composable
fun NoticeDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    icon: @Composable () -> Unit,
    text: @Composable (() -> Unit)? = null,
    confirmLabel: String? = null,
    confirmEnabled: Boolean = true,
    immediateConfirm: Boolean = false,
    content: TransformingLazyColumnScope.(TransformationSpec) -> Unit = {},
    onConfirm: () -> Unit = onDismissRequest,
) {
    val exit = key(visible) { rememberDialogExit(onDismissRequest, onConfirm) }
    val confirm = if (immediateConfirm) onConfirm else exit.confirm
    val spec = rememberListTransformationSpec()
    if (LocalConfiguration.current.isScreenRound) {
        AlertDialog(
            verticalArrangement = DialogVerticalArrangement,
            visible = visible,
            onDismissRequest = exit.cancel,
            modifier = exit.modifier,
            title = title,
            icon = icon,
            text = text,
            transformationSpec = spec,
            contentPadding = dialogContentPadding(edgeButton = true),
            edgeButton = {
                EdgeButton(
                    onClick = confirm,
                    buttonSize = EdgeButtonSize.Medium,
                    enabled = confirmEnabled,
                ) {
                    if (confirmLabel == null) {
                        AlertDialogDefaults.ConfirmIcon(this)
                        return@EdgeButton
                    }
                    Text(confirmLabel)
                }
            },
        ) {
            content(spec)
        }
        return
    }
    AlertDialog(
        verticalArrangement = DialogVerticalArrangement,
        visible = visible,
        onDismissRequest = exit.cancel,
        modifier = exit.modifier,
        title = title,
        icon = icon,
        text = text,
        transformationSpec = spec,
        contentPadding = { dialogStackPadding(it) },
    ) {
        content(spec)
        item { PageFooterButton(onClick = confirm, enabled = confirmEnabled, label = confirmLabel) }
    }
}

@Composable
internal fun ReportDialog() {
    val actions = LocalForumActions.current
    val report = actions.report ?: return
    if (report.types.isEmpty()) {
        ErrorDialog(
            title = stringResource(R.string.msg_report),
            message = stringResource(R.string.forum_write_forbidden),
            onDismiss = actions::cancelReport,
        )
        return
    }
    var reason by remember(report) { mutableStateOf<Int?>(null) }
    var text by remember(report) { mutableStateOf("") }
    val selected = report.types.firstOrNull { it.id == reason }
    NoticeDialog(
        visible = true,
        onDismissRequest = actions::cancelReport,
        icon = { DialogIcon(Icons.Rounded.Gavel) },
        title = { Text(stringResource(R.string.forum_report_reason)) },
        confirmEnabled = selected != null && (!selected.requiresText || text.isNotBlank()) && !actions.sending,
        confirmLabel = stringResource(R.string.msg_report),
        // Only a successful submission closes the form.
        immediateConfirm = true,
        onConfirm = { selected?.let { actions.submitReport(it.id, text) } },
        content = { spec ->
            report.types.forEach { type ->
                item(key = type.id) {
                    ActionButton(
                        spec, if (selected == type) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        label = type.name, onClick = { reason = type.id },
                        colors = if (selected == type) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
                    )
                }
            }
            item {
                SettingsTextFieldWidget(
                    spec, stringResource(if (selected?.requiresText == true) R.string.forum_report_required else R.string.forum_report_note),
                    text, { text = it }, icon = Icons.Rounded.EditNote, multiline = true,
                )
            }
        },
    )
}
