package com.hanhanawa.walnxdo.ui.state

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hanhanawa.walnxdo.data.update.AppUpdate
import com.hanhanawa.walnxdo.data.update.AppUpdateRepository
import com.hanhanawa.walnxdo.data.update.UpdateChannel
import com.hanhanawa.walnxdo.data.update.UpdateCheck
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class AppUpdates(context: Context) : ViewModel() {
    private val preferences = context.getSharedPreferences("app_updates", Context.MODE_PRIVATE)
    private val installed = PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))
    private val jobs = mutableMapOf<UpdateChannel, Job>()
    private val results = mutableStateMapOf<UpdateChannel, UpdateCheck>()
    var automatic by mutableStateOf(preferences.getBoolean("automatic", true))
        private set
    var betaEnabled by mutableStateOf(preferences.getBoolean("beta", false))
        private set
    var selected by mutableStateOf<AppUpdate?>(null)
    val available get() = listOfNotNull(results[UpdateChannel.Stable] as? AppUpdate, results[UpdateChannel.Beta] as? AppUpdate)
    val result: UpdateCheck?
        get() {
            if (results.containsValue(UpdateCheck.Checking)) return UpdateCheck.Checking
            available.maxByOrNull { it.code }?.let { return it }
            if (results.containsValue(UpdateCheck.RateLimited)) return UpdateCheck.RateLimited
            if (results.containsValue(UpdateCheck.Failed)) return UpdateCheck.Failed
            if (results.containsValue(UpdateCheck.Current)) return UpdateCheck.Current
            return results[UpdateChannel.Stable]
        }

    init {
        refresh()
    }

    private fun refresh() {
        if (!automatic) return
        check(UpdateChannel.Stable, automaticCheck = true)
        if (betaEnabled) check(UpdateChannel.Beta, automaticCheck = true)
    }

    fun automaticPrompt(): AppUpdate? {
        if (!automatic) return null
        return (result as? AppUpdate)?.takeUnless { it.code == selected?.code || isSkipped(it) }
    }

    fun isSkipped(update: AppUpdate) = preferences.getBoolean("skip_${update.code}", false)

    fun setSkipped(update: AppUpdate, skipped: Boolean) {
        preferences.edit { putBoolean("skip_${update.code}", skipped) }
    }

    fun checkNow() {
        check(UpdateChannel.Stable)
        if (betaEnabled) check(UpdateChannel.Beta)
    }

    private fun check(channel: UpdateChannel, automaticCheck: Boolean = false) {
        if (jobs[channel]?.isActive == true) return
        val lastCheck = "last_check_${channel.name}_$installed"
        val elapsed = System.currentTimeMillis() - preferences.getLong(lastCheck, 0)
        if (automaticCheck && elapsed in 0 until 6.hours.inWholeMilliseconds) return
        jobs[channel] = viewModelScope.launch {
            results[channel] = UpdateCheck.Checking
            val result = AppUpdateRepository.check(channel, installed)
            results[channel] = result
            if (result is AppUpdate || result == UpdateCheck.Current || result == UpdateCheck.Unavailable) {
                preferences.edit { putLong(lastCheck, System.currentTimeMillis()) }
            }
        }
    }

    fun changeAutomatic(enabled: Boolean) {
        automatic = enabled
        preferences.edit { putBoolean("automatic", enabled) }
        if (enabled) return refresh()
        changeBeta(false)
        jobs.remove(UpdateChannel.Stable)?.cancel()
        results.clear()
    }

    fun changeBeta(enabled: Boolean) {
        betaEnabled = enabled
        preferences.edit { putBoolean("beta", enabled) }
        if (enabled) return check(UpdateChannel.Beta)
        jobs.remove(UpdateChannel.Beta)?.cancel()
        results.remove(UpdateChannel.Beta)
    }
}
