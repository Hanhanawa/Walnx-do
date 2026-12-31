package com.hanhanawa.walnxdo.ui.screen.topic

import androidx.compose.runtime.mutableIntStateOf
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Schema
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.state.rememberTopicPostView
import com.hanhanawa.walnxdo.ui.component.ActionButton
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.InfoCard
import com.hanhanawa.walnxdo.ui.component.LoadFailureContent
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.markdown.sourceCode
import com.hanhanawa.walnxdo.ui.component.markdown.sourceLanguage
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.data.copyText

private fun parseMermaidNodes(code: String): List<String> {
    val labels = Regex("\\[([^\\]]+)]").findAll(code).map { it.groupValues[1].trim() }.filter { it.isNotEmpty() }.toList()
    if (labels.isNotEmpty()) return labels.distinct()
    return code.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("graph") && !it.startsWith("flowchart") && !it.startsWith("%%") }
        .flatMap { it.split(Regex("-->|->|---")) }
        .map { it.trim().trimEnd(';') }
        .filter { it.isNotEmpty() }
        .distinct()
        .toList()
}

@Composable
fun MermaidViewerScreen(
    topicId: Long,
    onBack: () -> Unit,
) {
    val context = rememberAppContext()
    val detail = rememberTopicPostView(topicId)?.detail
        ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    val elements = rememberReadingElements(detail, "pre")
    val blocks = remember(elements) {
        elements.orEmpty().filter { it.sourceLanguage().equals("mermaid", ignoreCase = true) }
            .map { it.sourceCode().trim() }.filter { it.isNotBlank() }
    }
    var index by rememberSaveable(topicId) { mutableIntStateOf(0) }
    val safeIndex = index.coerceIn(0, (blocks.size - 1).coerceAtLeast(0))
    val code = blocks.getOrNull(safeIndex).orEmpty()
    val nodes = remember(code) { parseMermaidNodes(code) }
    val scheme = MaterialTheme.colorScheme

    ScreenList(pageTitle = stringResource(R.string.mermaid_title), onBack = onBack, isLoading = elements == null) { spec ->
        if (blocks.isEmpty()) {
            item { EmptyState(spec, Icons.Rounded.Schema, stringResource(R.string.mermaid_empty)) }
        } else {
            item {
                InfoCard(
                    transformationSpec = spec,
                    modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AutoMarqueeText(
                        text = detail.title,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        color = scheme.onSurface,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = stringResource(R.string.mermaid_chart_index, safeIndex + 1, blocks.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            item {
                if (nodes.isEmpty()) {
                    LoadFailureContent(spec, reason = stringResource(R.string.mermaid_parse_failed))
                    return@item
                }
                InfoCard(
                    transformationSpec = spec,
                    modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.mermaid_preview),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        nodes.forEachIndexed { i, node ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .background(scheme.surfaceContainerHigh)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text(
                                    text = if (i == 0) node else "↓ $node",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
            item {
                InfoCard(
                    transformationSpec = spec,
                    modifier = Modifier.minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.mermaid_source),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                    )
                    SelectionContainer {
                        Text(
                            text = code,
                            softWrap = true,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = scheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .background(scheme.surfaceContainerHigh)
                                .padding(8.dp),
                        )
                    }
                    ActionButton(
                        icon = Icons.Rounded.ContentCopy,
                        label = stringResource(R.string.mermaid_copy),
                        onClick = {
                            val message = context.copyText(code, context.getString(R.string.mermaid_copied))
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (blocks.size > 1) {
                item {
                    ActionButton(
                        transformationSpec = spec,
                        icon = Icons.Rounded.Schema,
                        label = stringResource(R.string.mermaid_next),
                        secondaryText = stringResource(R.string.mermaid_current, safeIndex + 1, blocks.size),
                        onClick = { index = (safeIndex + 1) % blocks.size },
                    )
                }
            }
        }
    }
}
