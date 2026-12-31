package com.hanhanawa.walnxdo.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.hanhanawa.walnxdo.R

internal fun Context.copyText(text: String, success: String): String {
    val clipboard = getSystemService(ClipboardManager::class.java) ?: return getString(R.string.table_copy_error)
    val clip = ClipData.newPlainText(getString(R.string.app_name), text)
    return try {
        clipboard.setPrimaryClip(clip)
        success
    } catch (_: RuntimeException) {
        getString(R.string.table_copy_error)
    }
}
