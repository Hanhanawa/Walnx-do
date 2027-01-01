package com.hanhanawa.walnxdo.data.login

import android.app.Activity
import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.hanhanawa.walnxdo.MainActivity
import kotlinx.coroutines.launch

private fun browserIntent(url: String) = Intent(Intent.ACTION_VIEW, url.toUri())
    .addCategory(Intent.CATEGORY_BROWSABLE)

internal fun PackageManager.watchBrowser(): ComponentName? {
    val flags = PackageManager.MATCH_DEFAULT_ONLY or PackageManager.GET_RESOLVED_FILTER
    val handlers = queryIntentActivities(browserIntent(LoginSite.ENTRY), flags)
    // Wear OS can forward HTTPS links to a phone that cannot return the local callback.
    val browser = handlers.firstOrNull {
        it.activityInfo.packageName != "com.google.android.wearable.app" &&
            it.activityInfo.exported && it.filter.countDataAuthorities() == 0
    } ?: return null
    return ComponentName(browser.activityInfo.packageName, browser.activityInfo.name)
}

class BrowserCallbackActivity : ComponentActivity() {
    companion object {
        private class Handoff(val login: BrowserAuthorization, val taskId: Int)

        private var pending: Handoff? = null

        internal suspend fun authorize(
            activity: Activity,
            browser: ComponentName,
            login: BrowserAuthorization,
            launch: Boolean,
        ): BrowserGrant {
            // The redirect scheme is shared by Discourse clients. Only claim it during this request.
            activity.enableCallback(true)
            val handoff = Handoff(login, activity.taskId)
            pending = handoff
            try {
                if (launch) {
                    val intent = browserIntent(login.entry).setComponent(browser).addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT)
                    activity.startActivity(intent)
                }
                return login.awaitGrant()
            } finally {
                if (pending === handoff) {
                    pending = null
                    activity.enableCallback(false)
                }
            }
        }

        internal fun resetIfIdle(context: Context) {
            if (pending == null) context.enableCallback(false)
        }

        private fun Context.enableCallback(enabled: Boolean) {
            val state = when (enabled) {
                true -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                false -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            }
            packageManager.setComponentEnabledSetting(
                ComponentName(this, BrowserCallbackActivity::class.java),
                state,
                PackageManager.DONT_KILL_APP,
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val link = intent.data
        val handoff = pending
        if (handoff == null) enableCallback(false)
        if (intent.action != Intent.ACTION_VIEW || link == null || handoff == null) {
            finish()
            return
        }
        lifecycleScope.launch {
            if (handoff.login.accept(link)) {
                val tasks = getSystemService(ActivityManager::class.java)?.appTasks
                tasks?.firstOrNull { task ->
                    val info = task.taskInfo ?: return@firstOrNull false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return@firstOrNull info.taskId == handoff.taskId
                    info.baseActivity == ComponentName(this@BrowserCallbackActivity, MainActivity::class.java)
                }?.moveToFront()
            }
            finish()
        }
    }
}
