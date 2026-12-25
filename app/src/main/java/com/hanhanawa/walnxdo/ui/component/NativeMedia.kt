package com.hanhanawa.walnxdo.ui.component

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.hanhanawa.walnxdo.R

private fun Context.keepReadGrantIfSupported(uri: Uri) {
    try {
        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (_: SecurityException) {
        // Some pickers grant access only for the current session.
    }
}

private fun hasUsableSystemDocumentPicker(context: Context): Boolean {
    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "*/*"
    }
    val resolved = runCatching { context.packageManager.resolveActivity(intent, 0) }.getOrNull() ?: return false
    return !resolved.activityInfo.packageName.contains("frameworkpackagestubs")
}

@Composable
fun rememberSystemImagePicker(onPicked: (Uri) -> Unit): () -> Unit {
    val context = rememberAppContext()
    val latestOnPicked by rememberUpdatedState(onPicked)
    val fallbackLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            context.keepReadGrantIfSupported(it)
            latestOnPicked(it)
        }
    }
    val getContentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { latestOnPicked(it) }
    }
    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { latestOnPicked(it) }
    }
    return remember(photoPickerLauncher, fallbackLauncher, getContentLauncher) {
        {
            runCatching {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            }.recoverCatching {
                if (hasUsableSystemDocumentPicker(context)) {
                    fallbackLauncher.launch(arrayOf("image/*"))
                } else {
                    getContentLauncher.launch("image/*")
                }
            }.getOrElse { showSystemViewerUnavailable(context) }
        }
    }
}

@Composable
fun rememberSystemDocumentPicker(onPicked: (Uri) -> Unit): () -> Unit {
    val context = rememberAppContext()
    val latestOnPicked by rememberUpdatedState(onPicked)
    val openDocumentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            context.keepReadGrantIfSupported(it)
            latestOnPicked(it)
        }
    }
    val getContentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { latestOnPicked(it) }
    }
    return remember(openDocumentLauncher, getContentLauncher) {
        {
            runCatching {
                if (hasUsableSystemDocumentPicker(context)) {
                    openDocumentLauncher.launch(
                        arrayOf("application/pdf", "text/*", "application/zip", "application/octet-stream"),
                    )
                } else {
                    // Some watches provide GET_CONTENT but no document picker.
                    getContentLauncher.launch("*/*")
                }
            }.getOrElse { showSystemViewerUnavailable(context) }
        }
    }
}

fun queryDisplayName(context: Context, uri: Uri, fallback: String? = null): String {
    val fromProvider = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        }
    }.getOrNull()
    return fromProvider?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: fallback
        ?: context.getString(R.string.picker_attachment_default)
}

fun showSystemViewerUnavailable(context: Context) {
    Toast.makeText(context, context.getString(R.string.media_viewer_unavailable), Toast.LENGTH_SHORT).show()
}