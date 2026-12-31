package com.hanhanawa.walnxdo.data

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.text.format.DateUtils
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import com.hanhanawa.walnxdo.R
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.GZIPOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class CrashSummary(val timestamp: Long, val nativeCrash: Boolean, val logcat: List<String>) {
    val fileName: String
        get() {
            val time = SimpleDateFormat("yyyy-MM-dd_HH_mm_ss_SSS", Locale.ROOT).format(Date(timestamp))
            return "WalnxDo_crash_$time.txt.gz"
        }

    fun description(context: Context): String {
        val summary = context.getString(
            R.string.crash_summary,
            context.getString(if (nativeCrash) R.string.crash_native else R.string.crash_managed),
            DateUtils.formatDateTime(context, timestamp, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME),
            Build.VERSION.SDK_INT,
        )
        if (logcat.isEmpty()) return "$summary\n" + context.getString(R.string.crash_logcat_unavailable)
        return "$summary\nLogcat"
    }

    fun writeTo(context: Context, output: OutputStream) {
        GZIPOutputStream(output).bufferedWriter().use { writer ->
            writer.appendLine(description(context))
            logcat.forEach { writer.appendLine(it) }
        }
    }
}

internal suspend fun Context.saveCrash(crash: CrashSummary, uri: Uri) = withContext(Dispatchers.IO) {
    val output = contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Cannot open log destination")
    output.use { crash.writeTo(this@saveCrash, it) }
}

internal suspend fun Context.sendCrash(crash: CrashSummary) {
    val uri = withContext(Dispatchers.IO) {
        val directory = File(cacheDir, "reports")
        directory.mkdirs()
        val report = File(directory, crash.fileName)
        report.outputStream().use { crash.writeTo(this@sendCrash, it) }
        FileProvider.getUriForFile(this@sendCrash, "$packageName.updates", report)
    }
    val send = Intent(Intent.ACTION_SEND)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .setDataAndType(uri, "application/gzip")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    startActivity(Intent.createChooser(send, getString(R.string.send_log)))
}

// Read on an explicit preview, save or share request, never from the crashing process.
internal suspend fun Context.latestCrashSince(since: Long): Result<CrashSummary?> = withContext(Dispatchers.IO) {
    runCatching {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || since <= 0L) return@runCatching null
        val manager = checkNotNull(getSystemService(ActivityManager::class.java))
        val crash = manager.getHistoricalProcessExitReasons(packageName, 0, 0).firstOrNull {
            it.timestamp > since && (it.reason == ApplicationExitInfo.REASON_CRASH || it.reason == ApplicationExitInfo.REASON_CRASH_NATIVE)
        }
        crash?.let { CrashSummary(it.timestamp, it.reason == ApplicationExitInfo.REASON_CRASH_NATIVE, it.readLogcat(since)) }
    }
}

// Adapted from BakaSU's BugreportDataSource. Restrict the dump to this app's previous process.
@RequiresApi(Build.VERSION_CODES.R)
private fun ApplicationExitInfo.readLogcat(since: Long): List<String> {
    val start = maxOf(since, timestamp - 60_000L)
    val command = ProcessBuilder(
        "/system/bin/logcat", "-b", "main,crash", "-d", "-v", "epoch", "--pid=$pid", "-t", "256",
        "AndroidRuntime:W", "libc:F", "DEBUG:F", "art:W", "*:S",
    )
    return try {
        val process = command.start()
        try {
            process.inputStream.bufferedReader().useLines { lines ->
                lines.filter { line ->
                    val time = line.trimStart().substringBefore(' ').toBigDecimalOrNull() ?: return@filter false
                    time.movePointRight(3).toLong() in start..timestamp
                }.map { it.take(1024) }.toList().takeLast(128)
            }
        } finally {
            process.destroy()
        }
    } catch (_: IOException) {
        emptyList()
    } catch (_: SecurityException) {
        emptyList()
    }
}
