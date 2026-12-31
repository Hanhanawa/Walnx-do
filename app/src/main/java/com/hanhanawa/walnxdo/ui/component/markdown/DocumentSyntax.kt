package com.hanhanawa.walnxdo.ui.component.markdown

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.core.graphics.ColorUtils
import androidx.wear.compose.material3.ColorScheme
import com.gallatinapps.syntaxmp.spans.SyntaxTokenSpan
import com.gallatinapps.syntaxmp.tokenizer.SyntaxTokenizer
import com.hanhanawa.walnxdo.ui.component.AwaitPageResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode

private val codeTokenizer by lazy { SyntaxTokenizer() }

internal class DocumentCodeSyntax {
    private val cache = mutableMapOf<Element, Map<TextNode, List<SyntaxTokenSpan>>>()

    @Composable
    fun rememberHighlights(pre: Element): Map<TextNode, List<SyntaxTokenSpan>> {
        val sources = remember(pre) {
            pre.children().mapNotNull { code ->
                if (code.normalName() != "code" || !code.hasAttr("class")) return@mapNotNull null
                val source = code.childNodes().singleOrNull() as? TextNode ?: return@mapNotNull null
                val language = code.classNames().firstOrNull { it.startsWith("language-") }
                    ?.removePrefix("language-") ?: return@mapNotNull null
                source to language
            }
        }
        if (sources.isEmpty()) return emptyMap()

        var highlights by remember(this, pre) { mutableStateOf(cache[pre]) }
        if (highlights == null) {
            AwaitPageResource(true)
            LaunchedEffect(this, pre) {
                val result = withContext(Dispatchers.Default) {
                    buildMap {
                        for ((source, language) in sources) {
                            ensureActive()
                            val tokens = try {
                                codeTokenizer.tokenize(source.wholeText, language)
                            } catch (_: IllegalArgumentException) {
                                emptyList()
                            }
                            if (tokens.isNotEmpty()) put(source, tokens)
                        }
                    }
                }
                cache[pre] = result
                highlights = result
            }
        }
        return highlights.orEmpty()
    }
}

internal fun String.githubSyntaxClass(): String? = when (this) {
    "markup.diff.addition" -> "pl-mi1"

    "markup.diff.deletion" -> "pl-md"

    "markup.diff.header" -> "pl-c1"

    "markup.diff.hunk" -> "pl-mdr"

    "markup.diff.no-newline" -> "pl-c"

    "string.url" -> "pl-corl"

    else -> when (substringBefore('.')) {
        "keyword" -> "pl-k"
        "string" -> "pl-s"
        "number", "constant", "escape", "property" -> "pl-c1"
        "comment" -> "pl-c"
        "function", "type", "annotation", "attribute" -> "pl-en"
        "variable" -> "pl-v"
        "tag" -> "pl-ent"
        else -> null
    }
}

// Resolve contrast once per code surface, not once per token.
internal class SyntaxColors(private val scheme: ColorScheme, surface: Color) {
    private fun readable(color: Color, background: Color): Color {
        val backdrop = background.toArgb()
        if (ColorUtils.calculateContrast(color.toArgb(), backdrop) >= 4.5) return color
        if (ColorUtils.calculateContrast(scheme.onSurface.toArgb(), backdrop) >= 4.5) return scheme.onSurface
        return if (ColorUtils.calculateContrast(Color.White.toArgb(), backdrop) >= 4.5) Color.White else Color.Black
    }

    val text = readable(scheme.onSurface, surface)
    val comment = readable(scheme.onSurfaceVariant, surface)
    val keyword = readable(scheme.tertiary, surface)
    val literal = readable(scheme.secondary, surface)
    val symbol = readable(scheme.primary, surface)
    val warning = readable(scheme.error, surface)
    val deletion = SpanStyle(readable(scheme.onErrorContainer, scheme.errorContainer), background = scheme.errorContainer)
    val addition = SpanStyle(readable(scheme.onPrimaryContainer, scheme.primaryContainer), background = scheme.primaryContainer)
    val change = SpanStyle(readable(scheme.onTertiaryContainer, scheme.tertiaryContainer), background = scheme.tertiaryContainer)
}

internal fun SpanStyle.withDocumentSyntax(cssClass: String, colors: SyntaxColors, element: Element? = null): SpanStyle =
    when (cssClass) {
        "pl-c", "pl-sg" -> copy(color = colors.comment)
        "pl-c1", "pl-s", "pl-pds", "pl-sr", "pl-sre", "pl-sra" -> copy(color = colors.literal)
        "pl-e", "pl-ent", "pl-mo" -> copy(color = colors.symbol)
        "pl-en" -> copy(
            color = colors.symbol,
            fontWeight = if (element?.insideSyntaxClass("pl-mh") == true) FontWeight.Bold else fontWeight,
        )
        "pl-smi", "pl-ba" -> copy(color = colors.text)
        "pl-s1" -> when {
            element?.insideSyntaxClass("pl-pse") == true -> copy(color = colors.literal)
            element?.insideSyntaxClass("pl-s") == true -> copy(color = colors.text)
            else -> this
        }
        "pl-k" -> copy(color = colors.keyword, fontWeight = FontWeight.SemiBold)
        "pl-cce" -> if (element?.insideSyntaxClass("pl-sr") == true) {
            copy(color = colors.symbol, fontWeight = FontWeight.Bold)
        } else this
        "pl-v" -> copy(color = if (element?.insideSyntaxClass("pl-s") == true) colors.literal else colors.keyword)
        "pl-smw", "pl-ml" -> copy(color = colors.keyword)
        "pl-bu" -> copy(color = colors.warning)
        "pl-ii", "pl-c2", "pl-md" -> merge(colors.deletion)
        "pl-mi1" -> merge(colors.addition)
        "pl-mc", "pl-mi2" -> merge(colors.change)
        "pl-mh", "pl-ms", "pl-mdr" -> copy(color = colors.symbol, fontWeight = FontWeight.Bold)
        "pl-mi" -> copy(color = colors.text, fontStyle = FontStyle.Italic)
        "pl-mb" -> copy(color = colors.text, fontWeight = FontWeight.Bold)
        "pl-corl" -> copy(color = colors.literal, textDecoration = TextDecoration.Underline)
        else -> this
    }

private fun Element.insideSyntaxClass(cssClass: String): Boolean {
    var ancestor = parent()
    while (ancestor != null && ancestor.normalName() != "pre") {
        if (ancestor.hasClass(cssClass)) return true
        ancestor = ancestor.parent()
    }
    return false
}
