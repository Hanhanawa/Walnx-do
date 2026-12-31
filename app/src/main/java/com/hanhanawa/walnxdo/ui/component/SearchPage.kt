package com.hanhanawa.walnxdo.ui.component

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import com.hanhanawa.walnxdo.R
import com.hanhanawa.walnxdo.ui.state.SearchHistoryState

@Composable
internal fun SearchPage(
    title: String,
    history: SearchHistoryState? = null,
    initialQuery: String,
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    showEdgeButton: Boolean = true,
    allowEmptyQuery: Boolean = false,
) {
    val listState = rememberTransformingLazyColumnState()
    val query = rememberSaveable(initialQuery, saver = TextFieldState.Saver) { TextFieldState(initialQuery) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    fun submit(value: String) {
        if (!allowEmptyQuery && value.isBlank()) return
        keyboard?.hide()
        focusManager.clearFocus()
        val submitted = value.trim()
        query.setTextAndPlaceCursorAtEnd(submitted)
        history?.record(submitted)
        onSearch(submitted)
    }
    Box(Modifier.imePadding()) {
        ScreenList(pageTitle = title, onBack = onBack, showEdgeButton = showEdgeButton, listState = listState) { spec ->
            item {
                ScaledItem(transformationSpec = spec, content = {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(
                            state = query,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            onKeyboardAction = { submit(query.text.toString()) },
                            modifier = Modifier.weight(1f).heightIn(min = ButtonDefaults.Height)
                                .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.large)
                                .padding(12.dp).semantics { contentDescription = title },
                            decorator = { field ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (query.text.isEmpty()) AutoMarqueeText(stringResource(R.string.wear_search_input), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    field()
                                }
                            },
                        )
                        FilledTonalIconButton(
                            onClick = { submit(query.text.toString()) },
                            enabled = allowEmptyQuery || query.text.isNotBlank(),
                            modifier = Modifier.size(ButtonDefaults.Height),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = title)
                        }
                    }
                })
            }
            item {
                SectionHeader(
                    transformationSpec = spec,
                    title = stringResource(R.string.wear_search_history),
                )
            }
            if (history?.entries.isNullOrEmpty()) {
                item {
                    EmptyState(
                        transformationSpec = spec,
                        icon = Icons.Rounded.History,
                        text = stringResource(R.string.wear_search_history_empty),
                    )
                }
            }
            history?.entries?.forEach { previous ->
                item(key = previous) {
                    ModuleSwipeActions(
                        spec,
                        scrolling = listState.isScrollInProgress,
                        modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null),
                        primary = IconAction(
                            icon = Icons.Rounded.Delete,
                            label = stringResource(R.string.delete),
                            onClick = { history.remove(previous) },
                            destructive = true,
                        ),
                    ) {
                        ActionButton(
                            icon = Icons.Rounded.History,
                            label = previous,
                            onClick = { submit(previous) },
                            colors = ButtonDefaults.filledTonalButtonColors(),
                        )
                    }
                }
            }
        }
    }
}
