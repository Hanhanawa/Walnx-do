package com.hanhanawa.walnxdo.ui.component

import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalDensity
import com.hanhanawa.walnxdo.data.forum.AvatarRequest
import androidx.compose.ui.graphics.Shape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap
import com.hanhanawa.walnxdo.data.decodeLocalAvatar
import com.hanhanawa.walnxdo.model.AvatarFlair
import com.hanhanawa.walnxdo.ui.component.markdown.decodeDocumentSvg
import com.hanhanawa.walnxdo.ui.state.LocalForumStore
import java.util.Locale

internal val LocalAvatarFetchEnabled = compositionLocalOf { true }

@Composable
internal fun UserAvatar(username: String, modifier: Modifier = Modifier, size: Dp = 36.dp, userId: Long? = null) {
    WearAvatar(
        name = LocalForumStore.profileOverrides[username]?.displayName?.ifBlank { username } ?: username,
        modifier = modifier,
        paletteKey = username,
        userId = userId,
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
    allowRemote: Boolean = true,
    userId: Long? = null,
    showFlair: Boolean = true,
) {
    val remote = if (allowRemote) {
        LocalForumStore.avatar(paletteKey, userId)
    } else null
    Box(modifier.size(size)) {
        AvatarPortrait(
            name, Modifier.matchParentSize(), size, description ?: stringResource(R.string.avatar_default),
            paletteKey, imageKey, shape, remote?.template,
        )
        if (showFlair && remote?.flair != null) {
            AvatarOverlay(remote.flair, (size * 0.42f).coerceIn(9.dp, 28.dp), Modifier.align(Alignment.BottomEnd))
        }
    }
}

@Composable
private fun AvatarOverlay(flair: AvatarFlair, size: Dp, modifier: Modifier) {
    val image = flair.imageUrl?.let { rememberAvatarImage(it, with(LocalDensity.current) { size.roundToPx() }) }
    if (image == null && flair.glyph == null) return
    val scheme = MaterialTheme.colorScheme
    val background = flair.background?.let { Color(it) } ?: if (image == null) scheme.surfaceContainerHigh else Color.Transparent
    val description = flair.name?.let { stringResource(R.string.avatar_flair, it) }
    Box(
        modifier = modifier.size(size).background(background, CircleShape)
            .semantics { if (description != null) contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(bitmap = image, contentDescription = null, modifier = Modifier.size(size), contentScale = ContentScale.Fit)
        } else if (flair.glyph != null) {
            val fontSize = with(LocalDensity.current) { (size * 0.7f).toSp() }
            SiteGlyph(
                glyph = flair.glyph,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = fontSize, lineHeight = fontSize),
                color = flair.color?.let { Color(it) } ?: scheme.onSurface,
            )
        }
    }
}

@Composable
private fun rememberAvatarImage(template: String, pixels: Int): ImageBitmap? {
    return key(template, pixels) {
        val request = remember { AvatarRequest(template, pixels) }
        val cached = remember { request.cached?.asImageBitmap() }
        when {
            cached != null -> cached
            !LocalAvatarFetchEnabled.current -> null
            else -> {
                val context = LocalContext.current.applicationContext
                rememberPageImage(request) { request.load(context, ::decodeAvatarSvg)?.asImageBitmap() }
            }
        }
    }
}

@Composable
internal fun rememberPageImage(input: Any, decode: suspend () -> ImageBitmap?): ImageBitmap? = key(input) {
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    var loading by remember { mutableStateOf(true) }
    AwaitPageResource(loading)
    LaunchedEffect(Unit) {
        image = decode()
        loading = false
    }
    image
}

private fun decodeAvatarSvg(bytes: ByteArray, edge: Int): Bitmap? = try {
    decodeDocumentSvg(bytes, edge)?.drawable?.toBitmap()
} catch (_: IllegalArgumentException) {
    null
}

@Composable
private fun AvatarPortrait(
    name: String,
    modifier: Modifier,
    size: Dp,
    resolvedDescription: String,
    paletteKey: String,
    imageKey: String?,
    shape: Shape,
    template: String?,
) {
    val bitmap = if (imageKey?.startsWith("content://") == true) {
        val context = LocalContext.current.applicationContext
        rememberPageImage(imageKey) { context.decodeLocalAvatar(imageKey.toUri())?.asImageBitmap() }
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
    } else template?.let {
        // Reuse one thumbnail across feed, post headers and Boost chips.
        val pixels = if (size <= 40.dp) 72 else with(LocalDensity.current) { size.roundToPx() }
        rememberAvatarImage(it, pixels)
    }
    val animate = template != null && imageKey == null && !LocalReduceMotion.current
    var fadeIn by remember(template, animate) { mutableStateOf(animate && bitmap == null) }
    if (bitmap != null) {
        val fade = if (fadeIn) {
            val opacity = remember { Animatable(0f) }
            LaunchedEffect(opacity) {
                opacity.animateTo(1f, tween(160))
                fadeIn = false
            }
            Modifier.graphicsLayer { alpha = opacity.value }
        } else Modifier
        Image(
            bitmap = bitmap,
            contentDescription = resolvedDescription,
            modifier = modifier.size(size).clip(shape).background(avatarContainer(paletteKey)).then(fade),
            contentScale = ContentScale.Crop,
        )
        return
    }
    Box(
        modifier = modifier
            .size(size)
            .background(avatarContainer(paletteKey), shape)
            .semantics { contentDescription = resolvedDescription },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name.take(1).uppercase(Locale.ROOT),
            style = when {
                size >= 36.dp -> MaterialTheme.typography.titleSmall
                size < 20.dp -> {
                    val fontSize = with(LocalDensity.current) { (size * 0.6f).toSp() }
                    MaterialTheme.typography.labelSmall.copy(fontSize = fontSize, lineHeight = fontSize * 1.2f)
                }
                size == 20.dp -> MaterialTheme.typography.labelSmall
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
