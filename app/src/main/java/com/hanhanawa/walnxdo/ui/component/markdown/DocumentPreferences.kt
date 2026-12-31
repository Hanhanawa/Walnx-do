package com.hanhanawa.walnxdo.ui.component.markdown

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.compositionLocalOf
import org.jsoup.nodes.Element

internal data class DocumentPreferences(
    val loadPostImages: Boolean = false,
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
