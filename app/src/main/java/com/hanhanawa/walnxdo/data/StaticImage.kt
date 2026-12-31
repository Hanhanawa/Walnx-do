package com.hanhanawa.walnxdo.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import coil.ImageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale

// The callers own transport and caches. Coil only decodes bytes or a selected content URI.
private var decoder: ImageLoader? = null

@Synchronized
private fun imageDecoder(context: Context): ImageLoader = decoder ?: ImageLoader.Builder(context.applicationContext)
    .memoryCache(null)
    .diskCache(null)
    .networkCachePolicy(CachePolicy.DISABLED)
    .networkObserverEnabled(false)
    .bitmapFactoryMaxParallelism(2)
    .allowHardware(false)
    .precision(Precision.INEXACT)
    .build()
    .also { decoder = it }

internal fun ByteArray.imageBounds(): BitmapFactory.Options {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(this, 0, size, bounds)
    return bounds
}

internal suspend fun Context.decodeStaticImage(bytes: ByteArray, maxEdge: Int) =
    ImageRequest.Builder(this).data(bytes).decode(maxEdge)

internal suspend fun Context.decodeLocalAvatar(uri: Uri) =
    ImageRequest.Builder(this).data(uri).decode(384)

private suspend fun ImageRequest.Builder.decode(maxEdge: Int): Bitmap? {
    val request = size(maxEdge).scale(Scale.FIT).build()
    val result = imageDecoder(request.context).execute(request)
    return (result.drawable as? BitmapDrawable)?.bitmap
}
