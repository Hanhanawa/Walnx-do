package com.hanhanawa.walnxdo.ui.component.markdown

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.component.AutoMarqueeText
import com.hanhanawa.walnxdo.ui.component.LongPressMenuButton
import com.hanhanawa.walnxdo.ui.component.LongPressMenuPage
import com.hanhanawa.walnxdo.ui.screen.media.ZoomableMedia
import com.hanhanawa.walnxdo.ui.state.AppPreferences
import com.hanhanawa.walnxdo.ui.state.PrefValues
import org.jsoup.nodes.Element

internal fun Element.sourceLanguage(): String? = selectFirst("code")?.classNames()
    ?.firstOrNull { it.startsWith("language-") }?.removePrefix("language-")
    ?: attr("data-lang").takeIf { it.isNotBlank() }

internal fun Element.sourceCode(): String = (selectFirst("code") ?: this).wholeText()

internal fun copySourceCode(context: Context, code: String, blockNumber: Int? = null) {
    val result = runCatching {
        val clipboard = checkNotNull(context.getSystemService(ClipboardManager::class.java))
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.tools_copy_code), code))
    }
    val message = when {
        result.isFailure -> context.getString(R.string.table_copy_error)
        blockNumber != null -> context.getString(R.string.tools_code_copied_desc, blockNumber)
        else -> context.getString(R.string.markdown_code_copied)
    }
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

@Composable
internal fun CodeBlockViewer(element: Element, onBack: () -> Unit) {
    val context = LocalContext.current
    val source = remember(element) { element.sourceCode() }
    val code = remember(source) { source.removeSuffix("\n") }
    val language = remember(element) { element.sourceLanguage() }
    val scheme = MaterialTheme.colorScheme
    val colors = remember(scheme) { SyntaxColors(scheme, scheme.surfaceContainer) }
    val tokens = remember(element) { DocumentCodeSyntax() }.rememberHighlights(element)
    val text = remember(code, tokens, colors) {
        buildAnnotatedString {
            append(code)
            for (spans in tokens.values) for ((start, end, role) in spans) {
                val css = role.value.githubSyntaxClass() ?: continue
                if (start in code.indices && end > start) {
                    addStyle(SpanStyle().withDocumentSyntax(css, colors), start, minOf(end, code.length))
                }
            }
        }
    }
    // Lay out visible chunks, but copy the entire source.
    val breaks = remember(code) { buildList {
        add(0)
        code.forEachIndexed { index, char -> if (char == '\n') add(index + 1) }
    } }
    val title = if (language.isNullOrBlank()) stringResource(R.string.markdown_code_block_title, breaks.size)
        else stringResource(R.string.markdown_source_label, language, breaks.size)
    val wrap = AppPreferences.codeStyle == PrefValues.CodeWrap
    LongPressMenuPage(title = title, onDismissRequest = onBack) { spec ->
        item(key = "copy-source") {
            LongPressMenuButton(spec, Icons.Rounded.ContentCopy, stringResource(R.string.tools_copy_code), { copySourceCode(context, source) })
        }
        items((breaks.size + 15) / 16, key = { "source-$it" }) { chunk ->
            val start = breaks[chunk * 16]
            val end = breaks.getOrNull(chunk * 16 + 16)?.minus(1) ?: text.length
            val part = remember(text, start, end) { text.subSequence(start, end) }
            val style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, color = colors.text)
            Box(Modifier.fillMaxWidth().background(scheme.surfaceContainer, MaterialTheme.shapes.small).padding(6.dp)) {
                SelectionContainer {
                    BasicText(part, style = style, softWrap = wrap,
                        modifier = if (wrap) Modifier.fillMaxWidth() else Modifier.horizontalScroll(rememberScrollState()))
                }
            }
        }
    }
}

// Exclude rows from nested tables.
internal fun Element.readingRows(limit: Int = Int.MAX_VALUE): List<List<String>> = select("tr").asSequence()
    .filter { row -> row.parents().firstOrNull { it.normalName() == "table" } === this }
    .take(limit)
    .map { row -> row.children().asSequence().filter { it.normalName() == "th" || it.normalName() == "td" }.map { it.text() }.toList() }
    .filter { it.isNotEmpty() }.toList()

@Composable
internal fun ReadingTablePreview(table: Element, renderer: DocumentRenderer, modifier: Modifier, open: (Element) -> Unit) {
    val compact = LocalDocumentPreferences.current.compact
    val rows = remember(table) { table.readingRows(6) }
    val count = remember(table) { table.select("tr").size }
    val columns = rows.maxOfOrNull { it.size } ?: 0
    val simple = !compact && columns <= 2 && count <= 5
    Column(
        modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            .background(renderer.palette.inset, MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.markdown_open_table_fullscreen)) { open(table) }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (columns > 2) {
            Text(stringResource(R.string.markdown_table_size, count, columns), style = MaterialTheme.typography.labelSmall, color = renderer.palette.muted)
        }
        rows.take(if (simple) 5 else 3).forEachIndexed { index, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val shown = minOf(columns, 2)
                repeat(shown) { column ->
                    AutoMarqueeText(
                        text = row.getOrNull(column).orEmpty(),
                        modifier = Modifier.weight(if (column == 0 && columns == 2) 1.25f else 1f),
                        style = if (simple) MaterialTheme.typography.bodySmall else MaterialTheme.typography.labelSmall,
                        fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (index == 0) renderer.palette.link else renderer.palette.body.color,
                        maxLines = if (simple) 3 else 2,
                    )
                }
            }
        }
        Text(
            text = if (count > rows.size || !simple && count > 3) stringResource(R.string.markdown_view_all_rows, count)
                else stringResource(R.string.markdown_open_table_arrow),
            style = MaterialTheme.typography.labelSmall, color = renderer.palette.link,
        )
    }
}

@Composable
internal fun DocumentImageViewer(image: DocumentImage, onBack: () -> Unit) {
    var caption by remember(image) { mutableStateOf(true) }
    Dialog(visible = true, onDismissRequest = onBack) {
        ZoomableMedia(mediaKey = image, onTap = { caption = !caption }, content = {
            if (image.available) {
                image.Content(Modifier.fillMaxSize(), fullScreen = true)
                return@ZoomableMedia
            }
            Column(Modifier.fillMaxWidth(0.78f), horizontalAlignment = Alignment.CenterHorizontally) {
                if (image.alt.isNotBlank()) {
                    AutoMarqueeText(
                        text = image.alt, maxLines = 3, textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = stringResource(R.string.markdown_image_unavailable), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }) { _, _ ->
            if (caption && image.available && image.alt.isNotBlank()) AutoMarqueeText(
                text = image.alt, maxLines = 2,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp).fillMaxWidth(0.66f)
                    .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.small).padding(4.dp),
                color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyExtraSmall, textAlign = TextAlign.Center,
            )
        }
    }
}
