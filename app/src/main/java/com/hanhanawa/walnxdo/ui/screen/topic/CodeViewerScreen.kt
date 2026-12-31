package com.hanhanawa.walnxdo.ui.screen.topic

import androidx.compose.foundation.layout.defaultMinSize
import com.hanhanawa.walnxdo.ui.component.markdown.CodeBlockViewer
import com.hanhanawa.walnxdo.ui.component.markdown.copySourceCode
import com.hanhanawa.walnxdo.ui.component.markdown.sourceCode
import com.hanhanawa.walnxdo.ui.component.markdown.sourceLanguage
import org.jsoup.nodes.Element
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.state.rememberTopicPostView
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.Badge
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.rememberAppContext

@Composable
fun CodeViewerScreen(
    topicId: Long,
    onBack: () -> Unit,
) {
    val context = rememberAppContext()
    val detail = rememberTopicPostView(topicId)?.detail
        ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    val blocks = rememberReadingElements(detail, "pre")
    var selected by remember { mutableStateOf<Element?>(null) }
    val scheme = MaterialTheme.colorScheme
    ScreenList(pageTitle = context.getString(R.string.tools_code_viewer_title), onBack = onBack, isLoading = blocks == null) { spec ->
        if (blocks == null) return@ScreenList
        if (blocks.isEmpty()) {
            item { EmptyState(spec, Icons.Rounded.Code, context.getString(R.string.tools_no_code)) }
        } else {
            items(blocks.size, key = { "code-$it" }) { index ->
                val block = blocks[index]
                val code = remember(block) { block.sourceCode() }
                InfoCard(
                    transformationSpec = spec,
                    modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Badge(
                        text = listOfNotNull(context.getString(R.string.tools_code_block_index, index + 1), block.sourceLanguage()).joinToString(" · "),
                        containerColor = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer,
                    )
                    AutoMarqueeText(
                        text = code.removeSuffix("\n"),
                        maxLines = 6,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = scheme.onSurface,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                            .clip(MaterialTheme.shapes.medium).background(scheme.surfaceContainerHigh)
                            .combinedClickable(
                                onClickLabel = context.getString(R.string.markdown_open_code_fullscreen),
                                onClick = { selected = block },
                                onLongClickLabel = context.getString(R.string.tools_copy_code),
                                onLongClick = { copySourceCode(context, code, index + 1) },
                            ).padding(8.dp),
                    )
                    ActionButton(
                        icon = Icons.Rounded.ContentCopy, label = context.getString(R.string.tools_copy_code),
                        onClick = { copySourceCode(context, code, index + 1) }, modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
    selected?.let { CodeBlockViewer(it) { selected = null } }
}
