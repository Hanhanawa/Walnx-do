package com.hanhanawa.walnxdo.ui.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.hanhanawa.walnxdo.R

@Composable
fun MarkdownFormatDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onInsert: (String) -> Unit,
) {
    if (!visible) return
    val tools = listOf(
        Triple(stringResource(R.string.composer_format_heading), Icons.Rounded.FormatSize, stringResource(R.string.composer_snippet_heading)),
        Triple(stringResource(R.string.composer_format_bold), Icons.Rounded.FormatBold, stringResource(R.string.composer_snippet_bold)),
        Triple(stringResource(R.string.composer_format_italic), Icons.Rounded.FormatItalic, stringResource(R.string.composer_snippet_italic)),
        Triple(stringResource(R.string.composer_format_link), Icons.Rounded.Link, stringResource(R.string.composer_snippet_link)),
        Triple(stringResource(R.string.composer_format_quote), Icons.Rounded.FormatQuote, stringResource(R.string.composer_snippet_quote)),
        Triple(stringResource(R.string.composer_format_code), Icons.Rounded.Code, stringResource(R.string.composer_snippet_code)),
        Triple(stringResource(R.string.composer_format_table), Icons.Rounded.TableRows, stringResource(R.string.composer_snippet_table)),
        Triple(stringResource(R.string.composer_format_list), Icons.AutoMirrored.Rounded.FormatListBulleted, stringResource(R.string.composer_snippet_list)),
    )
    ActionMenu(
        visible = true,
        title = stringResource(R.string.composer_format),
        onDismiss = onDismiss,
        actions = tools.map { (label, icon, snippet) ->
            DialogAction(
                icon = icon,
                label = label,
                onClick = { onInsert(snippet) },
            )
        },
    )
}