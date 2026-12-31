package com.hanhanawa.walnxdo.data.update

import android.os.Build
import com.hanhanawa.walnxdo.data.cacheUsage
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONException
import org.json.JSONObject

internal enum class UpdateChannel { Stable, Beta }

internal sealed interface UpdateCheck {
    data object Checking : UpdateCheck
    data object Current : UpdateCheck
    data object Unavailable : UpdateCheck
    data object Failed : UpdateCheck
    data object RateLimited : UpdateCheck
}

internal data class AppUpdate(
    val channel: UpdateChannel,
    val name: String,
    val code: Long,
    val abi: String,
    val fileName: String,
    val url: String,
    val changelog: String,
) : UpdateCheck

// Adapted from BakaSU Wear. Asset names must match the per-ABI builds in build-apk.yml.
internal object AppUpdateRepository {
    private const val repo = "Hanhanawa/Walnx-do"
    private val apk = Regex("""WalnxDo_([A-Za-z0-9._+-]+)_(\d+)-(armeabi-v7a|arm64-v8a|x86|universal)-release\.apk""")
    private val artifacts = mapOf("armeabi-v7a" to "armv7", "arm64-v8a" to "armv8", "x86" to "x86")
    val client = OkHttpClient.Builder().followSslRedirects(false).build()
    private val checks = client.newBuilder().callTimeout(8, TimeUnit.SECONDS).build()

    fun oldPackages(cacheDir: File, installed: Long, clearBytes: Long?) =
        File(cacheDir, "updates").cacheUsage(clearBytes) { name ->
            val code = apk.matchEntire(name)?.groupValues?.get(2)?.toLongOrNull()
            code != null && code <= installed && name != UpdateDownloadService.task.value?.update?.fileName
        }

    suspend fun check(channel: UpdateChannel, installed: Long): UpdateCheck = withContext(Dispatchers.IO) {
        val path = when (channel) {
            UpdateChannel.Stable -> "releases/latest"
            UpdateChannel.Beta -> "actions/workflows/build-apk.yml/runs?branch=main&status=success&event=push&per_page=1"
        }
        val request = Request.Builder().url("https://api.github.com/repos/$repo/$path")
            .header("Accept", "application/vnd.github+json").build()
        try {
            val json = checks.newCall(request).execute().use { response ->
                if (response.code == 404) return@withContext UpdateCheck.Unavailable
                if (response.code == 429 || response.code == 403 && response.header("X-RateLimit-Remaining") == "0") {
                    return@withContext UpdateCheck.RateLimited
                }
                if (!response.isSuccessful) return@withContext UpdateCheck.Failed
                JSONObject(response.body.string())
            }
            if (channel == UpdateChannel.Beta) return@withContext beta(json, installed) ?: UpdateCheck.Unavailable
            val update = stable(json) ?: return@withContext UpdateCheck.Unavailable
            if (update.code <= installed) return@withContext UpdateCheck.Current
            update
        } catch (_: IOException) {
            UpdateCheck.Failed
        } catch (_: JSONException) {
            UpdateCheck.Failed
        }
    }

    private fun candidate(channel: UpdateChannel, file: String, url: String, changelog: String): AppUpdate? {
        val fields = apk.matchEntire(file)?.groupValues ?: return null
        val code = fields[2].toLongOrNull() ?: return null
        return AppUpdate(channel, fields[1], code, fields[3], file, url, changelog)
    }

    private fun stable(release: JSONObject): AppUpdate? {
        val assets = release.getJSONArray("assets")
        val notes = release.optString("body").takeUnless { release.isNull("body") }.orEmpty()
        val candidates = (0 until assets.length()).mapNotNull { index ->
            val asset = assets.getJSONObject(index)
            val url = asset.optString("browser_download_url")
            if (!url.startsWith("https://github.com/$repo/releases/download/")) return@mapNotNull null
            candidate(UpdateChannel.Stable, asset.getString("name"), url, notes)
        }
        val latest = candidates.maxOfOrNull { it.code } ?: return null
        return (Build.SUPPORTED_ABIS + "universal").firstNotNullOfOrNull { abi ->
            candidates.firstOrNull { it.code == latest && it.abi == abi }
        }
    }

    private fun beta(json: JSONObject, installed: Long): UpdateCheck? {
        val run = json.getJSONArray("workflow_runs").optJSONObject(0) ?: return null
        // build-apk.yml uses GITHUB_RUN_NUMBER + 1 for every ABI in a run.
        val code = run.getLong("run_number") + 1
        if (code <= installed) return UpdateCheck.Current
        val abi = Build.SUPPORTED_ABIS.firstOrNull { it in artifacts } ?: return null
        val artifact = "WalnxDo-${artifacts.getValue(abi)}-release"
        val url = "https://nightly.link/$repo/actions/runs/${run.getLong("id")}/$artifact.zip"
        // Read the APK name from the ZIP header, including any unsigned suffix.
        val header = Request.Builder().url(url).header("Range", "bytes=0-4095").build()
        val file = checks.newCall(header).execute().use { response ->
            if (response.code == 404) return null
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            ZipInputStream(response.body.byteStream()).use { it.nextEntry?.name ?: throw IOException("Missing APK") }
        }
        val notes = run.optJSONObject("head_commit")?.optString("message").orEmpty()
        return candidate(UpdateChannel.Beta, file, url, notes)?.takeIf { it.abi == abi && it.code == code }
    }
}
