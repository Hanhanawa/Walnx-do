package com.hanhanawa.walnxdo.ui.component.markdown

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import com.hanhanawa.walnxdo.ui.state.PrefValues
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.HorizontalDivider
import com.hanhanawa.walnxdo.model.DocumentFormat
import com.hanhanawa.walnxdo.model.DocumentNavigation
import com.hanhanawa.walnxdo.model.ModuleReadme
import com.hanhanawa.walnxdo.model.navigation
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node

internal val LocalDocumentWidth = compositionLocalOf { Dp.Unspecified }

@Composable
fun NativeDocumentContent(
    document: ModuleReadme,
    loading: MutableState<Boolean>,
    modifier: Modifier = Modifier,
    pendingContent: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalDocumentPolicy provides document.policy) {
        val parsed = rememberNativeDocument(document.content, document.format == DocumentFormat.MARKDOWN)
        SideEffect { loading.value = parsed == null }
        if (parsed == null) {
            pendingContent()
            return@CompositionLocalProvider
        }
        NativeDocumentContent(parsed, document.baseUrl, modifier)
    }
}

@Composable
internal fun NativeDocumentContent(document: NativeDocument, baseUrl: String?, modifier: Modifier = Modifier) {
    val renderer = rememberDocumentRenderer(document, baseUrl)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        CompositionLocalProvider(LocalDocumentWidth provides maxWidth) {
            SelectionContainer {
                DocumentBlocks(document.blocks, renderer, renderer.palette.body, Modifier.fillMaxWidth())
            }
        }
    }
}

private const val SynchronousDocumentLimit = 4000

// Cache the opening post's parse tree, not its per-card rendering state.
internal class ReadingDocument(val markdown: String) {
    val parsed by lazy { NativeDocument.parse(markdown, isMarkdown = true, lazy = true, escapeHtml = false) }
    var ready by mutableStateOf(false)
    var blockIndex = -1
        private set
    var blockFraction = 0f
        private set

    // Remember the last block that crossed the center before scrolling back to the menu.
    fun track(coordinates: LayoutCoordinates, offsets: IntArray, viewport: Int) {
        if (offsets.size <= 1) return
        val y = coordinates.localPositionOf(coordinates.findRootCoordinates(), Offset(viewport / 2f, viewport / 2f)).y
        if (!y.isFinite() || y < 0f || y >= offsets.last()) return
        val hit = offsets.binarySearch(y.toInt())
        blockIndex = (if (hit >= 0) hit else -hit - 2).coerceIn(0, offsets.lastIndex - 1)
        val start = offsets[blockIndex]
        blockFraction = ((y - start) / (offsets[blockIndex + 1] - start).coerceAtLeast(1)).coerceIn(0f, 1f)
    }
}

internal val LocalReadingDocument = compositionLocalOf<ReadingDocument?> { null }

@Composable
internal fun rememberReadingDocument(markdown: String?): ReadingDocument? {
    val entry = remember(markdown) { markdown?.let(::ReadingDocument) }
    LaunchedEffect(entry) {
        if (entry == null) return@LaunchedEffect
        withContext(Dispatchers.Default) { entry.parsed }
        entry.ready = true
    }
    return entry
}

@Composable
internal fun rememberNativeDocument(content: String?, isMarkdown: Boolean = false, lazy: Boolean = false, policy: com.hanhanawa.walnxdo.model.DocumentPolicy = LocalDocumentPolicy.current): NativeDocument? {
    val escapeHtml = policy.escapeEmbeddedHtml
    val prepared = LocalReadingDocument.current
    if (isMarkdown && lazy && !escapeHtml && prepared != null && prepared.markdown == content) {
        return if (prepared.markdown.length <= SynchronousDocumentLimit || prepared.ready) prepared.parsed else null
    }
    // Parse short posts synchronously to avoid a first-frame height jump.
    val initial = remember(content, isMarkdown, lazy, escapeHtml) {
        content?.takeIf { it.length <= SynchronousDocumentLimit }?.let { NativeDocument.parse(it, isMarkdown, lazy, escapeHtml) }
    }
    var document by remember(content, isMarkdown, lazy, escapeHtml) { mutableStateOf(initial) }
    LaunchedEffect(content, isMarkdown, lazy, escapeHtml) {
        if (content != null && document == null) {
            document = withContext(Dispatchers.Default) { NativeDocument.parse(content, isMarkdown, lazy, escapeHtml) }
        }
    }
    return document
}

internal class DocumentRequest(val destination: DocumentDestination, val complete: () -> Unit)

internal class DocumentRenderer(
    val baseUrl: String?,
    val palette: DocumentPalette,
    val codeSyntax: DocumentCodeSyntax,
    val syntaxColors: SyntaxColors,
    val imageSelections: DocumentImageSelections,
    val follow: (String) -> Unit,
    private val requested: () -> DocumentRequest?,
) {
    @Composable
    fun requestFor(element: Element): DocumentRequest? = matching(element) { it.element === element }

    @Composable
    fun requestFor(elements: Set<Element>): DocumentRequest? = if (elements.isEmpty()) null else matching(elements) { it.element in elements }

    @Composable
    fun disclosureRequest(element: Element): DocumentRequest? = matching(element) { element in it.disclosures }

    @Composable
    fun itemStartRequest(index: Int): DocumentRequest? = matching(index) { it.anchorAtItemStart && it.blockIndex == index }

    @Composable
    fun tableRequest(table: Element): DocumentRequest? = matching(table) { destination ->
        val target = destination.element
        when (target.normalName()) {
            "thead", "tbody", "tfoot", "colgroup" -> target.parent() === table
            "tr", "col" -> target.parent() === table || target.parent()?.parent() === table
            else -> false
        }
    }

    @Composable
    private fun matching(key: Any, matches: (DocumentDestination) -> Boolean): DocumentRequest? = remember(this, key) { derivedStateOf(structuralEqualityPolicy()) { requested()?.takeIf { matches(it.destination) } } }.value
}

data class DocumentPalette(
    val body: TextStyle,
    val muted: Color,
    val link: Color,
    val border: Color,
    val inset: Color,
    val alternate: Color,
    val dark: Boolean,
    val highlight: Color,
    val onHighlight: Color,
    val textScale: Float = 1f,
    val onLink: Color = Color.Unspecified,
)

@Composable
internal fun rememberDocumentRenderer(
    document: NativeDocument?,
    baseUrl: String?,
    reveal: suspend (DocumentDestination) -> Unit = {},
): DocumentRenderer {
    val uriHandler = LocalUriHandler.current
    val scale = LocalDocumentTextScale.current
    val basePalette = LocalDocumentPalette.current
    val palette = basePalette.copy(
        body = basePalette.body.copy(fontSize = basePalette.body.fontSize * scale, lineHeight = basePalette.body.lineHeight * scale),
        textScale = scale,
    )
    val scope = rememberCoroutineScope()
    val latestReveal by rememberUpdatedState(reveal)
    val codeSyntax = remember(document) { DocumentCodeSyntax() }
    val scheme = MaterialTheme.colorScheme
    val syntaxColors = remember(scheme, palette.inset) { SyntaxColors(scheme, palette.inset) }
    val imageSelections = remember(document) { DocumentImageSelections() }
    return remember(document, baseUrl, palette, uriHandler, syntaxColors) {
        var request by mutableStateOf<DocumentRequest?>(null)
        var navigation: Job? = null
        DocumentRenderer(
            baseUrl,
            palette,
            codeSyntax,
            syntaxColors,
            imageSelections,
            follow = follow@{ target ->
                val uri = target.toDocumentUri(baseUrl) ?: return@follow
                val fragment = uri.fragment
                if (fragment != null && (
                        target.startsWith('#') || ModuleReadme("", baseUrl.orEmpty()).navigation(
                            uri.toString(),
                            hasGesture = true,
                            mainFrame = true,
                        ) == DocumentNavigation.ANCHOR
                        )
                ) {
                    val anchors = document?.anchors ?: return@follow
                    val lower = fragment.lowercase()
                    val destination = anchors[fragment] ?: anchors[lower]
                        ?: anchors["user-content-$fragment"] ?: anchors["user-content-$lower"] ?: return@follow
                    navigation?.cancel()
                    navigation = scope.launch {
                        latestReveal(destination)
                        request = DocumentRequest(destination) { request = null }
                    }
                } else {
                    val url = uri.toString()
                    if (ModuleReadme("", baseUrl.orEmpty()).navigation(url, hasGesture = true, mainFrame = true) == DocumentNavigation.EXTERNAL) {
                        try {
                            uriHandler.openUri(url)
                        } catch (_: IllegalArgumentException) { }
                    }
                }
            },
            requested = { request },
        )
    }
}

private fun String.toDocumentUri(baseUrl: String?): URI? = runCatching {
    val target = URI(trim().replace(" ", "%20"))
    if (baseUrl == null) target else URI(baseUrl).resolve(target)
}.getOrNull()

val LocalDocumentTextScale = compositionLocalOf { 1f }
val LocalDocumentPalette = compositionLocalOf<DocumentPalette> { error("Document palette is required") }
internal val LocalDocumentPolicy = compositionLocalOf<com.hanhanawa.walnxdo.model.DocumentPolicy> {
    com.hanhanawa.walnxdo.model.DocumentPolicy.PublicHttps()
}

@Composable
private fun DocumentBlocks(
    blocks: List<List<Node>>,
    renderer: DocumentRenderer,
    style: TextStyle,
    modifier: Modifier = Modifier,
    spacing: Arrangement.Vertical? = null,
) {
    val compact = LocalDocumentPreferences.current.compact
    val resolvedSpacing = spacing ?: Arrangement.spacedBy(if (compact) 4.dp else 12.dp)
    Column(modifier, verticalArrangement = resolvedSpacing) {
        for (block in blocks) DocumentBlock(block, renderer, style)
    }
}

@Composable
private fun DocumentChildren(
    element: Element,
    renderer: DocumentRenderer,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(element) { documentBlocks(element.childNodes()) }
    DocumentBlocks(blocks, renderer, style, modifier)
}

@Composable
private fun DocumentBlock(
    nodes: List<Node>,
    renderer: DocumentRenderer,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val floated = floatImage(nodes)
    if (floated != null && nodes.size > 1) {
        val blockActions = LocalDocumentBlockActions.current
        BoxWithConstraints(modifier.fillMaxWidth()) {
            val image = rememberDocumentImage(floated, renderer.baseUrl, renderer.imageSelections, maxWidth * 0.55f, LocalDocumentWidth.current)
            val imageFirst = (floated.attr("align") == "left") == (LocalLayoutDirection.current == LayoutDirection.Ltr)
            val show = LocalDocumentPreferences.current.showImages
            val openImage: (() -> Unit)? = blockActions?.takeIf { show }
                ?.let { actions -> { actions.onOpenImage(image) } }
            val compact = LocalDocumentPreferences.current.compact
            val floatGap = if (compact) 6.dp else 8.dp
            Row(horizontalArrangement = Arrangement.spacedBy(floatGap)) {
                if (imageFirst) image.Content(modifier = Modifier.documentAnchor(floated, renderer), onClick = openImage)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(floatGap)) {
                    for (index in 1 until nodes.size) DocumentBlock(listOf(nodes[index]), renderer, style)
                }
                if (!imageFirst) image.Content(modifier = Modifier.documentAnchor(floated, renderer), onClick = openImage)
            }
        }
        return
    }
    val element = nodes.singleOrNull() as? Element
    if (element == null || !element.isDocumentBlock()) {
        DocumentText(nodes, renderer, style, modifier)
        return
    }
    val formatted = element.documentStyle(style)
    val prefs = LocalDocumentPreferences.current
    val blockModifier = modifier.then(Modifier.documentAnchor(element, renderer))
    when (element.normalName()) {
        "p", "summary" -> DocumentText(element.childNodes(), renderer, formatted, blockModifier)

        "h1", "h2", "h3", "h4", "h5", "h6" -> {
            val level = element.normalName()[1].digitToInt()
            val typography = MaterialTheme.typography
            val headingStyle = when {
                prefs.compact -> typography.titleSmall
                level == 1 -> typography.titleLarge
                level == 2 -> typography.titleMedium
                level == 3 -> typography.titleSmall
                else -> formatted.copy(fontWeight = if (level == 4) FontWeight.Bold else FontWeight.SemiBold)
            }
            val textScale = if (level <= 3 || prefs.compact) renderer.palette.textScale else 1f
            Column(blockModifier.semantics { heading() }, verticalArrangement = Arrangement.spacedBy(if (prefs.compact) 2.dp else 6.dp)) {
                DocumentText(
                    element.childNodes(),
                    renderer,
                    formatted.merge(headingStyle).copy(
                        fontSize = maxOf(headingStyle.fontSize.value * textScale, formatted.fontSize.value).sp,
                        lineHeight = maxOf(headingStyle.lineHeight.value * textScale, formatted.lineHeight.value).sp,
                    ),
                )
                if (level <= 2 && !prefs.compact) DocumentRule(renderer)
            }
        }

        "hr" -> DocumentRule(renderer, blockModifier)

        "pre" -> DocumentCodeBlock(element, renderer, formatted, blockModifier)

        "ol", "ul" -> DocumentList(element, renderer, formatted, blockModifier)

        "dt" -> DocumentChildren(element, renderer, formatted.copy(fontWeight = FontWeight.SemiBold), blockModifier)

        "dd" -> DocumentChildren(element, renderer, formatted, blockModifier.padding(start = 18.dp))

        "dl" -> DocumentBlocks(
            remember(element) { documentBlocks(element.childNodes()) },
            renderer,
            formatted,
            blockModifier,
            spacing = Arrangement.spacedBy(6.dp),
        )

        "blockquote" -> DocumentQuote(element, renderer, formatted.copy(color = renderer.palette.muted), null, blockModifier)

        "details" -> DocumentDetails(element, renderer, formatted, blockModifier)

        "table" -> {
            val tableActions = LocalDocumentBlockActions.current
            if (tableActions != null) {
                ReadingTablePreview(element, renderer, blockModifier, tableActions.onOpenTable)
            } else {
                TableDirection(formatted) {
                    DocumentTable(
                        element,
                        renderer.palette.border,
                        renderer.palette.alternate,
                        renderer.palette.inset,
                        blockModifier,
                        request = renderer.tableRequest(element),
                    ) { cell, alignment, header ->
                        DocumentCell(cell, alignment, header, renderer, formatted)
                    }
                }
            }
        }

        "figcaption" -> DocumentChildren(element, renderer, formatted.copy(color = renderer.palette.muted, fontStyle = FontStyle.Italic), blockModifier)

        "div" -> {
            val accent = if (element.hasClass("markdown-alert")) alertColor(element) else null
            if (accent == null) {
                DocumentChildren(element, renderer, formatted, blockModifier)
            } else {
                DocumentQuote(element, renderer, formatted, accent, blockModifier)
            }
        }

        else -> DocumentChildren(element, renderer, formatted, blockModifier)
    }
}

@Composable
private fun DocumentCodeBlock(
    element: Element,
    renderer: DocumentRenderer,
    formatted: TextStyle,
    modifier: Modifier = Modifier,
) {
    val prefs = LocalDocumentPreferences.current
    val actions = LocalDocumentBlockActions.current
    val context = LocalContext.current
    val raw = remember(element) { element.sourceCode() }
    val lines = remember(raw) { raw.removeSuffix("\n").lines() }
    val language = remember(element) { element.sourceLanguage() }
    if (language.equals("mermaid", ignoreCase = true)) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(renderer.palette.inset, MaterialTheme.shapes.small)
                .clickable(onClickLabel = stringResource(R.string.markdown_open_mermaid)) { actions?.onOpenMermaid?.invoke(raw) }
                .padding(if (prefs.compact) 8.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BasicText(
                text = stringResource(R.string.markdown_mermaid_label),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = renderer.palette.link,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
            AutoMarqueeText(
                text = raw.removeSuffix("\n"),
                maxLines = if (prefs.compact) 3 else 4,
                style = formatted.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = MaterialTheme.typography.labelMedium.fontSize * renderer.palette.textScale,
                    lineHeight = MaterialTheme.typography.labelMedium.lineHeight * renderer.palette.textScale,
                    color = renderer.palette.muted,
                ),
            )
            BasicText(
                text = stringResource(R.string.markdown_open_mermaid_arrow),
                style = MaterialTheme.typography.labelSmall.copy(color = renderer.palette.link),
            )
        }
        return
    }
    val foldLimit = if (prefs.compact) minOf(prefs.codeFoldLines, 4) else prefs.codeFoldLines
    val foldable = (prefs.foldCode || prefs.codeStyle == PrefValues.CodeFold || prefs.compact) && lines.size > foldLimit
    var expanded by rememberSaveable(element.id(), lines.size) { mutableStateOf(false) }
    val collapsed = foldable && !expanded
    val scroll = rememberScrollState()
    val wrap = prefs.codeStyle == PrefValues.CodeWrap || prefs.compact
    val codeBase = if (prefs.compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall
    val codeStyle = formatted.copy(
        fontFamily = FontFamily.Monospace,
        fontSize = codeBase.fontSize * renderer.palette.textScale,
        lineHeight = codeBase.lineHeight * renderer.palette.textScale,
        color = renderer.syntaxColors.text,
    )
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (prefs.compact) 2.dp else 4.dp)) {
        if (!language.isNullOrBlank()) {
            BasicText(
                language, modifier = Modifier.padding(horizontal = 6.dp),
                style = MaterialTheme.typography.labelSmall.copy(color = renderer.palette.link),
            )
        }
        Box(
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                .background(renderer.palette.inset, MaterialTheme.shapes.small)
                .then(if (actions == null) Modifier else Modifier.combinedClickable(
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.markdown_open_code_fullscreen),
                    onClick = { actions.onOpenCode(element) },
                    onLongClickLabel = stringResource(R.string.tools_copy_code),
                    onLongClick = { copySourceCode(context, raw) },
                ))
                .then(if (!wrap) Modifier.horizontalScroll(scroll) else Modifier)
                .padding(if (prefs.compact) 6.dp else 8.dp),
        ) {
            if (collapsed) {
                val code = remember(lines, foldLimit) { lines.take(foldLimit).joinToString("\n") }
                BasicText(text = code, style = codeStyle, softWrap = wrap)
            } else {
                DocumentText(
                    element.childNodes(), renderer, codeStyle,
                    preserveWhitespace = true, wrapCode = wrap,
                    codeHighlights = renderer.codeSyntax.rememberHighlights(element),
                )
            }
        }
        if (foldable || actions != null) {
            // Code actions
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (foldable) {
                    CodeAction(
                        if (expanded) stringResource(R.string.markdown_code_collapse) else stringResource(R.string.markdown_code_expand_all, lines.size),
                        renderer.palette.link,
                    ) {
                        expanded = !expanded
                    }
                }
                if (actions != null) {
                    CodeAction(stringResource(R.string.markdown_open_fullscreen), renderer.palette.link) { actions.onOpenCode(element) }
                }
            }
        }
    }
}

@Composable
private fun CodeAction(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .sizeIn(minWidth = 72.dp, minHeight = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = color, textAlign = TextAlign.Center),
        )
    }
}

@Composable
private fun alertColor(element: Element): Color {
    val scheme = MaterialTheme.colorScheme
    return when {
        element.hasClass("markdown-alert-tip") -> scheme.secondary
        element.hasClass("markdown-alert-important") || element.hasClass("markdown-alert-warning") -> scheme.tertiary
        element.hasClass("markdown-alert-caution") -> scheme.error
        else -> scheme.primary
    }
}

@Composable
private fun DocumentQuote(element: Element, renderer: DocumentRenderer, style: TextStyle, accent: Color?, modifier: Modifier = Modifier) {
    val blocks = remember(element) { documentBlocks(element.childNodes()) }
    val prefs = LocalDocumentPreferences.current
    val nested = remember(element) { element.parents().any { it.normalName() == "blockquote" } }
    val card = prefs.quoteStyle == PrefValues.QuoteCard && !nested
    val line = accent ?: renderer.palette.border
    val limit = with(LocalDensity.current) { (style.lineHeight.toDp() * if (prefs.compact) 3 else 5).roundToPx() }
    var expanded by rememberSaveable(element.id()) { mutableStateOf(false) }
    var overflowing by remember(element) { mutableStateOf(false) }
    val outer = if (card) {
        Modifier.background(renderer.palette.inset, MaterialTheme.shapes.small).padding(if (prefs.compact) 5.dp else 8.dp)
    } else if (!nested) {
        Modifier.drawBehind {
            val stroke = 2.dp.toPx()
            val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - stroke
            drawRect(line, Offset(x, 0f), androidx.compose.ui.geometry.Size(stroke, size.height))
        }.padding(start = if (prefs.compact) 6.dp else 8.dp)
    } else Modifier
    Column(modifier.fillMaxWidth().then(outer)) {
        Column(
            modifier = Modifier.fillMaxWidth().clipToBounds().layout { measurable, constraints ->
                val content = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                overflowing = !nested && content.height > limit
                val height = if (expanded || nested) content.height else minOf(content.height, limit)
                layout(content.width, height.coerceIn(constraints.minHeight, constraints.maxHeight)) { content.placeRelative(0, 0) }
            },
            verticalArrangement = Arrangement.spacedBy(prefs.paragraphGap / 2),
        ) {
            for (block in blocks) {
                val child = block.singleOrNull() as? Element
                val titleStyle = if (accent != null && child?.hasClass("markdown-alert-title") == true) {
                    style.copy(color = accent, fontWeight = FontWeight.SemiBold)
                } else style
                DocumentBlock(block, renderer, titleStyle)
            }
        }
        if (overflowing) {
            CodeAction(
                stringResource(if (expanded) R.string.markdown_quote_collapse else R.string.markdown_quote_expand),
                renderer.palette.link,
            ) { expanded = !expanded }
        }
    }
}

@Composable
private fun DocumentRule(renderer: DocumentRenderer, modifier: Modifier = Modifier) {
    HorizontalDivider(modifier.fillMaxWidth(), color = renderer.palette.border)
}

@Composable
private fun DocumentDetails(element: Element, renderer: DocumentRenderer, style: TextStyle, modifier: Modifier = Modifier) {
    val summary = remember(element) { element.children().firstOrNull { it.normalName() == "summary" } }
    val blocks = remember(element, summary) { documentBlocks(element.childNodes().filterNot { it === summary }) }
    var expanded by rememberSaveable(element.id(), summary?.text(), element.hasAttr("open")) { mutableStateOf(element.hasAttr("open")) }
    val request = renderer.disclosureRequest(element)
    LaunchedEffect(request) { if (request != null) expanded = true }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (LocalDocumentPreferences.current.compact) 4.dp else 8.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(role = Role.Button) { expanded = !expanded }
                .semantics {
                    if (expanded) {
                        collapse {
                            expanded = false
                            true
                        }
                    } else {
                        expand {
                            expanded = true
                            true
                        }
                    }
                }
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(if (expanded) "\u25BE" else "\u25B8", style = style.copy(color = renderer.palette.muted))
            if (summary == null) {
                BasicText(stringResource(R.string.markdown_info), style = style)
            } else {
                DocumentText(summary.childNodes(), renderer, summary.documentStyle(style), Modifier.weight(1f).documentAnchor(summary, renderer))
            }
        }
        if (expanded) DocumentBlocks(blocks, renderer, style, Modifier.padding(start = 16.dp))
    }
}

@Composable
internal fun LazyDocumentBlock(item: DocumentLazyItem.Block, index: Int, viewportWidth: Dp, renderer: DocumentRenderer, style: TextStyle, modifier: Modifier = Modifier) {
    val table = item.tablePlan
    if (table == null || LocalDocumentBlockActions.current != null) {
        DocumentBlock(item.nodes, renderer, style, modifier)
    } else {
        val element = item.nodes.single() as Element
        val formatted = element.documentStyle(style)
        val blockActions = LocalDocumentBlockActions.current
        val tableModifier = (if (index == 0) modifier.then(Modifier.documentAnchor(element, renderer)) else modifier)
            .then(if (blockActions != null) Modifier.clickable(onClickLabel = stringResource(R.string.markdown_open_table_fullscreen)) { blockActions.onOpenTable(element) } else Modifier)
        TableDirection(formatted) {
            table.Item(
                index,
                viewportWidth,
                renderer.palette.border,
                renderer.palette.alternate,
                renderer.palette.inset,
                tableModifier,
                renderer.tableRequest(element),
            ) { cell, alignment, header ->
                DocumentCell(cell, alignment, header, renderer, formatted)
            }
        }
    }
}

@Composable
private fun TableDirection(style: TextStyle, content: @Composable () -> Unit) {
    val direction = when (style.textDirection) {
        TextDirection.Rtl -> LayoutDirection.Rtl
        TextDirection.Ltr -> LayoutDirection.Ltr
        else -> LocalLayoutDirection.current
    }
    CompositionLocalProvider(LocalLayoutDirection provides direction, content = content)
}

@Composable
private fun DocumentCell(cell: Element, alignment: TextAlign, header: Boolean, renderer: DocumentRenderer, style: TextStyle) {
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextDirection.Rtl else TextDirection.Ltr
    val cellStyle = style.copy(textAlign = alignment, textDirection = direction, fontWeight = if (header) FontWeight.SemiBold else style.fontWeight)
    DocumentChildren(cell, renderer, cell.documentStyle(cellStyle), Modifier.documentAnchor(cell, renderer))
}

@Composable
private fun DocumentList(element: Element, renderer: DocumentRenderer, style: TextStyle, modifier: Modifier = Modifier) {
    val entries = remember(element) { documentListEntries(element) }
    val gap = LocalDocumentPreferences.current.paragraphGap / 2
    val measure = rememberTextMeasurer()
    val density = LocalDensity.current
    val width = remember(entries, measure, density, style) {
        with(density) { (entries.maxOfOrNull { measure.measure(it.marker, style = style).size.width } ?: 0).toDp() }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        for (entry in entries) DocumentListRow(entry, width, renderer, style)
    }
}

@Composable
internal fun DocumentListRow(
    entry: DocumentListEntry,
    width: Dp,
    renderer: DocumentRenderer,
    style: TextStyle,
    modifier: Modifier = Modifier,
    markerStyle: TextStyle = style,
) {
    val (item, marker) = entry
    val depth = remember(item) { item.parents().count { it.normalName() == "li" } }
    Row(
        modifier.fillMaxWidth().then(Modifier.documentAnchor(item, renderer)),
        horizontalArrangement = Arrangement.spacedBy(if (depth == 0) 5.dp else 2.dp),
    ) {
        if (marker.isNotEmpty() && depth <= 2) {
            BasicText(marker, Modifier.width(width), markerStyle.copy(textAlign = TextAlign.End, color = renderer.palette.muted), softWrap = false)
        }
        if (depth > 2 && marker.isNotEmpty()) {
            Column(Modifier.weight(1f)) {
                BasicText(marker, style = markerStyle.copy(color = renderer.palette.muted))
                DocumentChildren(item, renderer, item.documentStyle(style), Modifier.fillMaxWidth())
            }
        } else DocumentChildren(item, renderer, item.documentStyle(style), Modifier.weight(1f))
    }
}

internal fun Element.documentStyle(style: TextStyle): TextStyle {
    val align = when (attr("align")) {
        "left" -> TextAlign.Left
        "center" -> TextAlign.Center
        "right" -> TextAlign.Right
        "justify" -> TextAlign.Justify
        else -> if (normalName() == "center") TextAlign.Center else style.textAlign
    }
    val direction = when (attr("dir")) {
        "ltr" -> TextDirection.Ltr
        "rtl" -> TextDirection.Rtl
        "auto" -> TextDirection.Content
        else -> style.textDirection
    }
    val locales = attr("lang").takeIf(String::isNotEmpty)?.let(::LocaleList) ?: style.localeList
    return style.copy(textAlign = align, textDirection = direction, localeList = locales)
}

@Composable
internal fun Modifier.documentAnchor(element: Element, renderer: DocumentRenderer): Modifier {
    if (!element.hasAttr("id")) return this
    return documentAnchor(renderer.requestFor(element))
}

@Composable
internal fun Modifier.documentAnchor(request: DocumentRequest?, bounds: Rect? = null, waitForBounds: Boolean = false): Modifier {
    if (request == null) return this
    val requester = remember { BringIntoViewRequester() }
    var placed by remember(request) { mutableStateOf(false) }
    LaunchedEffect(request, placed, bounds) {
        if (placed && (!waitForBounds || bounds != null)) {
            requester.bringIntoView(bounds)
            request.complete()
        }
    }
    return bringIntoViewRequester(requester).onGloballyPositioned { placed = true }
}
