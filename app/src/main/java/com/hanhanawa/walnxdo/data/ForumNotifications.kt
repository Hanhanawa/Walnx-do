package com.hanhanawa.walnxdo.data

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.hanhanawa.walnxdo.MainActivity
import com.hanhanawa.walnxdo.R

private const val ForumChannel = "forum_activity"
private const val ForumAlertId = 3
private const val OpenInbox = "com.hanhanawa.walnxdo.OPEN_NOTIFICATION_CENTER"
private const val Recipient = "recipient_id"

internal enum class NotificationAccess { Allowed, NeedsPermission, AppBlocked, ChannelBlocked }

internal fun Context.forumNotificationAccess(): NotificationAccess {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return NotificationAccess.NeedsPermission
    val manager = getSystemService(NotificationManager::class.java)
    if (!manager.areNotificationsEnabled()) return NotificationAccess.AppBlocked
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        manager.createNotificationChannel(
            NotificationChannel(ForumChannel, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val channel = manager.getNotificationChannel(ForumChannel)
        if (channel == null || channel.importance == NotificationManager.IMPORTANCE_NONE) {
            return NotificationAccess.ChannelBlocked
        }
    }
    return NotificationAccess.Allowed
}

internal fun Activity.openForumNotificationSettings(access: NotificationAccess): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val settings = if (access == NotificationAccess.ChannelBlocked) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_CHANNEL_ID, ForumChannel)
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        }
        if (openSettings(settings.putExtra(Settings.EXTRA_APP_PACKAGE, packageName))) return true
    }
    return openSettings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
}

private fun Activity.openSettings(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}

internal fun Intent.forumNotificationOwner(): Long? {
    if (action != OpenInbox || flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
    return getLongExtra(Recipient, -1L).takeIf { it > 0 }
}

private fun Context.inboxIntent() = Intent(this, MainActivity::class.java)
    .setAction(OpenInbox)
    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)

internal fun Context.cancelForumNotification() {
    getSystemService(NotificationManager::class.java).cancel(ForumChannel, ForumAlertId)
    PendingIntent.getActivity(
        this, ForumAlertId, inboxIntent(), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )?.cancel()
}

// One replaceable, local-only alert. No author, topic, message, URL or account name in the notification.
internal fun Context.postForumNotification(accountId: Long) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return
    if (forumNotificationAccess() != NotificationAccess.Allowed) return
    val open = PendingIntent.getActivity(
        this, ForumAlertId, inboxIntent().putExtra(Recipient, accountId),
        PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val alert = NotificationCompat.Builder(this, ForumChannel)
        .setSmallIcon(R.drawable.ic_launcher_monochrome)
        .setContentTitle(getString(R.string.app_name))
        .setContentText(getString(R.string.notif_new))
        .setVisibility(NotificationCompat.VISIBILITY_SECRET)
        .setLocalOnly(true)
        .setAutoCancel(true)
        .setContentIntent(open)
        .build()
    try {
        getSystemService(NotificationManager::class.java).notify(ForumChannel, ForumAlertId, alert)
    } catch (_: SecurityException) {
        // The OS can revoke permission between checking and posting.
        open.cancel()
    }
}
