package com.hanhanawa.walnxdo.ui.screen.topic

import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.foundation.layout.heightIn
import com.hanhanawa.walnxdo.ui.component.markdown.readingRows
import com.hanhanawa.walnxdo.ui.component.screenContentWidth
import androidx.compose.runtime.mutableIntStateOf
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.state.rememberTopicPostView
import com.hanhanawa.walnxdo.ui.component.EmptyState
import com.hanhanawa.walnxdo.ui.component.IconAction
import com.hanhanawa.walnxdo.ui.component.LoadFailurePage
import com.hanhanawa.walnxdo.ui.component.OperationList
import com.hanhanawa.walnxdo.ui.component.ScaledItem
import com.hanhanawa.walnxdo.ui.component.ScreenList
import com.hanhanawa.walnxdo.ui.component.SearchPage
import com.hanhanawa.walnxdo.ui.component.rememberAppContext
import com.hanhanawa.walnxdo.ui.component.settings.ChoicePage
import com.hanhanawa.walnxdo.ui.component.settings.SettingsJumpPageWidget
import com.hanhanawa.walnxdo.ui.component.settings.SettingsSwitchWidget
import com.hanhanawa.walnxdo.ui.component.settings.lazySegmentedColumn
import com.hanhanawa.walnxdo.ui.navigation.SubNavigation
import kotlinx.coroutines.flow.first
import com.hanhanawa.walnxdo.ui.state.SearchHistoryState
import com.hanhanawa.walnxdo.data.copyText

@Composable
fun TableViewerScreen(
    topicId: Long,
    onBack: () -> Unit,
) {
    val context = rememberAppContext()
    val detail = rememberTopicPostView(topicId)?.detail
        ?: return LoadFailurePage(R.string.failure_topic_not_found, onBack)
    val tables = rememberReadingElements(detail, "table")
    if (tables == null) {
        ScreenList(pageTitle = context.getString(R.string.tools_table_title), onBack = onBack, isLoading = true) {}
        return
    }
    val rows = remember(tables) { tables.flatMap { it.readingRows() } }
    TableRowsScreen(rows, onBack, topicId)
}

@Composable
internal fun TableRowsScreen(rows: List<List<String>>, onBack: () -> Unit, topicId: Long = 0L) {
    val context = rememberAppContext()
    val scroll = rememberScrollState()
    val scheme = MaterialTheme.colorScheme
    var query by rememberSaveable(topicId) { mutableStateOf("") }
    val searchHistory = remember(topicId) { SearchHistoryState() }
    var hiddenColumns by remember(topicId) { mutableStateOf(setOf<Int>()) }
    var freezeFirst by rememberSaveable(topicId) { mutableStateOf(false) }
    var zebra by rememberSaveable(topicId) { mutableStateOf(false) }
    var fontSizeIndex by rememberSaveable(topicId) { mutableIntStateOf(1) }
    var landscape by rememberSaveable(topicId) { mutableStateOf(false) }
    val fontSizes = listOf(
        context.getString(R.string.tools_table_size_s),
        context.getString(R.string.tools_table_size_m),
        context.getString(R.string.tools_table_size_l),
    )
    val cellTextStyle = when (fontSizeIndex) {
        0 -> MaterialTheme.typography.bodyExtraSmall
        2 -> MaterialTheme.typography.bodyMedium
        else -> MaterialTheme.typography.bodySmall
    }
    val viewportWidth = screenContentWidth()
    val colWidth = (viewportWidth * if (landscape) 0.68f else 0.5f).coerceIn(72.dp, 144.dp)
    val frozenWidth = (viewportWidth * 0.35f).coerceIn(48.dp, 72.dp)
    val columnCount = rows.maxOfOrNull { it.size } ?: 0
    val header = rows.firstOrNull().orEmpty()
    val visibleColumnIndices = (0 until columnCount).filter { it !in hiddenColumns }
    val cellHeight = with(LocalDensity.current) {
        val line = cellTextStyle.lineHeight.takeIf { it.isSp } ?: cellTextStyle.fontSize * 1.5f
        (line.toDp() * 3 + 8.dp).coerceAtLeast(48.dp)
    }
    val listState = rememberTransformingLazyColumnState()
    val dataRows = remember(rows, query, visibleColumnIndices) {
        rows.drop(1).filter { row ->
            query.isBlank() || visibleColumnIndices.any { row.getOrNull(it)?.contains(query, ignoreCase = true) == true }
        }
    }
    val displayed = remember(header, dataRows) { listOf(header) + dataRows }
    fun cells(row: List<String>, separator: String) = visibleColumnIndices.joinToString(separator) { row.getOrElse(it) { "" } }
    fun copy(value: String, label: String) {
        Toast.makeText(context, context.copyText(value, label), Toast.LENGTH_SHORT).show()
    }
    fun copyTable(format: String) {
        val content = when (format) {
            "Markdown" -> buildString {
                fun markdown(row: List<String>) = "| " + visibleColumnIndices.joinToString(" | ") {
                    row.getOrElse(it) { "" }.replace("|", "\\|")
                } + " |"
                appendLine(markdown(header))
                appendLine(visibleColumnIndices.joinToString(" | ", prefix = "| ", postfix = " |") { "---" })
                dataRows.forEach { appendLine(markdown(it)) }
            }
            "CSV" -> displayed.joinToString("\n") { row ->
                visibleColumnIndices.joinToString(",") { index ->
                    val value = row.getOrElse(index) { "" }.replace("\"", "\"\"")
                    "\"$value\""
                }
            }
            else -> displayed.joinToString("\n") { cells(it, "\t") }
        }
        copy(content, context.getString(R.string.table_format_copied, format))
    }

    SubNavigation { page, open, back ->
        if (page == "tableSearch") {
            SearchPage(
                title = context.getString(R.string.tools_table_search),
                history = searchHistory,
                initialQuery = query,
                onBack = back,
                onSearch = { value ->
                    query = value
                    back()
                },
            )
            return@SubNavigation
        }
        if (page == "columns") {
            ScreenList(pageTitle = context.getString(R.string.tools_table_columns_title, visibleColumnIndices.size, columnCount), onBack = back) { spec ->
                items(columnCount, key = { "column-toggle-$it" }) { index ->
                    val visibleColumn = index !in hiddenColumns
                    val last = visibleColumn && visibleColumnIndices.size == 1
                    SettingsSwitchWidget(
                        spec, header.getOrNull(index)?.takeIf { it.isNotBlank() } ?: context.getString(R.string.tools_table_col_default, index + 1),
                        icon = Icons.Rounded.ViewColumn,
                        checked = visibleColumn, enabled = !last,
                        secondaryLabel = if (last) context.getString(R.string.table_col_last) else null,
                        onCheckedChange = { hiddenColumns = if (it) hiddenColumns - index else hiddenColumns + index },
                    )
                }
                item {
                    SettingsJumpPageWidget(spec, context.getString(R.string.table_reset), icon = Icons.Rounded.Restore, onClick = { hiddenColumns = emptySet() }, enabled = hiddenColumns.isNotEmpty())
                }
            }
            return@SubNavigation
        }
        if (page == "font") {
            ChoicePage(context.getString(R.string.table_font_choice), fontSizes.mapIndexed { i, size -> i.toString() to size }, fontSizeIndex.toString(), back) {
                fontSizeIndex = it.toInt(); back()
            }
            return@SubNavigation
        }
        if (page == "display") {
            ScreenList(pageTitle = context.getString(R.string.table_display_options), onBack = back) { spec ->
                item { SettingsSwitchWidget(spec, context.getString(R.string.table_freeze), freezeFirst, { freezeFirst = it }, icon = Icons.Rounded.PushPin) }
                item { SettingsSwitchWidget(spec, context.getString(R.string.table_zebra), zebra, { zebra = it }, icon = Icons.Rounded.TableRows) }
                item {
                    SettingsJumpPageWidget(spec, context.getString(R.string.tools_table_font_label, fontSizes[fontSizeIndex]), onClick = { open("font") }, icon = Icons.Rounded.FormatSize)
                }
                item {
                    SettingsSwitchWidget(spec, context.getString(R.string.table_wide), landscape, { landscape = it }, icon = Icons.Rounded.ScreenRotation, secondaryLabel = context.getString(R.string.table_wide_explain))
                }
            }
            return@SubNavigation
        }
        if (page == "export") {
            val formats = listOf(
                R.string.table_copy_markdown to "Markdown", R.string.table_copy_csv to "CSV", R.string.table_copy_tsv to "TSV",
            )
            ScreenList(pageTitle = context.getString(R.string.table_export_options), onBack = back) { spec ->
                item {
                    SettingsJumpPageWidget(
                        spec, context.getString(R.string.tools_copy_header),
                        onClick = { copy(cells(header, " | "), context.getString(R.string.tools_header_copied)) },
                        icon = Icons.Rounded.ContentCopy,
                    )
                }
                lazySegmentedColumn(formats, { it.second }) { (label, format) ->
                    SettingsJumpPageWidget(spec, context.getString(label), onClick = { copyTable(format) }, icon = Icons.Rounded.ContentCopy)
                }
            }
            return@SubNavigation
        }
        val actions = buildList {
            if (rows.isNotEmpty()) {
                add(IconAction(Icons.Rounded.Search, context.getString(R.string.tools_table_search)) { open("tableSearch") })
                if (query.isNotEmpty()) add(IconAction(Icons.Rounded.ClearAll, context.getString(R.string.clear_list_search)) { query = "" })
                add(IconAction(Icons.Rounded.FilterList, context.getString(R.string.table_column_filter)) { open("columns") })
                add(IconAction(Icons.Rounded.TableRows, context.getString(R.string.table_display_options)) { open("display") })
                add(IconAction(Icons.Rounded.ContentCopy, context.getString(R.string.table_export_options)) { open("export") })
            }
        }
        val title = if (topicId == 0L) context.getString(R.string.markdown_table_title, rows.size)
            else context.getString(R.string.tools_table_title)
        OperationList(
            menuKey = "table-$topicId", pageTitle = if (query.isEmpty()) title else "$title · $query",
            onBack = onBack, actions = actions, listState = listState,
            descriptions = if (query.isEmpty()) emptyMap() else mapOf(context.getString(R.string.tools_table_search) to query),
        ) { spec ->
            when {
                rows.isEmpty() -> item { EmptyState(spec, Icons.Rounded.TableRows, context.getString(R.string.tools_table_empty)) }
                query.isNotEmpty() && dataRows.isEmpty() -> item {
                    EmptyState(spec, Icons.Rounded.Search, context.getString(R.string.tools_table_no_match), context.getString(R.string.table_no_data_hint))
                }
                else -> {
                    if (query.isNotBlank()) item(key = "matches") {
                        ScaledItem(transformationSpec = spec) {
                            Text(context.getString(R.string.tools_table_match, dataRows.size, rows.size - 1), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    val pinned = freezeFirst && visibleColumnIndices.size > 1
                    val moving = if (pinned) visibleColumnIndices.drop(1) else visibleColumnIndices
                    items(displayed.size, key = { "row-$it" }) { index ->
                        val row = displayed[index]
                        val cell: @Composable (Int, Boolean) -> Unit = { column, fixed ->
                            val value = row.getOrElse(column) { "" }
                            val tint = when {
                                index == 0 -> scheme.secondaryContainer
                                fixed -> scheme.tertiaryContainer
                                zebra && index % 2 == 0 -> scheme.surfaceContainer
                                else -> scheme.surfaceContainerHigh
                            }
                            Text(
                                value,
                                style = if (index == 0) cellTextStyle.copy(fontWeight = FontWeight.Bold) else cellTextStyle,
                                color = when {
                                    index == 0 -> scheme.onSecondaryContainer
                                    fixed -> scheme.onTertiaryContainer
                                    else -> scheme.onSurface
                                },
                                modifier = Modifier.width(if (fixed) frozenWidth else colWidth)
                                    .heightIn(min = cellHeight).clip(MaterialTheme.shapes.small).background(tint)
                                    .combinedClickable(
                                        onClickLabel = context.getString(R.string.table_copy_cell),
                                        onClick = { copy(value, context.getString(R.string.tools_table_cell_copied)) },
                                        onLongClickLabel = context.getString(R.string.tools_table_copy_row),
                                        onLongClick = { copy(cells(row, " | "), context.getString(R.string.tools_table_row_copied)) },
                                    ).padding(4.dp),
                            )
                        }
                        // Visible rows share column widths and a horizontal scroll position.
                        ScaledItem(transformationSpec = spec) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (pinned) cell(visibleColumnIndices.first(), true)
                                Row(Modifier.weight(1f).horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    moving.forEach { column -> cell(column, false) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
