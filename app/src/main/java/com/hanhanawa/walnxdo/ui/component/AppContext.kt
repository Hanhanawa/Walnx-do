package com.hanhanawa.walnxdo.ui.component

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R

// Reread localized labels when the configuration changes.
@Composable
internal fun rememberAppContext(): Context {
    LocalConfiguration.current
    return LocalContext.current
}

@Composable
internal fun appVersionLabel(): String {
    val context = LocalContext.current
    val info = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    }
    val name = info?.versionName ?: return stringResource(R.string.settings_version_unknown)
    @Suppress("DEPRECATION")
    val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else info.versionCode.toLong()
    return stringResource(R.string.app_version, name, code)
}
