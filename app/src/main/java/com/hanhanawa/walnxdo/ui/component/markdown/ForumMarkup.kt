package com.hanhanawa.walnxdo.ui.component.markdown

import com.hanhanawa.walnxdo.model.EMOJI_SHORTCODE
import com.hanhanawa.walnxdo.model.EmojiCatalog
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

private val forumToken = Regex(
    """\[/?spoiler]|(?<![A-Za-z0-9_./@])@[A-Za-z0-9_][A-Za-z0-9_.-]{0,59}(?<![.-])(?![A-Za-z0-9_-])|$EMOJI_SHORTCODE""",
    RegexOption.IGNORE_CASE,
)

// Work on CommonMark's text nodes, never on source code, attributes or link destinations.
internal fun Element.prepareForumMarkup(markdown: Boolean) {
    select(".lightbox-wrapper .meta").remove()
    if (markdown) {
        for (parent in getAllElements().asReversed()) {
            if (parent.normalName() in literalTags || parent.parents().any { it.normalName() in literalTags }) continue
            parent.expandForumTokens()
            parent.wrapBlockSpoilers()
        }
    }
    // Keep block spoilers out of the lazy container flattener. Inline spoilers stay inline.
    for (block in select("div.spoiler, section.spoiler, div.spoiled, section.spoiled")) {
        block.tagName("details").removeAttr("open").addClass("spoiler")
    }
}

private val literalTags = setOf("code", "pre", "kbd", "samp", "a", "svg", "picture")

private fun Element.expandForumTokens() {
    var opening: TextNode? = null
    for (text in textNodes()) {
        val value = text.wholeText
        var start = 0
        for (match in forumToken.findAll(value)) {
            if (match.range.first > start) text.before(TextNode(value.substring(start, match.range.first)))
            val token = match.value
            when (token.first()) {
                '@' -> text.before(Element("a").attr("href", "/u/${token.drop(1)}").text(token))
                ':' -> {
                    val emoji = Element("img").addClass("emoji").attr("alt", token)
                    EmojiCatalog.url(token)?.let { emoji.attr("src", it) }
                    text.before(emoji)
                }
                else -> if (token[1] != '/') {
                    opening = TextNode(token).also { text.before(it) }
                } else {
                    val marker = opening
                    if (marker == null) text.before(TextNode(token)) else wrapSpoiler(marker, text)
                    opening = null
                }
            }
            start = match.range.last + 1
        }
        if (start == 0) continue
        if (start == value.length) text.remove() else text.text(value.substring(start))
    }
}

// CommonMark splits a multi-paragraph spoiler at blank lines.
private fun Element.wrapBlockSpoilers() {
    var start: TextNode? = null
    for (paragraph in children()) {
        if (paragraph.normalName() != "p") continue
        val first = paragraph.firstChild() as? TextNode
        if (first?.wholeText.equals("[spoiler]", ignoreCase = true)) start = first
        val marker = start ?: continue
        val last = paragraph.lastChild() as? TextNode
        if (last == null || !last.wholeText.equals("[/spoiler]", ignoreCase = true)) continue
        val opening = marker.parent() ?: continue
        val block = Element("details").addClass("spoiler")
        opening.before(block)
        marker.remove()
        last.remove()
        while (true) {
            val next = block.nextSibling() ?: break
            block.appendChild(next)
            if (next === paragraph) break
        }
        start = null
    }
}

private fun wrapSpoiler(start: Node, end: Node) {
    val spoiler = Element("span").addClass("spoiler")
    start.replaceWith(spoiler)
    while (true) {
        val next = spoiler.nextSibling() ?: break
        if (next === end) break
        spoiler.appendChild(next)
    }
}

internal fun Element.isInlineSpoiler(): Boolean = normalName() == "span" && (hasClass("spoiler") || hasClass("spoiled"))

internal fun Element.isDocumentEmoji(): Boolean = normalName() == "img" &&
    (hasClass("emoji") || hasClass("emoji-custom") || hasClass("emoji-only") || attr("src").contains("/images/emoji/"))
