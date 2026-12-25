package com.hanhanawa.walnxdo.ui.component.markdown

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.compositionLocalOf
import com.hanhanawa.walnxdo.ui.state.PrefValues
import org.jsoup.nodes.Element

internal data class DocumentPreferences(
    val codeStyle: String = PrefValues.CodeWrap,
    val foldCode: Boolean = false,
    val codeFoldLines: Int = 12,
    val showImages: Boolean = true,
    val tableStyle: String = PrefValues.TableGrid,
    val quoteStyle: String = PrefValues.QuoteLine,
    val linkStyle: String = PrefValues.LinkUnderline,
    val compact: Boolean = false,
    val paragraphGap: Dp = 8.dp,
    val maxImageHeightDp: Float? = null,
    val maxImageWidthDp: Float? = null,
)

internal class DocumentBlockActions(
    val onOpenCode: (Element) -> Unit,
    val onOpenTable: (Element) -> Unit,
    val onOpenImage: (DocumentImage) -> Unit,
    val onOpenMermaid: (String) -> Unit = {},
)

internal val LocalDocumentPreferences = compositionLocalOf { DocumentPreferences() }
internal val LocalDocumentBlockActions = compositionLocalOf<DocumentBlockActions?> { null }

internal fun Element.documentImageAlt(): String {
    val img = if (normalName() == "picture") selectFirst("img") else this
    val label = img?.attr("alt")?.takeIf { it.isNotBlank() } ?: text()
    return label
}
