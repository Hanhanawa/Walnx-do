package com.hanhanawa.walnxdo.ui.component.markdown

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.IdentityHashMap
import com.hanhanawa.walnxdo.model.DocumentFormat
import com.hanhanawa.walnxdo.model.DocumentPolicy
import com.hanhanawa.walnxdo.model.ModuleReadme
import org.jsoup.nodes.Element

class DocumentContentState internal constructor(
    private val document: NativeDocument,
    private val renderer: DocumentRenderer,
    private val offsets: IntArray,
    private val policy: DocumentPolicy,
) {
    val itemCount: Int get() = offsets.last()
    internal val headings by lazy { document.headings.map { it.copy(blockIndex = offsets[it.blockIndex]) } }
    private fun isHeading(index: Int): Boolean {
        val block = document.lazyItems.getOrNull(index) as? DocumentLazyItem.Block ?: return false
        val tag = (block.nodes.singleOrNull() as? Element)?.normalName() ?: return false
        return tag.length == 2 && tag[0] == 'h' && tag[1] in '1'..'6'
    }


    // A table can span multiple list items.
    internal fun itemForBlock(index: Int): Int? = offsets.getOrNull(index)
    internal fun previewNodes(index: Int) =
        (document.lazyItems.getOrNull(offsets.binarySearch(index)) as? DocumentLazyItem.Block)?.nodes.orEmpty()

    private val markerWidths = IdentityHashMap<Element, Pair<TextStyle, Dp>>()

    @Composable
    fun Item(
        index: Int,
        viewportWidth: Dp,
        modifier: Modifier = Modifier,
        verticalEdgePadding: Dp = 16.dp,
        maxLines: Int = Int.MAX_VALUE,
    ) {
        val search = offsets.binarySearch(index)
        val entryIndex = if (search >= 0) search else -search - 2
        val item = document.lazyItems[entryIndex]
        val localIndex = index - offsets[entryIndex]
        val style = item.containers.fold(renderer.palette.body) { style, element -> element.documentStyle(style) }
        if (maxLines != Int.MAX_VALUE) {
            if (item !is DocumentLazyItem.Block) return
            CompositionLocalProvider(LocalDocumentPolicy provides policy, LocalDocumentWidth provides viewportWidth) {
                DocumentExcerpt(item.nodes, renderer, style, maxLines)
            }
            return
        }
        val prefs = LocalDocumentPreferences.current
        val compact = prefs.compact
        val paragraphGap = prefs.paragraphGap
        val bottom = when {
            index == offsets.last() - 1 -> if (compact) minOf(4.dp, verticalEdgePadding) else verticalEdgePadding
            index + 1 != offsets[entryIndex + 1] -> 0.dp
            item is DocumentLazyItem.ListRow && item.rowIndex < item.entries.lastIndex -> paragraphGap / 2
            compact -> 4.dp
            isHeading(entryIndex + 1) -> paragraphGap * 1.5f
            isHeading(entryIndex) -> paragraphGap * 0.75f
            else -> paragraphGap
        }
        val padding = if (verticalEdgePadding == 0.dp && bottom > 0.dp) {
            modifier.fillMaxWidth().layout { measurable, constraints ->
                val block = measurable.measure(constraints)
                val gap = if (block.height == 0) 0 else bottom.roundToPx()
                layout(block.width, block.height + gap) { block.placeRelative(0, 0) }
            }
        } else {
            modifier.fillMaxWidth().padding(top = if (index == 0 && !compact) verticalEdgePadding else 0.dp, bottom = bottom)
        }
        val itemModifier = if (localIndex == 0) padding.documentAnchor(renderer.itemStartRequest(entryIndex)) else padding
        CompositionLocalProvider(LocalDocumentPolicy provides policy, LocalDocumentWidth provides viewportWidth) {
            Box(itemModifier) {
                when (item) {
                    is DocumentLazyItem.Block -> LazyDocumentBlock(item, localIndex, viewportWidth, renderer, style, Modifier)

                    is DocumentLazyItem.ListRow -> {
                        val measure = rememberTextMeasurer()
                        val density = LocalDensity.current
                        val listStyle = item.list.documentStyle(style)
                        val markerStyle = listStyle.copy(fontFeatureSettings = "'kern' 0")
                        val width = markerWidths[item.list]?.takeIf { it.first == listStyle }?.second ?: with(density) {
                            val glyphWidths = mutableMapOf<Char, Int>()
                            item.markerColumns.sumOf { column ->
                                column.maxOf { char ->
                                    glyphWidths.getOrPut(char) { measure.measure(char.toString(), style = markerStyle).size.width }
                                }
                            }.toDp()
                        }.also { markerWidths[item.list] = listStyle to it }
                        DocumentListRow(item.entries[item.rowIndex], width, renderer, listStyle, Modifier, markerStyle)
                    }
                }
            }
        }
    }
}

@Composable
fun rememberDocumentContentState(document: ModuleReadme?, reveal: suspend (Int) -> Unit = {}): DocumentContentState? {
    val policy = document?.policy ?: DocumentPolicy.PublicHttps()
    val parsed = rememberNativeDocument(document?.content, document?.format == DocumentFormat.MARKDOWN, lazy = true, policy = policy)
    val previewTables = LocalDocumentBlockActions.current != null
    val offsets = remember(parsed, previewTables) {
        val items = parsed?.lazyItems.orEmpty()
        IntArray(items.size + 1).also { offsets ->
            items.forEachIndexed { index, item ->
                offsets[index + 1] = offsets[index] + if (previewTables) 1 else ((item as? DocumentLazyItem.Block)?.tablePlan?.itemCount ?: 1)
            }
        }
    }
    val renderer = rememberDocumentRenderer(parsed, document?.baseUrl) { destination ->
        val entry = parsed?.lazyItems?.get(destination.blockIndex) as? DocumentLazyItem.Block
        reveal(offsets[destination.blockIndex] + if (previewTables) 0 else (entry?.tablePlan?.itemIndexFor(destination.element) ?: 0))
    }
    val density = LocalDensity.current
    return remember(parsed, renderer, offsets, policy, density) {
        parsed?.let { DocumentContentState(it, renderer, offsets, policy) }
    }
}
