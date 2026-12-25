package com.hanhanawa.walnxdo.ui.component

import androidx.compose.ui.graphics.Shape
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun UserAvatar(username: String, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    WearAvatar(
        name = LocalForumStore.profileOverrides[username]?.displayName?.ifBlank { username } ?: username,
        modifier = modifier,
        paletteKey = username,
        size = size,
        imageKey = LocalForumStore.profileAvatarImages[username],
        description = stringResource(R.string.feed_author_avatar, username),
    )
}

@Composable
fun WearAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    description: String? = null,
    paletteKey: String = name,
    imageKey: String? = null,
    shape: Shape = CircleShape,
) {
    val resolvedDescription = description ?: stringResource(R.string.avatar_default)
    if (imageKey?.startsWith("content://") == true) {
        val resolver = LocalContext.current.contentResolver
        val bitmap = produceState<ImageBitmap?>(null, imageKey) {
            value = null
            value = withContext(Dispatchers.IO) {
                try {
                    val uri = imageKey.toUri()
                    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                    val edge = maxOf(options.outWidth, options.outHeight)
                    if (edge <= 0) return@withContext null
                    options.inJustDecodeBounds = false
                    while (edge / options.inSampleSize.coerceAtLeast(1) > 384) {
                        options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
                    }
                    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }?.asImageBitmap()
                } catch (_: java.io.IOException) {
                    null
                } catch (_: SecurityException) {
                    null
                }
            }
        }.value
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = resolvedDescription,
                modifier = modifier.size(size).clip(shape).background(avatarContainer(paletteKey)),
                contentScale = ContentScale.Crop,
            )
            return
        }
    } else if (imageKey != null) {
        val (container, content) = localImageColors(imageKey)
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(container)
                .semantics { contentDescription = resolvedDescription },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(size * 0.5f),
            )
        }
        return
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(avatarContainer(paletteKey))
            .semantics { contentDescription = resolvedDescription },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name.take(1).uppercase(Locale.ROOT),
            style = when {
                size >= 36.dp -> MaterialTheme.typography.titleSmall
                size <= 20.dp -> MaterialTheme.typography.labelSmall
                else -> MaterialTheme.typography.labelMedium
            },
            fontWeight = if (size <= 20.dp) FontWeight.Medium else FontWeight.SemiBold,
            color = avatarContent(paletteKey),
            maxLines = 1,
        )
    }
}

@Composable
fun localImageColors(imageKey: String): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (imageKey) {
        "image-aurora" -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        "image-coast" -> scheme.primaryContainer to scheme.onPrimaryContainer
        "image-sunset" -> scheme.errorContainer to scheme.onErrorContainer
        "image-forest" -> scheme.secondaryContainer to scheme.onSecondaryContainer
        else -> scheme.surfaceContainerHigh to scheme.onSurfaceVariant
    }
}

@Composable
private fun avatarContainer(seed: String): Color {
    val scheme = MaterialTheme.colorScheme
    return when ((seed.hashCode() and 0x7fffffff) % 4) {
        0 -> scheme.primaryContainer
        1 -> scheme.secondaryContainer
        2 -> scheme.tertiaryContainer
        else -> scheme.surfaceContainerHigh
    }
}

@Composable
private fun avatarContent(seed: String): Color {
    val scheme = MaterialTheme.colorScheme
    return when ((seed.hashCode() and 0x7fffffff) % 4) {
        0 -> scheme.onPrimaryContainer
        1 -> scheme.onSecondaryContainer
        2 -> scheme.onTertiaryContainer
        else -> scheme.onSurface
    }
}
