package com.hanhanawa.walnxdo.ui.component.markdown

import com.hanhanawa.walnxdo.model.imageLabel
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.compose.ui.unit.em
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.wear.compose.material3.Icon
import com.gallatinapps.syntaxmp.spans.SyntaxTokenSpan
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.model.emojiGlyph
import com.hanhanawa.walnxdo.model.withEmojiGlyphs
import com.hanhanawa.walnxdo.ui.component.LocalReactionImages
import com.hanhanawa.walnxdo.ui.component.ReactionEmoji
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

internal val ExcerptTruncated: AlignmentLine = HorizontalAlignmentLine(::maxOf)

private sealed interface InlinePart {
    class Text(val value: String, val style: SpanStyle, val href: String?) : InlinePart
    class Image(val element: Element, val href: String?, val style: SpanStyle) : InlinePart
    class Emoji(val label: String, val href: String?, val content: InlineTextContent) : InlinePart
    class Spoiler(val element: Element, val revealed: Boolean) : InlinePart
    class Ruby(val base: String, val reading: String, val style: SpanStyle, val href: String?) : InlinePart
    class Check(val checked: Boolean) : InlinePart
    class Anchor(val element: Element) : InlinePart
}

@Composable
internal fun DocumentText(
    nodes: List<Node>,
    renderer: DocumentRenderer,
    style: TextStyle,
    modifier: Modifier = Modifier,
    preserveWhitespace: Boolean = false,
    codeHighlights: Map<TextNode, List<SyntaxTokenSpan>> = emptyMap(),
    maxLines: Int = Int.MAX_VALUE,
) {
    val parsed = remember(nodes, renderer, preserveWhitespace, codeHighlights) {
        derivedStateOf {
            InlineParser(renderer.palette, renderer.syntaxColors, preserveWhitespace, codeHighlights, renderer.revealedSpoilers).parse(nodes)
        }
    }.value
    val parts = if (parsed.none { it is InlinePart.Image || it is InlinePart.Spoiler }) parsed else parsed.map { part ->
        when (part) {
            is InlinePart.Spoiler -> key(part.element) {
                val request = renderer.disclosureRequest(part.element)
                LaunchedEffect(request) { if (request != null) renderer.revealedSpoilers[part.element] = true }
                part
            }
            is InlinePart.Image -> if (part.element.isDocumentEmoji()) {
                key(part.element) { inlineEmoji(part, renderer, style) }
            } else {
                part
            }
            else -> part
        }
    }
    val imageParts = parts.filterIsInstance<InlinePart.Image>()
    val onlyImages = imageParts.isNotEmpty() && parts.all { part ->
        part is InlinePart.Image || part is InlinePart.Anchor || (part is InlinePart.Text && part.value.isBlank())
    }
    if (onlyImages) {
        // Let DocumentPreview keep or omit the measured image block, never resize it as a text excerpt.
        if (maxLines != Int.MAX_VALUE) return
        val actions = LocalDocumentBlockActions.current
        val documentWidth = LocalDocumentWidth.current
        BoxWithConstraints(modifier.fillMaxWidth()) {
            val width = maxWidth
            val gallery = imageParts.size > 1
            Row(
                modifier = Modifier.fillMaxWidth().then(if (gallery) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                imageParts.forEach { part ->
                    val slot = if (gallery) width * 0.83f else width
                    val image = rememberDocumentImage(part.element, renderer.baseUrl, renderer.imageSelections, slot, documentWidth, style.color)
                    val click: (() -> Unit)? = if (actions != null) {
                        { actions.onOpenImage(image) }
                    } else part.href?.let { href -> { renderer.follow(href) } }
                    Box(Modifier.width(slot), contentAlignment = Alignment.Center) {
                        image.Content(onClick = click)
                    }
                }
            }
        }
        return
    }
    if (imageParts.isNotEmpty()) {
        BoxWithConstraints(modifier.fillMaxWidth()) {
            val objects = mutableMapOf<Int, InlineTextContent>()
            val density = LocalDensity.current
            val documentWidth = LocalDocumentWidth.current
            val blockActions = LocalDocumentBlockActions.current
            for ((index, part) in parts.withIndex()) {
                if (part !is InlinePart.Image) continue
                val image = key(part.element) {
                    rememberDocumentImage(part.element, renderer.baseUrl, renderer.imageSelections, maxWidth, documentWidth, style.color)
                }
                objects[index] = remember(part, renderer, image, density, blockActions) {
                    val img = if (part.element.normalName() == "picture") part.element.selectFirst("img") else part.element
                    val vertical = when (img?.attr("align")) {
                        "top" -> PlaceholderVerticalAlign.TextTop
                        "middle" -> PlaceholderVerticalAlign.TextCenter
                        "bottom" -> PlaceholderVerticalAlign.TextBottom
                        else -> PlaceholderVerticalAlign.AboveBaseline
                    }
                    val placeholder = with(density) {
                        Placeholder(image.width.toSp(), image.height.toSp(), vertical)
                    }
                    val hrefClick = part.href?.let { href -> { renderer.follow(href) } }
                    val click: (() -> Unit)? = when {
                        blockActions != null -> ({ blockActions.onOpenImage(image) })
                        else -> hrefClick
                    }
                    InlineTextContent(placeholder) {
                        image.Content(modifier = Modifier.fillMaxSize(), onClick = click)
                    }
                }
            }
            val imageStyle = remember(parts, style) {
                val onlyImage = parts.filterNot { it is InlinePart.Anchor }.singleOrNull() as? InlinePart.Image
                val align = onlyImage?.element?.let {
                    if (it.normalName() == "picture") it.selectFirst("img") else it
                }?.documentStyle(style)?.textAlign ?: style.textAlign
                style.copy(textAlign = align, lineHeight = TextUnit.Unspecified)
            }
            RenderInline(parts, renderer, imageStyle, objects, Modifier.fillMaxWidth(), maxLines)
        }
    } else {
        RenderInline(parts, renderer, style, emptyMap(), modifier, maxLines)
    }
}

// Use the text baseline even when a paragraph contains nothing but emoji.
@Composable
private fun inlineEmoji(part: InlinePart.Image, renderer: DocumentRenderer, style: TextStyle): InlinePart {
    val element = part.element
    val label = element.imageLabel()
    val id = label.removeSurrounding(":")
    val fallback = emojiGlyph(id) ?: label
    val size = with(LocalDensity.current) { style.fontSize.toDp() * 1.15f }
    val cached = LocalReactionImages.current[id] != null
    val image = if (!cached && element.hasAttr("src")) {
        rememberDocumentImage(element, renderer.baseUrl, renderer.imageSelections, size, inlineIcon = true)
    } else null
    if (!cached && image?.available != true) {
        return InlinePart.Text(fallback.ifBlank { stringResource(R.string.media_image) }, part.style, part.href)
    }
    return remember(part, image, cached, size) {
        val slot = Placeholder(1.15.em, 1.15.em, PlaceholderVerticalAlign.TextCenter)
        val content = InlineTextContent(slot) {
            if (cached) ReactionEmoji(id, Modifier.fillMaxSize(), size) else image?.Content(Modifier.fillMaxSize())
        }
        InlinePart.Emoji(label.ifBlank { "\uFFFC" }, part.href, content)
    }
}

@Composable
private fun RenderInline(
    parts: List<InlinePart>,
    renderer: DocumentRenderer,
    style: TextStyle,
    images: Map<Int, InlineTextContent>,
    modifier: Modifier = Modifier,
    maxLines: Int,
) {
    val extra = if (parts.none { it is InlinePart.Ruby || it is InlinePart.Check || it is InlinePart.Emoji }) {
        emptyMap()
    } else {
        val objects = mutableMapOf<Int, InlineTextContent>()
        val textMeasure = rememberTextMeasurer()
        val density = LocalDensity.current
        for ((index, part) in parts.withIndex()) {
            when (part) {
                is InlinePart.Emoji -> objects[index] = part.content
                is InlinePart.Ruby -> {
                    val displayStyle = style.merge(part.style).copy(textAlign = TextAlign.Center)
                    val size = displayStyle.fontSize.takeIf { it.isSp } ?: style.fontSize
                    val baseStyle = displayStyle.copy(fontSize = size, lineHeight = size * 1.2f)
                    val noteStyle = displayStyle.copy(fontSize = size * 0.56f, lineHeight = size * 0.7f)
                    val unit = remember(part, baseStyle, noteStyle, textMeasure, density) {
                        val base = textMeasure.measure(part.base, baseStyle, softWrap = false).size
                        val note = textMeasure.measure(part.reading, noteStyle, softWrap = false).size
                        with(density) {
                            Placeholder(maxOf(base.width, note.width).toSp(), (base.height + note.height).toSp(), PlaceholderVerticalAlign.AboveBaseline)
                        }
                    }
                    objects[index] = InlineTextContent(unit) {
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            BasicText(part.reading, style = noteStyle, softWrap = false)
                            BasicText(part.base, style = baseStyle, softWrap = false)
                        }
                    }
                }

                is InlinePart.Check -> {
                    objects[index] = InlineTextContent(Placeholder(1.05.em, 1.05.em, PlaceholderVerticalAlign.TextCenter)) {
                        DocumentCheckbox(part.checked, renderer.palette)
                    }
                }

                else -> Unit
            }
        }
        objects
    }
    val show = stringResource(R.string.markdown_spoiler_show)
    val hide = stringResource(R.string.markdown_spoiler_hide)
    val annotated = remember(parts, renderer, show, hide) { annotate(parts, renderer, show, hide) }
    val request = renderer.requestFor(annotated.anchors.keys)
    if (annotated.text.isBlank()) {
        if (annotated.anchors.isNotEmpty()) Box(modifier.documentAnchor(request).height(1.dp))
        return
    }
    val inlineContent = remember(images, extra) {
        val objects = when {
            images.isEmpty() -> extra
            extra.isEmpty() -> images
            else -> images + extra
        }
        if (objects.isEmpty()) emptyMap() else objects.mapKeys { it.key.toString() }
    }
    val textLayout = remember { mutableStateOf<TextLayoutResult?>(null) }
    val excerpt = maxLines != Int.MAX_VALUE
    val reportOverflow = if (excerpt) Modifier.layout { measurable, constraints ->
        val text = measurable.measure(constraints)
        val truncated = textLayout.value?.let { it.isLineEllipsized(it.lineCount - 1) } == true
        val lines = if (truncated) mapOf(ExcerptTruncated to 0) else emptyMap()
        layout(text.width, text.height, lines) { text.placeRelative(0, 0) }
    } else Modifier
    val bounds = request?.let { annotated.anchors[it.destination.element] }?.let { offset ->
        textLayout.value?.takeIf { it.layoutInput.text.text == annotated.text.text }?.getCursorRect(offset)?.inflate(1f)
    }
    BasicText(
        text = annotated.text,
        modifier = modifier.fillMaxWidth()
            .then(reportOverflow)
            .documentAnchor(request, bounds, waitForBounds = true),
        style = style.copy(lineBreak = LineBreak.Paragraph),
        maxLines = maxLines,
        overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
        inlineContent = inlineContent,
        onTextLayout = if (excerpt || annotated.anchors.isNotEmpty()) { result -> textLayout.value = result } else null,
    )
}

private class AnnotatedDocument(val text: AnnotatedString, val anchors: Map<Element, Int>)

private fun annotate(parts: List<InlinePart>, renderer: DocumentRenderer, show: String, hide: String): AnnotatedDocument {
    val anchors = mutableMapOf<Element, Int>()
    val text = AnnotatedString.Builder()
    var link: String? = null
    var linkStart = 0
    fun linkTo(href: String?) {
        if (link == href) return
        link?.takeIf { linkStart < text.length }?.let { target ->
            text.addLink(
                LinkAnnotation.Clickable(
                    tag = target,
                    styles = TextLinkStyles(style = SpanStyle(color = renderer.palette.link)),
                    linkInteractionListener = { renderer.follow(target) },
                ),
                linkStart,
                text.length,
            )
        }
        link = href
        linkStart = text.length
    }
    for ((index, part) in parts.withIndex()) {
        when (part) {
            is InlinePart.Text -> {
                linkTo(part.href)
                val start = text.length
                text.append(part.value)
                val style = if (part.href == null) part.style else part.style.decorate(TextDecoration.Underline)
                if (style != SpanStyle()) text.addStyle(style, start, text.length)
            }

            is InlinePart.Anchor -> anchors.putIfAbsent(part.element, text.length)

            is InlinePart.Emoji -> {
                linkTo(part.href)
                text.appendInlineContent(index.toString(), part.label)
            }

            is InlinePart.Spoiler -> {
                linkTo(null)
                val start = text.length
                text.append(if (part.revealed) hide else show)
                val style = SpanStyle(color = renderer.palette.link, background = renderer.palette.inset, fontWeight = FontWeight.SemiBold)
                val toggle = LinkAnnotation.Clickable("spoiler-$index", TextLinkStyles(style)) {
                    renderer.revealedSpoilers[part.element] = !part.revealed
                }
                text.addLink(toggle, start, text.length)
                if (part.revealed) text.append(" ")
            }

            is InlinePart.Image -> {
                linkTo(null)
                val element = if (part.element.normalName() == "picture") part.element.selectFirst("img") else part.element
                text.appendInlineContent(index.toString(), element?.imageLabel()?.takeIf(String::isNotBlank) ?: "\uFFFC")
            }

            is InlinePart.Ruby -> {
                linkTo(part.href)
                text.appendInlineContent(index.toString(), part.base)
            }

            is InlinePart.Check -> {
                linkTo(null)
                text.appendInlineContent(index.toString(), if (part.checked) "\u2611" else "\u2610")
            }
        }
    }
    linkTo(null)
    return AnnotatedDocument(text.toAnnotatedString(), anchors)
}

@Composable
private fun DocumentCheckbox(checked: Boolean, palette: DocumentPalette) {
    val shape = MaterialTheme.shapes.small
    Box(
        modifier = Modifier
            .fillMaxSize()
            .semantics {
                role = Role.Checkbox
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
                disabled()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.82f)
                    .background(palette.link, shape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = palette.onLink,
                    modifier = Modifier.fillMaxSize(0.76f),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.82f)
                    .border(1.dp, palette.muted, shape),
            )
        }
    }
}

private class InlineParser(
    private val palette: DocumentPalette,
    private val syntaxColors: SyntaxColors,
    private val preserveWhitespace: Boolean,
    private val codeHighlights: Map<TextNode, List<SyntaxTokenSpan>>,
    private val revealedSpoilers: Map<Element, Boolean>,
) {
    private val parts = mutableListOf<InlinePart>()
    private var pendingSpace: InlinePart.Text? = null
    private var lineStarted = false

    fun parse(nodes: List<Node>): List<InlinePart> {
        for (node in nodes) visit(node, SpanStyle(), null, 0)
        if (preserveWhitespace) {
            val last = parts.indexOfLast { it !is InlinePart.Anchor }
            val tail = parts.getOrNull(last) as? InlinePart.Text
            if (tail != null && tail.value.endsWith('\n')) {
                parts[last] = InlinePart.Text(tail.value.dropLast(1), tail.style, tail.href)
            }
        }
        return parts
    }

    private fun visit(node: Node, inherited: SpanStyle, href: String?, quoteDepth: Int) {
        if (node is TextNode) {
            val tokens = codeHighlights[node]
            if (tokens == null) {
                val literal = preserveWhitespace || href != null || inherited.fontFamily == FontFamily.Monospace
                append(if (literal) node.wholeText else node.wholeText.withEmojiGlyphs(), inherited, href)
            } else {
                appendHighlightedCode(node.wholeText, tokens, inherited, href)
            }
            return
        }
        if (node !is Element) return
        anchor(node)
        if (!preserveWhitespace && node.isInlineSpoiler()) {
            val revealed = revealedSpoilers[node] == true
            appendObject(InlinePart.Spoiler(node, revealed))
            if (!revealed) return
        }
        val tag = node.normalName()
        val syntaxClass = if (preserveWhitespace && node.hasAttr("class")) {
            node.classNames().firstOrNull { it.startsWith("pl-") }
        } else {
            null
        }
        val formatted = inlineStyle(node, inherited)
        val style = if (syntaxClass == null) formatted else formatted.withDocumentSyntax(syntaxClass, syntaxColors, node)
        val link = if (tag == "a") node.attr("href").takeIf(String::isNotBlank) else href
        if (syntaxClass == "pl-c2") append("^M", style, link)
        when (tag) {
            "br" -> {
                pendingSpace = null
                parts.add(InlinePart.Text("\n", style, link))
                lineStarted = false
            }

            "wbr" -> parts.add(InlinePart.Text("\u200B", style, link))

            "img", "picture", "svg" -> {
                val pictureLink = if (tag == "picture") {
                    node.children().forEach(::anchor)
                    node.selectFirst("a.image-link[href]")?.attr("href")
                } else {
                    null
                }
                appendObject(InlinePart.Image(node, link ?: pictureLink, style))
            }

            "input" -> if (node.attr("type").equals("checkbox", ignoreCase = true)) {
                appendObject(InlinePart.Check(node.hasAttr("checked")))
            }

            "ruby" -> ruby(node, style, link, quoteDepth)

            "rp", "source" -> Unit

            "q" -> {
                append(if (quoteDepth % 2 == 0) "\u201C" else "\u2018", style, link)
                node.childNodes().forEach { visit(it, style, link, quoteDepth + 1) }
                append(if (quoteDepth % 2 == 0) "\u201D" else "\u2019", style, link)
            }

            else -> {
                val control = directionControl(node, tag)
                if (control != null) parts.add(InlinePart.Text(control, style, link))
                node.childNodes().forEach { visit(it, style, link, quoteDepth) }
                if (control != null) parts.add(InlinePart.Text(if (tag == "bdo") "\u202C" else "\u2069", style, link))
            }
        }
    }

    private fun anchor(element: Element) {
        if (element.hasAttr("id") || (element.normalName() == "a" && element.hasAttr("name"))) {
            parts.add(InlinePart.Anchor(element))
        }
    }

    private fun ruby(element: Element, style: SpanStyle, href: String?, quoteDepth: Int) {
        val base = mutableListOf<Node>()
        for (child in element.childNodes()) {
            when ((child as? Element)?.normalName()) {
                "rp" -> Unit

                "rt" -> {
                    val reading = child.text()
                    val text = buildString {
                        for (node in base) {
                            when (node) {
                                is TextNode -> append(node.wholeText)
                                is Element -> append(node.text())
                            }
                        }
                    }.trim()
                    if (text.isNotEmpty() && reading.isNotEmpty()) {
                        base.filterIsInstance<Element>().forEach(::anchor)
                        anchor(child)
                        appendObject(InlinePart.Ruby(text, reading, style, href))
                    } else {
                        base.forEach { visit(it, style, href, quoteDepth) }
                    }
                    base.clear()
                }

                else -> base.add(child)
            }
        }
        base.forEach { visit(it, style, href, quoteDepth) }
    }

    private fun appendObject(part: InlinePart) {
        flushSpace()
        parts.add(part)
        lineStarted = true
    }

    private fun flushSpace() {
        pendingSpace?.let(parts::add)
        pendingSpace = null
    }

    private fun appendHighlightedCode(code: String, tokens: List<SyntaxTokenSpan>, style: SpanStyle, href: String?) {
        var offset = 0
        for ((start, endExclusive, role) in tokens) {
            val cssClass = role.value.githubSyntaxClass() ?: continue
            if (offset < start) append(code.substring(offset, start), style, href)
            append(code.substring(start, endExclusive), style.withDocumentSyntax(cssClass, syntaxColors), href)
            offset = endExclusive
        }
        if (offset < code.length) append(code.substring(offset), style, href)
    }

    private fun append(raw: String, style: SpanStyle, href: String?) {
        if (raw.isEmpty()) return
        if (preserveWhitespace) {
            parts.add(InlinePart.Text(raw, style, href))
            return
        }
        val text = StringBuilder(raw.length)
        var space = false
        for (char in raw) {
            if (char.isDocumentSpace()) {
                space = lineStarted
            } else {
                if (pendingSpace != null) {
                    flushSpace()
                } else if (space) {
                    text.append(' ')
                }
                text.append(char)
                lineStarted = true
                space = false
            }
        }
        if (space && pendingSpace == null) pendingSpace = InlinePart.Text(" ", style, href)
        if (text.isNotEmpty()) parts.add(InlinePart.Text(text.toString(), style, href))
    }

    private fun inlineStyle(node: Element, style: SpanStyle): SpanStyle {
        val tag = node.normalName()
        val formatted = when (tag) {
            "b", "strong" -> style.emphasis().copy(fontWeight = FontWeight.Bold)
            "i", "em", "cite", "dfn", "var" -> style.emphasis().copy(fontStyle = FontStyle.Italic)
            "s", "strike", "del" -> style.decorate(TextDecoration.LineThrough)
            "u", "ins" -> style.decorate(TextDecoration.Underline)
            "abbr" -> if (node.hasAttr("title")) style.decorate(TextDecoration.Underline) else style
            "tt", "samp" -> style.copy(fontFamily = FontFamily.Monospace)
            "code", "kbd" -> style.copy(fontFamily = FontFamily.Monospace, background = if (preserveWhitespace) Color.Unspecified else palette.inset)
            "mark" -> style.copy(background = palette.highlight, color = palette.onHighlight)
            "small" -> style.copy(fontSize = 0.83.em)
            "big" -> style.copy(fontSize = 1.2.em)
            "sub" -> style.copy(fontSize = 0.75.em, baselineShift = BaselineShift.Subscript)
            "sup" -> style.copy(fontSize = 0.75.em, baselineShift = BaselineShift.Superscript)
            else -> style
        }
        val locale = node.attr("lang")
        return if (locale.isEmpty()) formatted else formatted.copy(localeList = LocaleList(locale))
    }
}

// Resolve emphasis through a family that can synthesize missing weights and italics.
private fun SpanStyle.emphasis(): SpanStyle = copy(fontFamily = fontFamily ?: FontFamily.SansSerif, fontSynthesis = FontSynthesis.All)

private fun SpanStyle.decorate(decoration: TextDecoration): SpanStyle = copy(
    textDecoration = textDecoration?.plus(decoration) ?: decoration,
)

private fun directionControl(element: Element, tag: String): String? = if (tag == "bdo") {
    if (element.attr("dir") == "rtl") "\u202E" else "\u202D"
} else {
    when (element.attr("dir")) {
        "ltr" -> "\u2066"
        "rtl" -> "\u2067"
        "auto" -> "\u2068"
        else -> if (tag == "bdi") "\u2068" else null
    }
}
