package com.hanhanawa.walnxdo.data.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.appLanguageTag
import com.hanhanawa.walnxdo.data.withAppLanguage
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.util.zip.ZipInputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Request

internal data class UpdateDownload(
    val update: AppUpdate,
    val downloaded: Long = 0,
    val total: Long = -1,
    val file: File? = null,
    @StringRes val failure: Int? = null,
) {
    val active get() = file == null && failure == null
    val fraction get() = total.takeIf { it > 0 }?.let { (downloaded.toFloat() / it).coerceIn(0f, 1f) }
    val percent get() = fraction?.let { (it * 100).toInt() }
}

internal fun Context.installUpdateIntent(file: File) = Intent(Intent.ACTION_VIEW).apply {
    val uri = FileProvider.getUriForFile(this@installUpdateIntent, "$packageName.updates", file)
    setDataAndType(uri, "application/vnd.android.package-archive")
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}

internal class UpdateDownloadService : Service() {
    companion object {
        private const val channel = "app_updates"
        private const val notificationId = 1
        private const val maxUpdateBytes = 128L * 1024 * 1024
        private val current = MutableStateFlow<UpdateDownload?>(null)
        val task = current.asStateFlow()

        fun start(context: Context, update: AppUpdate) {
            val next = UpdateDownload(update)
            while (true) {
                val existing = current.value
                if (existing?.active == true) return
                if (current.compareAndSet(existing, next)) break
            }
            val intent = Intent(context, UpdateDownloadService::class.java)
            val component = try {
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> context.startForegroundService(intent)
                    else -> context.startService(intent)
                }
            } catch (_: IllegalStateException) {
                null
            } catch (_: SecurityException) {
                null
            }
            if (component == null) {
                current.compareAndSet(next, next.copy(failure = R.string.update_download_failed))
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeCall: Call? = null
    private val notifications by lazy { getSystemService(NotificationManager::class.java) }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base.withAppLanguage(base.appLanguageTag()))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notifications.createNotificationChannel(
                NotificationChannel(channel, getString(R.string.settings_update), NotificationManager.IMPORTANCE_LOW),
            )
        }
        val download = current.value?.takeIf { it.active } ?: run {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val placeholder = NotificationCompat.Builder(this, channel)
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setContentTitle(getString(R.string.settings_update))
                    .build()
                try {
                    startForeground(notificationId, placeholder)
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } catch (_: IllegalStateException) {
                } catch (_: SecurityException) {
                }
            }
            stopSelf(startId)
            return START_NOT_STICKY
        }
        notifications.cancel(notificationId + 1)
        val progress = notification(download).build()
        try {
            startForeground(notificationId, progress)
        } catch (_: IllegalStateException) {
            current.value = download.copy(failure = R.string.update_download_failed)
            stopSelf(startId)
            return START_NOT_STICKY
        } catch (_: SecurityException) {
            current.value = download.copy(failure = R.string.update_download_failed)
            stopSelf(startId)
            return START_NOT_STICKY
        }
        val call = AppUpdateRepository.client.newCall(Request.Builder().url(download.update.url).build())
        activeCall = call
        scope.launch {
            val result = try {
                withContext(Dispatchers.IO) { downloadApk(download, call) }
            } catch (_: IOException) {
                download.copy(failure = R.string.update_download_failed)
            } finally {
                activeCall = null
                // Keep the slot until the worker has closed and removed its partial APK.
                if (!isActive) current.value = download.copy(failure = R.string.update_download_failed)
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            current.value = result
            notify(result, notificationId + 1)
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun notification(task: UpdateDownload): NotificationCompat.Builder {
        val builder = NotificationCompat.Builder(this, channel)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentText(task.update.fileName)
            .setOnlyAlertOnce(true)
        if (task.active) {
            return builder.setContentTitle(getString(R.string.update_downloading))
                .setProgress(100, task.percent ?: 0, task.total <= 0).setOngoing(true)
        }
        builder.setAutoCancel(true).setSmallIcon(android.R.drawable.stat_sys_download_done)
        val apk = task.file ?: return builder.setContentTitle(getString(R.string.update_download_failed))
        val install = PendingIntent.getActivity(
            this, 0, installUpdateIntent(apk), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return builder.setContentTitle(getString(R.string.update_complete))
            .setContentIntent(install)
            .addAction(android.R.drawable.ic_menu_save, getString(R.string.update_install), install)
    }

    private fun notify(task: UpdateDownload, id: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        notifications.notify(id, notification(task).build())
    }

    private suspend fun downloadApk(task: UpdateDownload, call: Call): UpdateDownload {
        val update = task.update
        val directory = File(cacheDir, "updates")
        directory.mkdirs()
        val target = File(directory, update.fileName)
        val context = currentCoroutineContext()
        var verified = false
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val total = response.body.contentLength()
                if (total > maxUpdateBytes) throw IOException("Update exceeds size limit")
                current.value = task.copy(total = total)
                var copied = 0L
                var reported = 0L
                var notified = 0L
                // Measure beta download progress in compressed bytes.
                val source = object : FilterInputStream(response.body.byteStream()) {
                    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                        context.ensureActive()
                        val count = super.read(buffer, offset, length)
                        if (count <= 0) return count
                        copied += count
                        if (copied > maxUpdateBytes) throw IOException("Update exceeds size limit")
                        if (copied - reported < 64 * 1024) return count
                        reported = copied
                        val progress = task.copy(downloaded = copied, total = total)
                        current.value = progress
                        if (total > 0 && copied - notified >= total / 20) {
                            notified = copied
                            notify(progress, notificationId)
                        }
                        return count
                    }
                }
                val input = when (update.channel) {
                    UpdateChannel.Stable -> source
                    UpdateChannel.Beta -> ZipInputStream(source)
                }
                input.use {
                    if (it is ZipInputStream && it.nextEntry?.name != update.fileName) {
                        return task.copy(failure = R.string.update_invalid)
                    }
                    target.outputStream().buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var extracted = 0L
                        while (true) {
                            context.ensureActive()
                            val count = it.read(buffer)
                            if (count < 0) break
                            extracted += count
                            if (extracted > maxUpdateBytes) throw IOException("Extracted APK exceeds size limit")
                            output.write(buffer, 0, count)
                        }
                    }
                }
                context.ensureActive()
                val size = target.length()
                val finished = task.copy(downloaded = size, total = size)
                val failure = validate(target, update.code)
                if (failure != null) return finished.copy(failure = failure)
                verified = true
                return finished.copy(file = target)
            }
        } finally {
            if (!verified) target.delete()
        }
    }

    @StringRes
    private fun validate(file: File, code: Long): Int? {
        val flags = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> PackageManager.GET_SIGNING_CERTIFICATES
            else -> PackageManager.GET_SIGNATURES
        }
        val apk = packageManager.getPackageArchiveInfo(file.path, flags) ?: return R.string.update_invalid
        if (apk.packageName != packageName || PackageInfoCompat.getLongVersionCode(apk) != code) {
            return R.string.update_invalid
        }
        fun PackageInfo.signers() = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> signingInfo?.apkContentsSigners
            else -> signatures
        }?.toSet()
        val signers = apk.signers()
        if (signers.isNullOrEmpty() || signers != packageManager.getPackageInfo(packageName, flags).signers()) {
            return R.string.update_signature_mismatch
        }
        return null
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        activeCall?.cancel()
        stopSelf(startId)
    }

    override fun onDestroy() {
        scope.cancel()
        activeCall?.cancel()
        super.onDestroy()
    }
}
