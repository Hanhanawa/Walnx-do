package com.hanhanawa.walnxdo.ui.component.markdown

import com.hanhanawa.walnxdo.ui.component.LocalPostPolls
import com.hanhanawa.walnxdo.ui.component.PollContent

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.LocalAvatarFetchEnabled
import com.hanhanawa.walnxdo.ui.component.AwaitPageResource
import com.hanhanawa.walnxdo.ui.component.HorizontalDivider
import com.hanhanawa.walnxdo.model.DocumentFormat
import com.hanhanawa.walnxdo.model.DocumentNavigation
import com.hanhanawa.walnxdo.model.ModuleReadme
import com.hanhanawa.walnxdo.model.TopicPost
import com.hanhanawa.walnxdo.model.navigation
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

internal val LocalDocumentWidth = compositionLocalOf { Dp.Unspecified }
internal val LocalDocumentBlockExpansion = compositionLocalOf<((Boolean) -> Unit)?> { null }
internal val LocalEmojiCatalogRevision = compositionLocalOf { 0L }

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
internal class ReadingDocument(val content: String, val format: DocumentFormat) {
    val parsed by lazy { NativeDocument.parse(content, isMarkdown = format == DocumentFormat.MARKDOWN) }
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
internal fun rememberReadingDocument(post: TopicPost?): ReadingDocument? {
    val emojiCatalogRevision = LocalEmojiCatalogRevision.current
    val entry = remember(post?.content, post?.format, emojiCatalogRevision) {
        post?.let { ReadingDocument(it.content, it.format) }
    }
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
    val emojiCatalogRevision = LocalEmojiCatalogRevision.current
    val prepared = LocalReadingDocument.current
    if (lazy && !escapeHtml && prepared != null && prepared.content == content &&
        (prepared.format == DocumentFormat.MARKDOWN) == isMarkdown
    ) {
        if (prepared.content.length > SynchronousDocumentLimit && !prepared.ready) {
            AwaitPageResource(true)
            return null
        }
        return prepared.parsed
    }
    // Parse short posts synchronously to avoid a first-frame height jump.
    val initial = remember(content, isMarkdown, lazy, escapeHtml, emojiCatalogRevision) {
        content?.takeIf { it.length <= SynchronousDocumentLimit }?.let { NativeDocument.parse(it, isMarkdown, lazy, escapeHtml) }
    }
    var document by remember(content, isMarkdown, lazy, escapeHtml, emojiCatalogRevision) { mutableStateOf(initial) }
    AwaitPageResource(content != null && document == null)
    LaunchedEffect(content, isMarkdown, lazy, escapeHtml, emojiCatalogRevision) {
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
    val revealedSpoilers = mutableStateMapOf<Element, Boolean>()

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
    val onLink: Color = Color.Unspecified,
)

@Composable
internal fun rememberDocumentRenderer(
    document: NativeDocument?,
    baseUrl: String?,
    reveal: suspend (DocumentDestination) -> Unit = {},
): DocumentRenderer {
    val uriHandler = LocalUriHandler.current
    val palette = LocalDocumentPalette.current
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
    val resolvedSpacing = spacing ?: Arrangement.spacedBy(LocalDocumentPreferences.current.paragraphGap)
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
            val openImage: (() -> Unit)? = blockActions?.let { actions -> { actions.onOpenImage(image) } }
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
    if (element.hasClass("poll") && element.hasAttr("data-poll-name") && element.closest("blockquote, aside.quote") == null) {
        val poll = LocalPostPolls.current.firstOrNull { it.name == element.attr("data-poll-name") }
        if (poll != null) {
            PollContent(poll, blockModifier)
            return
        }
    }
    if (element.normalName() == "aside" && element.hasClass("quote")) {
        val title = remember(element) { element.children().firstOrNull { it.hasClass("title") } }
        val quote = remember(element) { element.children().firstOrNull { it.normalName() == "blockquote" } }
        if (title != null && quote != null) {
            DocumentQuote(
                quote, renderer, quote.documentStyle(formatted).copy(color = renderer.palette.muted),
                accent = null, modifier = blockModifier.documentAnchor(quote, renderer), title = title,
            )
            return
        }
    }
    if (element.normalName() == "aside" && element.hasClass("onebox")) {
        val repository = remember(element) {
            element.selectFirst(".github-row:has(img.thumbnail) h3 a[href], .github-row:has(.github-repo-description) h3 a[href]")
        }
        if (repository != null) {
            RepositoryCard(element, repository, renderer, blockModifier)
            return
        }
    }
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
            Column(blockModifier.semantics { heading() }, verticalArrangement = Arrangement.spacedBy(if (prefs.compact) 2.dp else 6.dp)) {
                DocumentText(
                    element.childNodes(),
                    renderer,
                    formatted.merge(headingStyle).copy(
                        fontSize = maxOf(headingStyle.fontSize.value, formatted.fontSize.value).sp,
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
                    fontSize = MaterialTheme.typography.labelMedium.fontSize,
                    lineHeight = MaterialTheme.typography.labelMedium.lineHeight,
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
    val foldable = prefs.compact && lines.size > 4
    var expanded by rememberSaveable(element.id(), lines.size) { mutableStateOf(false) }
    val collapsed = foldable && !expanded
    val codeBase = if (prefs.compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall
    val codeStyle = formatted.copy(
        fontFamily = FontFamily.Monospace,
        fontSize = codeBase.fontSize,
        lineHeight = codeBase.lineHeight,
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
                .padding(if (prefs.compact) 6.dp else 8.dp),
        ) {
            if (collapsed) {
                val code = remember(lines) { lines.take(4).joinToString("\n") }
                BasicText(text = code, style = codeStyle)
            } else {
                DocumentText(
                    element.childNodes(), renderer, codeStyle,
                    preserveWhitespace = true,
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
                    val onExpansion = LocalDocumentBlockExpansion.current
                    CodeAction(
                        if (expanded) stringResource(R.string.markdown_code_collapse) else stringResource(R.string.markdown_code_expand_all, lines.size),
                        renderer.palette.link,
                    ) {
                        onExpansion?.invoke(!expanded)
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
private fun RepositoryCard(element: Element, link: Element, renderer: DocumentRenderer, modifier: Modifier) {
    val href = link.attr("href")
    val source = remember(href) { href.toDocumentUri(renderer.baseUrl)?.host.orEmpty() }
    val name = remember(link) { link.text().removePrefix("GitHub - ") }
    val description = remember(element) { element.selectFirst(".github-repo-description")?.text().orEmpty() }
    val palette = renderer.palette
    Column(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(palette.inset)
            .clickable(role = Role.Button) { renderer.follow(href) }
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Rounded.Code, null, Modifier.size(16.dp), tint = palette.link)
            AutoMarqueeText(source, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = palette.muted)
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(14.dp), tint = palette.link)
        }
        BasicText(name, style = palette.body.copy(color = palette.link, fontWeight = FontWeight.SemiBold))
        if (description.isNotBlank()) {
            BasicText(description, style = MaterialTheme.typography.bodySmall.copy(color = palette.muted))
        }
    }
}

@Composable
private fun DocumentQuoteTitle(title: Element, renderer: DocumentRenderer, style: TextStyle) {
    val avatar = remember(title) {
        title.children().firstOrNull { it.normalName() == "img" && !it.isDocumentEmoji() }
    }
    val category = remember(title) { title.selectFirst(".badge-category__wrapper, .badge-category") }
    val label = remember(title) {
        val content = title.selectFirst(".quote-title__text-content") ?: title
        content.childNodes().filterNot { node ->
            node === avatar || node === category || node is Element && node.hasClass("quote-controls")
        }
    }
    Row(
        Modifier.fillMaxWidth().documentAnchor(title, renderer).padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (avatar != null) {
            val prefs = LocalDocumentPreferences.current
            CompositionLocalProvider(
                LocalDocumentPreferences provides prefs.copy(loadPostImages = prefs.loadPostImages && LocalAvatarFetchEnabled.current),
            ) {
                val image = rememberDocumentImage(avatar, renderer.baseUrl, renderer.imageSelections, 16.dp, inlineIcon = true)
                image.Content(Modifier.size(16.dp).clip(CircleShape))
            }
        }
        Column(Modifier.weight(1f)) {
            DocumentText(label, renderer, style.copy(color = renderer.palette.link, fontWeight = FontWeight.SemiBold))
            if (category == null) return@Column
            val link = category.attr("href")
            val icon = remember(category) {
                category.selectFirst("svg, img")?.clone()?.apply {
                    if (normalName() == "svg") attr("fill", "currentColor")
                }
            }
            Row(
                modifier = if (link.isBlank()) Modifier else Modifier.clickable { renderer.follow(link) },
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    val image = rememberDocumentImage(icon, renderer.baseUrl, renderer.imageSelections, 11.dp, currentColor = renderer.palette.muted, inlineIcon = true)
                    if (image.available) image.Content(Modifier.size(11.dp))
                }
                BasicText(
                    remember(category) { (category.selectFirst(".badge-category__name") ?: category).text() },
                    style = MaterialTheme.typography.labelSmall.copy(color = renderer.palette.muted),
                )
            }
        }
    }
}

private enum class PreviewBlock { Images, Text, Measure }

// Only skip layout for known content. Empty paragraphs and complex blocks still need measurement.
private fun List<Node>.previewBlock(): PreviewBlock {
    val root = singleOrNull() as? Element
    val inline = if (root?.normalName() == "p") root.childNodes() else this
    var images = false
    for (node in inline) {
        if (node is TextNode) {
            if (node.wholeText.isNotBlank()) return PreviewBlock.Text
            continue
        }
        if (node !is Element) return PreviewBlock.Measure
        val element = if (node.normalName() == "a" && !node.hasAttr("dir")) {
            node.childNodes().singleOrNull() as? Element
        } else node
        if (element?.isDocumentEmoji() == true) return PreviewBlock.Measure
        when (element?.normalName()) {
            "img", "picture", "svg" -> images = true
            "br" -> continue
            else -> return PreviewBlock.Measure
        }
    }
    return if (images) PreviewBlock.Images else PreviewBlock.Measure
}

// Measure the same preview in both states. A tall block alone need not hide anything.
@Composable
internal fun DocumentPreview(
    modifier: Modifier,
    count: Int,
    nodes: (Int) -> List<Node>,
    lineLimit: Int,
    gap: Dp = 0.dp,
    expandedMarks: IntArray? = null,
    onMeasured: (height: Int, overflow: Boolean, measured: Int) -> Unit,
    content: @Composable (index: Int, width: Dp, maxLines: Int) -> Unit,
) {
    val clickableImages = LocalDocumentBlockActions.current != null
    // Keep a stable preview budget for mixed text, quotes and images. Body text uses natural leading.
    val typography = MaterialTheme.typography
    val previewStyle = if (LocalDocumentPreferences.current.compact) typography.bodySmall else typography.bodyMedium
    val lineHeight = with(LocalDensity.current) { previewStyle.lineHeight.roundToPx() }
    val heightLimit = lineLimit * lineHeight
    SubcomposeLayout(modifier) { constraints ->
        val width = constraints.maxWidth.toDp()
        val itemConstraints = Constraints(maxWidth = constraints.maxWidth)
        val spacing = gap.roundToPx()
        val blocks = ArrayList<Placeable>()
        val minImageHeight = if (clickableImages) DocumentImageTouchSize.roundToPx() else 1
        var inspected = 0

        // Subcomposing a hidden image would also start its loader.
        fun knownOverflow(remaining: Int): Boolean {
            if (remaining >= minImageHeight) return false
            inspected = blocks.size + 1
            return when (nodes(blocks.size).previewBlock()) {
                PreviewBlock.Images -> true
                PreviewBlock.Text -> remaining <= 0
                PreviewBlock.Measure -> false
            }
        }

        fun nextBlock(): Placeable {
            val index = blocks.size
            val block = subcompose(index) { content(index, width, Int.MAX_VALUE) }.single().measure(itemConstraints)
            blocks.add(block)
            return block
        }

        val preview = ArrayList<Placeable>()
        var height = 0
        var overflow = false
        while (blocks.size < count) {
            val index = blocks.size
            val top = height + if (preview.isEmpty()) 0 else spacing
            val remaining = heightLimit - top
            if (preview.isNotEmpty() && knownOverflow(remaining)) {
                overflow = true
                break
            }
            val block = nextBlock()
            if (block.height == 0) continue
            if (block.height <= remaining || count == 1 && nodes(index).previewBlock() == PreviewBlock.Images) {
                preview.add(block)
                height = top + block.height
                continue
            }

            val lines = remaining / lineHeight
            val excerpt = if (lines > 0) {
                subcompose("excerpt-$index") { content(index, width, lines) }
                    .singleOrNull()?.measure(itemConstraints)?.takeIf { it.height > 0 }
            } else null
            if (excerpt == null && preview.isNotEmpty()) {
                overflow = true
                break
            }

            overflow = excerpt != null && excerpt[ExcerptTruncated] != AlignmentLine.Unspecified
            while (!overflow && blocks.size < count) {
                overflow = knownOverflow(0) || nextBlock().height > 0
            }
            val last = if (overflow && excerpt != null) excerpt else block
            preview.add(last)
            height = top + last.height
            break
        }
        onMeasured(height, overflow, maxOf(inspected, blocks.size))
        if (expandedMarks == null) {
            layout(constraints.maxWidth, height) {
                var y = 0
                for (item in preview) {
                    item.placeRelative(0, y)
                    y += item.height + spacing
                }
            }
        } else {
            val visibleCount = expandedMarks.lastIndex
            while (blocks.size < visibleCount) nextBlock()
            for (index in 0 until visibleCount) {
                expandedMarks[index + 1] = expandedMarks[index] + blocks[index].height
            }
            layout(constraints.maxWidth, expandedMarks.last()) {
                for (index in 0 until visibleCount) blocks[index].placeRelative(0, expandedMarks[index])
            }
        }
    }
}

@Composable
internal fun DocumentExcerpt(nodes: List<Node>, renderer: DocumentRenderer, style: TextStyle, maxLines: Int) {
    val element = nodes.singleOrNull() as? Element
    if (element?.normalName() == "p") {
        DocumentText(element.childNodes(), renderer, element.documentStyle(style), maxLines = maxLines)
        return
    }
    if (nodes.none { it is Element && it.isDocumentBlock() }) {
        DocumentText(nodes, renderer, style, maxLines = maxLines)
    }
}

@Composable
private fun DocumentQuote(
    element: Element,
    renderer: DocumentRenderer,
    style: TextStyle,
    accent: Color?,
    modifier: Modifier = Modifier,
    title: Element? = null,
) {
    val blocks = remember(element) { documentBlocks(element.childNodes()) }
    val prefs = LocalDocumentPreferences.current
    val nested = remember(element) { element.parents().any { it.normalName() == "blockquote" } }
    var expanded by rememberSaveable(element.id()) { mutableStateOf(false) }
    var overflowing by remember(element) { mutableStateOf(false) }
    val card = if (nested) Modifier else Modifier
        .background(renderer.palette.inset, MaterialTheme.shapes.small)
        .padding(if (prefs.compact) 5.dp else 8.dp)
    Column(modifier.fillMaxWidth().then(card)) {
        if (title != null) DocumentQuoteTitle(title, renderer, style)
        val spacing = prefs.paragraphGap / 2
        val body: @Composable (Int, Int) -> Unit = { index, lines ->
            val block = blocks[index]
            val child = block.singleOrNull() as? Element
            val blockStyle = if (accent != null && child?.hasClass("markdown-alert-title") == true) {
                style.copy(color = accent, fontWeight = FontWeight.SemiBold)
            } else style
            if (lines == Int.MAX_VALUE) DocumentBlock(block, renderer, blockStyle)
            else DocumentExcerpt(block, renderer, blockStyle, lines)
        }
        if (expanded || nested) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing)) {
                repeat(blocks.size) { body(it, Int.MAX_VALUE) }
            }
        } else {
            DocumentPreview(
                Modifier.fillMaxWidth(), blocks.size, blocks::get, if (prefs.compact) 3 else 5,
                spacing, onMeasured = { _, more, _ -> overflowing = more },
            ) { index, _, lines ->
                if (lines == Int.MAX_VALUE) Box { body(index, lines) } else body(index, lines)
            }
        }
        if (!nested && (overflowing || expanded)) {
            val onExpansion = LocalDocumentBlockExpansion.current
            CodeAction(
                stringResource(if (expanded) R.string.markdown_quote_collapse else R.string.markdown_quote_expand),
                renderer.palette.link,
            ) {
                onExpansion?.invoke(!expanded)
                expanded = !expanded
            }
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
    val onExpansion = LocalDocumentBlockExpansion.current
    fun reveal() {
        onExpansion?.invoke(true)
        expanded = true
    }
    LaunchedEffect(request) { if (request != null) reveal() }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (LocalDocumentPreferences.current.compact) 4.dp else 8.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(role = Role.Button) { if (expanded) expanded = false else reveal() }
                .semantics {
                    if (expanded) {
                        collapse {
                            expanded = false
                            true
                        }
                    } else {
                        expand {
                            reveal()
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
                val label = when {
                    !element.hasClass("spoiler") -> R.string.markdown_info
                    expanded -> R.string.markdown_spoiler_hide
                    else -> R.string.markdown_spoiler_show
                }
                BasicText(stringResource(label), style = style)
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
