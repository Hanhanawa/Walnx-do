package com.hanhanawa.walnxdo.ui.screen.settings

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.CrashSummary
import com.hanhanawa.walnxdo.data.latestCrashSince
import com.hanhanawa.walnxdo.data.saveCrash
import com.hanhanawa.walnxdo.data.sendCrash
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.DialogIcon
import com.hanhanawa.walnxdo.ui.component.NoticeDialog
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun CrashReportScreen(onBack: () -> Unit) {
    val context = rememberAppContext()
    val scope = rememberCoroutineScope()
    val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    val enabled = supported && AppPreferences.crashReport
    val since = AppPreferences.crashReportSince
    val sendLog = stringResource(R.string.send_log)
    var busy by remember { mutableStateOf(false) }
    var preview by remember(since) { mutableStateOf<CrashSummary?>(null) }
    var pendingSave by remember(since) { mutableStateOf<CrashSummary?>(null) }

    fun feedback(@StringRes message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun runAction(@StringRes failure: Int, action: suspend () -> Unit) {
        busy = true
        scope.launch {
            try {
                action()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                feedback(failure)
            } finally {
                busy = false
            }
        }
    }

    fun readCrash(@StringRes failure: Int, action: suspend (CrashSummary) -> Unit) {
        runAction(failure) {
            val result = context.latestCrashSince(since)
            val crash = result.getOrNull()
            if (crash == null) {
                feedback(if (result.isFailure) R.string.crash_unavailable else R.string.crash_empty)
                return@runAction
            }
            action(crash)
        }
    }

    val destination = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/gzip")) { uri ->
        val crash = pendingSave
        pendingSave = null
        if (uri == null) return@rememberLauncherForActivityResult
        if (crash == null) return@rememberLauncherForActivityResult feedback(R.string.tools_export_failed)
        runAction(R.string.tools_export_failed) {
            context.saveCrash(crash, uri)
            feedback(R.string.log_saved)
        }
    }

    ScreenList(pageTitle = sendLog, isLoading = busy, onBack = onBack) { spec ->
        if (enabled) {
            item(key = "save-log") {
                ActionButton(spec, Icons.Rounded.Save, stringResource(R.string.save_log), onClick = {
                    readCrash(R.string.tools_export_failed) { crash ->
                        pendingSave = crash
                        destination.launch(crash.fileName)
                    }
                })
            }
            item(key = "send-log") {
                ActionButton(spec, Icons.Rounded.Share, sendLog, onClick = {
                    readCrash(R.string.share_unavailable) { context.sendCrash(it) }
                })
            }
        }
        item(key = "crashReport") {
            SettingsSwitchWidget(
                spec, stringResource(R.string.settings_crash_report),
                checked = enabled,
                enabled = supported,
                onCheckedChange = AppPreferences::changeCrashReport,
                icon = Icons.Rounded.BugReport,
                secondaryLabel = stringResource(if (supported) R.string.crash_hint else R.string.crash_requires_android),
            )
        }
        if (enabled) item(key = "crashPreview") {
            SettingsJumpPageWidget(
                spec, stringResource(R.string.crash_preview),
                onClick = { readCrash(R.string.crash_unavailable) { preview = it } },
                icon = Icons.Rounded.Visibility,
            )
        }
    }

    val crash = preview ?: return
    NoticeDialog(
        visible = true,
        onDismissRequest = { preview = null },
        title = { Text(stringResource(R.string.crash_preview)) },
        icon = { DialogIcon(Icons.Rounded.BugReport, tint = MaterialTheme.colorScheme.onSurface) },
        text = { Text(crash.description(context)) },
        content = {
            items(crash.logcat.size) { index -> Text(crash.logcat[index], style = MaterialTheme.typography.bodyExtraSmall) }
        },
        confirmLabel = sendLog,
        onConfirm = {
            preview = null
            runAction(R.string.share_unavailable) { context.sendCrash(crash) }
        },
    )
}
