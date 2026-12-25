package com.hanhanawa.walnxdo.ui.component

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.wear.compose.material3.Dialog
import com.hanhanawa.walnxdo.ui.component.markdown.CodeBlockViewer
import com.hanhanawa.walnxdo.ui.component.markdown.DocumentContentState
import com.hanhanawa.walnxdo.ui.component.markdown.DocumentImage
import com.hanhanawa.walnxdo.ui.component.markdown.DocumentImageViewer
import com.hanhanawa.walnxdo.ui.component.markdown.LocalReadingDocument
import com.hanhanawa.walnxdo.ui.component.markdown.readingRows
import com.hanhanawa.walnxdo.ui.screen.topic.TableRowsScreen
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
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
import com.hanhanawa.walnxdo.ui.component.markdown.LocalDocumentTextScale
import com.hanhanawa.walnxdo.ui.component.markdown.rememberDocumentContentState
import com.hanhanawa.walnxdo.ui.navigation.LocalWebLinks
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import android.widget.Toast
import com.hanhanawa.walnxdo.ui.state.PrefValues
import org.jsoup.nodes.Element

// Track the heading's coordinates, not a past scroll offset.
class HeadingAnchor(val postId: Long, val index: Int) {
    internal var coordinates by mutableStateOf<LayoutCoordinates?>(null)
}

// Use the same type scale for text and collapsed height.
@Composable
internal fun markdownBodyStyle(compact: Boolean, insetByCard: Boolean): TextStyle {
    val typography = MaterialTheme.typography
    val body = when {
        compact && !insetByCard -> typography.bodyExtraSmall
        compact || AppPreferences.fontSize == PrefValues.FontSmall -> typography.bodySmall
        AppPreferences.fontSize == PrefValues.FontExtraLarge -> typography.bodyLarge.copy(
            fontSize = typography.titleLarge.fontSize,
            lineHeight = typography.titleLarge.lineHeight,
        )
        AppPreferences.fontSize == PrefValues.FontLarge -> typography.bodyLarge
        else -> typography.bodyMedium
    }
    if (compact) return body
    return when (AppPreferences.lineHeight) {
        PrefValues.LineCompact -> body.copy(lineHeight = body.lineHeight * 0.94f)
        PrefValues.LineLoose -> body.copy(lineHeight = body.lineHeight * 1.18f)
        else -> body
    }
}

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
    previewHeightPx: Int? = null,
    itemKey: String? = null,
) {
    MarkdownDocument(
        markdown, compact, insetByCard, onOpenMermaid, maxImageHeight, maxImageWidth,
    ) { nativeDocument, horizontal ->
        val colors = MaterialTheme.colorScheme
        if (nativeDocument != null) {
            val itemCount = nativeDocument.itemCount
            val target = headingAnchor?.let { nativeDocument.itemForBlock(it.index) }
            val contentModifier = modifier.fillMaxWidth().padding(horizontal = horizontal)
            val block: @Composable (Int, Dp) -> Unit = { index, width ->
                val anchorModifier = if (headingAnchor != null && index == target) {
                    Modifier.onGloballyPositioned { headingAnchor.coordinates = it }
                } else Modifier
                nativeDocument.Item(
                    index,
                    modifier = anchorModifier,
                    viewportWidth = width,
                    verticalEdgePadding = if (insetByCard) 0.dp else 16.dp,
                )
            }
            if (previewHeightPx == null || headingAnchor != null) {
                // Append blocks as the reader approaches the end of the card.
                val reading = LocalReadingDocument.current
                val viewport = LocalWindowInfo.current.containerSize.height
                var loaded by rememberSaveable(markdown.hashCode()) { mutableIntStateOf(4) }
                val visibleCount = if (itemKey == null) itemCount else minOf(itemCount, maxOf(loaded, (target ?: -1) + 1))
                val marks = remember(visibleCount) { IntArray(visibleCount + 1) }
                BoxWithConstraints(contentModifier) {
                    val width = maxWidth
                    Layout(
                        content = { repeat(visibleCount) { block(it, width) } },
                        modifier = Modifier.fillMaxWidth().onGloballyPositioned { coordinates ->
                            if (viewport <= 0 || !coordinates.isAttached) return@onGloballyPositioned
                            val top = coordinates.positionInRoot().y
                            if (visibleCount < itemCount && top + coordinates.size.height < viewport * 1.6f) {
                                loaded = minOf(visibleCount + 3, itemCount)
                            } else if (loaded < visibleCount) {
                                loaded = visibleCount
                            }
                            if (reading != null && reading.markdown == markdown) {
                                reading.track(coordinates, marks, viewport)
                            }
                        },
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
            } else {
                // Measure until the first overflow without truncating Markdown.
                SubcomposeLayout(contentModifier) { constraints ->
                    val width = constraints.maxWidth.toDp()
                    val itemConstraints = Constraints(maxWidth = constraints.maxWidth)
                    val measured = ArrayList<Placeable>()
                    var height = 0
                    for (index in 0 until itemCount) {
                        val item = subcompose(index) { block(index, width) }.single().measure(itemConstraints)
                        measured.add(item)
                        height += item.height
                        if (height > previewHeightPx) break
                    }
                    layout(constraints.maxWidth, height) {
                        var y = 0
                        for (item in measured) {
                            item.placeRelative(0, y)
                            y += item.height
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
    val baseBody = markdownBodyStyle(compact, insetByCard)
    val viewport = currentViewportSize()
    val gap = if (compact) 4.dp else PostCardDefaults.spacing
    val prefs = DocumentPreferences(
        codeStyle = AppPreferences.codeStyle,
        foldCode = AppPreferences.foldCode,
        codeFoldLines = AppPreferences.codeFoldLines,
        showImages = AppPreferences.showImages,
        tableStyle = AppPreferences.tableStyle,
        quoteStyle = AppPreferences.quoteStyle,
        linkStyle = AppPreferences.linkStyle,
        compact = compact,
        paragraphGap = gap,
        maxImageHeightDp = (maxImageHeight ?: viewport.height * if (compact) 0.42f else 0.82f).value,
        maxImageWidthDp = maxImageWidth?.value,
    )
    var fullCode by remember(markdown) { mutableStateOf<Element?>(null) }
    var fullTable by remember(markdown) { mutableStateOf<Element?>(null) }
    var fullImage by remember(markdown) { mutableStateOf<DocumentImage?>(null) }
    var fullMermaid by remember(markdown) { mutableStateOf<String?>(null) }
    val blockActions = remember(markdown) {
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

    val gutter = (viewport.width * 0.025f).coerceIn(3.dp, 7.dp)
    val horizontal = when (AppPreferences.contentWidth) {
        PrefValues.WidthNarrow -> if (insetByCard) gutter else gutter * 2
        PrefValues.WidthFull -> 0.dp
        else -> if (insetByCard) 0.dp else gutter
    }
    val tableAlternate = if (AppPreferences.tableStyle == PrefValues.TableMinimal) colors.background else colors.surfaceContainerLow

    CompositionLocalProvider(
        LocalUriHandler provides uriHandler,
        LocalDocumentTextScale provides 1f,
        LocalDocumentPreferences provides prefs,
        LocalDocumentBlockActions provides blockActions,
        LocalDocumentPalette provides DocumentPalette(
            baseBody.copy(color = colors.onSurface),
            colors.onSurfaceVariant,
            colors.primary,
            if (AppPreferences.tableStyle == PrefValues.TableMinimal) colors.outline.copy(alpha = 0.45f) else colors.outlineVariant,
            colors.surfaceContainerHigh,
            tableAlternate,
            dark,
            highlight = colors.tertiaryContainer,
            onHighlight = colors.onTertiaryContainer,
            onLink = colors.onPrimary,
        ),
    ) {
        val document = remember(markdown) {
            ModuleReadme(
                content = markdown,
                baseUrl = "https://linux.do",
                format = DocumentFormat.MARKDOWN,
            )
        }
        content(rememberDocumentContentState(document, reveal), horizontal)
    }
    fullCode?.let { CodeBlockViewer(it) { fullCode = null } }
    fullImage?.let { DocumentImageViewer(it) { fullImage = null } }
    fullTable?.let { table ->
        val rows = remember(table) { table.readingRows() }
        val close = { fullTable = null }
        Dialog(visible = true, onDismissRequest = close) {
            Background { TableRowsScreen(rows, onBack = close) }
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
    LongPressMenuPage(
        title = title,
        onDismissRequest = onDismiss,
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