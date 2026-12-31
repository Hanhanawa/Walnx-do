package com.hanhanawa.walnxdo.ui.component

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import com.hanhanawa.walnxdo.ui.component.markdown.CodeBlockViewer
import com.hanhanawa.walnxdo.ui.component.markdown.DocumentContentState
import com.hanhanawa.walnxdo.ui.component.markdown.DocumentImage
import com.hanhanawa.walnxdo.ui.component.markdown.DocumentImageViewer
import com.hanhanawa.walnxdo.ui.component.markdown.LocalReadingDocument
import com.hanhanawa.walnxdo.ui.component.markdown.isDocumentEmoji
import com.hanhanawa.walnxdo.ui.component.markdown.readingRows
import com.hanhanawa.walnxdo.ui.screen.topic.TableRowsScreen
import androidx.compose.foundation.layout.BoxWithConstraints
import com.hanhanawa.walnxdo.ui.component.markdown.DocumentPreview
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.DocumentFormat
import com.hanhanawa.walnxdo.model.ModuleReadme
import com.hanhanawa.walnxdo.ui.component.markdown.DocumentBlockActions
import com.hanhanawa.walnxdo.ui.component.markdown.DocumentPalette
import com.hanhanawa.walnxdo.ui.component.markdown.DocumentPreferences
import com.hanhanawa.walnxdo.ui.component.markdown.LocalDocumentBlockActions
import com.hanhanawa.walnxdo.ui.component.markdown.LocalDocumentPalette
import com.hanhanawa.walnxdo.ui.component.markdown.LocalDocumentPreferences
import com.hanhanawa.walnxdo.ui.component.markdown.rememberDocumentContentState
import com.hanhanawa.walnxdo.ui.navigation.LocalWebLinks
import android.widget.Toast
import org.jsoup.nodes.Element

// Track the heading's coordinates, not a past scroll offset.
class HeadingAnchor(val postId: Long, val index: Int) {
    internal var coordinates by mutableStateOf<LayoutCoordinates?>(null)
}

@Composable
internal fun postPreviewStyle(): TextStyle =
    MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = TextUnit.Unspecified)

@Composable
fun WearHtmlContent(
    markdown: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onOpenMermaid: ((String) -> Unit)? = null,
    headingAnchor: HeadingAnchor? = null,
    maxImageHeight: Dp? = null,
    maxImageWidth: Dp? = null,
    insetByCard: Boolean = false,
    previewLines: Int? = null,
    expanded: Boolean = false,
    onPreviewMeasured: (height: Int, overflow: Boolean) -> Unit = { _, _ -> },
    itemKey: String? = null,
    format: DocumentFormat = DocumentFormat.MARKDOWN,
    loadPostImages: Boolean = false,
    bodyStyle: TextStyle? = null,
) {
    MarkdownDocument(
        markdown, compact, insetByCard, onOpenMermaid, maxImageHeight, maxImageWidth,
        format = format,
        loadPostImages = loadPostImages,
        bodyStyle = bodyStyle,
    ) { nativeDocument, horizontal ->
        val colors = MaterialTheme.colorScheme
        if (nativeDocument != null) {
            val itemCount = nativeDocument.itemCount
            // A single text/emoji paragraph can wrap to its content without a page viewport.
            if (bodyStyle != null && itemCount == 1 && previewLines == null && headingAnchor == null) {
                val paragraph = nativeDocument.previewNodes(0).singleOrNull() as? Element
                if (paragraph?.normalName() == "p" && paragraph.children().all { it.isDocumentEmoji() || it.normalName() == "br" }) {
                    nativeDocument.Item(0, Dp.Unspecified, modifier.width(IntrinsicSize.Max), verticalEdgePadding = 0.dp)
                    return@MarkdownDocument
                }
            }
            val target = headingAnchor?.let { nativeDocument.itemForBlock(it.index) }
            val contentModifier = modifier.fillMaxWidth().padding(horizontal = horizontal)
            val block: @Composable (Int, Dp, Int) -> Unit = { index, width, maxLines ->
                val anchorModifier = if (headingAnchor != null && index == target) {
                    Modifier.onGloballyPositioned { headingAnchor.coordinates = it }
                } else Modifier
                nativeDocument.Item(
                    index,
                    modifier = anchorModifier,
                    viewportWidth = width,
                    maxLines = maxLines,
                    verticalEdgePadding = if (insetByCard) 0.dp else 16.dp,
                )
            }
            // Append blocks as the reader approaches the end of the card.
            val reading = LocalReadingDocument.current
            val viewport = LocalWindowInfo.current.containerSize.height
            var loaded by rememberSaveable(markdown.hashCode(), format) { mutableIntStateOf(4) }
            val visibleCount = if (itemKey == null) itemCount else minOf(itemCount, maxOf(loaded, (target ?: -1) + 1))
            val marks = remember(visibleCount) { IntArray(visibleCount + 1) }
            val full = previewLines == null || expanded || headingAnchor != null
            val track = Modifier.onGloballyPositioned { coordinates ->
                if (viewport <= 0 || !coordinates.isAttached) return@onGloballyPositioned
                val top = coordinates.positionInRoot().y
                if (visibleCount < itemCount && top + coordinates.size.height < viewport * 1.6f) {
                    loaded = minOf(visibleCount + 3, itemCount)
                } else if (loaded < visibleCount) {
                    loaded = visibleCount
                }
                if (reading != null && reading.format == format && reading.content == markdown) {
                    reading.track(coordinates, marks, viewport)
                }
            }
            if (previewLines != null) {
                DocumentPreview(
                    modifier = if (full) contentModifier.then(track) else contentModifier,
                    count = itemCount,
                    nodes = nativeDocument::previewNodes,
                    lineLimit = previewLines,
                    expandedMarks = marks.takeIf { full },
                    onMeasured = { height, overflow, count ->
                        if (count > loaded) loaded = count
                        onPreviewMeasured(height, overflow)
                    },
                    content = block,
                )
            } else {
                BoxWithConstraints(contentModifier) {
                    val width = maxWidth
                    Layout(
                        content = { repeat(visibleCount) { block(it, width, Int.MAX_VALUE) } },
                        modifier = Modifier.fillMaxWidth().then(track),
                    ) { children, constraints ->
                        val inner = constraints.copy(minHeight = 0, minWidth = 0)
                        val measured = children.mapIndexed { i, child ->
                            child.measure(inner).also { marks[i + 1] = marks[i] + it.height }
                        }
                        layout(constraints.maxWidth, marks.last()) {
                            measured.forEachIndexed { index, placeable -> placeable.placeRelative(0, marks[index]) }
                        }
                    }
                }
            }
        } else {
            // Reserve space while the document is being parsed.
            Box(
                modifier = modifier.fillMaxWidth().padding(horizontal = horizontal).heightIn(min = 44.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = stringResource(R.string.markdown_parsing),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

// Keep viewers alive when their source blocks scroll off screen.
@Composable
internal fun MarkdownDocument(
    markdown: String,
    compact: Boolean = false,
    insetByCard: Boolean = false,
    onOpenMermaid: ((String) -> Unit)? = null,
    maxImageHeight: Dp? = null,
    maxImageWidth: Dp? = null,
    format: DocumentFormat = DocumentFormat.MARKDOWN,
    loadPostImages: Boolean = false,
    bodyStyle: TextStyle? = null,
    reveal: suspend (Int) -> Unit = {},
    content: @Composable (DocumentContentState?, Dp) -> Unit,
) {
    val latestOnOpenMermaid by rememberUpdatedState(onOpenMermaid)
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val resources = LocalResources.current
    val webLinks = LocalWebLinks.current
    val uriHandler = remember(webLinks, context) {
        object : UriHandler {
            override fun openUri(uri: String) {
                try {
                    webLinks.openUri(uri)
                } catch (_: Exception) {
                    Toast.makeText(context, resources.getString(R.string.post_link_open_failed, uri), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val dark = colors.background.luminance() < 0.5f
    val baseBody = when {
        compact && !insetByCard -> MaterialTheme.typography.bodyExtraSmall
        compact -> postPreviewStyle()
        else -> MaterialTheme.typography.bodySmall.copy(lineHeight = TextUnit.Unspecified)
    }
    val viewport = currentViewportSize()
    val prefs = DocumentPreferences(
        loadPostImages = loadPostImages,
        compact = compact,
        paragraphGap = if (compact) 4.dp else 8.dp,
        maxImageHeightDp = (maxImageHeight ?: viewport.height * if (compact) 0.42f else 0.82f).value,
        maxImageWidthDp = maxImageWidth?.value,
    )
    var fullCode by remember(markdown, format) { mutableStateOf<Element?>(null) }
    var fullTable by remember(markdown, format) { mutableStateOf<Element?>(null) }
    var fullImage by remember(markdown, format) { mutableStateOf<DocumentImage?>(null) }
    var fullMermaid by remember(markdown, format) { mutableStateOf<String?>(null) }
    val blockActions = remember(markdown, format) {
        DocumentBlockActions(
            onOpenCode = { fullCode = it },
            onOpenTable = { fullTable = it },
            onOpenImage = { fullImage = it },
            onOpenMermaid = { code ->
                val handler = latestOnOpenMermaid
                if (handler != null) handler(code) else fullMermaid = code
            },
        )
    }

    val horizontal = if (insetByCard) 0.dp else (viewport.width * 0.025f).coerceIn(3.dp, 7.dp)

    CompositionLocalProvider(
        LocalUriHandler provides uriHandler,
        LocalDocumentPreferences provides prefs,
        LocalDocumentBlockActions provides blockActions,
        LocalDocumentPalette provides DocumentPalette(
            bodyStyle ?: baseBody.copy(color = colors.onSurface),
            colors.onSurfaceVariant,
            colors.primary,
            colors.outlineVariant,
            colors.surfaceContainerHigh,
            colors.surfaceContainerLow,
            dark,
            highlight = colors.tertiaryContainer,
            onHighlight = colors.onTertiaryContainer,
            onLink = colors.onPrimary,
        ),
    ) {
        val document = remember(markdown, format) {
            ModuleReadme(
                content = markdown,
                baseUrl = "https://linux.do",
                format = format,
            )
        }
        content(rememberDocumentContentState(document, reveal), horizontal)
    }
    fullCode?.let { CodeBlockViewer(it) { fullCode = null } }
    fullImage?.let { DocumentImageViewer(it) { fullImage = null } }
    fullTable?.let { table ->
        val rows = remember(table) { table.readingRows() }
        val exit = rememberDialogExit({ fullTable = null })
        FullScreenDialog(onDismissRequest = exit.cancel, modifier = exit.modifier) {
            TableRowsScreen(rows, onBack = exit.cancel)
        }
    }
    fullMermaid?.let { code ->
        FullScreenContentDialog(
            title = stringResource(R.string.markdown_mermaid_viewer),
            onDismiss = { fullMermaid = null },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.markdown_mermaid_local_preview),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
                code.lines().filter { it.isNotBlank() }.forEachIndexed { index, line ->
                    Text(
                        text = "${index + 1}. ${line.trim()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surfaceContainerHigh, MaterialTheme.shapes.small)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }

}

@Composable
private fun FullScreenContentDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val exit = rememberDialogExit(onDismiss)
    LongPressMenuPage(
        icon = Icons.Rounded.AccountTree,
        title = title,
        onDismissRequest = exit.cancel,
        modifier = exit.modifier,
    ) { _ ->
        item(key = "fullscreen-content") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                content()
            }
        }
    }
}
