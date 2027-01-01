package com.hanhanawa.walnxdo.ui.component.markdown

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.PictureDrawable
import android.os.Build
import android.util.Base64
import android.util.Xml
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.LocalScreenIsActive
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import com.caverock.androidsvg.SVG
import com.caverock.androidsvg.SVGParseException
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.data.decodeStaticImage
import com.hanhanawa.walnxdo.data.forum.ImagePayload
import com.hanhanawa.walnxdo.data.forum.MAX_IMAGE_BYTES
import com.hanhanawa.walnxdo.data.forum.isForumImage
import com.hanhanawa.walnxdo.data.forum.loadPostImage
import com.hanhanawa.walnxdo.data.imageBounds
import com.hanhanawa.walnxdo.model.imageLabel
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.AwaitPageResource
import com.hanhanawa.walnxdo.ui.component.currentViewportSize
import java.io.IOException
import java.lang.ref.WeakReference
import java.net.URI
import java.net.URISyntaxException
import java.nio.ByteBuffer
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.nodes.Element
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException

internal val DocumentImageTouchSize = 48.dp

internal class DocumentImage internal constructor(
    val width: Dp,
    val height: Dp,
    val alt: String,
    private val loading: Boolean,
    private val thumbnail: Boolean,
    private val frameProvider: () -> DocumentImageFrame?,
) {
    val available: Boolean get() = frameProvider() != null

    @Composable
    fun Content(
        modifier: Modifier = Modifier,
        fullScreen: Boolean = false,
        altColor: Color = Color.Unspecified,
        onClick: (() -> Unit)? = null,
    ) {
        val altStyle = MaterialTheme.typography.labelMedium
        Box(
            modifier = modifier
                .then(
                    if (onClick != null) {
                        Modifier
                            .defaultMinSize(minWidth = DocumentImageTouchSize, minHeight = DocumentImageTouchSize)
                            .then(if (loading) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = (if (fullScreen) Modifier.fillMaxSize() else Modifier.size(width, height))
                    .then(if (thumbnail && !fullScreen) Modifier.clip(MaterialTheme.shapes.small) else Modifier.clipToBounds())
                    .then(
                        if (alt.isNotBlank()) {
                            Modifier.semantics {
                                contentDescription = alt
                                role = Role.Image
                            }
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val frame = frameProvider()
                when {
                    frame is DocumentImageFrame.Raster -> Image(
                        bitmap = frame.bitmap,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                    )
                    frame is DocumentImageFrame.Animated && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                        val drawable = remember(frame) { frame.acquire() }
                        if (drawable != null) DrawableImage(drawable)
                    }
                    frame is DocumentImageFrame.StaticDrawable -> DrawableImage(frame.drawable)
                    loading -> ImagePlaceholder()
                    alt.isNotBlank() -> AutoMarqueeText(
                        text = alt,
                        modifier = Modifier.clearAndSetSemantics {}.fillMaxWidth(),
                        color = altColor.takeOrElse { LocalDocumentPalette.current.body.color },
                        style = altStyle,
                    )
                }
            }
        }
    }
}

@Composable
private fun ImagePlaceholder() {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxSize().background(colors.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Image,
            contentDescription = stringResource(R.string.wear_loading),
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun DrawableImage(drawable: Drawable) {
    val painter = rememberDrawablePainter(drawable)
    if (drawable is Animatable) {
        val play = !LocalReduceMotion.current && LocalScreenIsActive.current
        // DrawablePainter starts animations when remembered, including on inactive pages.
        DisposableEffect(drawable, play) {
            when {
                !play -> drawable.stop()
                !drawable.isRunning -> drawable.start()
            }
            onDispose { drawable.stop() }
        }
    }
    val modifier = when (drawable) {
        // PictureDrawable clips to its bounds instead of scaling the SVG.
        is PictureDrawable -> Modifier.layout { measurable, constraints ->
            val image = measurable.measure(Constraints.fixed(drawable.intrinsicWidth, drawable.intrinsicHeight))
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val scale = minOf(width.toFloat() / image.width, height.toFloat() / image.height)
            layout(width, height) {
                image.placeWithLayer((width - image.width) / 2, (height - image.height) / 2) {
                    scaleX = scale
                    scaleY = scale
                }
            }
        }
        else -> Modifier.fillMaxSize()
    }
    Image(painter, contentDescription = null, modifier = modifier)
}

// SVG defaults to black when no fill is specified.
private val DefaultSvgInk = Color.Black

@Composable
internal fun rememberDocumentImage(
    element: Element,
    baseUrl: String?,
    selections: DocumentImageSelections,
    availableWidth: Dp,
    documentWidth: Dp = availableWidth,
    currentColor: Color = DefaultSvgInk,
    inlineIcon: Boolean = false,
    dark: Boolean = LocalDocumentPalette.current.dark,
    loadPostImages: Boolean = LocalDocumentPreferences.current.loadPostImages,
): DocumentImage {
    val windowSize = currentViewportSize()
    val density = LocalDensity.current
    val prefs = LocalDocumentPreferences.current
    val viewport = ImageViewport(
        width = documentWidth.value.takeIf { it.isFinite() && it > 0f } ?: windowSize.width.value,
        height = windowSize.height.value,
        density = density.density,
        dark = dark,
    )
    val slotWidth = availableWidth.value.takeIf { it.isFinite() } ?: viewport.width
    val maxWidth = slotWidth.coerceIn(1f, MAX_DISPLAY_DP)
    val svg = element.takeIf { it.normalName() == "svg" }
    val img = remember(element) {
        when (element.normalName()) {
            "img", "svg" -> element
            else -> element.getElementsByTag("img").firstOrNull()
        }
    }
    val description = remember(element, img) {
        val label = if (svg == null) {
            img?.imageLabel() ?: element.text()
        } else if (svg.attr("aria-hidden") == "true") {
            ""
        } else {
            svg.attr("aria-label").ifBlank { svg.children().firstOrNull { it.normalName() == "title" }?.text().orEmpty() }
        }
        label.replace(htmlWhitespace, " ").trim()
    }
    val svgColor = if (svg == null) 0 else currentColor.toArgb() and 0xffffff
    val candidates = remember(element, img, baseUrl, viewport, maxWidth, svgColor, loadPostImages) {
        if (svg != null) {
            listOf(ImageCandidate(ImageReference.InlineSvg(svg, svgColor), 1f, imageDimensions(svg, null, maxWidth, viewport.height)))
        } else {
            findImageCandidates(element, img, baseUrl, viewport, maxWidth, loadPostImages)
        }
    }
    val selection = remember(candidates, selections, element) {
        selections.get(element, candidates.firstOrNull()?.reference)
    }
    val loaded = remember(candidates, selection) { mutableStateOf(selection.cached(candidates)) }
    val failed = remember(candidates, selection) { mutableStateOf(candidates.isEmpty()) }
    AwaitPageResource(loaded.value == null && !failed.value)
    val context = LocalContext.current.applicationContext
    LaunchedEffect(candidates, selection) {
        if (candidates.isEmpty() || loaded.value != null) return@LaunchedEffect
        loaded.value = selection.load(context, candidates)
        failed.value = loaded.value == null
    }
    val alt = if (failed.value && description.isBlank()) stringResource(R.string.markdown_image_unavailable) else description
    val current = loaded.value
    val loading = !inlineIcon && current == null && !failed.value
    val size = when {
        inlineIcon -> DpSize(maxWidth.dp, maxWidth.dp)
        current != null -> current.displaySize(maxWidth)
        loading -> candidates.first().dimensions.pendingSize(maxWidth)
        else -> {
            val label = rememberTextMeasurer(cacheSize = 1).measure(
                text = AnnotatedString(alt),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                constraints = Constraints(maxWidth = with(density) { minOf(maxWidth, 180f).dp.roundToPx() }),
            ).size
            with(density) { DpSize(minOf(maxWidth.dp, label.width.toDp() + 1.dp), label.height.toDp() + 1.dp) }
        }
    }
    // Inline placeholders and block images must reserve the same scaled size.
    val scale = minOf(
        1f,
        prefs.maxImageWidthDp?.div(size.width.value) ?: 1f,
        prefs.maxImageHeightDp?.div(size.height.value) ?: 1f,
    )
    val thumbnail = !inlineIcon && (loading || current != null)
    return remember(loaded, size, scale, alt, loading, thumbnail) {
        DocumentImage(size.width * scale, size.height * scale, alt, loading, thumbnail) { loaded.value?.frame }
    }
}

private val htmlWhitespace = Regex("[ \\t\\n\\r\\u000c]+")
private const val MAX_DISPLAY_DP = 1_200f

internal data class ImageViewport(val width: Float, val height: Float, val density: Float, val dark: Boolean)
private data class ImageDimensions(val width: Float?, val height: Float?)
private data class ImageCandidate(val reference: ImageReference, val scale: Float, val dimensions: ImageDimensions)
private data class LoadedDocumentImage(val candidate: ImageCandidate, val frame: DocumentImageFrame)

internal class DocumentImageSelections {
    private val entries = mutableMapOf<Element, Selection>()

    fun get(element: Element, first: ImageReference?): Selection {
        val entry = entries[element]
        if (entry != null && entry.first == first) return entry
        return Selection(first).also { entries[element] = it }
    }

    // Share frames between measured and visible blocks without retaining offscreen bitmaps.
    class Selection(val first: ImageReference?) {
        val lock = Mutex()
        var reference: ImageReference? = null
        var frame: WeakReference<DocumentImageFrame>? = null
    }
}

private fun DocumentImageSelections.Selection.cached(candidates: List<ImageCandidate>): LoadedDocumentImage? {
    val current = frame?.get() ?: return null
    val candidate = candidates.firstOrNull { it.reference == reference } ?: return null
    return LoadedDocumentImage(candidate, current)
}

private suspend fun DocumentImageSelections.Selection.load(context: Context, candidates: List<ImageCandidate>) = lock.withLock {
    cached(candidates)?.let { return@withLock it }
    val preferred = candidates.indexOfFirst { it.reference == reference }.coerceAtLeast(0)
    context.loadDocumentImageCandidates(candidates, preferred)?.also {
        reference = it.candidate.reference
        frame = WeakReference(it.frame)
    }
}

// Reserve the same aspect ratio while waiting for a permit and while downloading.
private fun ImageDimensions.pendingSize(maxWidth: Float): DpSize {
    val ratio = if (width != null && height != null) width / height else 4f / 3f
    val requested = width ?: height?.let { it * ratio } ?: maxWidth
    val displayWidth = minOf(requested, maxWidth, MAX_DISPLAY_DP * ratio)
    return DpSize(displayWidth.coerceAtLeast(1f).dp, (displayWidth / ratio).coerceAtLeast(1f).dp)
}

private fun LoadedDocumentImage.displaySize(maxWidth: Float): DpSize {
    val dimensions = candidate.dimensions
    val ratio = frame.width.toFloat() / frame.height
    val requestedWidth = when {
        dimensions.width != null -> dimensions.width
        candidate.reference is ImageReference.InlineSvg && dimensions.height != null -> dimensions.height * ratio
        else -> frame.width / candidate.scale
    }
    val displayWidth = minOf(requestedWidth, maxWidth, MAX_DISPLAY_DP * ratio)
    return DpSize(displayWidth.coerceAtLeast(1f).dp, (displayWidth / ratio).coerceAtLeast(1f).dp)
}

internal sealed interface ImageReference {
    data class Network(val url: HttpUrl) : ImageReference
    data class Inline(val data: String, val mimeType: String) : ImageReference
    data class InlineSvg(val element: Element, val color: Int) : ImageReference
}

private val dimensionPattern = Regex("([0-9]{1,5}(?:\\.[0-9]+)?)\\s*(px|%)?", RegexOption.IGNORE_CASE)

private fun parseDimension(raw: String, reference: Float): Float? {
    val match = dimensionPattern.matchEntire(raw.trim()) ?: return null
    val value = match.groupValues[1].toFloatOrNull()?.takeIf { it.isFinite() && it > 0f } ?: return null
    return if (match.groupValues[2] == "%") reference * (value / 100f) else value
}

private fun imageDimensions(source: Element, fallback: Element?, width: Float, height: Float) = ImageDimensions(
    parseDimension(source.attr("width"), width) ?: fallback?.let { parseDimension(it.attr("width"), width) },
    parseDimension(source.attr("height"), height) ?: fallback?.let { parseDimension(it.attr("height"), height) },
)

private fun findImageCandidates(
    element: Element,
    img: Element?,
    baseUrl: String?,
    viewport: ImageViewport,
    slotWidth: Float,
    loadPostImages: Boolean,
): List<ImageCandidate> {
    val base = baseUrl?.toHttpUrlOrNull()
    val result = ArrayList<ImageCandidate>()
    val seen = HashSet<ImageReference>()
    fun addCandidates(source: Element, defaultSrc: ImageReference?) {
        val dimensions = imageDimensions(source, img.takeUnless { it === source }, slotWidth, viewport.height)
        val displayWidth = dimensions.width?.coerceAtMost(slotWidth) ?: slotWidth
        val autoWidth = displayWidth.takeIf { img?.attr("loading").equals("lazy", ignoreCase = true) }
        val sourceSize = resolveImageSourceSize(source.attr("sizes"), viewport, autoWidth) ?: displayWidth
        val srcset = parseSrcset(source.attr("srcset"), sourceSize) { resolveImageReference(it, base, loadPostImages) }
        val options = if (defaultSrc != null && srcset.none { it.widthBased || it.scale == 1f }) {
            srcset + ResponsiveImage(defaultSrc, 1f, widthBased = false)
        } else {
            srcset
        }
        val preference = compareBy<ResponsiveImage> { it.scale < viewport.density }
            .thenBy { if (it.scale >= viewport.density) it.scale else -it.scale }
        for ((reference, scale) in options.sortedWith(preference)) {
            if (seen.add(reference)) result.add(ImageCandidate(reference, scale, dimensions))
        }
        if (defaultSrc != null && seen.add(defaultSrc)) {
            result.add(ImageCandidate(defaultSrc, 1f, dimensions))
        }
    }
    if (element.normalName() == "picture") {
        var sourceGroups = 0
        for (source in element.children()) {
            if (source === img) break
            if (source.normalName() != "source" || !supportedSourceType(source.attr("type"))) continue
            if (!matchesImageMedia(source.attr("media"), viewport)) continue
            val before = result.size
            addCandidates(source, null)
            if (result.size > before && ++sourceGroups == 8) break
        }
    }
    if (img != null) addCandidates(img, resolveImageReference(img.attr("src"), base, loadPostImages))
    return result
}

private data class ResponsiveImage(val reference: ImageReference, val scale: Float, val widthBased: Boolean)
private val descriptor = Regex("([0-9]+(?:\\.[0-9]+)?)([wx])")

private fun Char.isSrcsetSpace(): Boolean = this == ' ' || this == '\t' || this == '\n' || this == '\r' || this == '\u000c'

private fun parseSrcset(raw: String, sourceSize: Float, resolve: (String) -> ImageReference?): List<ResponsiveImage> {
    if (raw.length > MAX_DATA_URL) return emptyList()
    val result = ArrayList<ResponsiveImage>()
    var pos = 0
    var count = 0
    while (pos < raw.length && count < 64) {
        while (pos < raw.length && (raw[pos].isSrcsetSpace() || raw[pos] == ',')) pos++
        if (pos == raw.length) break
        count++
        val start = pos
        while (pos < raw.length && !raw[pos].isSrcsetSpace()) pos++
        val url = raw.substring(start, pos)
        val attributes = if (url.endsWith(',')) {
            ""
        } else {
            val attributeStart = pos
            var parentheses = 0
            while (pos < raw.length) {
                when (raw[pos]) {
                    ',' -> if (parentheses == 0) break
                    '(' -> parentheses++
                    ')' -> if (parentheses > 0) parentheses--
                }
                pos++
            }
            raw.substring(attributeStart, pos).trim()
        }
        val reference = resolve(url.trimEnd(',')) ?: continue
        if (attributes.isEmpty()) {
            result.add(ResponsiveImage(reference, 1f, widthBased = false))
            continue
        }
        val match = descriptor.matchEntire(attributes) ?: continue
        val amount = match.groupValues[1].toFloatOrNull()?.takeIf { it.isFinite() && it > 0f } ?: continue
        val widthBased = match.groupValues[2] == "w"
        val scale = if (widthBased) amount / sourceSize else amount
        if (scale.isFinite() && scale > 0f) result.add(ResponsiveImage(reference, scale, widthBased))
    }
    return result
}

private val sourceSizeLength = Regex("((?:[0-9]*\\.)?[0-9]+)(px|em|rem|vw|vh|vmin|vmax)?")
private val sourceSizeOperator = Regex("\\s+([+-])\\s+")

internal fun resolveImageSourceSize(raw: String, viewport: ImageViewport, autoWidth: Float? = null): Float? {
    if (raw.length > 1024) return null
    var start = 0
    var depth = 0
    for (end in 0..raw.length) {
        when (raw.getOrNull(end)) {
            '(' -> depth++

            ')' -> depth--

            ',', null -> if (depth == 0) {
                val entry = raw.substring(start, end).trim().lowercase()
                start = end + 1
                var sizeStart = entry.length
                var parentheses = 0
                while (sizeStart > 0) {
                    val ch = entry[sizeStart - 1]
                    if (ch.isSrcsetSpace() && parentheses == 0) break
                    if (ch == ')') parentheses++
                    if (ch == '(') parentheses--
                    sizeStart--
                }
                val size = entry.substring(sizeStart)
                val width = if (size == "auto") autoWidth else parseSourceSize(size, viewport)
                if (width != null && width.isFinite() && width > 0f &&
                    matchesImageMedia(entry.substring(0, sizeStart), viewport)
                ) {
                    return width
                }
            }
        }
    }
    return null
}

private fun parseSourceSize(raw: String, viewport: ImageViewport): Float? {
    if (!raw.startsWith("calc(") || !raw.endsWith(')')) return parseSourceSizeLength(raw, viewport)
    val expression = raw.substring(5, raw.lastIndex).trim()
    var operator = sourceSizeOperator.find(expression)
    var width = parseSourceSizeLength(expression.substring(0, operator?.range?.first ?: expression.length), viewport)
        ?: return null
    while (operator != null) {
        val nextStart = operator.range.last + 1
        val nextOperator = operator.next()
        val length = parseSourceSizeLength(expression.substring(nextStart, nextOperator?.range?.first ?: expression.length), viewport)
            ?: return null
        width += if (operator.groupValues[1] == "+") length else -length
        operator = nextOperator
    }
    return width
}

private fun parseSourceSizeLength(raw: String, viewport: ImageViewport): Float? {
    val match = sourceSizeLength.matchEntire(raw) ?: return null
    val (value, unit) = match.destructured
    val length = value.toFloatOrNull() ?: return null
    return when (unit) {
        "px" -> length
        "em", "rem" -> length * 16f
        "vw" -> viewport.width * (length / 100f)
        "vh" -> viewport.height * (length / 100f)
        "vmin" -> minOf(viewport.width, viewport.height) * (length / 100f)
        "vmax" -> maxOf(viewport.width, viewport.height) * (length / 100f)
        else -> if (length == 0f) 0f else null
    }
}

private val mediaAnd = Regex("\\s+and\\s+")
private val mediaRange = Regex("(width|height|resolution)\\s*(<=|>=|=|<|>)\\s*(.+)")
private val mediaLength = Regex("([0-9]+(?:\\.[0-9]+)?)\\s*(px|em|rem|dppx|dpi|dpcm)?")

internal fun matchesImageMedia(raw: String, viewport: ImageViewport): Boolean {
    if (raw.isBlank()) return true
    if (raw.length > 256) return false
    return raw.lowercase().split(',').any { query ->
        var clause = query.trim().removePrefix("only ")
        val negate = clause.startsWith("not ")
        if (negate) clause = clause.removePrefix("not ")
        clause.isNotEmpty() && clause.split(mediaAnd).all { matchesMediaClause(it, viewport) } != negate
    }
}

private fun matchesMediaClause(raw: String, viewport: ImageViewport): Boolean {
    val clause = raw.trim()
    if (clause == "screen" || clause == "all") return true
    if (!clause.startsWith('(') || !clause.endsWith(')')) return false
    val expression = clause.substring(1, clause.lastIndex).trim()
    mediaRange.matchEntire(expression)?.let {
        val (feature, operator, value) = it.destructured
        return compareMedia(feature, operator, value, viewport)
    }
    val colon = expression.indexOf(':')
    if (colon == -1) return false
    val feature = expression.substring(0, colon).trim()
    val value = expression.substring(colon + 1).trim()
    return when {
        feature == "prefers-color-scheme" -> value == if (viewport.dark) "dark" else "light"
        feature == "orientation" -> value == if (viewport.width > viewport.height) "landscape" else "portrait"
        feature.startsWith("min-") -> compareMedia(feature.removePrefix("min-"), ">=", value, viewport)
        feature.startsWith("max-") -> compareMedia(feature.removePrefix("max-"), "<=", value, viewport)
        else -> compareMedia(feature, "=", value, viewport)
    }
}

private fun compareMedia(feature: String, operator: String, value: String, viewport: ImageViewport): Boolean {
    val match = mediaLength.matchEntire(value) ?: return false
    val number = match.groupValues[1].toFloatOrNull()?.takeIf { it.isFinite() } ?: return false
    val unit = match.groupValues[2]
    val actual: Float
    val expected: Float
    when (feature) {
        "width", "height" -> {
            actual = if (feature == "width") viewport.width else viewport.height
            expected = when (unit) {
                "px" -> number
                "em", "rem" -> number * 16f
                "" -> if (number == 0f) 0f else return false
                else -> return false
            }
        }

        "resolution", "-webkit-device-pixel-ratio" -> {
            actual = viewport.density
            expected = when (unit) {
                "dppx" -> number
                "dpi" -> number / 96f
                "dpcm" -> number * 2.54f / 96f
                "" -> if (feature == "-webkit-device-pixel-ratio") number else return false
                else -> return false
            }
        }

        else -> return false
    }
    return when (operator) {
        ">=" -> actual >= expected
        "<=" -> actual <= expected
        ">" -> actual > expected
        "<" -> actual < expected
        else -> actual == expected
    }
}

private const val MAX_DATA_URL = 256 * 1024
private const val MAX_URL = 4096
private const val SVG_MIME = "image/svg+xml"
private val rasterMimeTypes = setOf("image/png", "image/jpeg", "image/gif", "image/webp", "image/avif", "image/heif")
private val urlWhitespace = Regex("[\\t\\n\\r]")
private val dataWhitespace = Regex("[ \\t\\n\\r\\u000c]")
private val dataCharacters = Regex("[A-Za-z0-9+/= \\t\\n\\r\\u000c]+")

private fun String.normalizedMimeType(): String = when (val type = trim().lowercase()) {
    "image/jpg" -> "image/jpeg"
    "image/heic" -> "image/heif"
    else -> type
}

private fun supportedSourceType(raw: String): Boolean {
    val type = raw.normalizedMimeType()
    return type.isEmpty() || type == SVG_MIME || (type in rasterMimeTypes && (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || ImageDecoder.isMimeTypeSupported(type)))
}

private fun resolveImageReference(raw: String, base: HttpUrl?, loadPostImages: Boolean): ImageReference? {
    if (raw.length > MAX_DATA_URL) return null
    val normalized = raw.trim().replace(urlWhitespace, "")
    if (normalized.startsWith("data:", ignoreCase = true)) {
        val comma = normalized.indexOf(',')
        if (comma == -1) return null
        val metadata = normalized.substring(5, comma)
        if (!metadata.endsWith(";base64", ignoreCase = true)) return null
        val type = metadata.dropLast(7).normalizedMimeType()
        if (type !in rasterMimeTypes) return null
        val data = normalized.substring(comma + 1)
        return if (dataCharacters.matches(data)) ImageReference.Inline(data, type) else null
    }
    if (!loadPostImages) return null
    return resolveHttpImage(normalized, base)?.let(ImageReference::Network)
}

private fun resolveHttpImage(normalized: String, base: HttpUrl?): HttpUrl? {
    if (normalized.isEmpty() || normalized.startsWith('#') || normalized.length > MAX_URL ||
        normalized.any { it < ' ' || it == '\u007f' || it == '\\' }
    ) {
        return null
    }
    val uri = try {
        URI(normalized)
    } catch (_: URISyntaxException) {
        return null
    }
    if (uri.isOpaque || uri.rawUserInfo != null || ((uri.isAbsolute || uri.rawAuthority != null) && uri.host == null)) return null
    val resolved = (base?.resolve(normalized) ?: normalized.toHttpUrlOrNull()) ?: return null
    if (!resolved.isForumImage()) return null
    return if (resolved.fragment == null) resolved else resolved.newBuilder().fragment(null).build()
}

private const val MAX_IMAGE_SIDE = 8192
private const val MAX_IMAGE_PIXELS = 24L * 1024 * 1024
private const val MAX_ANIMATED_PIXELS = 4L * 1024 * 1024
private const val MAX_RASTER_SIDE = 1536
private const val MAX_ANIMATED_SIDE = 768
private val imageLoadPermits = Semaphore(3)

internal sealed interface DocumentImageFrame {
    val width: Int
    val height: Int

    class Raster(nativeBitmap: Bitmap, override val width: Int, override val height: Int) : DocumentImageFrame {
        val bitmap: ImageBitmap = nativeBitmap.asImageBitmap()
    }

    class Animated(
        initial: Drawable,
        private val bytes: ByteArray,
        private val mimeType: String,
        override val width: Int,
        override val height: Int,
    ) : DocumentImageFrame {
        private var cached: Drawable? = initial

        @RequiresApi(Build.VERSION_CODES.P)
        fun acquire(): Drawable? {
            synchronized(this) {
                cached?.let {
                    cached = null
                    return it
                }
            }
            return try {
                decodeAnimationDrawable(bytes, mimeType)?.drawable as? AnimatedImageDrawable
            } catch (_: IOException) {
                null
            } catch (_: RuntimeException) {
                null
            }
        }
    }

    class StaticDrawable(
        val drawable: Drawable,
        override val width: Int,
        override val height: Int,
    ) : DocumentImageFrame
}

private const val IMAGE_LOAD_TIMEOUT_MS = 12_000L
private const val IMAGE_CANDIDATE_TIMEOUT_MS = 4_000L

private suspend fun Context.loadDocumentImageCandidates(candidates: List<ImageCandidate>, preferred: Int): LoadedDocumentImage? {
    if (candidates.isEmpty()) return null
    val ordered = if (preferred == 0) {
        candidates
    } else {
        candidates.toMutableList().apply {
            val selected = removeAt(preferred)
            add(0, selected)
        }
    }
    return imageLoadPermits.withPermit {
        withTimeoutOrNull(IMAGE_LOAD_TIMEOUT_MS.milliseconds) {
            for ((index, candidate) in ordered.withIndex()) {
                val frame = if (index == ordered.lastIndex) {
                    loadDocumentImage(candidate.reference)
                } else {
                    withTimeoutOrNull(IMAGE_CANDIDATE_TIMEOUT_MS.milliseconds) { loadDocumentImage(candidate.reference) }
                } ?: continue
                return@withTimeoutOrNull LoadedDocumentImage(candidate, frame)
            }
            null
        }
    }
}

private suspend fun Context.loadDocumentImage(reference: ImageReference): DocumentImageFrame? {
    return try {
        withContext(Dispatchers.IO) {
            val payload = when (reference) {
                is ImageReference.Inline -> {
                    val bytes = Base64.decode(reference.data.replace(dataWhitespace, ""), Base64.DEFAULT)
                    ImagePayload(bytes, reference.mimeType)
                }

                is ImageReference.InlineSvg -> {
                    val svg = reference.element.clone()
                    for (node in svg.select("[style]")) {
                        val importantProperties = mutableSetOf<String>()
                        for (declaration in node.attr("style").splitToSequence(';')) {
                            val property = declaration.substringBefore(':').trim().lowercase()
                            if (property !in svgPresentationAttributes) continue
                            val value = declaration.substringAfter(':', "").trim()
                            val important = cssImportant.find(value)
                            val presentation = important?.let { value.substring(0, it.range.first).trimEnd() } ?: value
                            if (presentation.isEmpty() || (important == null && property in importantProperties)) continue
                            node.attr(property, presentation)
                            if (important != null) importantProperties.add(property)
                        }
                        node.removeAttr("style")
                    }
                    if (!svg.hasAttr("color")) svg.attr("color", "#" + reference.color.toString(16).padStart(6, '0'))
                    if (svg.hasClass("octicon") && !svg.hasAttr("fill")) svg.attr("fill", "currentColor")
                    ImagePayload(svg.outerHtml().encodeToByteArray(), SVG_MIME)
                }

                is ImageReference.Network -> loadPostImage(reference.url) ?: return@withContext null
            }
            if (payload.mimeType == SVG_MIME) {
                decodeDocumentSvg(payload.bytes)
            } else {
                decodeDocumentRaster(payload.bytes, payload.mimeType.normalizedMimeType())
            }
        }
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}

// GIF has no animation flag. WebP marks animation in VP8X; HEIF sequences use a sequence brand.
private fun ByteArray.mayAnimate(mime: String): Boolean = when (mime) {
    "image/gif" -> true
    "image/webp" -> size > 20 && decodeToString(12, 16) == "VP8X" && this[20].toInt() and 2 != 0
    "image/heif", "image/avif" -> size >= 12 && decodeToString(8, 12) in sequenceBrands
    else -> false
}

private val sequenceBrands = setOf("msf1", "hevc", "hevx", "hevm", "hevs", "avis")

private suspend fun Context.decodeDocumentRaster(bytes: ByteArray, expectedMime: String): DocumentImageFrame? {
    if (expectedMime !in rasterMimeTypes) return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && bytes.mayAnimate(expectedMime)) {
        return decodeAnimationContainer(bytes, expectedMime)
    }
    val bounds = bytes.imageBounds()
    val width = bounds.outWidth
    val height = bounds.outHeight
    if (bounds.outMimeType.orEmpty().normalizedMimeType() != expectedMime ||
        width !in 1..MAX_IMAGE_SIDE || height !in 1..MAX_IMAGE_SIDE || width.toLong() * height > MAX_IMAGE_PIXELS
    ) {
        return null
    }
    val bitmap = decodeStaticImage(bytes, MAX_RASTER_SIDE) ?: return null
    // Coil applies EXIF rotation; layout still needs the original dimensions, not the sampled size.
    if ((width > height) != (bitmap.width > bitmap.height)) return DocumentImageFrame.Raster(bitmap, height, width)
    return DocumentImageFrame.Raster(bitmap, width, height)
}

private class DecodedAnimation(val drawable: Drawable, val width: Int, val height: Int)

@RequiresApi(Build.VERSION_CODES.P)
private fun decodeAnimationDrawable(bytes: ByteArray, expectedMime: String): DecodedAnimation? {
    var width = 0
    var height = 0
    val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
        val type = info.mimeType.normalizedMimeType()
        if (type != expectedMime) throw IOException("Unsupported image type")
        width = info.size.width
        height = info.size.height
        val limit = if (info.isAnimated) MAX_ANIMATED_PIXELS else MAX_IMAGE_PIXELS
        if (width !in 1..MAX_IMAGE_SIDE || height !in 1..MAX_IMAGE_SIDE || width.toLong() * height > limit) {
            throw IOException("Document image dimensions exceed limits")
        }
        val side = if (info.isAnimated) MAX_ANIMATED_SIDE else MAX_RASTER_SIDE
        if (maxOf(width, height) > side) {
            val scale = side.toFloat() / maxOf(width, height)
            decoder.setTargetSize((width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1))
        }
    }
    return DecodedAnimation(drawable, width, height)
}

@RequiresApi(Build.VERSION_CODES.P)
private fun decodeAnimationContainer(bytes: ByteArray, expectedMime: String): DocumentImageFrame? {
    val decoded = decodeAnimationDrawable(bytes, expectedMime) ?: return null
    return when (val drawable = decoded.drawable) {
        is BitmapDrawable -> DocumentImageFrame.Raster(drawable.bitmap, decoded.width, decoded.height)
        is AnimatedImageDrawable -> DocumentImageFrame.Animated(drawable, bytes, expectedMime, decoded.width, decoded.height)
        else -> null
    }
}

private const val SVG_NAMESPACE = "http://www.w3.org/2000/svg"
private const val XLINK_NAMESPACE = "http://www.w3.org/1999/xlink"
private const val MAX_SVG_ELEMENTS = 2_048
private const val MAX_SVG_DEPTH = 24
private const val MAX_SVG_REFERENCE_DEPTH = 48
private const val MAX_SVG_EXPANSION = 16_384
private val svgElements = setOf(
    "svg", "g", "defs", "title", "desc", "path", "rect", "circle", "ellipse", "line", "polyline", "polygon",
    "text", "tspan", "linearGradient", "radialGradient", "stop", "clipPath", "mask", "metadata", "symbol", "use", "pattern",
    "filter", "feGaussianBlur", "feOffset", "feMerge", "feMergeNode", "feColorMatrix", "feBlend", "feFlood",
    "feComposite", "feDropShadow",
)
private val svgGradients = setOf("linearGradient", "radialGradient")
private val svgHrefElements = svgGradients + setOf("use", "pattern")
private val svgPaintAttributes = setOf("fill", "stroke", "clip-path", "mask", "filter", "pattern")
private val svgPresentationAttributes = svgPaintAttributes + setOf(
    "color", "opacity", "fill-opacity", "fill-rule", "stroke-width", "stroke-opacity",
    "stroke-linecap", "stroke-linejoin", "stroke-miterlimit", "stroke-dasharray", "stroke-dashoffset",
    "clip-rule", "stop-color", "stop-opacity", "visibility", "display",
)
private val cssImportant = Regex("\\s*!\\s*important$", RegexOption.IGNORE_CASE)
private const val SVG_ID = "[^\\p{C}\\p{Z}\"'<>\\\\()]+"
private val localSvgHref = Regex("#($SVG_ID)")

private val localSvgPaint = Regex(
    "url\\(\\s*(['\"]?)#($SVG_ID)\\1\\s*\\)(?:\\s*([a-z]+|#[0-9a-f]+|(?:rgba?|hsla?)\\([0-9.,%+\\s-]+\\)))?",
    RegexOption.IGNORE_CASE,
)

private class SvgElement(val name: String) {
    val dependencies = ArrayList<SvgElement>()
    var depth = 0
    var expandedCount = 0
}

private data class SvgReference(val source: SvgElement, val attribute: String, val id: String)

private fun isSupportedSvg(bytes: ByteArray): Boolean {
    if (bytes.size > MAX_IMAGE_BYTES) return false
    val parser = Xml.newPullParser()
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
    parser.setInput(bytes.inputStream(), null)
    val ids = HashMap<String, SvgElement>()
    val references = ArrayList<SvgReference>()
    val parents = ArrayList<SvgElement>(MAX_SVG_DEPTH)
    var root: SvgElement? = null
    var count = 0
    while (true) {
        when (parser.nextToken()) {
            XmlPullParser.DOCDECL, XmlPullParser.PROCESSING_INSTRUCTION -> return false

            XmlPullParser.ENTITY_REF -> if (parser.text == null) return false

            XmlPullParser.END_DOCUMENT -> break

            XmlPullParser.END_TAG -> parents.removeAt(parents.lastIndex)

            XmlPullParser.START_TAG -> {
                val name = parser.name
                if (++count > MAX_SVG_ELEMENTS || parser.depth > MAX_SVG_DEPTH || parser.attributeCount > 64 ||
                    name !in svgElements || (parser.namespace.isNotEmpty() && parser.namespace != SVG_NAMESPACE)
                ) {
                    return false
                }
                val node = SvgElement(name)
                val parent = parents.lastOrNull()
                if (parent == null) {
                    if (root != null || name != "svg") return false
                    root = node
                } else {
                    parent.dependencies.add(node)
                }
                parents.add(node)
                for (i in 0 until parser.attributeCount) {
                    val attr = parser.getAttributeName(i).lowercase()
                    val value = parser.getAttributeValue(i).trim()
                    if (attr == "style" || attr.startsWith("on") || value.length > 65_536) return false
                    when {
                        attr == "id" -> if (ids.put(value, node) != null) return false

                        attr == "href" -> {
                            val namespace = parser.getAttributeNamespace(i)
                            if (name !in svgHrefElements || (namespace.isNotEmpty() && namespace != XLINK_NAMESPACE)) return false
                            val id = localSvgHref.matchEntire(value)?.groupValues?.get(1) ?: return false
                            references.add(SvgReference(node, attr, id))
                        }

                        value.contains("url(", ignoreCase = true) -> {
                            if (attr !in svgPaintAttributes) return false
                            val paint = localSvgPaint.matchEntire(value) ?: return false
                            if (paint.groups[3] != null && attr != "fill" && attr != "stroke") return false
                            references.add(SvgReference(node, attr, paint.groupValues[2]))
                        }
                    }
                }
            }
        }
    }
    for ((source, attribute, id) in references) {
        val target = ids[id] ?: continue
        val validTarget = when (attribute) {
            "clip-path" -> target.name == "clipPath"

            "mask" -> target.name == "mask"

            "href" -> when (source.name) {
                "use" -> true
                "pattern" -> target.name == "pattern"
                else -> target.name in svgGradients
            }

            else -> true
        }
        if (!validTarget) return false
        source.dependencies.add(target)
    }
    return root?.let { measureSvgExpansion(it, MAX_SVG_REFERENCE_DEPTH) } == true
}

private fun measureSvgExpansion(node: SvgElement, remainingDepth: Int): Boolean {
    if (remainingDepth <= 0 || node.expandedCount < 0 || node.depth > remainingDepth) return false
    if (node.expandedCount > 0) return true
    node.expandedCount = -1
    var count = 1
    var depth = 1
    for (dependency in node.dependencies) {
        if (!measureSvgExpansion(dependency, remainingDepth - 1)) return false
        count += dependency.expandedCount
        if (count > MAX_SVG_EXPANSION) return false
        depth = maxOf(depth, dependency.depth + 1)
    }
    node.expandedCount = count
    node.depth = depth
    return true
}

private val svgParser by lazy {
    SVG.setInternalEntitiesEnabled(false)
    SVG::getFromInputStream
}

internal fun decodeDocumentSvg(bytes: ByteArray, targetEdge: Int? = null): DocumentImageFrame.StaticDrawable? = try {
    if (!isSupportedSvg(bytes)) throw IOException("Unsupported or oversized SVG structure")
    val svg = svgParser(bytes.inputStream())
    val viewBox = svg.documentViewBox
    val width = svg.documentWidth.takeIf { it.isFinite() && it > 0f } ?: viewBox?.width() ?: 300f
    val height = svg.documentHeight.takeIf { it.isFinite() && it > 0f } ?: viewBox?.height() ?: 150f
    if (width !in 1f..MAX_IMAGE_SIDE.toFloat() || height !in 1f..MAX_IMAGE_SIDE.toFloat()) {
        throw IOException("Invalid SVG dimensions")
    }
    val edge = maxOf(width, height)
    val scale = targetEdge?.let { it / edge } ?: minOf(2f, MAX_RASTER_SIDE / edge)
    if (viewBox == null) svg.setDocumentViewBox(0f, 0f, width, height)
    svg.setDocumentWidth("100%")
    svg.setDocumentHeight("100%")
    val picture = svg.renderToPicture(
        (width * scale).roundToInt().coerceAtLeast(1),
        (height * scale).roundToInt().coerceAtLeast(1),
    )
    DocumentImageFrame.StaticDrawable(
        PictureDrawable(picture),
        width.roundToInt(),
        height.roundToInt(),
    )
} catch (_: SVGParseException) {
    null
} catch (_: XmlPullParserException) {
    null
} catch (_: IOException) {
    null
}
